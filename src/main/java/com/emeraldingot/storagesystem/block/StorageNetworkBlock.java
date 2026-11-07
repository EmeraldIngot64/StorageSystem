package com.emeraldingot.storagesystem.block;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.util.SkullUtil;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.Skull;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import com.emeraldingot.storagesystem.util.Base64Util;
import java.util.List;

// Blocos da rede: cabo, terminal de bloco e wireless access point. São cabeças marcadas por PDC
public class StorageNetworkBlock {

    public enum NodeType {
        CABLE("cable", "Storage Cable", "Connects devices to the controller",
                "http://textures.minecraft.net/texture/92f704b3b33e90c696a4ac825f2813485c00c9d7ee5a0b4e857b85d9886b7897"),
        TERMINAL("terminal", "Storage Terminal (Block)", "Access with crafting grid",
                "http://textures.minecraft.net/texture/e5c0358fb64eaac6db69a857f8987b5197fcea72609c060a8628da92266fd592"),
        WIRELESS("wireless", "Wireless Access Point", "Insert an upgrade to extend the wireless range",
                "http://textures.minecraft.net/texture/b7c81d15068854baafd67760f6fea9d8fb4b0a3b79e347c5159179591b85c4e7");

        public final String id;
        public final String name;
        public final String description;
        private final String defaultTexture;

        NodeType(String id, String name, String description, String defaultTexture) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.defaultTexture = defaultTexture;
        }

        public String texture() {
            return StorageSystem.getInstance().getConfig().getString("textures." + id, defaultTexture);
        }

        static NodeType fromId(String id) {
            for (NodeType type : values()) {
                if (type.id.equals(id)) {
                    return type;
                }
            }
            return null;
        }
    }

    public static final NamespacedKey NODE_KEY = new NamespacedKey(StorageSystem.getInstance(), "network_node");
    private static final NamespacedKey UPGRADE_ITEM_KEY = new NamespacedKey(StorageSystem.getInstance(), "wireless_upgrade_item");

    public static ItemStack getStack(NodeType type) {
        ItemStack item;
        try {
            item = SkullUtil.createPlayerHead(type.texture());
        } catch (Exception e) {
            item = new ItemStack(Material.PLAYER_HEAD);
        }
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(ChatColor.YELLOW + type.name);
        meta.setLore(List.of(ChatColor.GRAY + type.description, ChatColor.DARK_GRAY + "StorageSystem Network"));
        meta.getPersistentDataContainer().set(NODE_KEY, PersistentDataType.STRING, type.id);
        item.setItemMeta(meta);
        return item;
    }

    public static NodeType getType(ItemStack item) {
        if (item == null || item.getType() != Material.PLAYER_HEAD || !item.hasItemMeta()) {
            return null;
        }
        String id = item.getItemMeta().getPersistentDataContainer().get(NODE_KEY, PersistentDataType.STRING);
        return id == null ? null : NodeType.fromId(id);
    }

    public static boolean isHead(Block block) {
        return block.getType() == Material.PLAYER_HEAD || block.getType() == Material.PLAYER_WALL_HEAD;
    }

    public static NodeType getType(Block block) {
        if (!isHead(block) || !(block.getState() instanceof Skull skull)) {
            return null;
        }
        String id = skull.getPersistentDataContainer().get(NODE_KEY, PersistentDataType.STRING);
        return id == null ? null : NodeType.fromId(id);
    }

    public static NodeType getType(Skull skull) {
        String id = skull.getPersistentDataContainer().get(NODE_KEY, PersistentDataType.STRING);
        return id == null ? null : NodeType.fromId(id);
    }

    public static void init(Block block, NodeType type) {
        Skull skull = (Skull) block.getState();
        skull.getPersistentDataContainer().set(NODE_KEY, PersistentDataType.STRING, type.id);
        skull.update();
    }

    // ---- Upgrade guardado no wireless ----
    public static ItemStack getUpgrade(Skull skull) {
        String data = skull.getPersistentDataContainer().get(UPGRADE_ITEM_KEY, PersistentDataType.STRING);
        if (data == null) {
            return null;
        }
        try {
            return (ItemStack) Base64Util.fromBase64(data);
        } catch (Exception e) {
            return null;
        }
    }

    public static void setUpgrade(Block block, ItemStack upgrade) {
        if (!(block.getState() instanceof Skull skull)) {
            return;
        }
        if (upgrade == null || upgrade.getType().isAir()) {
            skull.getPersistentDataContainer().remove(UPGRADE_ITEM_KEY);
        } else {
            skull.getPersistentDataContainer().set(UPGRADE_ITEM_KEY, PersistentDataType.STRING,
                    Base64Util.toBase64(upgrade));
        }
        skull.update();
    }
}
