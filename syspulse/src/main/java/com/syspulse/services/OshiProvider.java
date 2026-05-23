package com.syspulse.services;

import oshi.SystemInfo;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.software.os.OperatingSystem;

/**
 * OshiProvider - Proveedor centralizado de instancias OSHI.
 *
 * Patrón: Singleton
 *
 * OSHI (Operating System & Hardware Information) es costoso de inicializar.
 * Este proveedor garantiza que SystemInfo, HAL y OS se creen UNA SOLA VEZ
 * y se reutilicen en todos los módulos.
 *
 * Todos los collectors inyectan OshiProvider en lugar de crear su propio
 * SystemInfo, evitando overhead innecesario.
 */
public class OshiProvider {

    private static volatile OshiProvider instance;

    private final SystemInfo systemInfo;
    private final HardwareAbstractionLayer hardware;
    private final OperatingSystem operatingSystem;

    private OshiProvider() {
        // Esta inicialización puede tomar ~100-300ms en el primer arranque
        this.systemInfo      = new SystemInfo();
        this.hardware        = systemInfo.getHardware();
        this.operatingSystem = systemInfo.getOperatingSystem();
    }

    public static OshiProvider getInstance() {
        if (instance == null) {
            synchronized (OshiProvider.class) {
                if (instance == null) {
                    instance = new OshiProvider();
                }
            }
        }
        return instance;
    }

    /** Hardware Abstraction Layer - acceso a CPU, RAM, discos, red, sensores */
    public HardwareAbstractionLayer getHardware() {
        return hardware;
    }

    /** OperatingSystem - procesos, sesiones, sistema de archivos */
    public OperatingSystem getOs() {
        return operatingSystem;
    }

    /** SystemInfo completo de OSHI */
    public SystemInfo getSystemInfo() {
        return systemInfo;
    }
}
