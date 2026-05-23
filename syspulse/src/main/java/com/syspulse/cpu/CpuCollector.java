package com.syspulse.cpu;

import com.syspulse.model.SystemSnapshot.CpuMetrics;
import com.syspulse.services.MetricsCollector;
import com.syspulse.services.OshiProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import oshi.hardware.CentralProcessor;
import oshi.hardware.CentralProcessor.TickType;

/**
 * CpuCollector - Recolector de métricas del procesador.
 *
 * Cómo funciona el cálculo de uso de CPU:
 *
 *   OSHI usa "ticks" - contadores de tiempo en modo kernel/user/idle/etc.
 *   Para calcular el % de uso, necesitamos DOS lecturas con intervalo de
 *   tiempo entre ellas (delta de ticks). Esto es exactamente como lo hace
 *   el kernel de Linux con /proc/stat.
 *
 *   Primera lectura: guarda los ticks actuales
 *   Segunda lectura: calcula delta = ticks_nuevo - ticks_anterior
 *   % uso = (total_ticks - idle_ticks) / total_ticks * 100
 *
 * El mismo principio aplica para uso por núcleo.
 */
public class CpuCollector implements MetricsCollector<CpuMetrics> {

    private static final Logger log = LoggerFactory.getLogger(CpuCollector.class);

    private final CentralProcessor processor;

    // Ticks anteriores para calcular deltas (total del CPU)
    private long[] previousTicks;

    // Ticks anteriores por núcleo
    private long[][] previousPerCoreTicks;

    public CpuCollector(OshiProvider oshi) {
        this.processor = oshi.getHardware().getProcessor();
    }

    @Override
    public void initialize() {
        // Primera lectura de ticks - establece la línea base
        // Sin esto, la primera métrica daría 0% de uso
        previousTicks         = processor.getSystemCpuLoadTicks();
        previousPerCoreTicks  = processor.getProcessorCpuLoadTicks();
        log.debug("CpuCollector inicializado con {} núcleos lógicos",
                  processor.getLogicalProcessorCount());
    }

    @Override
    public CpuMetrics collect() {
        try {
            return collectInternal();
        } catch (Exception e) {
            log.error("Error recolectando métricas de CPU", e);
            return buildEmptyMetrics();
        }
    }

    private CpuMetrics collectInternal() {
        // ── Uso total del CPU ────────────────────────────────────────────────
        long[] currentTicks = processor.getSystemCpuLoadTicks();
        double totalUsage   = processor.getSystemCpuLoadBetweenTicks(previousTicks) * 100.0;
        previousTicks = currentTicks;

        // ── Uso por núcleo ───────────────────────────────────────────────────
        long[][] currentPerCoreTicks = processor.getProcessorCpuLoadTicks();
        double[] perCoreLoad = processor.getProcessorCpuLoadBetweenTicks(previousPerCoreTicks);
        previousPerCoreTicks = currentPerCoreTicks;

        // Convertir de 0-1 a 0-100 con límite para evitar valores > 100 por redondeo
        double[] perCorePercent = new double[perCoreLoad.length];
        for (int i = 0; i < perCoreLoad.length; i++) {
            perCorePercent[i] = Math.min(100.0, perCoreLoad[i] * 100.0);
        }

        // ── Frecuencia ───────────────────────────────────────────────────────
        // getProcessorIdentifier().getVendorFreq() = frecuencia base del fabricante
        // Para frecuencia actual hay que leer /sys/devices/system/cpu/cpu0/cpufreq/
        long maxFreqHz     = processor.getProcessorIdentifier().getVendorFreq();
        long currentFreqHz = processor.getCurrentFreq().length > 0
                             ? processor.getCurrentFreq()[0]
                             : maxFreqHz;

        // ── Carga promedio del sistema (solo Linux/Unix) ──────────────────────
        double[] loadAvg = processor.getSystemLoadAverage(3); // 1, 5, 15 min

        return CpuMetrics.builder()
                .totalUsagePercent(Math.min(100.0, totalUsage))
                .perCoreUsagePercent(perCorePercent)
                .frequencyMHz(currentFreqHz / 1_000_000)
                .maxFrequencyMHz(maxFreqHz / 1_000_000)
                .loadAverage(loadAvg)
                .physicalCores(processor.getPhysicalProcessorCount())
                .logicalCores(processor.getLogicalProcessorCount())
                .processorName(processor.getProcessorIdentifier().getName())
                .ticks(currentTicks)
                .build();
    }

    /**
     * Retorna métricas vacías/seguras en caso de error.
     * La UI nunca debe recibir null.
     */
    private CpuMetrics buildEmptyMetrics() {
        int cores = processor.getLogicalProcessorCount();
        return CpuMetrics.builder()
                .totalUsagePercent(0.0)
                .perCoreUsagePercent(new double[cores])
                .frequencyMHz(0)
                .maxFrequencyMHz(0)
                .loadAverage(new double[]{-1, -1, -1})
                .physicalCores(processor.getPhysicalProcessorCount())
                .logicalCores(cores)
                .processorName(processor.getProcessorIdentifier().getName())
                .ticks(new long[TickType.values().length])
                .build();
    }

    @Override
    public String getName() {
        return "CpuCollector";
    }
}
