package com.emeraldingot.storagesystem.item;

import com.emeraldingot.storagesystem.StorageSystem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

// Padrão em branco: precisa ser craftado e é consumido ao codificar uma receita nele
public final class BlankPattern {
    private BlankPattern() {}

    private static NamespacedKey key() {
        return new NamespacedKey(StorageSystem.getInstance(), "blank_pattern");
    }

    public static ItemStack getStack() {
        ItemStack stack = new ItemStack(Material.PAPER);
        ItemMeta meta = stack.getItemMeta();
        meta.setDisplayName(ChatColor.YELLOW + "Blank Pattern");
        meta.setLore(List.of(
                ChatColor.GRAY + "Encode a recipe on it in the terminal",
                ChatColor.RESET + "" + ChatColor.DARK_GRAY + "StorageSystem"));
        meta.getPersistentDataContainer().set(key(), PersistentDataType.BYTE, (byte) 0);
        stack.setItemMeta(meta);
        return stack;
    }

    public static boolean isBlank(ItemStack stack) {
        return stack != null && stack.getType() == Material.PAPER && stack.hasItemMeta()
                && stack.getItemMeta().getPersistentDataContainer().has(key(), PersistentDataType.BYTE);
    }
}
