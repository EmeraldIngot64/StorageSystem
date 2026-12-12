package com.emeraldingot.storagesystem.block;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Barrel;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;

// Drive: Barrel marcado por PDC; as células guardadas nele entram no controlador encostado
public class StorageDriveBlock {

    public static final NamespacedKey DRIVE_KEY = new NamespacedKey(StorageSystem.getInstance(), "storage_drive");

    public static ItemStack getStack() {
        ItemStack drive = new ItemStack(Material.BARREL);
        ItemMeta itemMeta = drive.getItemMeta();
        itemMeta.setItemName(Language.STORAGE_DRIVE_ITEM);
        itemMeta.setDisplayName(Language.STORAGE_DRIVE_ITEM);
        ArrayList<String> lore = new ArrayList<>();
        lore.add(Language.STORAGE_SYSTEM_LORE_TAG);
        itemMeta.setLore(lore);
        itemMeta.getPersistentDataContainer().set(DRIVE_KEY, PersistentDataType.BYTE, (byte) 0);
        drive.setItemMeta(itemMeta);
        return drive;
    }

    public static boolean isStorageDriveItem(ItemStack itemStack) {
        if (itemStack == null || itemStack.getType() != Material.BARREL) {
            return false;
        }
        ItemMeta itemMeta = itemStack.getItemMeta();
        return itemMeta != null && itemMeta.getPersistentDataContainer().has(DRIVE_KEY);
    }

    public static boolean isStorageDrive(Barrel barrel) {
        return barrel.getPersistentDataContainer().has(DRIVE_KEY);
    }

    public static boolean isStorageDrive(Location location) {
        if (location.getBlock().getType() != Material.BARREL) {
            return false;
        }
        return isStorageDrive((Barrel) location.getBlock().getState());
    }
}
