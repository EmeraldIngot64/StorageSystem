package com.emeraldingot.storagesystem.item;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class CellSettingsTest {

    @Test
    void emptyFilterAcceptsEverythingSoExistingCellsKeepWorking() {
        assertTrue(CellSettings.accepts(Set.of(), "DIAMOND"));
    }

    @Test
    void filterOnlyAcceptsItsMaterials() {
        Set<String> filter = Set.of("DIAMOND", "EMERALD");
        assertTrue(CellSettings.accepts(filter, "DIAMOND"));
        assertFalse(CellSettings.accepts(filter, "DIRT"));
    }

    @Test
    void filterSurvivesEncodingAndIgnoresBlanks() {
        Set<String> filter = new LinkedHashSet<>(List.of("DIAMOND", "OAK_LOG"));
        assertEquals(filter, CellSettings.decode(CellSettings.encode(filter)));
        assertTrue(CellSettings.decode(null).isEmpty());
        assertEquals(Set.of("STONE"), CellSettings.decode(" STONE , ,"));
    }

    @Test
    void priorityIsClamped() {
        assertEquals(1000, CellSettings.clampPriority(50_000));
        assertEquals(-1000, CellSettings.clampPriority(-50_000));
        assertEquals(7, CellSettings.clampPriority(7));
    }

    @Test
    void higherPriorityComesFirstAndTiesKeepOrder() {
        List<String> sorted = CellSettings.sortByPriority(List.of("a", "b", "c", "d"), name -> switch (name) {
            case "c" -> 10;
            case "d" -> -5;
            default -> 0;
        });
        assertEquals(List.of("c", "a", "b", "d"), sorted);
    }
}
