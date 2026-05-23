package com.syspulse.network;

import com.syspulse.model.SystemSnapshot.NetworkMetrics;
import com.syspulse.services.MetricsCollector;
import com.syspulse.services.OshiProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import oshi.hardware.NetworkIF;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * NetworkCollector - Recolector de métricas de interfaces de red.
 *
 * Calcula velocidad real de transferencia usando diferencia de contadores
 * entre dos lecturas consecutivas dividida por el tiempo transcurrido.
 *
 *   bytes_per_sec = (bytes_now - bytes_prev) / elapsed_seconds
 *
 * Filtra interfaces loopback (lo) y las que están inactivas sin tráfico.
 */
public class NetworkCollector implements MetricsCollector<List<NetworkMetrics>> {

    private static final Logger log = LoggerFactory.getLogger(NetworkCollector.class);

    private final OshiProvider oshi;

    // Cache de stats previos para calcular velocidad
    // Key: nombre de interfaz, Value: [bytesRecv, bytesSent, timestamp]
    private final Map<String, long[]> previousStats = new ConcurrentHashMap<>();

    public NetworkCollector(OshiProvider oshi) {
        this.oshi = oshi;
    }

    @Override
    public void initialize() {
        // Primera lectura para establecer línea base
        List<NetworkIF> interfaces = oshi.getHardware().getNetworkIFs(false);
        long now = System.currentTimeMillis();
        for (NetworkIF net : interfaces) {
            net.updateAttributes();
            previousStats.put(net.getName(),
                new long[]{net.getBytesRecv(), net.getBytesSent(), now});
        }
        log.debug("NetworkCollector inicializado con {} interfaces", interfaces.size());
    }

    @Override
    public List<NetworkMetrics> collect() {
        try {
            return collectInternal();
        } catch (Exception e) {
            log.error("Error recolectando métricas de red", e);
            return Collections.emptyList();
        }
    }

    private List<NetworkMetrics> collectInternal() {
        List<NetworkIF> interfaces = oshi.getHardware().getNetworkIFs(false);
        long now = System.currentTimeMillis();

        return interfaces.stream()
                .filter(net -> !net.getName().equals("lo")) // excluir loopback
                .map(net -> buildNetworkMetrics(net, now))
                .sorted(Comparator.comparing(NetworkMetrics::getInterfaceName))
                .collect(Collectors.toList());
    }

    private NetworkMetrics buildNetworkMetrics(NetworkIF net, long now) {
        net.updateAttributes();

        long bytesRecv = net.getBytesRecv();
        long bytesSent = net.getBytesSent();

        long recvSpeed = 0;
        long sendSpeed = 0;

        long[] prev = previousStats.get(net.getName());
        if (prev != null) {
            long elapsed = now - prev[2]; // milisegundos
            if (elapsed > 0) {
                // bytes/ms * 1000 = bytes/s
                recvSpeed = (long) ((bytesRecv - prev[0]) * 1000.0 / elapsed);
                sendSpeed = (long) ((bytesSent - prev[1]) * 1000.0 / elapsed);
                // Protección contra valores negativos (reset de contador)
                recvSpeed = Math.max(0, recvSpeed);
                sendSpeed = Math.max(0, sendSpeed);
            }
        }

        // Actualizar cache
        previousStats.put(net.getName(), new long[]{bytesRecv, bytesSent, now});

        // Obtener IP
        String ipv4 = net.getIPv4addr().length > 0 ? net.getIPv4addr()[0] : "N/A";
        String ipv6 = net.getIPv6addr().length > 0 ? net.getIPv6addr()[0] : "";

        return NetworkMetrics.builder()
                .interfaceName(net.getName())
                .ipv4Address(ipv4)
                .ipv6Address(ipv6)
                .receiveBytesPerSec(recvSpeed)
                .sendBytesPerSec(sendSpeed)
                .totalPacketsReceived(net.getPacketsRecv())
                .totalPacketsSent(net.getPacketsSent())
                .up(net.isKnownVmMacAddr() || bytesRecv > 0 || bytesSent > 0)
                .build();
    }

    @Override
    public String getName() {
        return "NetworkCollector";
    }
}
