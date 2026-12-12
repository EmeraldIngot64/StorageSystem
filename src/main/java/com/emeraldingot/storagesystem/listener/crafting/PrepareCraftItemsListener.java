package com.emeraldingot.storagesystem.listener.crafting;


import com.emeraldingot.storagesystem.block.StorageBusBlock;
import com.emeraldingot.storagesystem.block.StorageControllerBlock;
import com.emeraldingot.storagesystem.block.StorageDriveBlock;
import com.emeraldingot.storagesystem.impl.StorageCellType;
import com.emeraldingot.storagesystem.item.StorageCell;
import com.emeraldingot.storagesystem.item.StorageCore;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class PrepareCraftItemsListener implements Listener {
    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        // The exact choice recipe matcher does not work with differing lore so it is set to accept player heads instead
        // this checks to make sure the correct player head is in place

        CraftingInventory inventory = event.getInventory();
        ItemStack result = inventory.getResult();

        if (result == null || !result.hasItemMeta()) {
            return;
        }

        // Recipe: Storage Controller
        if (StorageControllerBlock.isStorageControllerItem(result)) {
            if (!StorageCore.isStorageCore(inventory.getItem(5))) {
                inventory.setResult(null);
            }
            return;
        }

        // Recipe: Storage Drive e buses (núcleo no centro)
        if (StorageDriveBlock.isStorageDriveItem(result) || StorageBusBlock.getType(result) != null) {
            if (!StorageCore.isStorageCore(inventory.getItem(5))) {
                inventory.setResult(null);
            }
            return;
        }

        // From here on is storage cells only
        StorageCellType resultType = getCellType(result);
        if (resultType == null) {
            return;
        }

        ItemStack centerItem = inventory.getItem(5);

        // Recipe: 1k cell (núcleo no centro)
        if (resultType == StorageCellType.CELL_1K) {
            if (!StorageCore.isStorageCore(centerItem)) {
                inventory.setResult(null);
            }
            return;
        }

        // Recipes: 4k..256k — o centro precisa ser a célula do tier anterior
        StorageCellType required = resultType.previous();
        if (required == null) {
            return;
        }

        StorageCellType centerType = getCellType(centerItem);
        if (centerType == null && centerItem != null && StorageCell.isLegacy(centerItem)) {
            // isStorageCell migra células antigas (lore) para PDC
            if (StorageCell.isStorageCell(centerItem)) {
                centerType = getCellType(centerItem);
            }
        }

        if (centerType != required) {
            inventory.setResult(null);
        }
    }

    private static StorageCellType getCellType(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return null;
        }
        ItemMeta meta = stack.getItemMeta();
        String type = meta.getPersistentDataContainer().get(StorageCell.CELL_TYPE_KEY, PersistentDataType.STRING);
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
