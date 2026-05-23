package com.syspulse.memory;

import com.syspulse.model.SystemSnapshot.MemoryMetrics;
import com.syspulse.services.MetricsCollector;
import com.syspulse.services.OshiProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import oshi.hardware.GlobalMemory;
import oshi.hardware.VirtualMemory;

/**
 * MemoryCollector - Recolector de métricas de RAM y Swap.
 *
 * OSHI expone GlobalMemory para RAM física y VirtualMemory para swap.
 *
 * Notas sobre memoria en Linux:
 *   - "available" != "free": Linux usa memoria libre para cache de disco.
 *     getAvailable() retorna la memoria que PUEDE ser liberada inmediatamente
 *     para aplicaciones, que es el número útil para mostrar al usuario.
 *   - Page cache: memoria usada como buffer/cache del kernel.
 *     usedBytes = total - available (más preciso que total - free).
 */
public class MemoryCollector implements MetricsCollector<MemoryMetrics> {

    private static final Logger log = LoggerFactory.getLogger(MemoryCollector.class);

    private final GlobalMemory memory;

    public MemoryCollector(OshiProvider oshi) {
        this.memory = oshi.getHardware().getMemory();
    }

    @Override
    public MemoryMetrics collect() {
        try {
            return collectInternal();
        } catch (Exception e) {
            log.error("Error recolectando métricas de memoria", e);
            return buildEmptyMetrics();
        }
    }

    private MemoryMetrics collectInternal() {
        long total     = memory.getTotal();
        long available = memory.getAvailable();
        long used      = total - available;

        double usedPercent = total > 0 ? (double) used / total * 100.0 : 0.0;

        // ── Swap ─────────────────────────────────────────────────────────────
        VirtualMemory swap    = memory.getVirtualMemory();
        long swapTotal        = swap.getSwapTotal();
        long swapUsed         = swap.getSwapUsed();
        double swapPercent    = swapTotal > 0 ? (double) swapUsed / swapTotal * 100.0 : 0.0;

        // ── Page cache (Linux) ───────────────────────────────────────────────
        // En Linux: memory.getPageSize() * /proc/meminfo Cached
        // OSHI no expone directamente el page cache; lo aproximamos
        // como: total - used - free  (donde free es la memoria completamente libre)
        long pageCache = Math.max(0, available - (total - used));

        return MemoryMetrics.builder()
                .totalBytes(total)
                .availableBytes(available)
                .usedBytes(used)
                .usedPercent(usedPercent)
                .swapTotalBytes(swapTotal)
                .swapUsedBytes(swapUsed)
                .swapUsedPercent(swapPercent)
                .pageCacheBytes(pageCache)
                .build();
    }

    private MemoryMetrics buildEmptyMetrics() {
        return MemoryMetrics.builder()
                .totalBytes(0).availableBytes(0).usedBytes(0)
                .usedPercent(0.0).swapTotalBytes(0).swapUsedBytes(0)
                .swapUsedPercent(0.0).pageCacheBytes(0)
                .build();
    }

    @Override
    public String getName() {
        return "MemoryCollector";
    }
}
