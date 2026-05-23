package com.syspulse.ui;

import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.EnumMap;
import java.util.Map;
import java.lang.Runnable;

/**
 * KeyboardHandler - Procesador de entrada del teclado desacoplado.
 *
 * Patrón: Command + Registry
 *
 * Registra acciones (Runnable) por tecla.
 * La aplicación puede añadir bindings sin conocer los detalles de Lanterna.
 *
 * Extensible: fácil añadir teclas de función, flechas, combinaciones.
 */
public class KeyboardHandler {

    private static final Logger log = LoggerFactory.getLogger(KeyboardHandler.class);

    /** Acciones registradas por carácter */
    private final Map<Character, Runnable> charBindings = new java.util.HashMap<>();

    /** Acciones registradas por tipo de tecla especial */
    private final Map<KeyType, Runnable> typeBindings = new EnumMap<>(KeyType.class);

    /**
     * Registra una acción para un carácter (case-insensitive).
     *
     * @param key    Tecla (ej: 'q', 's', 'r')
     * @param action Acción a ejecutar
     */
    public void bind(char key, Runnable action) {
        charBindings.put(Character.toLowerCase(key), action);
        charBindings.put(Character.toUpperCase(key), action);
    }

    /**
     * Registra una acción para una tecla especial.
     *
     * @param type   Tipo de tecla (F1-F12, Escape, Arrow*, etc.)
     * @param action Acción a ejecutar
     */
    public void bind(KeyType type, Runnable action) {
        typeBindings.put(type, action);
    }

    /**
     * Procesa un KeyStroke y ejecuta la acción registrada si existe.
     *
     * @param key KeyStroke recibido de Lanterna
     * @return true si se procesó alguna acción, false si no hay binding
     */
    public boolean handle(KeyStroke key) {
        if (key == null) return false;

        // Primero revisar bindings por tipo especial
        Runnable typeAction = typeBindings.get(key.getKeyType());
        if (typeAction != null) {
            executeAction(typeAction, key.getKeyType().name());
            return true;
        }

        // Luego bindings por carácter
        if (key.getKeyType() == KeyType.Character && key.getCharacter() != null) {
            Runnable charAction = charBindings.get(key.getCharacter());
            if (charAction != null) {
                executeAction(charAction, String.valueOf(key.getCharacter()));
                return true;
            }
        }

        return false;
    }

    private void executeAction(Runnable action, String keyName) {
        try {
            action.run();
        } catch (Exception e) {
            log.error("Error ejecutando acción para tecla: {}", keyName, e);
        }
    }

    /** Elimina todos los bindings (útil para cambiar modos) */
    public void clearAll() {
        charBindings.clear();
        typeBindings.clear();
    }
}
