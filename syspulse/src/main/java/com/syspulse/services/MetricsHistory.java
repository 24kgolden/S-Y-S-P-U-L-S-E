package com.syspulse.services;

import com.syspulse.model.SystemSnapshot;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * MetricsHistory - Historial circular de métricas para gráficos sparkline.
 *
 * Mantiene los últimos N snapshots en un buffer circular (Deque).
 * La UI puede usar este historial para dibujar mini-gráficos de tendencia
 * directamente en la terminal con caracteres Unicode como:
 *
 *   ▁▁▂▃▄▅▆▇█▇▆▅▄▃  ← sparkline de uso de CPU
 *
 * Diseñado para ser thread-safe con sincronización mínima.
 */
public class MetricsHistory {

    /** Caracteres Unicode para sparklines (de menor a mayor) */
    private static final char[] SPARK_CHARS = {'▁', '▂', '▃', '▄', '▅', '▆', '▇', '█'};

    private final int maxSize;

    // Buffers de valores históricos (doble para CPU y RAM principalmente)
    private final Deque<Double> cpuHistory;
    private final Deque<Double> ramHistory;
    private final Deque<Double> tempHistory;

    public MetricsHistory(int maxSize) {
        this.maxSize    = maxSize;
        this.cpuHistory  = new ArrayDeque<>(maxSize);
        this.ramHistory  = new ArrayDeque<>(maxSize);
        this.tempHistory = new ArrayDeque<>(maxSize);
    }

    /**
     * Añade un snapshot al historial.
     * Elimina el más antiguo si se supera el tamaño máximo.
     */
    public synchronized void add(SystemSnapshot snapshot) {
        if (snapshot == null) return;

        addToBuffer(cpuHistory,  snapshot.getCpu().getTotalUsagePercent());
        addToBuffer(ramHistory,  snapshot.getMemory().getUsedPercent());

        if (snapshot.getTemperature().isAvailable()) {
            addToBuffer(tempHistory, snapshot.getTemperature().getCpuTemperatureCelsius());
        }
    }

    private void addToBuffer(Deque<Double> buffer, double value) {
        if (buffer.size() >= maxSize) {
            buffer.pollFirst(); // eliminar el más antiguo
        }
        buffer.addLast(value);
    }

    /**
     * Genera un sparkline de CPU para la UI.
     * Ej: "▁▂▃▄▅▆▇█▇▆▅▄▃▂▁▂▃▄▅▆"
     *
     * @param width Número de caracteres del sparkline
     */
    public synchronized String getCpuSparkline(int width) {
        return buildSparkline(cpuHistory, width, 0.0, 100.0);
    }

    public synchronized String getRamSparkline(int width) {
        return buildSparkline(ramHistory, width, 0.0, 100.0);
    }

    public synchronized String getTempSparkline(int width) {
        return buildSparkline(tempHistory, width, 30.0, 100.0);
    }

    /**
     * Construye la cadena sparkline desde un buffer de valores.
     *
     * @param buffer  Buffer de valores históricos
     * @param width   Ancho deseado del sparkline
     * @param minVal  Valor mínimo esperado (escala)
     * @param maxVal  Valor máximo esperado (escala)
     */
    private String buildSparkline(Deque<Double> buffer, int width, double minVal, double maxVal) {
        if (buffer.isEmpty()) {
            return "▁".repeat(width);
        }

        List<Double> values = new ArrayList<>(buffer);

        // Si hay menos puntos que el ancho, repetir el primero para llenar
        while (values.size() < width) {
            values.add(0, values.isEmpty() ? 0.0 : values.get(0));
        }

        // Tomar los últimos N puntos
        int start = Math.max(0, values.size() - width);
        values = values.subList(start, values.size());

        double range = maxVal - minVal;
        if (range <= 0) range = 1.0;

        StringBuilder sb = new StringBuilder();
        for (double v : values) {
            double normalized = Math.max(0.0, Math.min(1.0, (v - minVal) / range));
            int idx = (int) Math.round(normalized * (SPARK_CHARS.length - 1));
            idx = Math.max(0, Math.min(SPARK_CHARS.length - 1, idx));
            sb.append(SPARK_CHARS[idx]);
        }

        return sb.toString();
    }

    // Getters para la UI
    public synchronized List<Double> getCpuValues()  { return new ArrayList<>(cpuHistory); }
    public synchronized List<Double> getRamValues()  { return new ArrayList<>(ramHistory); }
    public synchronized List<Double> getTempValues() { return new ArrayList<>(tempHistory); }

    public int getMaxSize() { return maxSize; }
}
