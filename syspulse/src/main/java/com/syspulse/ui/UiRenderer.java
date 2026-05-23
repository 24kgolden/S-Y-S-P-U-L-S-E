package com.syspulse.ui;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextCharacter;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.graphics.TextGraphics;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;
import com.googlecode.lanterna.terminal.Terminal;
import com.syspulse.config.AppConfig;
import com.syspulse.model.SystemSnapshot;
import com.syspulse.model.SystemSnapshot.*;
import com.syspulse.utils.BarRenderer;
import com.syspulse.utils.FormatUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

/**
 * UiRenderer - Motor de renderizado del dashboard TUI.
 *
 * Usa Lanterna para dibujar el dashboard en la terminal.
 *
 * Arquitectura de renderizado:
 *   1. Screen buffer de Lanterna (doble buffer)
 *   2. Dibujamos en el buffer "trasero"
 *   3. screen.refresh() hace el flip al buffer visible
 *   → Elimina parpadeo (flicker-free rendering)
 *
 * Layout del dashboard:
 *   ┌─────────────────────────────────────────────────────┐
 *   │                 SYSPULSE HEADER                      │
 *   ├────────────────────┬────────────────────────────────┤
 *   │       CPU          │           MEMORY               │
 *   ├────────────────────┴────────────────────────────────┤
 *   │                 DISCOS / RED                         │
 *   ├─────────────────────────────────────────────────────┤
 *   │                   PROCESOS                          │
 *   ├─────────────────────────────────────────────────────┤
 *   │              SYSTEM INFO / AYUDA                    │
 *   └─────────────────────────────────────────────────────┘
 */
public class UiRenderer {

    private static final Logger log = LoggerFactory.getLogger(UiRenderer.class);

    private final AppConfig  config;
    private final BarRenderer barRenderer;

    private Terminal terminal;
    private Screen   screen;
    private TextGraphics graphics;

    // Dimensiones actuales del terminal
    private int termWidth;
    private int termHeight;

    public UiRenderer(AppConfig config) {
        this.config      = config;
        this.barRenderer = new BarRenderer(config);
    }

    /**
     * Inicializa la pantalla Lanterna y entra en modo TUI.
     */
    public void initialize() throws IOException {
        DefaultTerminalFactory factory = new DefaultTerminalFactory();
        factory.setInitialTerminalSize(new TerminalSize(120, 40));

        terminal = factory.createTerminal();
        screen   = new TerminalScreen(terminal);
        graphics = screen.newTextGraphics();

        screen.startScreen();
        screen.setCursorPosition(null); // Ocultar cursor
        screen.clear();

        updateTerminalSize();
        log.debug("UI inicializada: {}x{}", termWidth, termHeight);
    }

    /**
     * Renderiza un snapshot completo del sistema.
     *
     * @param snapshot El snapshot más reciente a renderizar
     */
    public void render(SystemSnapshot snapshot) {
        if (snapshot == null || screen == null) return;

        try {
            updateTerminalSize();
            screen.clear();

            // ── Dibujar secciones ────────────────────────────────────────────
            int row = 0;
            row = renderHeader(row, snapshot.getSystemInfo());
            row = renderCpuMemoryRow(row, snapshot.getCpu(), snapshot.getMemory());
            row = renderDiskNetworkRow(row, snapshot.getDisks(), snapshot.getNetworks(), snapshot.getTemperature());
            row = renderProcesses(row, snapshot.getProcesses(), snapshot.getCpu().getLogicalCores());
            renderFooter(row);

            screen.refresh();
        } catch (IOException e) {
            log.error("Error al renderizar pantalla", e);
        } catch (Exception e) {
            log.error("Error inesperado en render", e);
        }
    }

    // =========================================================================
    // SECCIÓN: HEADER
    // =========================================================================

