package com.syspulse.services;

import com.syspulse.config.AppConfig;
import com.syspulse.cpu.CpuCollector;
import com.syspulse.disk.DiskCollector;
import com.syspulse.memory.MemoryCollector;
import com.syspulse.model.SystemSnapshot;
import com.syspulse.network.NetworkCollector;
import com.syspulse.process.ProcessCollector;
import com.syspulse.temperature.TemperatureCollector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * DataCollectorService - Servicio orquestador de todos los collectors.
 *
 * Patrón: Facade + Observer
 *
 * Este servicio:
 *   1. Inicializa todos los collectors
 *   2. Los ejecuta periódicamente en un hilo separado
 *   3. Mantiene el último snapshot disponible (thread-safe)
 *   4. Notifica a los listeners (UI) cuando hay nuevos datos
 *
 * Concurrencia:
 *   - Un ScheduledExecutorService ejecuta la recolección cada N ms
 *   - El snapshot se guarda en AtomicReference (lectura sin lock desde UI)
 *   - Los listeners se notifican en el hilo del scheduler (no el EDT)
 */
public class DataCollectorService {

    private static final Logger log = LoggerFactory.getLogger(DataCollectorService.class);

    private final AppConfig config;
    private final OshiProvider oshi;

    // ─── Collectors ──────────────────────────────────────────────────────────
    private final CpuCollector         cpuCollector;
    private final MemoryCollector      memoryCollector;
    private final DiskCollector        diskCollector;
    private final NetworkCollector     networkCollector;
    private final ProcessCollector     processCollector;
    private final TemperatureCollector temperatureCollector;
    private final SystemInfoCollector  systemInfoCollector;

    // ─── Estado ──────────────────────────────────────────────────────────────
    /** Último snapshot recolectado, accesible sin bloqueos */
    private final AtomicReference<SystemSnapshot> latestSnapshot = new AtomicReference<>();

    /** Listeners que se notifican cuando hay nuevo snapshot */
    private final CopyOnWriteArrayList<Consumer<SystemSnapshot>> listeners = new CopyOnWriteArrayList<>();

    /** Executor del scheduler de recolección */
    private ScheduledExecutorService scheduler;

    /** Tarea de recolección en curso */
    private ScheduledFuture<?> collectionTask;

    /** Si el servicio está activo */
    private volatile boolean running = false;

    public DataCollectorService(AppConfig config) {
        this.config = config;
        this.oshi   = OshiProvider.getInstance();

        // Instanciar collectors
        this.cpuCollector         = new CpuCollector(oshi);
        this.memoryCollector      = new MemoryCollector(oshi);
        this.diskCollector        = new DiskCollector(oshi);
        this.networkCollector     = new NetworkCollector(oshi);
        this.processCollector     = new ProcessCollector(oshi, config);
        this.temperatureCollector = new TemperatureCollector(oshi);
        this.systemInfoCollector  = new SystemInfoCollector(oshi);
    }

    /**
     * Inicia el servicio de recolección.
     *
     * Inicializa todos los collectors, realiza una primera recolección
     * síncrona para que la UI tenga datos inmediatamente, y luego
     * programa el ciclo periódico.
     */
    public void start() {
        if (running) {
            log.warn("DataCollectorService ya está en ejecución");
            return;
        }

        log.info("Inicializando collectors...");

        // Inicializar todos (establece líneas base para deltas)
        cpuCollector.initialize();
        memoryCollector.initialize();
        diskCollector.initialize();
        networkCollector.initialize();
        processCollector.initialize();
        temperatureCollector.initialize();
        systemInfoCollector.initialize();

        // Primera recolección inmediata
        // (los deltas darán 0% pero al menos la UI tiene datos para mostrar)
        collectAndNotify();

        // Programar recolección periódica
        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "syspulse-collector");
            t.setDaemon(true); // No bloquear shutdown de la JVM
            return t;
        });

        collectionTask = scheduler.scheduleAtFixedRate(
            this::collectAndNotify,
            config.getRefreshIntervalMs(),  // delay inicial
            config.getRefreshIntervalMs(),  // período
            TimeUnit.MILLISECONDS
        );

        running = true;
        log.info("DataCollectorService iniciado (intervalo: {}ms)", config.getRefreshIntervalMs());
    }

    /**
     * Detiene el servicio de forma limpia.
     */
    public void stop() {
        if (!running) return;

        running = false;
        if (collectionTask != null) {
            collectionTask.cancel(false);
        }
        if (scheduler != null) {
            scheduler.shutdown();
            try {
                if (!scheduler.awaitTermination(3, TimeUnit.SECONDS)) {
                    scheduler.shutdownNow();
                }
            } catch (InterruptedException e) {
                scheduler.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        // Liberar recursos de collectors
        cpuCollector.shutdown();
        memoryCollector.shutdown();
        networkCollector.shutdown();

        log.info("DataCollectorService detenido");
    }

    /**
     * Recolecta todas las métricas y notifica a los listeners.
     * Se ejecuta en el hilo del scheduler.
     */
    private void collectAndNotify() {
        try {
            SystemSnapshot snapshot = buildSnapshot();
            latestSnapshot.set(snapshot);

            // Notificar a todos los listeners (UI)
            for (Consumer<SystemSnapshot> listener : listeners) {
                try {
                    listener.accept(snapshot);
                } catch (Exception e) {
                    log.error("Error en listener de snapshot", e);
                }
            }
        } catch (Exception e) {
            log.error("Error en ciclo de recolección", e);
        }
    }

    /**
     * Construye un snapshot completo del sistema.
     */
    private SystemSnapshot buildSnapshot() {
        return SystemSnapshot.builder()
                .timestamp(Instant.now())
                .cpu(cpuCollector.collect())
                .memory(memoryCollector.collect())
                .disks(diskCollector.collect())
                .networks(networkCollector.collect())
                .processes(processCollector.collect())
                .temperature(temperatureCollector.collect())
                .systemInfo(systemInfoCollector.collect())
                .build();
    }

    /**
     * Retorna el último snapshot disponible.
     * Puede ser null si aún no se ha recolectado ninguno.
     */
    public SystemSnapshot getLatestSnapshot() {
        return latestSnapshot.get();
    }

    /**
     * Registra un listener que será notificado con cada nuevo snapshot.
     *
     * @param listener Función que recibe el snapshot (generalmente la UI)
     */
    public void addSnapshotListener(Consumer<SystemSnapshot> listener) {
        listeners.add(listener);
    }

    public void removeSnapshotListener(Consumer<SystemSnapshot> listener) {
        listeners.remove(listener);
    }

    public boolean isRunning() {
        return running;
    }
}
