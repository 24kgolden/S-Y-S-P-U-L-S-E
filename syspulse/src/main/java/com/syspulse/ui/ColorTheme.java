package com.syspulse.ui;

import com.googlecode.lanterna.TextColor;

/**
 * ColorTheme - Sistema de temas de color para SysPulse.
 *
 * Define la paleta de colores del dashboard.
 * Actualmente implementa el tema CYBERPUNK.
 *
 * Los colores son TextColor de Lanterna, que soporta:
 *   - TextColor.ANSI       (16 colores estándar de terminal)
 *   - TextColor.Indexed    (256 colores xterm)
 *   - TextColor.RGB        (color verdadero, requiere terminal compatible)
 *
 * Usamos Indexed para máxima compatibilidad con terminales modernas.
 */
public class ColorTheme {

    // ─── CYBERPUNK Theme ─────────────────────────────────────────────────────
    // Inspirado en btop, con tonos cyan/magenta/verde neón sobre fondo oscuro

    /** Fondo del panel principal */
    public static final TextColor BG_PANEL      = new TextColor.RGB(13, 17, 23);

    /** Fondo de encabezado/título */
    public static final TextColor BG_HEADER     = new TextColor.RGB(21, 27, 40);

    /** Color del título principal "SYSPULSE" */
    public static final TextColor FG_TITLE      = new TextColor.RGB(0, 255, 180);   // Cyan neón

    /** Color de texto normal */
    public static final TextColor FG_TEXT        = new TextColor.RGB(200, 210, 220);

    /** Color de texto secundario/apagado */
    public static final TextColor FG_MUTED       = new TextColor.RGB(90, 100, 120);

    /** Color de etiquetas (CPU, RAM, etc.) */
    public static final TextColor FG_LABEL       = new TextColor.RGB(120, 180, 255); // Azul claro

    /** Color de valores numéricos destacados */
    public static final TextColor FG_VALUE       = new TextColor.RGB(255, 255, 180); // Amarillo suave

    /** Color para estado normal/OK */
    public static final TextColor FG_OK          = new TextColor.RGB(80, 220, 120);  // Verde

    /** Color para estado de advertencia */
    public static final TextColor FG_WARNING     = new TextColor.RGB(255, 180, 50);  // Naranja

    /** Color para estado crítico */
    public static final TextColor FG_CRITICAL    = new TextColor.RGB(255, 80, 80);   // Rojo

    /** Color de bordes de paneles */
    public static final TextColor FG_BORDER      = new TextColor.RGB(50, 80, 120);   // Azul oscuro

    /** Color de bordes de paneles activos/seleccionados */
    public static final TextColor FG_BORDER_ACTIVE = new TextColor.RGB(0, 200, 255); // Cyan brillante

    /** Color de barras de progreso (relleno normal) */
    public static final TextColor BAR_NORMAL     = new TextColor.RGB(0, 200, 140);   // Teal

    /** Color de barras de progreso (relleno warning) */
    public static final TextColor BAR_WARNING    = new TextColor.RGB(240, 160, 20);  // Amarillo

    /** Color de barras de progreso (relleno crítico) */
    public static final TextColor BAR_CRITICAL   = new TextColor.RGB(220, 50, 50);   // Rojo

    /** Color de barras de progreso (vacío) */
    public static final TextColor BAR_EMPTY      = new TextColor.RGB(30, 40, 55);    // Gris oscuro

    /** Color del nombre de proceso en lista */
    public static final TextColor FG_PROCESS     = new TextColor.RGB(160, 200, 255); // Azul claro

    /** Color de PID */
    public static final TextColor FG_PID         = new TextColor.RGB(120, 140, 160); // Gris medio

    /** Color de acento para el encabezado decorativo */
    public static final TextColor FG_ACCENT      = new TextColor.RGB(180, 100, 255); // Magenta/púrpura

    /** Color de texto de ayuda/atajos de teclado */
    public static final TextColor FG_KEYBIND     = new TextColor.RGB(80, 150, 200);  // Azul medio

    // ─── Caracteres de borde Unicode ─────────────────────────────────────────
    // Box drawing characters para paneles estilo btop

    public static final char BORDER_H       = '─';  // Horizontal
    public static final char BORDER_V       = '│';  // Vertical
    public static final char BORDER_TL      = '╭';  // Top-left rounded
    public static final char BORDER_TR      = '╮';  // Top-right rounded
    public static final char BORDER_BL      = '╰';  // Bottom-left rounded
    public static final char BORDER_BR      = '╯';  // Bottom-right rounded
    public static final char BORDER_T_DOWN  = '┬';  // T intersection down
    public static final char BORDER_T_UP    = '┴';  // T intersection up
    public static final char BORDER_T_RIGHT = '├';  // T intersection right
    public static final char BORDER_T_LEFT  = '┤';  // T intersection left
    public static final char BORDER_CROSS   = '┼';  // Cross

    // Para título en borde
    public static final char TITLE_LEFT     = '┤';
    public static final char TITLE_RIGHT    = '├';

    // Indicadores
    public static final String ARROW_UP     = "▲";
    public static final String ARROW_DOWN   = "▼";
    public static final String BULLET       = "●";
    public static final String DOT          = "·";
}