    private int renderHeader(int startRow, SystemInfo info) {
        int col = 0;

        // Borde superior
        drawBorderTop(startRow, 0, termWidth);

        // Título centrado
        String title = " ◈ SysPulse ◈ ";
        int titleCol = (termWidth - title.length()) / 2;
        putString(startRow, titleCol, title, ColorTheme.FG_TITLE, ColorTheme.BG_HEADER);

        startRow++;

        // Info del sistema en una línea
        if (info != null) {
            String left = String.format(" %s  %s  up: %s",
                    info.getHostname(),
                    info.getOperatingSystem(),
                    FormatUtils.formatUptime(info.getUptimeSeconds()));
            String right = String.format("kernel: %s  java: %s ",
                    info.getKernelVersion(),
                    info.getJavaVersion());

            // Dibujar borde vertical izquierdo
            putChar(startRow, 0, ColorTheme.BORDER_V, ColorTheme.FG_BORDER);
            putString(startRow, 1, left, ColorTheme.FG_MUTED, null);

            // Right-align
            int rightCol = termWidth - right.length() - 1;
            if (rightCol > left.length() + 2) {
                putString(startRow, rightCol, right, ColorTheme.FG_MUTED, null);
            }
            putChar(startRow, termWidth - 1, ColorTheme.BORDER_V, ColorTheme.FG_BORDER);
        }

        startRow++;
        drawBorderMiddle(startRow, 0, termWidth);
        return startRow + 1;
    }

    // =========================================================================
    // SECCIÓN: CPU + MEMORIA (lado a lado)
    // =========================================================================

    private int renderCpuMemoryRow(int startRow, CpuMetrics cpu, MemoryMetrics mem) {
        int halfWidth   = termWidth / 2;
        int sectionRows = 0;

        // Calcular cuántas filas necesitamos para CPU
        int cpuRows = 4; // básico
        if (config.isShowPerCoreUsage() && cpu != null) {
            int cores = cpu.getPerCoreUsagePercent() != null ? cpu.getPerCoreUsagePercent().length : 0;
            cpuRows += (int) Math.ceil(cores / 2.0) + 1;
        }
        sectionRows = Math.max(cpuRows, 7);

        // Dibujar panel CPU (izquierda)
        renderCpuPanel(startRow, 0, halfWidth, sectionRows, cpu);

        // Dibujar panel MEMORIA (derecha)
        renderMemoryPanel(startRow, halfWidth, termWidth - halfWidth, sectionRows, mem);

        return startRow + sectionRows + 1;
    }

    private void renderCpuPanel(int row, int col, int width, int height, CpuMetrics cpu) {
        // Título del panel
        drawPanelBorderTop(row, col, width, " CPU ");

        int r = row + 1;

        if (cpu == null) {
            putString(r, col + 2, "No disponible", ColorTheme.FG_MUTED, null);
            return;
        }

        // ── Uso total ─────────────────────────────────────────────────────────
        int barWidth = width - 20;
        String bar   = barRenderer.render(cpu.getTotalUsagePercent(), Math.max(10, barWidth));
        TextColor barColor = getUsageColor(cpu.getTotalUsagePercent(), BarRenderer.MetricType.CPU);

        putString(r, col + 2, "Total ", ColorTheme.FG_LABEL, null);
        putColoredBar(r, col + 8, bar, barColor, ColorTheme.BAR_EMPTY, config.getBarFilled(), config.getBarEmpty());
        putString(r, col + 8 + bar.length() + 1,
                  FormatUtils.formatPercentPadded(cpu.getTotalUsagePercent()),
                  barColor, null);
        r++;

        // ── Frecuencia y núcleos ──────────────────────────────────────────────
        putString(r, col + 2,
                  String.format("Freq  %s  (%d/%d cores)",
                      FormatUtils.formatFrequency(cpu.getFrequencyMHz()),
                      cpu.getPhysicalCores(), cpu.getLogicalCores()),
                  ColorTheme.FG_MUTED, null);
        r++;

        // ── Load average ──────────────────────────────────────────────────────
        if (cpu.getLoadAverage() != null && cpu.getLoadAverage()[0] >= 0) {
            putString(r, col + 2,
                      String.format("Load  %.2f  %.2f  %.2f  (1/5/15m)",
                          cpu.getLoadAverage()[0],
                          cpu.getLoadAverage()[1],
                          cpu.getLoadAverage()[2]),
                      ColorTheme.FG_MUTED, null);
            r++;
        }

        // ── Barras por núcleo ─────────────────────────────────────────────────
        if (config.isShowPerCoreUsage() && cpu.getPerCoreUsagePercent() != null) {
            putString(r, col + 2, "Cores:", ColorTheme.FG_LABEL, null);
            r++;

            double[] cores = cpu.getPerCoreUsagePercent();
            int coreBarWidth = (width - 6) / 2 - 10;
            coreBarWidth = Math.max(8, coreBarWidth);

            for (int i = 0; i < cores.length; i += 2) {
                // Dos núcleos por línea
                String core1Label = String.format("C%-2d ", i);
                String core1Bar   = barRenderer.render(cores[i], coreBarWidth);
                TextColor c1Color = getUsageColor(cores[i], BarRenderer.MetricType.CPU);

                putString(r, col + 2, core1Label, ColorTheme.FG_PID, null);
                putColoredBar(r, col + 6, core1Bar, c1Color, ColorTheme.BAR_EMPTY, config.getBarFilled(), config.getBarEmpty());
                putString(r, col + 6 + coreBarWidth + 1,
                          String.format("%5.1f%%", cores[i]), c1Color, null);

                // Segundo núcleo si existe
                if (i + 1 < cores.length) {
                    int col2 = col + width / 2 - 2;
                    String core2Label = String.format("C%-2d ", i + 1);
                    String core2Bar   = barRenderer.render(cores[i + 1], coreBarWidth);
                    TextColor c2Color = getUsageColor(cores[i + 1], BarRenderer.MetricType.CPU);

                    putString(r, col2, core2Label, ColorTheme.FG_PID, null);
                    putColoredBar(r, col2 + 4, core2Bar, c2Color, ColorTheme.BAR_EMPTY, config.getBarFilled(), config.getBarEmpty());
                    putString(r, col2 + 4 + coreBarWidth + 1,
                              String.format("%5.1f%%", cores[i + 1]), c2Color, null);
                }
                r++;
                if (r >= row + height) break;
            }
        }

        // Borde inferior del panel
        drawPanelBorderBottom(row + height, col, width);
    }

