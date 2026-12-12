package com.emeraldingot.storagesystem.impl;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CellRecoveryTest {

    @Test
    void picksTheSmallestTierThatFits() {
        assertEquals(StorageCellType.CELL_1K, CellRecovery.chooseTier(0));
        assertEquals(StorageCellType.CELL_1K, CellRecovery.chooseTier(1024));
        assertEquals(StorageCellType.CELL_4K, CellRecovery.chooseTier(1025));
        assertEquals(StorageCellType.CELL_16K, CellRecovery.chooseTier(10_000));
        assertEquals(StorageCellType.CELL_64K, CellRecovery.chooseTier(65_536));
        assertEquals(StorageCellType.CELL_256K, CellRecovery.chooseTier(65_537));
    }

    @Test
    void fallsBackToTheLargestTierWhenNothingFits() {
        assertEquals(StorageCellType.CELL_256K, CellRecovery.chooseTier(10_000_000));
    }
}
