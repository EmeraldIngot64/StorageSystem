package com.emeraldingot.storagesystem.item;

import com.emeraldingot.storagesystem.impl.StorageCellType;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class StorageCell64K extends StorageCell {

    private static final String TEXTURE = "http://textures.minecraft.net/texture/92f704b3b33e90c696a4ac825f2813485c00c9d7ee5a0b4e857b85d9886b7897";
    private static final String NAME = "64k Storage Cell";

    @Override
    public ItemStack getStack(int filledBytes, UUID uuid) {
        return build(StorageCellType.CELL_64K, TEXTURE, NAME, filledBytes, uuid);
    }

    @Override
    public ItemStack getStack() {
        return getStack(0, StorageCell.EMPTY_UUID);
    }

    @Override
    public int getCapacity() {
        return StorageCellType.CELL_64K.getCapacity();
    }
}