    private void renderMemoryPanel(int row, int col, int width, int height, MemoryMetrics mem) {
        drawPanelBorderTop(row, col, width, " MEM ");

        int r = row + 1;

        if (mem == null) {
            putString(r, col + 2, "No disponible", ColorTheme.FG_MUTED, null);
            return;
        }

        int barWidth = width - 22;
        barWidth = Math.max(10, barWidth);

        // ── RAM ───────────────────────────────────────────────────────────────
        String ramBar   = barRenderer.render(mem.getUsedPercent(), barWidth);
        TextColor ramColor = getUsageColor(mem.getUsedPercent(), BarRenderer.MetricType.RAM);
        putString(r, col + 2, "RAM   ", ColorTheme.FG_LABEL, null);
        putColoredBar(r, col + 8, ramBar, ramColor, ColorTheme.BAR_EMPTY, config.getBarFilled(), config.getBarEmpty());
        putString(r, col + 8 + barWidth + 1, FormatUtils.formatPercentPadded(mem.getUsedPercent()), ramColor, null);
        r++;

        // ── Valores numéricos RAM ─────────────────────────────────────────────
        putString(r, col + 2,
                  String.format("Used  %s / %s",
                      FormatUtils.formatBytes(mem.getUsedBytes()),
                      FormatUtils.formatBytes(mem.getTotalBytes())),
                  ColorTheme.FG_VALUE, null);
        r++;

        putString(r, col + 2,
                  String.format("Free  %s", FormatUtils.formatBytes(mem.getAvailableBytes())),
                  ColorTheme.FG_MUTED, null);
        r++;

        // ── SWAP ──────────────────────────────────────────────────────────────
        if (mem.getSwapTotalBytes() > 0) {
            String swapBar = barRenderer.render(mem.getSwapUsedPercent(), barWidth);
            TextColor swapColor = getUsageColor(mem.getSwapUsedPercent(), BarRenderer.MetricType.RAM);
            putString(r, col + 2, "Swap  ", ColorTheme.FG_LABEL, null);
            putColoredBar(r, col + 8, swapBar, swapColor, ColorTheme.BAR_EMPTY, config.getBarFilled(), config.getBarEmpty());
            putString(r, col + 8 + barWidth + 1, FormatUtils.formatPercentPadded(mem.getSwapUsedPercent()), swapColor, null);
            r++;

            putString(r, col + 2,
                      String.format("      %s / %s",
                          FormatUtils.formatBytes(mem.getSwapUsedBytes()),
                          FormatUtils.formatBytes(mem.getSwapTotalBytes())),
                      ColorTheme.FG_MUTED, null);
        } else {
            putString(r, col + 2, "Swap  N/A", ColorTheme.FG_MUTED, null);
        }

        drawPanelBorderBottom(row + height, col, width);
    }

