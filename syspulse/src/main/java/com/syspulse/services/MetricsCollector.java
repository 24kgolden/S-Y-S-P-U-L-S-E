package com.syspulse.services;

/**
 * MetricsCollector - Interfaz base para todos los recolectores de métricas.
 *
 * Patrón: Strategy + Template Method
 *
 * Cada módulo (CPU, RAM, Disco, etc.) implementa esta interfaz.
 * El DataCollectorService los orquesta y llama a todos periódicamente.
 *
 * @param <T> El tipo de métrica que retorna este collector
 */
public interface MetricsCollector<T> {

    /**
     * Recopila las métricas del sistema en este momento.
     *
     * Este método se llama periódicamente desde el scheduler.
     * Debe ser eficiente y no bloquear el hilo por más de unos ms.
     *
     * @return Las métricas recolectadas, nunca null
     */
    T collect();

    /**
     * Nombre identificador del collector (para logs y debugging).
     */
    String getName();

    /**
     * Inicialización del collector (llamado una vez al arrancar).
     * Permite pre-cachear datos estáticos o establecer líneas base.
     */
    default void initialize() {}

    /**
     * Liberación de recursos al cerrar la aplicación.
     */
    default void shutdown() {}
}
