package com.emeraldingot.storagesystem.item;

import com.emeraldingot.storagesystem.impl.StorageCellType;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class StorageCell16K extends StorageCell {

    private static final String TEXTURE = "http://textures.minecraft.net/texture/71aa292c330a1359206d3fec265231becce31650f379eb399d0bab159db5fb9e";
    private static final String NAME = "16k Storage Cell";

    @Override
    public ItemStack getStack(int filledBytes, UUID uuid) {
        return build(StorageCellType.CELL_16K, TEXTURE, NAME, filledBytes, uuid);
    }

    @Override
    public ItemStack getStack() {
        return getStack(0, StorageCell.EMPTY_UUID);
    }

    @Override
    public int getCapacity() {
        return StorageCellType.CELL_16K.getCapacity();
    }
}
