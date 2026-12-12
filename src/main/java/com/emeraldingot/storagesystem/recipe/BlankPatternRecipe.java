package com.emeraldingot.storagesystem.recipe;

import com.emeraldingot.storagesystem.item.BlankPattern;
import com.emeraldingot.storagesystem.item.StorageCore;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;

public class BlankPatternRecipe {
    public static final String KEY = "blank_pattern";

    public void registerRecipe(Plugin plugin) {
        ItemStack result = BlankPattern.getStack();
        result.setAmount(4);
        ShapedRecipe recipe = new ShapedRecipe(new NamespacedKey(plugin, KEY), result);
        recipe.shape("PRP", "RCR", "PRP");
        recipe.setIngredient('P', Material.PAPER);
        recipe.setIngredient('R', Material.REDSTONE);
        // Núcleo exato; o PrepareCraftItemsListener ainda reconfere
        recipe.setIngredient('C', new RecipeChoice.ExactChoice(StorageCore.getStack()));
        plugin.getServer().addRecipe(recipe);
    }
}
