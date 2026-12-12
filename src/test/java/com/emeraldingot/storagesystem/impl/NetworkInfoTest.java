package com.emeraldingot.storagesystem.impl;

import org.bukkit.ChatColor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NetworkInfoTest {

    @Test
    void percentIsClampedAndSafeWithoutCapacity() {
        assertEquals(0, NetworkInfo.percent(10, 0));
        assertEquals(50, NetworkInfo.percent(512, 1024));
        assertEquals(100, NetworkInfo.percent(5000, 1024)); // célula acima do limite após reduzir a capacidade
        assertEquals(0, NetworkInfo.percent(-4, 1024));
    }

    @Test
    void barHasFixedWidthAndShowsAnyUsage() {
        assertEquals("░░░░░░░░░░", NetworkInfo.bar(0, 1000, 10));
        assertEquals("█░░░░░░░░░", NetworkInfo.bar(1, 1000, 10));
        assertEquals("█████░░░░░", NetworkInfo.bar(500, 1000, 10));
        assertEquals("██████████", NetworkInfo.bar(9999, 1000, 10));
        assertEquals(10, NetworkInfo.bar(333, 1000, 10).length());
    }

    @Test
    void colorsWarnAsTheCellFills() {
        assertEquals(ChatColor.GREEN, NetworkInfo.colorFor(69));
        assertEquals(ChatColor.YELLOW, NetworkInfo.colorFor(70));
        assertEquals(ChatColor.RED, NetworkInfo.colorFor(90));
    }
}
