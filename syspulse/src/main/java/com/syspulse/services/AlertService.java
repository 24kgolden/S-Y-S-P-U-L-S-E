package com.syspulse.services;

import com.syspulse.config.AppConfig;
import com.syspulse.model.SystemSnapshot;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * AlertService - Monitoreo de umbrales y notificaciones.
 *
 * Evalúa cada snapshot contra los umbrales configurados.
 * Cuando se supera un umbral, genera una alerta y la notifica.
 *
 * Anti-spam: Una misma alerta no se repite hasta que la métrica
 * vuelva a nivel normal (cooldown basado en estado).
 *
 * Arquitectura de extensión futura:
 *   - Añadir AlertChannel (email, Slack, webhook) como Strategy
 *   - Actualmente solo loggea; la integración externa es trivial
 */
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    public enum AlertLevel { WARNING, CRITICAL }

    /**
     * Representa una alerta generada.
     */
    public record Alert(
        Instant timestamp,
        AlertLevel level,
        String metric,
        double value,
        double threshold,
        String message
    ) {}

    private final AppConfig config;

    // Listeners de alertas (para UI, exportación, etc.)
    private final List<Consumer<Alert>> alertListeners = new ArrayList<>();

    // Estado de alertas activas para evitar spam
    // Key: nombre de métrica, Value: si la alerta está activa
    private final Map<String, Boolean> activeAlerts = new ConcurrentHashMap<>();

    public AlertService(AppConfig config) {
        this.config = config;
    }

    /**
     * Evalúa un snapshot y genera alertas si corresponde.
     */
    public void evaluate(SystemSnapshot snapshot) {
        if (snapshot == null) return;

        // CPU
        checkThreshold("cpu.total",
            snapshot.getCpu().getTotalUsagePercent(),
            config.getCpuCriticalThreshold(),
            -1, // no hay warning para CPU, solo critical
            "CPU");

        // RAM
        checkThreshold("ram.used",
            snapshot.getMemory().getUsedPercent(),
            config.getRamCriticalThreshold(),
            config.getRamWarningThreshold(),
            "RAM");

        // Temperatura
        if (snapshot.getTemperature().isAvailable()) {
            checkThreshold("cpu.temp",
                snapshot.getTemperature().getCpuTemperatureCelsius(),
                config.getTempCriticalThreshold(),
                config.getTempCriticalThreshold() - 10,
                "CPU Temp");
        }

        // Discos
        for (var disk : snapshot.getDisks()) {
            checkThreshold("disk." + disk.getMountPoint(),
                disk.getUsedPercent(),
                95.0, // crítico
                config.getDiskWarningThreshold(),
                "Disco " + disk.getMountPoint());
        }
    }

    private void checkThreshold(String key, double value, double critical, double warning, String label) {
        AlertLevel level = null;
        double threshold = 0;

        if (critical > 0 && value >= critical) {
            level = AlertLevel.CRITICAL;
            threshold = critical;
        } else if (warning > 0 && value >= warning) {
            level = AlertLevel.WARNING;
            threshold = warning;
        }

        boolean wasActive = activeAlerts.getOrDefault(key, false);

        if (level != null && !wasActive) {
            // Nueva alerta: activar y notificar
            activeAlerts.put(key, true);
            Alert alert = new Alert(
                Instant.now(),
                level,
                key,
                value,
                threshold,
                String.format("[%s] %s: %.1f%% (umbral: %.0f%%)", level, label, value, threshold)
            );
            notifyAlert(alert);
        } else if (level == null && wasActive) {
            // Volvió a normal: desactivar
            activeAlerts.put(key, false);
            log.info("[RECUPERADO] {} volvió a niveles normales ({:.1f}%)", label, value);
        }
    }

    private void notifyAlert(Alert alert) {
        // Log siempre
        if (alert.level() == AlertLevel.CRITICAL) {
            log.warn("🔴 ALERTA CRÍTICA: {}", alert.message());
        } else {
            log.warn("🟡 ADVERTENCIA: {}", alert.message());
        }

        // Notificar a listeners (UI, etc.)
        for (Consumer<Alert> listener : alertListeners) {
            try {
                listener.accept(alert);
            } catch (Exception e) {
                log.error("Error en listener de alerta", e);
            }
        }
    }

    public void addAlertListener(Consumer<Alert> listener) {
        alertListeners.add(listener);
    }

    /**
     * Retorna las alertas actualmente activas.
     */
    public List<String> getActiveAlertKeys() {
        return activeAlerts.entrySet().stream()
            .filter(Map.Entry::getValue)
            .map(Map.Entry::getKey)
            .toList();
    }

    public boolean hasActiveAlerts() {
        return activeAlerts.values().stream().anyMatch(v -> v);
    }
}
