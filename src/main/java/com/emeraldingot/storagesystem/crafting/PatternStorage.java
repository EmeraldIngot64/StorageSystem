package com.emeraldingot.storagesystem.crafting;

import com.emeraldingot.storagesystem.impl.NetworkManager;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Barrel;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Padrões da rede: ficam dentro dos drives encostados no controller (ou ligados por cabos)
public final class PatternStorage {
    private PatternStorage() {}

    public static List<PatternRecipe> collect(Location controller) {
        Map<String, PatternRecipe> byId = new LinkedHashMap<>();
        for (Barrel drive : NetworkManager.getDrives(controller)) {
            for (ItemStack item : drive.getInventory().getContents()) {
                NamespacedKey key = CraftingPattern.getRecipeKey(item);
                if (key == null) {
                    continue;
                }
                PatternRecipe recipe = PatternRecipeFactory.fromKey(key);
                if (recipe != null) {
                    byId.putIfAbsent(recipe.id(), recipe);
                }
            }
        }
        return new ArrayList<>(byId.values());
    }
}