    // =========================================================================
    // SECCIÓN: DISCO + RED + TEMPERATURA
    // =========================================================================

    private int renderDiskNetworkRow(int startRow, List<DiskMetrics> disks,
                                      List<NetworkMetrics> networks,
                                      TemperatureMetrics temp) {
        int diskWidth = termWidth * 2 / 5;
        int netWidth  = termWidth - diskWidth;
        int rows      = 0;

        int diskRows = disks != null ? Math.min(disks.size(), 4) + 2 : 3;
        int netRows  = networks != null ? Math.min(networks.size(), 3) + 2 : 3;
        if (temp != null && temp.isAvailable()) netRows++;
        rows = Math.max(diskRows, netRows);

        // Panel Disco
        renderDiskPanel(startRow, 0, diskWidth, rows, disks);

        // Panel Red + Temperatura
        renderNetworkPanel(startRow, diskWidth, netWidth, rows, networks, temp);

        return startRow + rows + 1;
    }

    private void renderDiskPanel(int row, int col, int width, int height, List<DiskMetrics> disks) {
        drawPanelBorderTop(row, col, width, " DISK ");
        int r = row + 1;

        if (disks == null || disks.isEmpty()) {
            putString(r, col + 2, "No hay discos disponibles", ColorTheme.FG_MUTED, null);
        } else {
            int barWidth = width - 25;
            barWidth = Math.max(8, barWidth);

            for (DiskMetrics disk : disks) {
                if (r >= row + height) break;

                String mount    = FormatUtils.truncate(disk.getMountPoint(), 10);
                String bar      = barRenderer.render(disk.getUsedPercent(), barWidth);
                TextColor color = getUsageColor(disk.getUsedPercent(), BarRenderer.MetricType.DISK);

                putString(r, col + 2,
                          FormatUtils.padRight(mount, 10),
                          ColorTheme.FG_LABEL, null);
                putColoredBar(r, col + 13, bar, color, ColorTheme.BAR_EMPTY, config.getBarFilled(), config.getBarEmpty());
                putString(r, col + 13 + barWidth + 1,
                          FormatUtils.formatPercentPadded(disk.getUsedPercent()),
                          color, null);
                r++;

                if (r < row + height) {
                    putString(r, col + 4,
                              String.format("%s used / %s total  [%s]",
                                  FormatUtils.formatBytes(disk.getUsedBytes()),
                                  FormatUtils.formatBytes(disk.getTotalBytes()),
                                  disk.getFileSystem()),
                              ColorTheme.FG_MUTED, null);
                    r++;
                }
            }
        }

        drawPanelBorderBottom(row + height, col, width);
    }

    private void renderNetworkPanel(int row, int col, int width, int height,
                                     List<NetworkMetrics> networks,
                                     TemperatureMetrics temp) {
        drawPanelBorderTop(row, col, width, " NET ");
        int r = row + 1;

        // Temperatura (si disponible)
        if (temp != null && temp.isAvailable()) {
            TextColor tempColor = temp.getCpuTemperatureCelsius() >= config.getTempCriticalThreshold()
                                  ? ColorTheme.FG_CRITICAL : ColorTheme.FG_OK;
            putString(r, col + 2, "CPU Temp  ", ColorTheme.FG_LABEL, null);
            putString(r, col + 12,
                      FormatUtils.formatTemperature(temp.getCpuTemperatureCelsius()),
                      tempColor, null);
            r++;
        }

        if (networks == null || networks.isEmpty()) {
            putString(r, col + 2, "No hay interfaces activas", ColorTheme.FG_MUTED, null);
        } else {
            for (NetworkMetrics net : networks) {
                if (r >= row + height) break;

                String iface = FormatUtils.padRight(net.getInterfaceName(), 8);
                putString(r, col + 2, iface, ColorTheme.FG_LABEL, null);
                putString(r, col + 11, net.getIpv4Address(), ColorTheme.FG_VALUE, null);
                r++;

                if (r < row + height) {
                    putString(r, col + 4,
                              String.format("▲ %-12s  ▼ %s",
                                  FormatUtils.formatBytesPerSec(net.getSendBytesPerSec()),
                                  FormatUtils.formatBytesPerSec(net.getReceiveBytesPerSec())),
                              ColorTheme.FG_MUTED, null);
                    r++;
                }
            }
        }

        drawPanelBorderBottom(row + height, col, width);
    }

