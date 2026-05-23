package com.syspulse.ui;

import com.googlecode.lanterna.TextCharacter;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.screen.Screen;

import java.io.IOException;

/**
 * HelpOverlay - Pantalla de ayuda superpuesta al dashboard.
 *
 * Al presionar 'h', se dibuja este overlay encima del contenido actual.
 * Al presionar cualquier otra tecla, se cierra.
 *
 * Rendering:
 *   - Fondo semitransparente (caracteres vacíos de color oscuro)
 *   - Panel central con bordes Unicode
 *   - Lista de atajos de teclado
 */
public class HelpOverlay {

    private static final String[][] KEYBINDS = {
        {"q",      "Salir de SysPulse"},
        {"s",      "Cambiar orden de procesos (CPU → MEM → PID → NAME)"},
        {"r",      "Forzar refresco inmediato"},
        {"h",      "Mostrar/cerrar esta ayuda"},
        {"Esc",    "Cerrar overlay / cancelar"},
        {"↑/↓",   "Scroll en lista de procesos (próxima versión)"},
        {"F5",     "Pausar/reanudar actualización automática"},
        {"F10",    "Exportar snapshot actual a JSON"},
    };

    private static final String[] INFO_LINES = {
        "SysPulse v1.0.0  —  Monitor de Sistema Linux",
        "Java 21 · OSHI 6.6.1 · Lanterna 3.1.2",
        "",
        "Logs: ~/.syspulse/logs/syspulse.log",
        "Config: ~/.syspulse/config.properties",
    };

    private final Screen screen;
    private final TextGraphics graphics;

    public HelpOverlay(Screen screen) {
        this.screen   = screen;
        this.graphics = screen.newTextGraphics();
    }

    /**
     * Dibuja el overlay de ayuda y hace refresh.
     */
    public void show() throws IOException {
        int width  = screen.getTerminalSize().getColumns();
        int height = screen.getTerminalSize().getRows();

        int panelW = Math.min(60, width - 4);
        int panelH = KEYBINDS.length + INFO_LINES.length + 8;
        int startX = (width  - panelW) / 2;
        int startY = (height - panelH) / 2;

        // Oscurecer fondo (overlay semitransparente)
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                graphics.setCharacter(x, y, new TextCharacter(
                    ' ',
                    ColorTheme.FG_MUTED,
                    new TextColor.RGB(5, 8, 12)
                ));
            }
        }

        // Panel principal
        drawBox(startX, startY, panelW, panelH);

        // Título
        String title = " SYSPULSE — AYUDA ";
        int titleX = startX + (panelW - title.length()) / 2;
        putString(startY, titleX, title, ColorTheme.FG_TITLE, new TextColor.RGB(5, 8, 12));

        int row = startY + 2;

        // Sección atajos
        putString(row, startX + 2, "ATAJOS DE TECLADO", ColorTheme.FG_LABEL, null);
        row++;
        putString(row, startX + 2, "─".repeat(panelW - 4), ColorTheme.FG_BORDER, null);
        row++;

        for (String[] bind : KEYBINDS) {
            String key  = bind[0];
            String desc = bind[1];
            putString(row, startX + 2, padRight(key, 8), ColorTheme.FG_ACCENT, null);
            putString(row, startX + 12, desc, ColorTheme.FG_TEXT, null);
            row++;
        }

        row++;
        putString(row, startX + 2, "─".repeat(panelW - 4), ColorTheme.FG_BORDER, null);
        row++;

        for (String line : INFO_LINES) {
            putString(row, startX + 2, line, ColorTheme.FG_MUTED, null);
            row++;
        }

        row++;
        String closeHint = "[ Presiona cualquier tecla para cerrar ]";
        putString(row, startX + (panelW - closeHint.length()) / 2,
                  closeHint, ColorTheme.FG_KEYBIND, null);

        screen.refresh();
    }

    private void drawBox(int x, int y, int w, int h) {
        // Top
        putChar(y, x, ColorTheme.BORDER_TL, ColorTheme.FG_BORDER_ACTIVE);
        for (int i = x + 1; i < x + w - 1; i++) putChar(y, i, ColorTheme.BORDER_H, ColorTheme.FG_BORDER_ACTIVE);
        putChar(y, x + w - 1, ColorTheme.BORDER_TR, ColorTheme.FG_BORDER_ACTIVE);

        // Sides
        for (int i = y + 1; i < y + h - 1; i++) {
            putChar(i, x, ColorTheme.BORDER_V, ColorTheme.FG_BORDER_ACTIVE);
            putChar(i, x + w - 1, ColorTheme.BORDER_V, ColorTheme.FG_BORDER_ACTIVE);
        }

        // Bottom
        putChar(y + h - 1, x, ColorTheme.BORDER_BL, ColorTheme.FG_BORDER_ACTIVE);
        for (int i = x + 1; i < x + w - 1; i++) putChar(y + h - 1, i, ColorTheme.BORDER_H, ColorTheme.FG_BORDER_ACTIVE);
        putChar(y + h - 1, x + w - 1, ColorTheme.BORDER_BR, ColorTheme.FG_BORDER_ACTIVE);
    }

    private void putString(int row, int col, String text, TextColor fg, TextColor bg) {
        if (text == null) return;
        int width = screen.getTerminalSize().getColumns();
        for (int i = 0; i < text.length(); i++) {
            int c = col + i;
            if (c >= width || c < 0) break;
            TextColor bgColor = bg != null ? bg : new TextColor.RGB(5, 8, 12);
            graphics.setCharacter(c, row, new TextCharacter(text.charAt(i), fg, bgColor));
        }
    }

    private void putChar(int row, int col, char ch, TextColor fg) {
        int w = screen.getTerminalSize().getColumns();
        int h = screen.getTerminalSize().getRows();
        if (col < 0 || col >= w || row < 0 || row >= h) return;
        graphics.setCharacter(col, row, new TextCharacter(ch, fg, new TextColor.RGB(5, 8, 12)));
    }

    private String padRight(String s, int len) {
        if (s.length() >= len) return s;
        return s + " ".repeat(len - s.length());
    }
}
