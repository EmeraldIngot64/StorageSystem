package com.emeraldingot.storagesystem.recipe;

import com.emeraldingot.storagesystem.block.StorageDriveBlock;
import com.emeraldingot.storagesystem.item.StorageCore;
import org.bukkit.Material;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;

import java.net.MalformedURLException;

public class StorageDriveRecipe {
    public void registerRecipe(Plugin plugin) throws MalformedURLException {

        NamespacedKey namespacedKey = new NamespacedKey(plugin, "storage_drive");
        ShapedRecipe shapedRecipe = new ShapedRecipe(namespacedKey, StorageDriveBlock.getStack());
        shapedRecipe.shape("#*#", "#&#", "###");

        shapedRecipe.setIngredient('#', Material.IRON_INGOT);
        // Núcleo exato (ExactChoice); o PrepareCraftItemsListener ainda reconfere
        shapedRecipe.setIngredient('&', new RecipeChoice.ExactChoice(StorageCore.getStack()));
        shapedRecipe.setIngredient('*', Material.BARREL);

        plugin.getServer().addRecipe(shapedRecipe);
    }

}
