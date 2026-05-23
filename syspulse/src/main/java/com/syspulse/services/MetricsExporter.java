package com.syspulse.services;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.syspulse.config.AppConfig;
import com.syspulse.model.SystemSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * MetricsExporter - Exporta snapshots del sistema a archivos JSON.
 *
 * Diseñado para:
 *   - Análisis histórico offline
 *   - Integración futura con dashboards web (Grafana, etc.)
 *   - Debugging y auditoría de rendimiento
 *
 * Estrategia de escritura:
 *   - Acumula snapshots en memoria (buffer)
 *   - Cada N segundos (config) escribe el buffer a disco en batch
 *   - Un archivo por día: metrics-YYYY-MM-DD.jsonl (JSON Lines format)
 *
 * JSON Lines (JSONL): un JSON por línea, fácil de parsear y appendable.
 */
public class MetricsExporter {

    private static final Logger log = LoggerFactory.getLogger(MetricsExporter.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final AppConfig config;
    private final ObjectMapper mapper;
    private final Path exportDir;

    // Buffer en memoria para batch writes
    private final List<SystemSnapshot> buffer = new ArrayList<>();
    private final Object bufferLock = new Object();

    private ScheduledExecutorService scheduler;
    private volatile boolean running = false;

    public MetricsExporter(AppConfig config) {
        this.config    = config;
        this.exportDir = Paths.get(config.getSyspulseHome(), "exports");

        // Configurar Jackson con soporte de Java 8 time types
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .enable(SerializationFeature.INDENT_OUTPUT);
    }

    /**
     * Inicia el exportador si está habilitado en configuración.
     */
    public void start() {
        if (!config.isExportMetrics()) {
            log.debug("Exportación de métricas deshabilitada");
            return;
        }

        try {
            Files.createDirectories(exportDir);
        } catch (IOException e) {
            log.error("No se pudo crear directorio de exportación: {}", exportDir, e);
            return;
        }

        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "syspulse-exporter");
            t.setDaemon(true);
            return t;
        });

        long intervalSec = config.getExportIntervalSeconds();
        scheduler.scheduleAtFixedRate(
            this::flushBuffer,
            intervalSec, intervalSec,
            TimeUnit.SECONDS
        );

        running = true;
        log.info("MetricsExporter iniciado (intervalo: {}s, dir: {})", intervalSec, exportDir);
    }

    /**
     * Añade un snapshot al buffer de exportación.
     * Llamado desde DataCollectorService en cada ciclo.
     */
    public void addSnapshot(SystemSnapshot snapshot) {
        if (!running) return;
        synchronized (bufferLock) {
            buffer.add(snapshot);
            // Si el buffer crece mucho, forzar flush
            if (buffer.size() >= 120) {
                flushBuffer();
            }
        }
    }

    /**
     * Escribe el buffer actual a disco y lo limpia.
     */
    private void flushBuffer() {
        List<SystemSnapshot> toWrite;
        synchronized (bufferLock) {
            if (buffer.isEmpty()) return;
            toWrite = new ArrayList<>(buffer);
            buffer.clear();
        }

        Path file = exportDir.resolve("metrics-" + LocalDate.now().format(DATE_FMT) + ".jsonl");
        try {
            StringBuilder sb = new StringBuilder();
            for (SystemSnapshot snapshot : toWrite) {
                sb.append(mapper.writeValueAsString(snapshot)).append('\n');
            }

            Files.writeString(file, sb.toString(),
                StandardOpenOption.CREATE,
                StandardOpenOption.APPEND);

            log.debug("Exportados {} snapshots a {}", toWrite.size(), file.getFileName());
        } catch (IOException e) {
            log.error("Error exportando métricas a {}", file, e);
        }
    }

    /**
     * Para el exportador y hace flush final del buffer.
     */
    public void stop() {
        if (!running) return;
        running = false;

        if (scheduler != null) {
            scheduler.shutdown();
            try {
                scheduler.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // Flush final antes de cerrar
        flushBuffer();
        log.info("MetricsExporter detenido");
    }
}
