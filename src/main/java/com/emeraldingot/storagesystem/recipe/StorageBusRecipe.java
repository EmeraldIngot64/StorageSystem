package com.emeraldingot.storagesystem.recipe;

import com.emeraldingot.storagesystem.block.StorageBusBlock;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;

public class StorageBusRecipe {
    public void registerRecipe(Plugin plugin) {
        register(plugin, "storage_import_bus", StorageBusBlock.BusType.IMPORT, Material.HOPPER);
        register(plugin, "storage_export_bus", StorageBusBlock.BusType.EXPORT, Material.DROPPER);
    }

    private void register(Plugin plugin, String key, StorageBusBlock.BusType type, Material top) {
        ShapedRecipe shapedRecipe = new ShapedRecipe(new NamespacedKey(plugin, key), StorageBusBlock.getStack(type));
        shapedRecipe.shape("#*#", "#&#", "###");

        shapedRecipe.setIngredient('#', Material.IRON_INGOT);
        shapedRecipe.setIngredient('*', top);
        // Cabeça de jogador; o núcleo no centro é conferido no PrepareCraftItemsListener
        shapedRecipe.setIngredient('&', Material.PLAYER_HEAD);

        plugin.getServer().addRecipe(shapedRecipe);
    }
}
