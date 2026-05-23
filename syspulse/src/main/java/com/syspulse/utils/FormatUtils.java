package com.syspulse.utils;

/**
 * FormatUtils - Utilidades de formateo para la interfaz TUI.
 *
 * Centraliza toda la lógica de conversión de valores numéricos a
 * strings legibles: bytes a KB/MB/GB, segundos a HH:MM:SS, etc.
 *
 * Clase utilitaria - solo métodos estáticos, no instanciable.
 */
public final class FormatUtils {

    private FormatUtils() {}

    // ─── Formateo de bytes ───────────────────────────────────────────────────

    private static final long KB = 1024L;
    private static final long MB = 1024L * KB;
    private static final long GB = 1024L * MB;
    private static final long TB = 1024L * GB;

    /**
     * Convierte bytes a representación humana legible.
     * Ej: 1073741824 → "1.0 GB"
     */
    public static String formatBytes(long bytes) {
        if (bytes < 0)  return "N/A";
        if (bytes < KB) return bytes + " B";
        if (bytes < MB) return String.format("%.1f KB", bytes / (double) KB);
        if (bytes < GB) return String.format("%.1f MB", bytes / (double) MB);
        if (bytes < TB) return String.format("%.2f GB", bytes / (double) GB);
        return String.format("%.2f TB", bytes / (double) TB);
    }

    /**
     * Formatea bytes por segundo para velocidades de red/disco.
     * Ej: 1048576 → "1.0 MB/s"
     */
    public static String formatBytesPerSec(long bytesPerSec) {
        if (bytesPerSec < 0)  return "0 B/s";
        if (bytesPerSec < KB) return bytesPerSec + " B/s";
        if (bytesPerSec < MB) return String.format("%.1f KB/s", bytesPerSec / (double) KB);
        if (bytesPerSec < GB) return String.format("%.1f MB/s", bytesPerSec / (double) MB);
        return String.format("%.2f GB/s", bytesPerSec / (double) GB);
    }

    // ─── Formateo de tiempo ──────────────────────────────────────────────────

    /**
     * Convierte segundos a formato legible de uptime.
     * Ej: 90061 → "1d 1h 1m"
     */
    public static String formatUptime(long seconds) {
        if (seconds < 0) return "N/A";

        long days    = seconds / 86400;
        long hours   = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;

        StringBuilder sb = new StringBuilder();
        if (days    > 0) sb.append(days).append("d ");
        if (hours   > 0) sb.append(hours).append("h ");
        sb.append(minutes).append("m");
        return sb.toString().trim();
    }

    /**
     * Convierte segundos a HH:MM:SS (para tiempo de CPU de procesos).
     */
    public static String formatCpuTime(long totalMs) {
        long seconds = totalMs / 1000;
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        return String.format("%02d:%02d:%02d", h, m, s);
    }

    // ─── Formateo de porcentajes ─────────────────────────────────────────────

    /**
     * Formatea un porcentaje con un decimal.
     * Ej: 72.456 → "72.5%"
     */
    public static String formatPercent(double percent) {
        return String.format("%.1f%%", Math.max(0, Math.min(100, percent)));
    }

    /**
     * Formatea porcentaje con padding para alineación en columnas.
     * Ej: 5.2% → " 5.2%"  (siempre 5 caracteres)
     */
    public static String formatPercentPadded(double percent) {
        return String.format("%5.1f%%", Math.max(0, Math.min(100, percent)));
    }

    // ─── Formateo de frecuencia ──────────────────────────────────────────────

    /**
     * Formatea frecuencia en MHz o GHz.
     * Ej: 3600 → "3.60 GHz"
     */
    public static String formatFrequency(long mhz) {
        if (mhz <= 0) return "N/A";
        if (mhz < 1000) return mhz + " MHz";
        return String.format("%.2f GHz", mhz / 1000.0);
    }

    // ─── Formateo de temperatura ─────────────────────────────────────────────

    /**
     * Formatea temperatura en Celsius.
     * Ej: 63.0 → "63°C"
     */
    public static String formatTemperature(double celsius) {
        if (celsius <= 0) return "N/A";
        return String.format("%.0f°C", celsius);
    }

    // ─── Utilidades de strings ───────────────────────────────────────────────

    /**
     * Trunca un string y añade "…" si supera el máximo.
     */
    public static String truncate(String s, int maxLen) {
        if (s == null) return "";
        if (s.length() <= maxLen) return s;
        return s.substring(0, maxLen - 1) + "…";
    }

    /**
     * Rellena un string con espacios a la derecha hasta el ancho dado.
     */
    public static String padRight(String s, int width) {
        if (s == null) s = "";
        if (s.length() >= width) return s.substring(0, width);
        return s + " ".repeat(width - s.length());
    }

    /**
     * Rellena un string con espacios a la izquierda hasta el ancho dado.
     */
    public static String padLeft(String s, int width) {
        if (s == null) s = "";
        if (s.length() >= width) return s.substring(0, width);
        return " ".repeat(width - s.length()) + s;
    }
}
