package com.syspulse.config;

import lombok.Getter;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/**
 * AppConfig - Configuración centralizada de SysPulse
 *
 * Patrón Singleton con carga desde archivo de propiedades.
 * Permite personalización sin recompilación del proyecto.
 *
 * El archivo de config se busca en:
 *   1. ~/.syspulse/config.properties  (config del usuario)
 *   2. classpath:/syspulse.properties  (defaults del proyecto)
 */
@Getter
@Setter
public class AppConfig {

    private static final Logger log = LoggerFactory.getLogger(AppConfig.class);

    // ─── Instancia Singleton ────────────────────────────────────────────────
    private static volatile AppConfig instance;

    // ─── Configuración de actualización ────────────────────────────────────
    /** Intervalo de refresco en milisegundos (default: 1000ms = 1 segundo) */
    private long refreshIntervalMs = 1000L;

    /** Cuántos procesos mostrar en la lista */
    private int maxProcessesDisplayed = 10;

    /** Ordenar procesos por: CPU, MEMORY, PID, NAME */
    private String processSortBy = "CPU";

    // ─── Configuración visual ───────────────────────────────────────────────
    /** Tema de color: CYBERPUNK, MATRIX, CLASSIC, MINIMAL */
    private String colorTheme = "CYBERPUNK";

    /** Carácter para barras de progreso (bloque lleno) */
    private String barFilled = "█";

    /** Carácter para barras de progreso (bloque vacío) */
    private String barEmpty = "░";

    /** Ancho de las barras de progreso */
    private int barWidth = 20;

    /** Mostrar uso por núcleo de CPU */
    private boolean showPerCoreUsage = true;

    /** Mostrar temperatura (requiere sensores) */
    private boolean showTemperature = true;

    /** Habilitar animaciones/parpadeo */
    private boolean enableAnimations = true;

    // ─── Configuración de logs ──────────────────────────────────────────────
    /** Directorio base de SysPulse en el home del usuario */
    private String syspulseHome = System.getProperty("user.home") + "/.syspulse";

    /** Habilitar exportación de métricas a JSON */
    private boolean exportMetrics = false;

    /** Intervalo de exportación en segundos */
    private int exportIntervalSeconds = 60;

    // ─── Umbrales de alerta ─────────────────────────────────────────────────
    /** % CPU para marcar como crítico (rojo) */
    private double cpuCriticalThreshold = 90.0;

    /** % RAM para marcar como alto (amarillo) */
    private double ramWarningThreshold = 75.0;

    /** % RAM para marcar como crítico (rojo) */
    private double ramCriticalThreshold = 90.0;

    /** % Disco para marcar como alto */
    private double diskWarningThreshold = 80.0;

    /** Temperatura CPU crítica en Celsius */
    private double tempCriticalThreshold = 85.0;

    // ─── Constructor privado (Singleton) ────────────────────────────────────
    private AppConfig() {
        loadConfiguration();
        ensureDirectoriesExist();
    }

    /**
     * Obtiene la instancia única de AppConfig.
     * Thread-safe con double-checked locking.
     */
    public static AppConfig getInstance() {
        if (instance == null) {
            synchronized (AppConfig.class) {
                if (instance == null) {
                    instance = new AppConfig();
                }
            }
        }
        return instance;
    }

    /**
     * Carga configuración desde archivo de propiedades.
     * Prioridad: archivo de usuario > defaults del classpath.
     */
    private void loadConfiguration() {
        Properties props = new Properties();

        // 1. Cargar defaults desde classpath
        try (InputStream is = getClass().getResourceAsStream("/syspulse.properties")) {
            if (is != null) {
                props.load(is);
                log.debug("Configuración base cargada desde classpath");
            }
        } catch (IOException e) {
            log.warn("No se pudo cargar syspulse.properties del classpath", e);
        }

        // 2. Override con config del usuario si existe
        Path userConfig = Paths.get(syspulseHome, "config.properties");
        if (Files.exists(userConfig)) {
            try (InputStream is = Files.newInputStream(userConfig)) {
                props.load(is);
                log.info("Configuración del usuario cargada desde: {}", userConfig);
            } catch (IOException e) {
                log.warn("Error leyendo config del usuario: {}", userConfig, e);
            }
        }

        // 3. Aplicar propiedades cargadas
        applyProperties(props);
    }

    /**
     * Aplica las propiedades cargadas a los campos de configuración.
     */
    private void applyProperties(Properties props) {
        refreshIntervalMs     = getLong(props,   "refresh.interval.ms",       refreshIntervalMs);
        maxProcessesDisplayed = getInt(props,    "processes.max.displayed",    maxProcessesDisplayed);
        processSortBy         = getString(props, "processes.sort.by",          processSortBy);
        colorTheme            = getString(props, "ui.color.theme",             colorTheme);
        barWidth              = getInt(props,    "ui.bar.width",               barWidth);
        showPerCoreUsage      = getBool(props,   "cpu.show.per.core",          showPerCoreUsage);
        showTemperature       = getBool(props,   "temperature.show",           showTemperature);
        enableAnimations      = getBool(props,   "ui.enable.animations",       enableAnimations);
        exportMetrics         = getBool(props,   "export.metrics.enabled",     exportMetrics);
        exportIntervalSeconds = getInt(props,    "export.interval.seconds",    exportIntervalSeconds);
        cpuCriticalThreshold  = getDouble(props, "threshold.cpu.critical",     cpuCriticalThreshold);
        ramWarningThreshold   = getDouble(props, "threshold.ram.warning",      ramWarningThreshold);
        ramCriticalThreshold  = getDouble(props, "threshold.ram.critical",     ramCriticalThreshold);
        diskWarningThreshold  = getDouble(props, "threshold.disk.warning",     diskWarningThreshold);
        tempCriticalThreshold = getDouble(props, "threshold.temp.critical",    tempCriticalThreshold);
    }

    /**
     * Crea los directorios necesarios para SysPulse.
     */
    private void ensureDirectoriesExist() {
        try {
            Files.createDirectories(Paths.get(syspulseHome, "logs"));
            Files.createDirectories(Paths.get(syspulseHome, "exports"));
        } catch (IOException e) {
            log.warn("No se pudieron crear directorios de SysPulse en: {}", syspulseHome, e);
        }
    }

    // ─── Helpers de parsing seguro ──────────────────────────────────────────

    private String getString(Properties p, String key, String def) {
        return p.getProperty(key, def);
    }

    private int getInt(Properties p, String key, int def) {
        try { return Integer.parseInt(p.getProperty(key, String.valueOf(def))); }
        catch (NumberFormatException e) { return def; }
    }

    private long getLong(Properties p, String key, long def) {
        try { return Long.parseLong(p.getProperty(key, String.valueOf(def))); }
        catch (NumberFormatException e) { return def; }
    }

    private double getDouble(Properties p, String key, double def) {
        try { return Double.parseDouble(p.getProperty(key, String.valueOf(def))); }
        catch (NumberFormatException e) { return def; }
    }

    private boolean getBool(Properties p, String key, boolean def) {
        String val = p.getProperty(key);
        return val != null ? Boolean.parseBoolean(val) : def;
    }
}
