package com.emeraldingot.storagesystem.impl;

import com.emeraldingot.storagesystem.item.*;

import java.util.function.Supplier;

// A ordem das constantes é a ordem de upgrade (1K -> 4K -> 16K -> 64K -> 256K)
public enum StorageCellType {
    CELL_1K(1024, StorageCell1K::new),
    CELL_4K(4 * 1024, StorageCell4K::new),
    CELL_16K(16 * 1024, StorageCell16K::new),
    CELL_64K(64 * 1024, StorageCell64K::new),
    CELL_256K(256 * 1024, StorageCell256K::new);

    private final int capacity;
    private final Supplier<StorageCell> factory;
    private StorageCell cell;

    StorageCellType(int capacity, Supplier<StorageCell> factory) {
        this.capacity = capacity;
        this.factory = factory;
    }

    // Capacidade em "bytes"; não precisa de servidor, ao contrário de getCell()
    public int getCapacity() {
        return capacity;
    }

    // Criada só no primeiro uso (StorageCell depende da instância do plugin)
    public synchronized StorageCell getCell() {
        if (cell == null) {
            cell = factory.get();
        }
        return cell;
    }

    // Tier que precisa estar no centro do craft para gerar este, ou null para a 1K
    public StorageCellType previous() {
        return ordinal() == 0 ? null : values()[ordinal() - 1];
    }
}
