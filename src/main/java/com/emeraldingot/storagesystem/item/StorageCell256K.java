package com.emeraldingot.storagesystem.item;

import com.emeraldingot.storagesystem.impl.StorageCellType;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class StorageCell256K extends StorageCell {

    private static final String TEXTURE = "http://textures.minecraft.net/texture/c4bb880535638d45f16f7fc657452d14bcb9f3f0c598d53876355df8919d0898";
    private static final String NAME = "256k Storage Cell";

    @Override
    public ItemStack getStack(int filledBytes, UUID uuid) {
        return build(StorageCellType.CELL_256K, TEXTURE, NAME, filledBytes, uuid);
    }

    @Override
    public ItemStack getStack() {
        return getStack(0, StorageCell.EMPTY_UUID);
    }

    @Override
    public int getCapacity() {
        return StorageCellType.CELL_256K.getCapacity();
    }
}
