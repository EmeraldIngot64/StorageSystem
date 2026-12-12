package com.emeraldingot.storagesystem.crafting;

import com.emeraldingot.storagesystem.impl.StorageCellData;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

// Executa um pedido de craft e conta o resultado ao jogador; usado pelo comando e pela tela do terminal
public final class AutoCraftService {
    public static final int MAX_AMOUNT = 100_000;

    private AutoCraftService() {}

    public static String pretty(Material material) {
        return material.name().toLowerCase().replace('_', ' ');
    }

    public static boolean run(Player player, StorageCellData data, List<PatternRecipe> recipes, Material material, int amount) {
        if (recipes.isEmpty()) {
            player.sendMessage(ChatColor.RED + "No crafting patterns in this network. Encode one in the terminal (Pattern Encoder button) and put it in a drive.");
            return false;
        }
        AutoCraft.Result result = AutoCraft.run(data, recipes, material, amount);
        CraftPlan plan = result.plan();
        if (!result.success()) {
            player.sendMessage(ChatColor.RED + plan.reason());
            plan.missing().forEach((name, missing) -> player.sendMessage(ChatColor.GRAY + " - missing "
                    + ChatColor.WHITE + missing + "x " + name.toLowerCase().replace('_', ' ')));
            return false;
        }

        player.sendMessage(ChatColor.GREEN + "Crafted " + amount + "x " + pretty(material)
                + ChatColor.GRAY + " in " + plan.crafts() + " crafting step(s).");
        for (ItemStack item : result.overflow()) {
            player.getInventory().addItem(item).values().forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
        }
        if (!result.overflow().isEmpty()) {
            player.sendMessage(ChatColor.YELLOW + "The storage is full: some of the result was given to you.");
        }
        return true;
    }
}
