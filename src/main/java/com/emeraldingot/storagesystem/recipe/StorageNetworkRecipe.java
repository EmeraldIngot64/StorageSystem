package com.emeraldingot.storagesystem.recipe;

import com.emeraldingot.storagesystem.block.StorageNetworkBlock;
import com.emeraldingot.storagesystem.item.StorageCore;
import com.emeraldingot.storagesystem.item.WirelessUpgrade;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.Plugin;

// Receitas do cabo, terminal de bloco, wireless access point e upgrades de alcance
public class StorageNetworkRecipe {
    public void registerRecipe(Plugin plugin) {
        // Cabo: 4 por receita
        ItemStack cables = StorageNetworkBlock.getStack(StorageNetworkBlock.NodeType.CABLE);
        cables.setAmount(4);
        ShapedRecipe cable = new ShapedRecipe(new NamespacedKey(plugin, "storage_cable"), cables);
        cable.shape(" # ", "#R#", " # ");
        cable.setIngredient('#', Material.IRON_INGOT);
        cable.setIngredient('R', Material.REDSTONE);
        plugin.getServer().addRecipe(cable);

        // Terminal de bloco e wireless: núcleo exato no centro
        ShapedRecipe terminal = new ShapedRecipe(new NamespacedKey(plugin, "storage_terminal_block"),
                StorageNetworkBlock.getStack(StorageNetworkBlock.NodeType.TERMINAL));
        terminal.shape("#G#", "#&#", "###");
        terminal.setIngredient('#', Material.IRON_INGOT);
        terminal.setIngredient('G', Material.GLASS);
        terminal.setIngredient('&', new RecipeChoice.ExactChoice(StorageCore.getStack()));
        plugin.getServer().addRecipe(terminal);

        ShapedRecipe wireless = new ShapedRecipe(new NamespacedKey(plugin, "storage_wireless_block"),
                StorageNetworkBlock.getStack(StorageNetworkBlock.NodeType.WIRELESS));
        wireless.shape("#E#", "#&#", "###");
        wireless.setIngredient('#', Material.IRON_INGOT);
        wireless.setIngredient('E', Material.ENDER_PEARL);
        wireless.setIngredient('&', new RecipeChoice.ExactChoice(StorageCore.getStack()));
        plugin.getServer().addRecipe(wireless);

        // Upgrades: cada tier consome o anterior
        ShapedRecipe t1 = new ShapedRecipe(new NamespacedKey(plugin, "wireless_upgrade_1"), WirelessUpgrade.getStack(1));
        t1.shape("RGR", "GEG", "RGR");
        t1.setIngredient('R', Material.REDSTONE);
        t1.setIngredient('G', Material.GOLD_INGOT);
        t1.setIngredient('E', Material.ENDER_PEARL);
        plugin.getServer().addRecipe(t1);

        ShapedRecipe t2 = new ShapedRecipe(new NamespacedKey(plugin, "wireless_upgrade_2"), WirelessUpgrade.getStack(2));
        t2.shape("DPD", "PUP", "DPD");
        t2.setIngredient('D', Material.DIAMOND);
        t2.setIngredient('P', Material.ENDER_PEARL);
        t2.setIngredient('U', new RecipeChoice.ExactChoice(WirelessUpgrade.getStack(1)));
        plugin.getServer().addRecipe(t2);

        ShapedRecipe t3 = new ShapedRecipe(new NamespacedKey(plugin, "wireless_upgrade_3"), WirelessUpgrade.getStack(3));
        t3.shape("BEB", "EUE", "BEB");
        t3.setIngredient('B', Material.DIAMOND_BLOCK);
        t3.setIngredient('E', Material.ENDER_EYE);
        t3.setIngredient('U', new RecipeChoice.ExactChoice(WirelessUpgrade.getStack(2)));
        plugin.getServer().addRecipe(t3);

        ShapedRecipe t4 = new ShapedRecipe(new NamespacedKey(plugin, "wireless_upgrade_4"), WirelessUpgrade.getStack(4));
        t4.shape("NEN", "EUE", "NEN");
        t4.setIngredient('N', Material.NETHERITE_INGOT);
        t4.setIngredient('E', Material.ENDER_EYE);
        t4.setIngredient('U', new RecipeChoice.ExactChoice(WirelessUpgrade.getStack(3)));
        plugin.getServer().addRecipe(t4);
    }
}
