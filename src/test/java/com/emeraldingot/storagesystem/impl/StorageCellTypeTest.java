package com.emeraldingot.storagesystem.impl;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StorageCellTypeTest {

    @Test
    void capacitiesMatchTheOnesStoredInExistingCells() {
        // Estes números também são usados para migrar células antigas pelo lore: não podem mudar
        assertEquals(1024, StorageCellType.CELL_1K.getCapacity());
        assertEquals(4096, StorageCellType.CELL_4K.getCapacity());
        assertEquals(16384, StorageCellType.CELL_16K.getCapacity());
        assertEquals(65536, StorageCellType.CELL_64K.getCapacity());
        assertEquals(262144, StorageCellType.CELL_256K.getCapacity());
    }

    @Test
    void upgradeChainGoesOneTierAtATime() {
        assertNull(StorageCellType.CELL_1K.previous());
        assertEquals(StorageCellType.CELL_1K, StorageCellType.CELL_4K.previous());
        assertEquals(StorageCellType.CELL_4K, StorageCellType.CELL_16K.previous());
        assertEquals(StorageCellType.CELL_16K, StorageCellType.CELL_64K.previous());
        assertEquals(StorageCellType.CELL_64K, StorageCellType.CELL_256K.previous());
    }

    @Test
    void constantNamesStayStableBecauseTheyArePersistedInTheItems() {
        // O nome da constante é gravado no PDC de cada célula (cell_type)
        assertEquals("CELL_64K", StorageCellType.CELL_64K.toString());
        assertEquals(StorageCellType.CELL_256K, StorageCellType.valueOf("CELL_256K"));
    }

    @Test
    void capacityGrowsWithEveryTier() {
        StorageCellType[] types = StorageCellType.values();
        for (int i = 1; i < types.length; i++) {
            assertTrue(types[i].getCapacity() > types[i - 1].getCapacity());
        }
    }

    @org.junit.jupiter.api.AfterEach
    void restoreDefaults() {
        StorageCellType.resetCapacities();
    }

    @Test
    void configuredCapacitiesAreApplied() {
        var rejected = StorageCellType.applyCapacities(type -> type == StorageCellType.CELL_4K ? 8192 : type.getDefaultCapacity());
        assertTrue(rejected.isEmpty());
        assertEquals(8192, StorageCellType.CELL_4K.getCapacity());
        assertEquals(1024, StorageCellType.CELL_1K.getCapacity());
    }

    @Test
    void invalidCapacitiesKeepTheDefaultAndAreReported() {
        var rejected = StorageCellType.applyCapacities(type -> switch (type) {
            case CELL_1K -> 0;
            case CELL_4K -> -5;
            case CELL_16K -> 63;
            case CELL_64K -> Integer.MAX_VALUE;
            default -> type.getDefaultCapacity();
        });
        assertEquals(4, rejected.size());
        assertEquals(1024, StorageCellType.CELL_1K.getCapacity());
        assertEquals(4096, StorageCellType.CELL_4K.getCapacity());
        assertEquals(16384, StorageCellType.CELL_16K.getCapacity());
        assertEquals(65536, StorageCellType.CELL_64K.getCapacity());
    }
}