    // =========================================================================
    // SECCIÓN: PROCESOS
    // =========================================================================

    private int renderProcesses(int startRow, List<ProcessInfo> processes, int cpuCores) {
        int rows = processes != null ? Math.min(processes.size(), config.getMaxProcessesDisplayed()) + 3 : 4;

        drawPanelBorderTop(startRow, 0, termWidth, " PROCESSES ");
        int r = startRow + 1;

        // Encabezado de columnas
        putString(r, 2,
                  String.format("%-7s  %-20s  %-10s  %8s  %8s  %5s",
                      "PID", "NAME", "USER", "CPU%", "MEM", "ST"),
                  ColorTheme.FG_LABEL, null);
        r++;

        // Línea separadora
        putString(r, 2, "─".repeat(termWidth - 4), ColorTheme.FG_BORDER, null);
        r++;

        if (processes == null || processes.isEmpty()) {
            putString(r, 2, "Sin procesos disponibles", ColorTheme.FG_MUTED, null);
            r++;
        } else {
            for (ProcessInfo proc : processes) {
                if (r >= startRow + rows) break;

                TextColor cpuColor = proc.getCpuPercent() >= 50 ? ColorTheme.FG_WARNING
                                   : proc.getCpuPercent() >= 80 ? ColorTheme.FG_CRITICAL
                                   : ColorTheme.FG_TEXT;

                putString(r, 2,
                          String.format("%-7d", proc.getPid()),
                          ColorTheme.FG_PID, null);
                putString(r, 10,
                          FormatUtils.padRight(proc.getName(), 20),
                          ColorTheme.FG_PROCESS, null);
                putString(r, 31,
                          FormatUtils.padRight(proc.getUser(), 10),
                          ColorTheme.FG_MUTED, null);
                putString(r, 42,
                          String.format("%7.1f%%", proc.getCpuPercent()),
                          cpuColor, null);
                putString(r, 51,
                          FormatUtils.padLeft(FormatUtils.formatBytes(proc.getMemoryBytes()), 8),
                          ColorTheme.FG_VALUE, null);
                putString(r, 60,
                          String.format("  %s", proc.getState()),
                          ColorTheme.FG_MUTED, null);
                r++;
            }
        }

        drawPanelBorderBottom(startRow + rows, 0, termWidth);
        return startRow + rows + 1;
    }

    // =========================================================================
    // FOOTER con atajos de teclado
    // =========================================================================

    private void renderFooter(int row) {
        if (row >= termHeight - 1) return;
        String footer = "  q:Salir  s:SortBy  r:Refresh  h:Help ";
        int col = 0;
        putChar(row, col, ColorTheme.BORDER_V, ColorTheme.FG_BORDER);
        putString(row, col + 1, FormatUtils.padRight(footer, termWidth - 2), ColorTheme.FG_KEYBIND, null);
        putChar(row, termWidth - 1, ColorTheme.BORDER_V, ColorTheme.FG_BORDER);
    }

    // =========================================================================
    // HELPERS DE DIBUJO
    // =========================================================================

    private void drawBorderTop(int row, int col, int width) {
        putChar(row, col, ColorTheme.BORDER_TL, ColorTheme.FG_BORDER);
        for (int i = col + 1; i < col + width - 1; i++) {
            putChar(row, i, ColorTheme.BORDER_H, ColorTheme.FG_BORDER);
        }
        putChar(row, col + width - 1, ColorTheme.BORDER_TR, ColorTheme.FG_BORDER);
    }

