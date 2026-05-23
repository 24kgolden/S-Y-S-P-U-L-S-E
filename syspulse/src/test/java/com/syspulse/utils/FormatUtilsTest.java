package com.syspulse.utils;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests unitarios para FormatUtils.
 *
 * No requieren OSHI ni Lanterna, son tests puros de lógica de formateo.
 */
class FormatUtilsTest {

    // ─── formatBytes ──────────────────────────────────────────────────────────

    @Test
    void formatBytes_lessThanKB() {
        assertEquals("512 B", FormatUtils.formatBytes(512));
    }

    @Test
    void formatBytes_kilobytes() {
        assertEquals("1.0 KB", FormatUtils.formatBytes(1024));
        assertEquals("1.5 KB", FormatUtils.formatBytes(1536));
    }

    @Test
    void formatBytes_megabytes() {
        assertEquals("1.0 MB", FormatUtils.formatBytes(1024 * 1024));
    }

    @Test
    void formatBytes_gigabytes() {
        assertEquals("4.00 GB", FormatUtils.formatBytes(4L * 1024 * 1024 * 1024));
    }

    @Test
    void formatBytes_negative_returnsNA() {
        assertEquals("N/A", FormatUtils.formatBytes(-1));
    }

    // ─── formatUptime ─────────────────────────────────────────────────────────

    @Test
    void formatUptime_minutes() {
        assertEquals("5m", FormatUtils.formatUptime(300));
    }

    @Test
    void formatUptime_hoursAndMinutes() {
        assertEquals("1h 30m", FormatUtils.formatUptime(5400));
    }

    @Test
    void formatUptime_daysHoursMinutes() {
        assertEquals("1d 1h 1m", FormatUtils.formatUptime(90061));
    }

    @Test
    void formatUptime_negative_returnsNA() {
        assertEquals("N/A", FormatUtils.formatUptime(-1));
    }

    // ─── formatPercent ────────────────────────────────────────────────────────

    @Test
    void formatPercent_normalValue() {
        assertEquals("72.5%", FormatUtils.formatPercent(72.456));
    }

    @Test
    void formatPercent_clampAbove100() {
        assertEquals("100.0%", FormatUtils.formatPercent(105.0));
    }

    @Test
    void formatPercent_clampBelow0() {
        assertEquals("0.0%", FormatUtils.formatPercent(-5.0));
    }

    // ─── formatBytesPerSec ───────────────────────────────────────────────────

    @Test
    void formatBytesPerSec_kbps() {
        assertEquals("10.0 KB/s", FormatUtils.formatBytesPerSec(10 * 1024));
    }

    @Test
    void formatBytesPerSec_mbps() {
        assertEquals("1.0 MB/s", FormatUtils.formatBytesPerSec(1024 * 1024));
    }

    // ─── formatFrequency ─────────────────────────────────────────────────────

    @Test
    void formatFrequency_mhz() {
        assertEquals("800 MHz", FormatUtils.formatFrequency(800));
    }

    @Test
    void formatFrequency_ghz() {
        assertEquals("3.60 GHz", FormatUtils.formatFrequency(3600));
    }

    @Test
    void formatFrequency_zero_returnsNA() {
        assertEquals("N/A", FormatUtils.formatFrequency(0));
    }

    // ─── truncate ─────────────────────────────────────────────────────────────

    @Test
    void truncate_shorterThanMax_unchanged() {
        assertEquals("hello", FormatUtils.truncate("hello", 10));
    }

    @Test
    void truncate_exactlyMax_unchanged() {
        assertEquals("hello", FormatUtils.truncate("hello", 5));
    }

    @Test
    void truncate_longerThanMax_truncated() {
        String result = FormatUtils.truncate("longprocessname", 10);
        assertEquals(10, result.length());
        assertTrue(result.endsWith("…"));
    }

    // ─── padRight ─────────────────────────────────────────────────────────────

    @Test
    void padRight_shorter_paddedWithSpaces() {
        assertEquals("hi   ", FormatUtils.padRight("hi", 5));
    }

    @Test
    void padRight_exactLength_unchanged() {
        assertEquals("hello", FormatUtils.padRight("hello", 5));
    }
}
