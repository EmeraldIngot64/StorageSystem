package com.emeraldingot.storagesystem.item;

import com.emeraldingot.storagesystem.StorageSystem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

// Upgrade de alcance do Wireless Access Point. Tiers 1 a 4; o alcance vem do config (-1 = ilimitado, outras dimensões)
public class WirelessUpgrade {
    public static final NamespacedKey UPGRADE_KEY = new NamespacedKey(StorageSystem.getInstance(), "wireless_upgrade_tier");
    public static final int MAX_TIER = 4;

    private static final Material[] MATERIALS = {
            Material.AMETHYST_SHARD, Material.PRISMARINE_SHARD, Material.ECHO_SHARD, Material.NAUTILUS_SHELL};
    private static final int[] DEFAULT_RANGES = {32, 128, 256, -1};

    public static ItemStack getStack(int tier) {
        ItemStack item = new ItemStack(MATERIALS[tier - 1]);
        ItemMeta meta = item.getItemMeta();
        String name = ChatColor.AQUA + "Wireless Range Upgrade " + ChatColor.YELLOW + "T" + tier;
        meta.setItemName(name);
        meta.setDisplayName(name);
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Range: " + describeRange(tier));
        lore.add(ChatColor.DARK_GRAY + "StorageSystem Upgrade");
        meta.setLore(lore);
        meta.setMaxStackSize(1);
        meta.getPersistentDataContainer().set(UPGRADE_KEY, PersistentDataType.INTEGER, tier);
        item.setItemMeta(meta);
        return item;
    }

    // 0 se não for um upgrade
    public static int getTier(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) {
            return 0;
        }
        Integer tier = item.getItemMeta().getPersistentDataContainer().get(UPGRADE_KEY, PersistentDataType.INTEGER);
        return tier == null || tier < 1 || tier > MAX_TIER ? 0 : tier;
    }

    // Alcance em blocos; -1 = ilimitado
    public static int getRange(int tier) {
        if (tier < 1) {
            return 0;
        }
        return StorageSystem.getInstance().getConfig().getInt("wireless-range-t" + tier, DEFAULT_RANGES[tier - 1]);
    }

    public static String describeRange(int tier) {
        int range = getRange(tier);
        return range < 0 ? "unlimited (any dimension)" : range + " blocks";
    }
}
