package com.syspulse.utils;

import com.syspulse.config.AppConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests para BarRenderer.
 */
class BarRendererTest {

    private BarRenderer renderer;

    @BeforeEach
    void setUp() {
        renderer = new BarRenderer(AppConfig.getInstance());
    }

    @Test
    void render_zeroPercent_allEmpty() {
        String bar = renderer.render(0.0, 10);
        assertEquals(10, bar.length());
        assertFalse(bar.contains("█"));
    }

    @Test
    void render_hundredPercent_allFilled() {
        String bar = renderer.render(100.0, 10);
        assertEquals(10, bar.length());
        assertFalse(bar.contains("░"));
    }

    @Test
    void render_fiftyPercent_halfFilled() {
        String bar = renderer.render(50.0, 10);
        assertEquals(10, bar.length());
        long filled = bar.chars().filter(c -> c == '█').count();
        assertEquals(5, filled);
    }

    @Test
    void render_above100_clamped() {
        // No debe lanzar excepción ni producir barra más larga
        String bar = renderer.render(150.0, 10);
        assertEquals(10, bar.length());
    }

    @Test
    void render_negative_clamped() {
        String bar = renderer.render(-20.0, 10);
        assertEquals(10, bar.length());
        assertFalse(bar.contains("█"));
    }

    @Test
    void renderWithPercent_containsPercentage() {
        String result = renderer.renderWithPercent(72.5, 10);
        assertTrue(result.contains("72.5%"));
    }

    @Test
    void getUsageLevel_cpuBelowCritical_returnsNormal() {
        BarRenderer.UsageLevel level = renderer.getUsageLevel(50.0, BarRenderer.MetricType.CPU);
        assertEquals(BarRenderer.UsageLevel.NORMAL, level);
    }

    @Test
    void getUsageLevel_ramAboveWarning_returnsWarning() {
        BarRenderer.UsageLevel level = renderer.getUsageLevel(80.0, BarRenderer.MetricType.RAM);
        assertEquals(BarRenderer.UsageLevel.WARNING, level);
    }

    @Test
    void getUsageLevel_ramAboveCritical_returnsCritical() {
        BarRenderer.UsageLevel level = renderer.getUsageLevel(95.0, BarRenderer.MetricType.RAM);
        assertEquals(BarRenderer.UsageLevel.CRITICAL, level);
    }
}
