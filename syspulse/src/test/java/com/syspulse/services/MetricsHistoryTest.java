package com.syspulse.services;

import com.syspulse.model.SystemSnapshot;
import com.syspulse.model.SystemSnapshot.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests para MetricsHistory - historial circular de métricas.
 */
class MetricsHistoryTest {

    private MetricsHistory history;

    @BeforeEach
    void setUp() {
        history = new MetricsHistory(5); // buffer pequeño para tests
    }

    @Test
    void add_singleSnapshot_recorded() {
        history.add(buildSnapshot(50.0, 60.0));
        List<Double> values = history.getCpuValues();
        assertEquals(1, values.size());
        assertEquals(50.0, values.get(0), 0.01);
    }

    @Test
    void add_exceedsMaxSize_oldestDropped() {
        for (int i = 1; i <= 7; i++) {
            history.add(buildSnapshot(i * 10.0, 50.0));
        }
        List<Double> values = history.getCpuValues();
        assertEquals(5, values.size()); // buffer máximo = 5
        // Los últimos 5 valores son: 30, 40, 50, 60, 70
        assertEquals(30.0, values.get(0), 0.01);
        assertEquals(70.0, values.get(4), 0.01);
    }

    @Test
    void getCpuSparkline_returnsCorrectLength() {
        for (int i = 0; i < 3; i++) {
            history.add(buildSnapshot(i * 25.0, 50.0));
        }
        String sparkline = history.getCpuSparkline(10);
        assertEquals(10, sparkline.length());
    }

    @Test
    void getCpuSparkline_emptyHistory_allLowest() {
        String sparkline = history.getCpuSparkline(5);
        // Buffer vacío → todos los caracteres deberían ser el más bajo
        assertEquals(5, sparkline.length());
        for (char c : sparkline.toCharArray()) {
            assertEquals('▁', c);
        }
    }

    @Test
    void addNull_doesNotThrow() {
        assertDoesNotThrow(() -> history.add(null));
        assertTrue(history.getCpuValues().isEmpty());
    }

    // ─── Helper para construir snapshots de prueba ──────────────────────────

    private SystemSnapshot buildSnapshot(double cpuPercent, double ramPercent) {
        long totalRam = 16L * 1024 * 1024 * 1024; // 16 GB
        long usedRam  = (long)(totalRam * ramPercent / 100.0);

        return SystemSnapshot.builder()
            .timestamp(Instant.now())
            .cpu(CpuMetrics.builder()
                .totalUsagePercent(cpuPercent)
                .perCoreUsagePercent(new double[]{cpuPercent})
                .frequencyMHz(3600)
                .maxFrequencyMHz(3600)
                .loadAverage(new double[]{0.5, 0.5, 0.5})
                .physicalCores(4)
                .logicalCores(8)
                .processorName("Test CPU")
                .ticks(new long[7])
                .build())
            .memory(MemoryMetrics.builder()
                .totalBytes(totalRam)
                .usedBytes(usedRam)
                .availableBytes(totalRam - usedRam)
                .usedPercent(ramPercent)
                .swapTotalBytes(0)
                .swapUsedBytes(0)
                .swapUsedPercent(0)
                .pageCacheBytes(0)
                .build())
            .disks(List.of())
            .networks(List.of())
            .processes(List.of())
            .temperature(TemperatureMetrics.builder()
                .cpuTemperatureCelsius(-1.0)
                .sensors(List.of())
                .available(false)
                .build())
            .systemInfo(SystemInfo.builder()
                .hostname("test-host")
                .operatingSystem("Linux")
                .kernelVersion("6.x")
                .architecture("amd64")
                .uptimeSeconds(3600)
                .cpuModel("Test CPU")
                .totalCores(8)
                .totalRamBytes(totalRam)
                .javaVersion("21")
                .build())
            .build();
    }
}
