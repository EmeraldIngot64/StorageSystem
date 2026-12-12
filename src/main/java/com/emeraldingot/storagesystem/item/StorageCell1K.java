package com.emeraldingot.storagesystem.item;

import com.emeraldingot.storagesystem.impl.StorageCellType;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class StorageCell1K extends StorageCell {

    private static final String TEXTURE = "http://textures.minecraft.net/texture/5c718e958e31e7fa62de6bd616d1f7eacd4a3ffeedfa27307dde372e3200fb17";
    private static final String NAME = "1k Storage Cell";

    @Override
    public ItemStack getStack(int filledBytes, UUID uuid) {
        return build(StorageCellType.CELL_1K, TEXTURE, NAME, filledBytes, uuid);
    }

    @Override
    public ItemStack getStack() {
        return getStack(0, StorageCell.EMPTY_UUID);
    }

    @Override
    public int getCapacity() {
        return StorageCellType.CELL_1K.getCapacity();
    }
}
