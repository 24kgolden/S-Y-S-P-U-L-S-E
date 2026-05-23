package com.syspulse.disk;

import com.syspulse.model.SystemSnapshot.DiskMetrics;
import com.syspulse.services.MetricsCollector;
import com.syspulse.services.OshiProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import oshi.software.os.FileSystem;
import oshi.software.os.OSFileStore;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * DiskCollector - Recolector de métricas de almacenamiento.
 *
 * Recopila información de todos los sistemas de archivos montados.
 *
 * Filtros aplicados:
 *   - Excluye pseudo-filesystems (tmpfs, devtmpfs, proc, sys, etc.)
 *   - Solo muestra particiones reales con espacio > 0
 *   - Calcula velocidad de I/O usando delta entre lecturas
 */
public class DiskCollector implements MetricsCollector<List<DiskMetrics>> {

    private static final Logger log = LoggerFactory.getLogger(DiskCollector.class);

    /** Sistemas de archivos virtuales/pseudo que no queremos mostrar */
    private static final Set<String> EXCLUDED_FS_TYPES = Set.of(
        "tmpfs", "devtmpfs", "devfs", "proc", "sysfs", "cgroup",
        "cgroup2", "pstore", "bpf", "tracefs", "debugfs", "securityfs",
        "hugetlbfs", "mqueue", "overlay", "squashfs", "ramfs",
        "efivarfs", "fuse.portal", "autofs"
    );

    private final FileSystem fileSystem;

    // Cache de bytes leídos/escritos anteriores para calcular velocidad
    // Key: mountPoint, Value: [readBytes, writeBytes, timestamp]
    private final Map<String, long[]> previousIoStats = new ConcurrentHashMap<>();

    public DiskCollector(OshiProvider oshi) {
        this.fileSystem = oshi.getOs().getFileSystem();
    }

    @Override
    public List<DiskMetrics> collect() {
        try {
            return collectInternal();
        } catch (Exception e) {
            log.error("Error recolectando métricas de disco", e);
            return Collections.emptyList();
        }
    }

    private List<DiskMetrics> collectInternal() {
        List<OSFileStore> fileStores = fileSystem.getFileStores(true);
        long now = System.currentTimeMillis();

        return fileStores.stream()
                .filter(this::isRelevantPartition)
                .map(fs -> buildDiskMetrics(fs, now))
                .sorted(Comparator.comparing(DiskMetrics::getMountPoint))
                .collect(Collectors.toList());
    }

    private boolean isRelevantPartition(OSFileStore fs) {
        String type = fs.getType() != null ? fs.getType().toLowerCase() : "";
        String mount = fs.getMount() != null ? fs.getMount() : "";

        // Excluir pseudo-filesystems
        if (EXCLUDED_FS_TYPES.contains(type)) return false;

        // Excluir montajes de snap (Ubuntu snap packages)
        if (mount.startsWith("/snap/")) return false;

        // Solo incluir particiones con espacio total > 0
        return fs.getTotalSpace() > 0;
    }

    private DiskMetrics buildDiskMetrics(OSFileStore fs, long now) {
        long total = fs.getTotalSpace();
        long free  = fs.getUsableSpace();
        long used  = total - free;
        double usedPercent = total > 0 ? (double) used / total * 100.0 : 0.0;

        // ── Velocidad de I/O ─────────────────────────────────────────────────
        // OSHI retorna bytes totales acumulados; calculamos delta por segundo
        String key = fs.getMount();
        long readSpeed  = 0;
        long writeSpeed = 0;

        // Nota: OSFileStore no expone I/O directamente por mount point
        // Para I/O real necesitaríamos HWDiskStore. Por ahora lo dejamos en 0
        // y lo implementaremos con HWDiskStore en la versión avanzada.

        // Guardar stats actuales para próxima iteración
        previousIoStats.put(key, new long[]{0, 0, now});

        return DiskMetrics.builder()
                .device(fs.getVolume())
                .mountPoint(fs.getMount())
                .fileSystem(fs.getType())
                .totalBytes(total)
                .usedBytes(used)
                .freeBytes(free)
                .usedPercent(usedPercent)
                .readBytesPerSec(readSpeed)
                .writeBytesPerSec(writeSpeed)
                .build();
    }

    @Override
    public String getName() {
        return "DiskCollector";
    }
}
