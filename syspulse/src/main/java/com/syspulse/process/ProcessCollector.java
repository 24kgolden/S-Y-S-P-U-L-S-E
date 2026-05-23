package com.syspulse.process;

import com.syspulse.config.AppConfig;
import com.syspulse.model.SystemSnapshot.ProcessInfo;
import com.syspulse.services.MetricsCollector;
import com.syspulse.services.OshiProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import oshi.software.os.OSProcess;
import oshi.software.os.OperatingSystem;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * ProcessCollector - Recolector de información de procesos activos.
 *
 * El cálculo de CPU% por proceso requiere el mismo enfoque de delta de ticks
 * que el CPU total. OSHI facilita esto con OSProcess.getProcessCpuLoadBetweenTicks().
 *
 * Estrategia de rendimiento:
 *   - Solo pedimos los N procesos más relevantes a OSHI, no TODOS
 *   - Usamos caché de procesos anteriores para calcular deltas de CPU
 *   - El sort se aplica después del enriquecimiento para ser preciso
 */
public class ProcessCollector implements MetricsCollector<List<ProcessInfo>> {

    private static final Logger log = LoggerFactory.getLogger(ProcessCollector.class);

    private final OperatingSystem os;
    private final AppConfig config;

    // Cache de snapshots previos de procesos para calcular CPU%
    // Key: PID, Value: snapshot OSHI anterior
    private final Map<Integer, OSProcess> previousProcesses = new ConcurrentHashMap<>();

    // RAM total del sistema (para calcular %)
    private final long totalRamBytes;

    public ProcessCollector(OshiProvider oshi, AppConfig config) {
        this.os           = oshi.getOs();
        this.config       = config;
        this.totalRamBytes = oshi.getHardware().getMemory().getTotal();
    }

    @Override
    public List<ProcessInfo> collect() {
        try {
            return collectInternal();
        } catch (Exception e) {
            log.error("Error recolectando métricas de procesos", e);
            return Collections.emptyList();
        }
    }

    private List<ProcessInfo> collectInternal() {
        // Obtener procesos actuales de OSHI
        // Pedimos más de los que mostramos para tener buenos candidatos al ordenar
        int fetchCount = config.getMaxProcessesDisplayed() * 3;

        List<OSProcess> currentProcesses = os.getProcesses(
            null,    // sin filtro de estado
            getSortComparator(),
            fetchCount
        );

        // Mapear a nuestra estructura enriquecida
        List<ProcessInfo> result = new ArrayList<>();
        for (OSProcess proc : currentProcesses) {
            OSProcess prev = previousProcesses.get(proc.getProcessID());
            result.add(buildProcessInfo(proc, prev));
        }

        // Actualizar cache para próxima iteración
        previousProcesses.clear();
        for (OSProcess proc : currentProcesses) {
            previousProcesses.put(proc.getProcessID(), proc);
        }

        // Ordenar según configuración del usuario
        sortProcesses(result);

        // Limitar al máximo configurado
        return result.stream()
                .limit(config.getMaxProcessesDisplayed())
                .collect(Collectors.toList());
    }

    private ProcessInfo buildProcessInfo(OSProcess proc, OSProcess prevProc) {
        // CPU% entre dos ticks
        double cpuPercent = prevProc != null
                ? proc.getProcessCpuLoadBetweenTicks(prevProc) * 100.0
                : 0.0;

        // Limitar a 100% (puede pasar con HyperThreading y multicore)
        cpuPercent = Math.min(cpuPercent, 100.0);
        cpuPercent = Math.max(cpuPercent, 0.0);

        long memBytes    = proc.getResidentSetSize();
        double memPercent = totalRamBytes > 0 ? (double) memBytes / totalRamBytes * 100.0 : 0.0;

        // Estado del proceso
        String state = switch (proc.getState()) {
            case RUNNING  -> "R";
            case SLEEPING -> "S";
            case WAITING  -> "W";
            case ZOMBIE   -> "Z";
            case STOPPED  -> "T";
            case OTHER    -> "?";
            case NEW      -> "N";
            case INVALID  -> "I";
            default       -> "?";
        };

        return ProcessInfo.builder()
                .pid(proc.getProcessID())
                .name(truncateName(proc.getName(), 20))
                .user(truncateName(proc.getUser(), 10))
                .cpuPercent(cpuPercent)
                .memoryBytes(memBytes)
                .memoryPercent(memPercent)
                .state(state)
                .cpuTimeSeconds(proc.getUserTime() + proc.getKernelTime())
                .build();
    }

    private Comparator<OSProcess> getSortComparator() {
        return switch (config.getProcessSortBy().toUpperCase()) {
            case "CPU"    -> Comparator.comparingDouble(OSProcess::getProcessCpuLoadCumulative).reversed();
            case "MEMORY" -> Comparator.comparingLong(OSProcess::getResidentSetSize).reversed();
            case "PID"    -> Comparator.comparingInt(OSProcess::getProcessID);
            default       -> Comparator.comparingDouble(OSProcess::getProcessCpuLoadCumulative).reversed();
        };
    }

    private void sortProcesses(List<ProcessInfo> processes) {
        Comparator<ProcessInfo> comparator = switch (config.getProcessSortBy().toUpperCase()) {
            case "CPU"    -> Comparator.comparingDouble(ProcessInfo::getCpuPercent).reversed();
            case "MEMORY" -> Comparator.comparingLong(ProcessInfo::getMemoryBytes).reversed();
            case "PID"    -> Comparator.comparingInt(ProcessInfo::getPid);
            case "NAME"   -> Comparator.comparing(ProcessInfo::getName);
            default       -> Comparator.comparingDouble(ProcessInfo::getCpuPercent).reversed();
        };
        processes.sort(comparator);
    }

    private String truncateName(String name, int maxLen) {
        if (name == null) return "?";
        return name.length() > maxLen ? name.substring(0, maxLen - 1) + "…" : name;
    }

    @Override
    public String getName() {
        return "ProcessCollector";
    }
}
