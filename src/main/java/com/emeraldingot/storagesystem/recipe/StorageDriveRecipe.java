package com.emeraldingot.storagesystem.recipe;

import com.emeraldingot.storagesystem.block.StorageDriveBlock;
import org.bukkit.Material;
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
        // Cabeça de jogador; o núcleo no centro é conferido no PrepareCraftItemsListener
        shapedRecipe.setIngredient('&', Material.PLAYER_HEAD);
        shapedRecipe.setIngredient('*', Material.BARREL);

        plugin.getServer().addRecipe(shapedRecipe);
    }

}
