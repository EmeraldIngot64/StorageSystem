package com.emeraldingot.storagesystem.impl;

import com.emeraldingot.storagesystem.item.*;

import java.util.function.Supplier;
import java.util.function.ToIntFunction;

// A ordem das constantes é a ordem de upgrade (1K -> 4K -> 16K -> 64K -> 256K)
public enum StorageCellType {
    CELL_1K("1k", 1024, StorageCell1K::new),
    CELL_4K("4k", 4 * 1024, StorageCell4K::new),
    CELL_16K("16k", 16 * 1024, StorageCell16K::new),
    CELL_64K("64k", 64 * 1024, StorageCell64K::new),
    CELL_256K("256k", 256 * 1024, StorageCell256K::new);

    // Um item que não empilha ocupa 64 "bytes"; menos que isso nenhuma célula guardaria nada
    public static final int MIN_CAPACITY = 64;
    public static final int MAX_CAPACITY = 1_000_000_000;

    private final String configName;
    private final int defaultCapacity;
    private final Supplier<StorageCell> factory;
    private volatile int capacity;
    private StorageCell cell;

    StorageCellType(String configName, int defaultCapacity, Supplier<StorageCell> factory) {
        this.configName = configName;
        this.defaultCapacity = defaultCapacity;
        this.capacity = defaultCapacity;
        this.factory = factory;
    }

    // Chave usada no config (cell-capacity.<nome>) e nas receitas (recipes.cell-<nome>)
    public String getConfigName() {
        return configName;
    }

    // Capacidade em "bytes"; não precisa de servidor, ao contrário de getCell()
    public int getCapacity() {
        return capacity;
    }

    public int getDefaultCapacity() {
        return defaultCapacity;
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

    /**
     * Aplica capacidades vindas do config. Valores fora de [MIN_CAPACITY, MAX_CAPACITY] são ignorados e o tier
     * mantém o padrão. Só muda o limite: o conteúdo guardado no banco nunca é tocado.
     *
     * @return os tiers cujo valor foi rejeitado
     */
    public static java.util.List<StorageCellType> applyCapacities(ToIntFunction<StorageCellType> source) {
        java.util.List<StorageCellType> rejected = new java.util.ArrayList<>();
        for (StorageCellType type : values()) {
            int wanted = source.applyAsInt(type);
            if (wanted < MIN_CAPACITY || wanted > MAX_CAPACITY) {
                type.capacity = type.defaultCapacity;
                rejected.add(type);
            } else {
                type.capacity = wanted;
            }
        }
        return rejected;
    }

    public static void resetCapacities() {
        for (StorageCellType type : values()) {
            type.capacity = type.defaultCapacity;
        }
    }
}