    private void drawBorderMiddle(int row, int col, int width) {
        putChar(row, col, ColorTheme.BORDER_T_RIGHT, ColorTheme.FG_BORDER);
        for (int i = col + 1; i < col + width - 1; i++) {
            putChar(row, i, ColorTheme.BORDER_H, ColorTheme.FG_BORDER);
        }
        putChar(row, col + width - 1, ColorTheme.BORDER_T_LEFT, ColorTheme.FG_BORDER);
    }

    private void drawPanelBorderTop(int row, int col, int width, String title) {
        putChar(row, col, ColorTheme.BORDER_TL, ColorTheme.FG_BORDER);
        int titleStart = col + 2;
        putString(row, titleStart, title, ColorTheme.FG_LABEL, null);
        int afterTitle = titleStart + title.length();
        for (int i = afterTitle; i < col + width - 1; i++) {
            putChar(row, i, ColorTheme.BORDER_H, ColorTheme.FG_BORDER);
        }
        putChar(row, col + width - 1, ColorTheme.BORDER_TR, ColorTheme.FG_BORDER);

        // Bordes verticales de la sección
        // (se dibujan fila a fila al renderizar contenido)
    }

    private void drawPanelBorderBottom(int row, int col, int width) {
        if (row >= termHeight) return;
        putChar(row, col, ColorTheme.BORDER_BL, ColorTheme.FG_BORDER);
        for (int i = col + 1; i < col + width - 1; i++) {
            putChar(row, i, ColorTheme.BORDER_H, ColorTheme.FG_BORDER);
        }
        putChar(row, col + width - 1, ColorTheme.BORDER_BR, ColorTheme.FG_BORDER);
    }

    /**
     * Dibuja una barra con dos colores: relleno y vacío.
     */
    private void putColoredBar(int row, int col, String bar,
                                 TextColor fillColor, TextColor emptyColor,
                                 String fillChar, String emptyChar) {
        for (int i = 0; i < bar.length() && col + i < termWidth; i++) {
            char c = bar.charAt(i);
            TextColor color = (c != emptyChar.charAt(0)) ? fillColor : emptyColor;
            putChar(row, col + i, c, color);
        }
    }

    private void putString(int row, int col, String text, TextColor fg, TextColor bg) {
        if (row < 0 || row >= termHeight || text == null) return;
        for (int i = 0; i < text.length(); i++) {
            int c = col + i;
            if (c >= termWidth) break;
            if (c < 0) continue;
            TextColor bgColor = bg != null ? bg : TextColor.ANSI.DEFAULT;
            graphics.setCharacter(c, row, new TextCharacter(text.charAt(i), fg, bgColor));
        }
    }

    private void putChar(int row, int col, char c, TextColor fg) {
        if (row < 0 || row >= termHeight || col < 0 || col >= termWidth) return;
        graphics.setCharacter(col, row, new TextCharacter(c, fg, TextColor.ANSI.DEFAULT));
    }

    private TextColor getUsageColor(double percent, BarRenderer.MetricType type) {
        BarRenderer.UsageLevel level = barRenderer.getUsageLevel(percent, type);
        return switch (level) {
            case CRITICAL -> ColorTheme.BAR_CRITICAL;
            case WARNING  -> ColorTheme.BAR_WARNING;
            case NORMAL   -> ColorTheme.BAR_NORMAL;
        };
    }

    private void updateTerminalSize() {
        TerminalSize size = screen.getTerminalSize();
        termWidth  = size.getColumns();
        termHeight = size.getRows();
    }

    // =========================================================================
    // GESTIÓN DEL CICLO DE VIDA
    // =========================================================================

    /**
     * Expone la Screen de Lanterna para que otros componentes (HelpOverlay)
     * puedan dibujar sobre ella.
     */
    public Screen getScreen() {
        return screen;
    }

    /**
     * Lee el siguiente input del teclado (sin bloquear).
     * Retorna null si no hay input.
     */
    public com.googlecode.lanterna.input.KeyStroke pollInput() {
        try {
            return screen.pollInput();
        } catch (IOException e) {
            log.error("Error leyendo input", e);
            return null;
        }
    }

    /**
     * Cierra la pantalla y restaura el terminal al modo normal.
     */
    public void shutdown() {
        try {
            if (screen != null) {
                screen.stopScreen();
            }
            if (terminal != null) {
                terminal.close();
            }
        } catch (IOException e) {
            log.error("Error al cerrar pantalla", e);
        }
    }
}
