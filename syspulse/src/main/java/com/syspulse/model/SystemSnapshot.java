package com.syspulse.model;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

/**
 * SystemSnapshot - Fotografía completa del sistema en un instante dado.
 *
 * Patrón: Value Object / DTO
 *
 * Esta clase agrupa TODAS las métricas del sistema en un objeto inmutable.
 * Los collectors llenan este objeto, y la UI lo consume para renderizar.
 *
 * Ventajas:
 *   - Separación total entre recolección y presentación
 *   - Thread-safe para pasarlo entre hilos
 *   - Fácil de serializar a JSON para exportación
 *   - Historial: se puede almacenar una lista de snapshots
 */
@Data
@Builder
public class SystemSnapshot {

    /** Timestamp del snapshot */
    private final Instant timestamp;

    /** Métricas de CPU */
    private final CpuMetrics cpu;

    /** Métricas de memoria */
    private final MemoryMetrics memory;

    /** Lista de discos/particiones */
    private final List<DiskMetrics> disks;

    /** Lista de interfaces de red activas */
    private final List<NetworkMetrics> networks;

    /** Lista de procesos (ordenada según config) */
    private final List<ProcessInfo> processes;

    /** Temperaturas de sensores */
    private final TemperatureMetrics temperature;

    /** Información estática del sistema */
    private final SystemInfo systemInfo;

    // =========================================================
    // INNER CLASSES - Métricas por módulo
    // =========================================================

    /**
     * Métricas de CPU
     */
    @Data
    @Builder
    public static class CpuMetrics {
        /** Uso total de CPU en porcentaje (0.0 - 100.0) */
        private final double totalUsagePercent;

        /** Uso por núcleo lógico (índice = núcleo) */
        private final double[] perCoreUsagePercent;

        /** Frecuencia actual en MHz */
        private final long frequencyMHz;

        /** Frecuencia máxima en MHz */
        private final long maxFrequencyMHz;

        /** Carga promedio del sistema (1, 5, 15 minutos) */
        private final double[] loadAverage;

        /** Número de núcleos físicos */
        private final int physicalCores;

        /** Número de núcleos lógicos (con HyperThreading) */
        private final int logicalCores;

        /** Nombre del procesador */
        private final String processorName;

        /** Ticks de CPU (idle, user, system, etc.) para delta */
        private final long[] ticks;
    }

    /**
     * Métricas de Memoria RAM y Swap
     */
    @Data
    @Builder
    public static class MemoryMetrics {
        /** RAM total en bytes */
        private final long totalBytes;

        /** RAM disponible en bytes */
        private final long availableBytes;

        /** RAM usada en bytes (total - available) */
        private final long usedBytes;

        /** Porcentaje de RAM usada */
        private final double usedPercent;

        /** Swap total en bytes */
        private final long swapTotalBytes;

        /** Swap usado en bytes */
        private final long swapUsedBytes;

        /** Porcentaje de swap usado */
        private final double swapUsedPercent;

        /** Caché de página en bytes (Linux) */
        private final long pageCacheBytes;
    }

    /**
     * Métricas de un disco/partición
     */
    @Data
    @Builder
    public static class DiskMetrics {
        /** Nombre del dispositivo (ej: /dev/sda1) */
        private final String device;

        /** Punto de montaje (ej: /, /home) */
        private final String mountPoint;

        /** Sistema de archivos (ej: ext4, btrfs) */
        private final String fileSystem;

        /** Espacio total en bytes */
        private final long totalBytes;

        /** Espacio usado en bytes */
        private final long usedBytes;

        /** Espacio libre en bytes */
        private final long freeBytes;

        /** Porcentaje usado */
        private final double usedPercent;

        /** Velocidad de lectura en bytes/s */
        private final long readBytesPerSec;

        /** Velocidad de escritura en bytes/s */
        private final long writeBytesPerSec;
    }

    /**
     * Métricas de una interfaz de red
     */
    @Data
    @Builder
    public static class NetworkMetrics {
        /** Nombre de la interfaz (ej: eth0, wlan0) */
        private final String interfaceName;

        /** Dirección IPv4 */
        private final String ipv4Address;

        /** Dirección IPv6 */
        private final String ipv6Address;

        /** Bytes recibidos por segundo */
        private final long receiveBytesPerSec;

        /** Bytes enviados por segundo */
        private final long sendBytesPerSec;

        /** Paquetes recibidos total */
        private final long totalPacketsReceived;

        /** Paquetes enviados total */
        private final long totalPacketsSent;

        /** Si la interfaz está activa */
        private final boolean up;
    }

    /**
     * Información de un proceso
     */
    @Data
    @Builder
    public static class ProcessInfo {
        /** Process ID */
        private final int pid;

        /** Nombre del proceso */
        private final String name;

        /** Usuario propietario */
        private final String user;

        /** Uso de CPU en porcentaje */
        private final double cpuPercent;

        /** Memoria RAM usada en bytes */
        private final long memoryBytes;

        /** Porcentaje de RAM usada */
        private final double memoryPercent;

        /** Estado del proceso (Running, Sleeping, etc.) */
        private final String state;

        /** Tiempo de CPU acumulado */
        private final long cpuTimeSeconds;
    }

    /**
     * Temperaturas del sistema
     */
    @Data
    @Builder
    public static class TemperatureMetrics {
        /** Temperatura CPU en Celsius */
        private final double cpuTemperatureCelsius;

        /** Lista de sensores adicionales */
        private final List<SensorReading> sensors;

        /** Si el hardware soporta lectura de temperatura */
        private final boolean available;
    }

    /**
     * Lectura de un sensor individual
     */
    @Data
    @Builder
    public static class SensorReading {
        private final String name;
        private final double temperatureCelsius;
    }

    /**
     * Información estática del sistema operativo/hardware
     */
    @Data
    @Builder
    public static class SystemInfo {
        private final String hostname;
        private final String operatingSystem;
        private final String kernelVersion;
        private final String architecture;
        private final long uptimeSeconds;
        private final String cpuModel;
        private final int totalCores;
        private final long totalRamBytes;
        private final String javaVersion;
    }
}
