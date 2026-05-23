package com.syspulse.temperature;

import com.syspulse.model.SystemSnapshot.SensorReading;
import com.syspulse.model.SystemSnapshot.TemperatureMetrics;
import com.syspulse.services.MetricsCollector;
import com.syspulse.services.OshiProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import oshi.hardware.Sensors;

import java.util.ArrayList;
import java.util.List;

/**
 * TemperatureCollector - Recolector de temperaturas del sistema.
 *
 * Nota sobre disponibilidad en Linux:
 *   La lectura de temperatura requiere permisos específicos y soporte
 *   del hardware. En algunas VMs o contenedores puede no estar disponible.
 *
 *   OSHI lee de:
 *     - /sys/class/thermal/thermal_zone* /temp  (Linux)
 *     - /sys/class/hwmon/hwmon* /temp*_input     (Linux hwmon)
 *
 *   Si la temperatura retorna 0.0, asumimos que no está disponible
 *   y mostramos "N/A" en la UI en lugar de un valor falso.
 */
public class TemperatureCollector implements MetricsCollector<TemperatureMetrics> {

    private static final Logger log = LoggerFactory.getLogger(TemperatureCollector.class);

    private final Sensors sensors;
    private boolean availabilityChecked = false;
    private boolean isAvailable         = false;

    public TemperatureCollector(OshiProvider oshi) {
        this.sensors = oshi.getHardware().getSensors();
    }

    @Override
    public void initialize() {
        // Verificar disponibilidad una vez al inicio
        double temp = sensors.getCpuTemperature();
        isAvailable = temp > 0.0 && temp < 150.0; // Rango razonable
        availabilityChecked = true;

        if (isAvailable) {
            log.info("Sensores de temperatura disponibles: {}°C (inicial)", temp);
        } else {
            log.warn("Sensores de temperatura no disponibles o no soportados (temp={}).", temp);
        }
    }

    @Override
    public TemperatureMetrics collect() {
        try {
            return collectInternal();
        } catch (Exception e) {
            log.debug("Error leyendo temperatura (puede ser normal en VMs): {}", e.getMessage());
            return buildUnavailableMetrics();
        }
    }

    private TemperatureMetrics collectInternal() {
        double cpuTemp = sensors.getCpuTemperature();

        // Re-verificar disponibilidad si el valor parece inválido
        boolean available = isAvailable && cpuTemp > 0.0 && cpuTemp < 150.0;

        // Leer sensores de ventiladores (RPM) - informativo
        int[] fanSpeeds = sensors.getFanSpeeds();

        List<SensorReading> sensorReadings = new ArrayList<>();
        if (available) {
            sensorReadings.add(SensorReading.builder()
                    .name("CPU Package")
                    .temperatureCelsius(cpuTemp)
                    .build());
        }

        // Añadir velocidades de ventilador si disponibles
        for (int i = 0; i < fanSpeeds.length; i++) {
            if (fanSpeeds[i] > 0) {
                sensorReadings.add(SensorReading.builder()
                        .name("Fan " + (i + 1))
                        .temperatureCelsius(fanSpeeds[i]) // reusing field para RPM
                        .build());
            }
        }

        return TemperatureMetrics.builder()
                .cpuTemperatureCelsius(available ? cpuTemp : -1.0)
                .sensors(sensorReadings)
                .available(available)
                .build();
    }

    private TemperatureMetrics buildUnavailableMetrics() {
        return TemperatureMetrics.builder()
                .cpuTemperatureCelsius(-1.0)
                .sensors(List.of())
                .available(false)
                .build();
    }

    @Override
    public String getName() {
        return "TemperatureCollector";
    }
}
