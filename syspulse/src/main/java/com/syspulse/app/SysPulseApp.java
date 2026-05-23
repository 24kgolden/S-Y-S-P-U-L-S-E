package com.syspulse.app;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.syspulse.config.AppConfig;
import com.syspulse.model.SystemSnapshot;
import com.syspulse.services.AlertService;
import com.syspulse.services.DataCollectorService;
import com.syspulse.services.MetricsExporter;
import com.syspulse.services.MetricsHistory;
import com.syspulse.ui.HelpOverlay;
import com.syspulse.ui.KeyboardHandler;
import com.syspulse.ui.UiRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * SysPulseApp - Punto de entrada y controlador principal.
 *
 * Ensambla todos los servicios y coordina el ciclo de vida.
 *
 * Responsabilidades:
 *   - Inicialización ordenada de servicios
 *   - Loop de input con KeyboardHandler
 *   - Coordinación entre DataCollectorService → UiRenderer
 *   - Shutdown limpio (garantía de liberar terminal)
 *
 * Flujo de datos:
 *   DataCollectorService ──snapshot──► AlertService.evaluate()
 *                        ──snapshot──► MetricsHistory.add()
 *                        ──snapshot──► MetricsExporter.addSnapshot()
 *                        ──snapshot──► UiRenderer.render()
 */
public class SysPulseApp {

    private static final Logger log = LoggerFactory.getLogger(SysPulseApp.class);

    private final AppConfig            config;
    private final DataCollectorService collector;
    private final UiRenderer           ui;
    private final AlertService         alertService;
    private final MetricsExporter      exporter;
    private final MetricsHistory       history;
    private final KeyboardHandler      keyboard;

    private volatile boolean running     = true;
    private volatile boolean showHelp    = false;
    private volatile boolean paused      = false;

    public SysPulseApp() {
        this.config       = AppConfig.getInstance();
        this.collector    = new DataCollectorService(config);
        this.ui           = new UiRenderer(config);
        this.alertService = new AlertService(config);
        this.exporter     = new MetricsExporter(config);
        this.history      = new MetricsHistory(60); // últimos 60 puntos
        this.keyboard     = new KeyboardHandler();
    }

    public void start() throws Exception {
        log.info("=== Iniciando SysPulse v1.0.0 ===");

        // 1. Inicializar UI primero (captura el terminal)
        ui.initialize();

        // 2. Registrar atajos de teclado
        setupKeyBindings();

        // 3. Iniciar servicios de soporte
        exporter.start();

        // 4. Registrar listener de snapshots
        collector.addSnapshotListener(this::onNewSnapshot);

        // 5. Iniciar colector (empieza a generar datos)
        collector.start();

        log.info("SysPulse iniciado. Presiona 'h' para ayuda, 'q' para salir.");

        // 6. Loop principal de input (bloquea hasta salir)
        runInputLoop();

        // 7. Shutdown garantizado (incluso si hay excepción arriba)
        shutdown();
    }

    // ─── Configuración de teclas ──────────────────────────────────────────────

    private void setupKeyBindings() {
        keyboard.bind('q', () -> {
            log.info("Salida solicitada por usuario");
            running = false;
        });

        keyboard.bind('h', () -> {
            showHelp = !showHelp;
            if (showHelp) {
                try {
                    new HelpOverlay(ui.getScreen()).show();
                } catch (Exception e) {
                    log.error("Error mostrando ayuda", e);
                    showHelp = false;
                }
            } else {
                // Re-renderizar el dashboard al cerrar help
                SystemSnapshot latest = collector.getLatestSnapshot();
                if (latest != null) ui.render(latest);
            }
        });

        keyboard.bind('s', () -> {
            cycleSortOrder();
            // Forzar re-render inmediato con nuevo orden
            SystemSnapshot latest = collector.getLatestSnapshot();
            if (latest != null) ui.render(latest);
        });

        keyboard.bind('r', () -> {
            SystemSnapshot latest = collector.getLatestSnapshot();
            if (latest != null) ui.render(latest);
        });

        // F5 - pausar/reanudar
        keyboard.bind(KeyType.F5, () -> {
            paused = !paused;
            log.info("Actualización {}", paused ? "pausada" : "reanudada");
        });

        // F10 - exportar snapshot actual a JSON manualmente
        keyboard.bind(KeyType.F10, () -> {
            SystemSnapshot latest = collector.getLatestSnapshot();
            if (latest != null) {
                exporter.addSnapshot(latest);
                log.info("Snapshot exportado manualmente");
            }
        });

        // Escape - cerrar overlays
        keyboard.bind(KeyType.Escape, () -> {
            if (showHelp) {
                showHelp = false;
                SystemSnapshot latest = collector.getLatestSnapshot();
                if (latest != null) ui.render(latest);
            }
        });
    }

