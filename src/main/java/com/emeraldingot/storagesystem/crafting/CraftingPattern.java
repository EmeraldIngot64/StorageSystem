package com.emeraldingot.storagesystem.crafting;

import com.emeraldingot.storagesystem.StorageSystem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

// Padrão de craft: um papel que aponta para uma receita do Minecraft; fica guardado nos drives da rede
public final class CraftingPattern {
    private CraftingPattern() {}

    private static NamespacedKey patternKey() {
        return new NamespacedKey(StorageSystem.getInstance(), "crafting_pattern");
    }

    public static ItemStack create(Recipe recipe, NamespacedKey recipeKey) {
        ItemStack output = recipe.getResult();
        ItemStack pattern = new ItemStack(Material.PAPER);
        ItemMeta meta = pattern.getItemMeta();
        meta.setDisplayName(ChatColor.YELLOW + "Crafting Pattern");
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Makes: " + ChatColor.WHITE + output.getAmount() + "x " + output.getType().name().toLowerCase().replace('_', ' '));
        lore.add(ChatColor.DARK_GRAY + "Put it in a Storage Drive, then use /storagesystem autocraft");
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(patternKey(), PersistentDataType.STRING, recipeKey.toString());
        pattern.setItemMeta(meta);
        return pattern;
    }

    public static boolean isPattern(ItemStack item) {
        return getRecipeKey(item) != null;
    }

    public static NamespacedKey getRecipeKey(ItemStack item) {
        if (item == null || item.getType() != Material.PAPER || !item.hasItemMeta()) {
            return null;
        }
        String raw = item.getItemMeta().getPersistentDataContainer().get(patternKey(), PersistentDataType.STRING);
        return raw == null ? null : NamespacedKey.fromString(raw);
    }
}
