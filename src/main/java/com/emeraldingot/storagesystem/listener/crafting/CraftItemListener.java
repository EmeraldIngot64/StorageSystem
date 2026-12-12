package com.emeraldingot.storagesystem.listener.crafting;


import com.emeraldingot.storagesystem.impl.StorageCellType;
import com.emeraldingot.storagesystem.item.CellSettings;
import com.emeraldingot.storagesystem.item.StorageCell;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.UUID;

public class CraftItemListener implements Listener {
    @EventHandler
    public void onCraft(CraftItemEvent event) {
        ItemStack newCell = event.getCurrentItem();
        StorageCellType cellType = getCellType(newCell);

        // Qualquer craft que não gere uma célula (ou seja, 1K) não nos interessa
        if (cellType == null || cellType == StorageCellType.CELL_1K) {
            return;
        }

        ItemStack oldCell = event.getInventory().getItem(5);
        if (oldCell == null || !StorageCell.isStorageCell(oldCell)) {
            return;
        }

        ItemMeta oldMeta = oldCell.getItemMeta();
        if (oldMeta == null
                || !oldMeta.getPersistentDataContainer().has(StorageCell.CELL_UUID_KEY, PersistentDataType.STRING)
                || !oldMeta.getPersistentDataContainer().has(StorageCell.BYTES_USED_KEY, PersistentDataType.INTEGER)) {
            return;
        }

        UUID uuid = StorageCell.getUuid(oldCell);
        int oldFilledAmount = StorageCell.getBytesUsed(oldCell);

        ItemStack migrated = cellType.getCell().getStack(oldFilledAmount, uuid);
        CellSettings.copy(oldCell, migrated);
        event.setCurrentItem(migrated);
    }

    private static StorageCellType getCellType(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return null;
        }
        String type = stack.getItemMeta().getPersistentDataContainer().get(StorageCell.CELL_TYPE_KEY, PersistentDataType.STRING);
        if (type == null) {
            return null;
        }
        try {
            return StorageCellType.valueOf(type);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
