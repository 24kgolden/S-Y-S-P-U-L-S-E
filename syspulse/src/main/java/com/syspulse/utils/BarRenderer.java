package com.syspulse.utils;

import com.syspulse.config.AppConfig;

/**
 * BarRenderer - Generador de barras de progreso Unicode.
 *
 * Genera barras como:  ███████░░░░░ 65%
 *
 * El nivel de "llenado" determina qué caracteres se usan:
 *   - Normal (< warning):  color verde  ▓
 *   - Warning (< critical): color amarillo ▓
 *   - Critical (>= critical): color rojo ▓
 *
 * En modo texto puro devuelve la cadena sin códigos ANSI.
 * En modo Lanterna se aplican los TextColors en el renderer de UI.
 */
public class BarRenderer {

    /** Nivel de uso para determinar color */
    public enum UsageLevel {
        NORMAL,   // Verde
        WARNING,  // Amarillo
        CRITICAL  // Rojo
    }

    private final AppConfig config;

    public BarRenderer(AppConfig config) {
        this.config = config;
    }

    /**
     * Genera una barra de progreso con el ancho por defecto configurado.
     *
     * @param percent Porcentaje de uso (0.0 - 100.0)
     * @return Barra como string: "███████░░░░░"
     */
    public String render(double percent) {
        return render(percent, config.getBarWidth());
    }

    /**
     * Genera una barra de progreso con ancho específico.
     *
     * @param percent Porcentaje de uso (0.0 - 100.0)
     * @param width   Ancho total de la barra en caracteres
     * @return Barra como string
     */
    public String render(double percent, int width) {
        // Clamp al rango válido
        double clamped = Math.max(0.0, Math.min(100.0, percent));

        int filled = (int) Math.round(clamped / 100.0 * width);
        filled = Math.min(filled, width); // seguridad

        String filledChar = config.getBarFilled();
        String emptyChar  = config.getBarEmpty();

        return filledChar.repeat(filled) + emptyChar.repeat(width - filled);
    }

    /**
     * Genera una barra con indicador de porcentaje al final.
     * Ej: "███████░░░░  65.2%"
     */
    public String renderWithPercent(double percent) {
        return renderWithPercent(percent, config.getBarWidth());
    }

    public String renderWithPercent(double percent, int width) {
        String bar     = render(percent, width);
        String pctStr  = FormatUtils.formatPercentPadded(percent);
        return bar + " " + pctStr;
    }

    /**
     * Determina el nivel de uso basándose en los umbrales configurados.
     *
     * @param percent Porcentaje actual
     * @param type    Tipo de métrica para usar los umbrales correctos
     */
    public UsageLevel getUsageLevel(double percent, MetricType type) {
        return switch (type) {
            case CPU  -> {
                if (percent >= config.getCpuCriticalThreshold()) yield UsageLevel.CRITICAL;
                yield UsageLevel.NORMAL;
            }
            case RAM  -> {
                if (percent >= config.getRamCriticalThreshold()) yield UsageLevel.CRITICAL;
                if (percent >= config.getRamWarningThreshold())  yield UsageLevel.WARNING;
                yield UsageLevel.NORMAL;
            }
            case DISK -> {
                if (percent >= config.getDiskWarningThreshold()) yield UsageLevel.WARNING;
                yield UsageLevel.NORMAL;
            }
            default -> UsageLevel.NORMAL;
        };
    }

    /** Tipos de métricas para selección de umbral correcto */
    public enum MetricType {
        CPU, RAM, DISK, NETWORK, TEMPERATURE, GENERIC
    }
}
