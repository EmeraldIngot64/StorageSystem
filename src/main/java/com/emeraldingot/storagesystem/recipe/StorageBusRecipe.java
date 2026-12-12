package com.emeraldingot.storagesystem.recipe;

import com.emeraldingot.storagesystem.block.StorageBusBlock;
import com.emeraldingot.storagesystem.item.StorageCore;
import org.bukkit.Material;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;

public class StorageBusRecipe {
    public void registerRecipe(Plugin plugin) {
        register(plugin, "storage_import_bus", StorageBusBlock.BusType.IMPORT, Material.HOPPER);
        register(plugin, "storage_export_bus", StorageBusBlock.BusType.EXPORT, Material.DROPPER);
        register(plugin, "storage_external_bus", StorageBusBlock.BusType.STORAGE, Material.CHEST);
    }

    private void register(Plugin plugin, String key, StorageBusBlock.BusType type, Material top) {
        ShapedRecipe shapedRecipe = new ShapedRecipe(new NamespacedKey(plugin, key), StorageBusBlock.getStack(type));
        shapedRecipe.shape("#*#", "#&#", "###");

        shapedRecipe.setIngredient('#', Material.IRON_INGOT);
        shapedRecipe.setIngredient('*', top);
        // Núcleo exato (ExactChoice); o PrepareCraftItemsListener ainda reconfere
        shapedRecipe.setIngredient('&', new RecipeChoice.ExactChoice(StorageCore.getStack()));

        plugin.getServer().addRecipe(shapedRecipe);
    }
}
