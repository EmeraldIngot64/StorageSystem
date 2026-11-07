package com.emeraldingot.storagesystem.gui.wireless;

import com.emeraldingot.storagesystem.block.StorageNetworkBlock;
import com.emeraldingot.storagesystem.item.WirelessUpgrade;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Skull;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

public class WirelessGui {
    public static final int UPGRADE_SLOT = 4;
    public static final int INFO_SLOT = 0;

    public static void open(Player player, Location location) {
        Block block = location.getBlock();
        if (!(block.getState() instanceof Skull skull)) {
            return;
        }

        WirelessHolder holder = new WirelessHolder(location);
        Inventory inventory = Bukkit.createInventory(holder, 9, Language.WIRELESS_TITLE);
        holder.setInventory(inventory);

        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta paneMeta = pane.getItemMeta();
        paneMeta.setHideTooltip(true);
        pane.setItemMeta(paneMeta);
        for (int i = 0; i < 9; i++) {
            inventory.setItem(i, pane);
        }

        ItemStack upgrade = StorageNetworkBlock.getUpgrade(skull);
        inventory.setItem(UPGRADE_SLOT, upgrade);
        refreshInfo(inventory, upgrade);

        player.openInventory(inventory);
    }

    public static void refreshInfo(Inventory inventory, ItemStack upgrade) {
        int tier = WirelessUpgrade.getTier(upgrade);
        ItemStack info = new ItemStack(Material.PAPER);
        ItemMeta meta = info.getItemMeta();
        meta.setItemName(ChatColor.YELLOW + "Wireless range");
        if (tier == 0) {
            meta.setLore(List.of(ChatColor.GRAY + "No upgrade installed",
                    ChatColor.GRAY + "Insert an upgrade in the middle slot"));
        } else {
            meta.setLore(List.of(ChatColor.GRAY + "Tier: " + ChatColor.AQUA + tier,
                    ChatColor.GRAY + "Range: " + ChatColor.AQUA + WirelessUpgrade.describeRange(tier)));
        }
        info.setItemMeta(meta);
        inventory.setItem(INFO_SLOT, info);
    }

    // Grava o upgrade do slot no bloco; devolve false se o bloco não existe mais
    public static boolean save(WirelessHolder holder, Inventory inventory) {
        Block block = holder.getLocation().getBlock();
        if (StorageNetworkBlock.getType(block) != StorageNetworkBlock.NodeType.WIRELESS) {
            return false;
        }
        ItemStack upgrade = inventory.getItem(UPGRADE_SLOT);
        StorageNetworkBlock.setUpgrade(block, upgrade);
        refreshInfo(inventory, upgrade);
        return true;
    }
}
