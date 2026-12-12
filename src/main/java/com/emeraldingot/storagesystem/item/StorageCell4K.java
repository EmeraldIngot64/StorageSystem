package com.emeraldingot.storagesystem.item;

import com.emeraldingot.storagesystem.impl.StorageCellType;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class StorageCell4K extends StorageCell {

    private static final String TEXTURE = "http://textures.minecraft.net/texture/b7c81d15068854baafd67760f6fea9d8fb4b0a3b79e347c5159179591b85c4e7";
    private static final String NAME = "4k Storage Cell";

    @Override
    public ItemStack getStack(int filledBytes, UUID uuid) {
        return build(StorageCellType.CELL_4K, TEXTURE, NAME, filledBytes, uuid);
    }

    @Override
    public ItemStack getStack() {
        return getStack(0, StorageCell.EMPTY_UUID);
    }

    @Override
    public int getCapacity() {
        return StorageCellType.CELL_4K.getCapacity();
    }
}
