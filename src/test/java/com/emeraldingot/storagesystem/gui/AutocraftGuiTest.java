package com.emeraldingot.storagesystem.gui;

import com.emeraldingot.storagesystem.crafting.AutoCraftService;
import com.emeraldingot.storagesystem.gui.autocraft.AutocraftGui;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AutocraftGuiTest {
    @Test
    void craftAmountsMustBePositive() {
        assertEquals(64, AutocraftGui.parseAmount("64", false));
        assertEquals(5, AutocraftGui.parseAmount("  5 ", false));
        assertNull(AutocraftGui.parseAmount("0", false));
        assertNull(AutocraftGui.parseAmount("-3", false));
    }

    @Test
    void stockTargetsAllowZeroToTurnOff() {
        assertEquals(0, AutocraftGui.parseAmount("0", true));
        assertEquals(128, AutocraftGui.parseAmount("128", true));
    }

    @Test
    void junkAndHugeNumbersAreRejected() {
        assertNull(AutocraftGui.parseAmount("", false));
        assertNull(AutocraftGui.parseAmount("abc", true));
        assertNull(AutocraftGui.parseAmount("1.5", false));
        assertNull(AutocraftGui.parseAmount(String.valueOf(AutoCraftService.MAX_AMOUNT + 1), false));
        assertNull(AutocraftGui.parseAmount("99999999999999", true));
        assertEquals(AutoCraftService.MAX_AMOUNT, AutocraftGui.parseAmount(String.valueOf(AutoCraftService.MAX_AMOUNT), false));
    }
}
