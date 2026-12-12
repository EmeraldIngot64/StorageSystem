package com.emeraldingot.storagesystem.impl;

import com.emeraldingot.storagesystem.block.StorageBusBlock;
import com.emeraldingot.storagesystem.block.StorageControllerBlock;
import com.emeraldingot.storagesystem.block.StorageDriveBlock;
import com.emeraldingot.storagesystem.item.*;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;

public class ItemsGUI {
    public static Inventory getInventory() {
        Inventory inventory = Bukkit.createInventory(null, 9 * 2, Language.STORAGE_SYSTEM_ITEMS_TITLE);
        inventory.addItem(StorageCore.getStack());
        inventory.addItem(new StorageCell1K().getStack());
        inventory.addItem(new StorageCell4K().getStack());
        inventory.addItem(new StorageCell16K().getStack());
        inventory.addItem(new StorageCell64K().getStack());
        inventory.addItem(new StorageCell256K().getStack());
        inventory.addItem(StorageControllerBlock.getStack());
        inventory.addItem(StorageDriveBlock.getStack());
        inventory.addItem(StorageBusBlock.getStack(StorageBusBlock.BusType.IMPORT));
        inventory.addItem(StorageBusBlock.getStack(StorageBusBlock.BusType.EXPORT));
        inventory.addItem(StorageBusBlock.getStack(StorageBusBlock.BusType.STORAGE));
        inventory.addItem(StorageTerminal.getStack());
        for (com.emeraldingot.storagesystem.block.StorageNetworkBlock.NodeType type : com.emeraldingot.storagesystem.block.StorageNetworkBlock.NodeType.values()) {
            inventory.addItem(com.emeraldingot.storagesystem.block.StorageNetworkBlock.getStack(type));
        }
        for (int tier = 1; tier <= WirelessUpgrade.MAX_TIER; tier++) {
            inventory.addItem(WirelessUpgrade.getStack(tier));
        }
        return inventory;
    }
}
