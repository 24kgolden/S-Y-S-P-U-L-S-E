package com.syspulse.services;

import com.syspulse.model.SystemSnapshot.SystemInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import oshi.hardware.CentralProcessor;
import oshi.software.os.OperatingSystem;

/**
 * SystemInfoCollector - Recolector de información estática del sistema.
 *
 * A diferencia de los otros collectors, esta información cambia raramente
 * (hostname, kernel, arquitectura) o nunca (modelo CPU, RAM total).
 *
 * Por eso se recolecta una SOLA VEZ al iniciar y se cachea.
 * El uptime sí se actualiza en cada ciclo.
 */
public class SystemInfoCollector implements MetricsCollector<SystemInfo> {

    private static final Logger log = LoggerFactory.getLogger(SystemInfoCollector.class);

    private final OshiProvider oshi;
    private SystemInfo cachedStaticInfo;

    public SystemInfoCollector(OshiProvider oshi) {
        this.oshi = oshi;
    }

    @Override
    public void initialize() {
        // Pre-cargar info estática
        cachedStaticInfo = collectStaticInfo();
        log.info("Sistema: {} | Kernel: {} | CPU: {}",
                cachedStaticInfo.getOperatingSystem(),
                cachedStaticInfo.getKernelVersion(),
                cachedStaticInfo.getCpuModel());
    }

    @Override
    public SystemInfo collect() {
        // Solo actualizar el uptime, mantener el resto cacheado
        if (cachedStaticInfo == null) {
            cachedStaticInfo = collectStaticInfo();
        }

        long uptime = oshi.getOs().getSystemUptime();

        // Reconstruir con uptime actualizado (Lombok builder)
        return SystemInfo.builder()
                .hostname(cachedStaticInfo.getHostname())
                .operatingSystem(cachedStaticInfo.getOperatingSystem())
                .kernelVersion(cachedStaticInfo.getKernelVersion())
                .architecture(cachedStaticInfo.getArchitecture())
                .uptimeSeconds(uptime)
                .cpuModel(cachedStaticInfo.getCpuModel())
                .totalCores(cachedStaticInfo.getTotalCores())
                .totalRamBytes(cachedStaticInfo.getTotalRamBytes())
                .javaVersion(cachedStaticInfo.getJavaVersion())
                .build();
    }

    private SystemInfo collectStaticInfo() {
        OperatingSystem os = oshi.getOs();
        CentralProcessor cpu = oshi.getHardware().getProcessor();

        String hostname = "";
        try {
            hostname = java.net.InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            hostname = System.getenv().getOrDefault("HOSTNAME", "unknown");
        }

        String osName = os.getFamily() + " " + os.getVersionInfo().getVersion();
        String kernel = os.getVersionInfo().getBuildNumber() != null
                        ? os.getVersionInfo().getBuildNumber()
                        : "N/A";

        return SystemInfo.builder()
                .hostname(hostname)
                .operatingSystem(osName)
                .kernelVersion(os.getVersionInfo().getVersion())
                .architecture(System.getProperty("os.arch", "unknown"))
                .uptimeSeconds(os.getSystemUptime())
                .cpuModel(cpu.getProcessorIdentifier().getName())
                .totalCores(cpu.getLogicalProcessorCount())
                .totalRamBytes(oshi.getHardware().getMemory().getTotal())
                .javaVersion(System.getProperty("java.version", "unknown"))
                .build();
    }

    @Override
    public String getName() {
        return "SystemInfoCollector";
    }
}
