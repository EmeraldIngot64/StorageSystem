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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Padrão codificado: um papel que guarda o id de uma receita (do Minecraft ou da composteira); vive nos drives da rede
public final class CraftingPattern {
    private CraftingPattern() {}

    private static NamespacedKey patternKey() {
        return new NamespacedKey(StorageSystem.getInstance(), "crafting_pattern");
    }

    private static String pretty(String material) {
        return material.toLowerCase().replace('_', ' ');
    }

    public static ItemStack create(Recipe recipe, NamespacedKey recipeKey) {
        PatternRecipe parsed = PatternRecipeFactory.from(recipe);
        if (parsed == null) {
            throw new IllegalArgumentException("Unsupported recipe: " + recipeKey);
        }
        return create(recipeKey.toString(), PatternRecipeFactory.station(recipe), parsed);
    }

    public static ItemStack create(String id, String station, PatternRecipe recipe) {
        ItemStack pattern = new ItemStack(Material.PAPER);
        ItemMeta meta = pattern.getItemMeta();
        meta.setDisplayName(ChatColor.YELLOW + "Crafting Pattern" + ChatColor.GRAY + " (" + pretty(recipe.output()) + ")");

        // Ingredientes somados, usando a primeira opção de cada um
        Map<String, Integer> needs = new LinkedHashMap<>();
        for (List<String> options : recipe.ingredients()) {
            needs.merge(options.get(0), 1, Integer::sum);
        }
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Makes: " + ChatColor.WHITE + recipe.outputAmount() + "x " + pretty(recipe.output()));
        lore.add(ChatColor.GRAY + "Station: " + ChatColor.WHITE + station);
        needs.forEach((material, amount) -> lore.add(ChatColor.DARK_GRAY + " - " + amount + "x " + pretty(material)));
        meta.setLore(lore);
        meta.getPersistentDataContainer().set(patternKey(), PersistentDataType.STRING, id);
        pattern.setItemMeta(meta);
        return pattern;
    }

    public static boolean isPattern(ItemStack item) {
        return getId(item) != null;
    }

    public static String getId(ItemStack item) {
        if (item == null || item.getType() != Material.PAPER || !item.hasItemMeta()) {
            return null;
        }
        return item.getItemMeta().getPersistentDataContainer().get(patternKey(), PersistentDataType.STRING);
    }

    // Só para padrões de receitas do Minecraft (null para a composteira)
    public static NamespacedKey getRecipeKey(ItemStack item) {
        String id = getId(item);
        return id == null || id.startsWith(PatternRecipeFactory.COMPOSTER_PREFIX) ? null : NamespacedKey.fromString(id);
    }

    // A receita que o planejador usa, venha o padrão de onde vier; null se a receita não existe mais
    public static PatternRecipe resolve(ItemStack item) {
        String id = getId(item);
        if (id == null) {
            return null;
        }
        if (id.startsWith(PatternRecipeFactory.COMPOSTER_PREFIX)) {
            Material material = Material.matchMaterial(id.substring(PatternRecipeFactory.COMPOSTER_PREFIX.length()));
            return material == null ? null : PatternRecipeFactory.composter(material);
        }
        NamespacedKey key = NamespacedKey.fromString(id);
        return key == null ? null : PatternRecipeFactory.fromKey(key);
    }
}