    // ─── Callback de nuevos datos ─────────────────────────────────────────────

    /**
     * Llamado por DataCollectorService en cada ciclo (hilo del scheduler).
     */
    private void onNewSnapshot(SystemSnapshot snapshot) {
        if (!running) return;

        // Actualizar historial (sparklines)
        history.add(snapshot);

        // Evaluar alertas
        alertService.evaluate(snapshot);

        // Exportar si está habilitado
        exporter.addSnapshot(snapshot);

        // Renderizar (solo si no está pausado y no hay overlay)
        if (!paused && !showHelp) {
            ui.render(snapshot);
        }
    }

    // ─── Loop de input ────────────────────────────────────────────────────────

    private void runInputLoop() {
        while (running) {
            try {
                KeyStroke key = ui.pollInput();
                if (key != null) {
                    // Si hay help abierto, cualquier tecla la cierra
                    if (showHelp && key.getKeyType() != KeyType.EOF) {
                        showHelp = false;
                        SystemSnapshot latest = collector.getLatestSnapshot();
                        if (latest != null) ui.render(latest);
                    } else {
                        keyboard.handle(key);
                    }

                    // EOF = terminal cerrado
                    if (key.getKeyType() == KeyType.EOF) {
                        running = false;
                    }
                }

                Thread.sleep(16); // ~60fps polling
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.error("Error en loop de input", e);
            }
        }
    }

    // ─── Helpers ──────────────────────────────────────────────────────────────

    private void cycleSortOrder() {
        String next = switch (config.getProcessSortBy()) {
            case "CPU"    -> "MEMORY";
            case "MEMORY" -> "PID";
            case "PID"    -> "NAME";
            default       -> "CPU";
        };
        config.setProcessSortBy(next);
        log.debug("Orden de procesos: {}", next);
    }

    // ─── Shutdown ─────────────────────────────────────────────────────────────

    private void shutdown() {
        log.info("Apagando SysPulse...");
        running = false;

        // Orden inverso al de inicio
        try { collector.stop();  } catch (Exception e) { log.error("Error deteniendo collector", e); }
        try { exporter.stop();   } catch (Exception e) { log.error("Error deteniendo exporter", e); }
        try { ui.shutdown();     } catch (Exception e) { log.error("Error cerrando UI", e); }

        log.info("SysPulse terminado correctamente.");
        System.out.println("\n◈ SysPulse cerrado. ¡Hasta luego!\n");
    }

    // ─── main ─────────────────────────────────────────────────────────────────

    public static void main(String[] args) {
        // Gancho de shutdown para liberar terminal si se interrumpe con Ctrl+C
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            // La pantalla Lanterna se restaura en UiRenderer.shutdown()
            // que ya se llama desde el flujo normal. Aquí solo logueamos.
            LoggerFactory.getLogger(SysPulseApp.class).info("ShutdownHook ejecutado");
        }, "syspulse-shutdown"));

        String os = System.getProperty("os.name", "").toLowerCase();
        if (!os.contains("linux") && !os.contains("mac")) {
            System.err.println("⚠  SysPulse está optimizado para Linux.");
            System.err.println("   Ejecutando en: " + os);
        }

        try {
            new SysPulseApp().start();
        } catch (Exception e) {
            System.err.println("\nError fatal: " + e.getMessage());
            LoggerFactory.getLogger(SysPulseApp.class).error("Error fatal", e);
            System.exit(1);
        }
    }
}
