package com.emeraldingot.storagesystem.block;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.langauge.Language;
import com.emeraldingot.storagesystem.util.Base64Util;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Dropper;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

// Bus de import/export: Dropper marcado por PDC; a frente dele aponta para o inventário alvo
public class StorageBusBlock {

    public enum BusType {
        IMPORT, EXPORT, STORAGE;

        public String getItemName() {
            return switch (this) {
                case IMPORT -> Language.STORAGE_IMPORT_BUS_ITEM;
                case EXPORT -> Language.STORAGE_EXPORT_BUS_ITEM;
                case STORAGE -> Language.STORAGE_STORAGE_BUS_ITEM;
            };
        }
    }

    // Filtro lido do bloco; vazio + lista de permitidos: import aceita tudo, export não tira nada
    public record BusFilter(BusType type, List<ItemStack> items, boolean blacklist) {
        public boolean allows(ItemStack itemStack) {
            boolean listed = items.stream().anyMatch(filterItem -> matches(filterItem, itemStack));
            if (blacklist) {
                return !listed;
            }
            if (items.isEmpty()) {
                // Import aceita tudo; o bus de armazenamento sem filtro expõe tudo do inventário
                return type == BusType.IMPORT || type == BusType.STORAGE;
            }
            return listed;
        }

        // Item de filtro sem meta compara só o material; com meta compara o item todo
        private static boolean matches(ItemStack filterItem, ItemStack itemStack) {
            if (!filterItem.hasItemMeta()) {
                return filterItem.getType() == itemStack.getType();
            }
            return filterItem.isSimilar(itemStack);
        }
    }

    public static final NamespacedKey BUS_KEY = new NamespacedKey(StorageSystem.getInstance(), "storage_bus");
    private static final NamespacedKey FILTER_KEY = new NamespacedKey(StorageSystem.getInstance(), "bus_filter");
    private static final NamespacedKey BLACKLIST_KEY = new NamespacedKey(StorageSystem.getInstance(), "bus_blacklist");

    public static ItemStack getStack(BusType type) {
        ItemStack bus = new ItemStack(Material.DROPPER);
        ItemMeta itemMeta = bus.getItemMeta();
        itemMeta.setItemName(type.getItemName());
        itemMeta.setDisplayName(type.getItemName());
        ArrayList<String> lore = new ArrayList<>();
        lore.add(Language.STORAGE_SYSTEM_LORE_TAG);
        itemMeta.setLore(lore);
        itemMeta.getPersistentDataContainer().set(BUS_KEY, PersistentDataType.STRING, type.name());
        bus.setItemMeta(itemMeta);
        return bus;
    }

    public static BusType getType(ItemStack itemStack) {
        if (itemStack == null || itemStack.getType() != Material.DROPPER || !itemStack.hasItemMeta()) {
            return null;
        }
        return parseType(itemStack.getItemMeta().getPersistentDataContainer());
    }

    public static BusType getType(Dropper dropper) {
        return parseType(dropper.getPersistentDataContainer());
    }

    private static BusType parseType(PersistentDataContainer container) {
        String name = container.get(BUS_KEY, PersistentDataType.STRING);
        return name == null ? null : BusType.valueOf(name);
    }

    public static void initBlock(Dropper dropper, BusType type) {
        dropper.getPersistentDataContainer().set(BUS_KEY, PersistentDataType.STRING, type.name());
        dropper.update();
    }

    public static boolean isBlacklist(Dropper dropper) {
        return dropper.getPersistentDataContainer().getOrDefault(BLACKLIST_KEY, PersistentDataType.BYTE, (byte) 0) == 1;
    }

    public static void setBlacklist(Dropper dropper, boolean blacklist) {
        dropper.getPersistentDataContainer().set(BLACKLIST_KEY, PersistentDataType.BYTE, (byte) (blacklist ? 1 : 0));
        dropper.update();
    }

    public static List<ItemStack> getFilterItems(Dropper dropper) {
        List<ItemStack> items = new ArrayList<>();
        String data = dropper.getPersistentDataContainer().get(FILTER_KEY, PersistentDataType.STRING);
        if (data == null) {
            return items;
        }
        try {
            for (ItemStack itemStack : (ItemStack[]) Base64Util.fromBase64(data)) {
                if (itemStack != null) {
                    items.add(itemStack);
                }
            }
        } catch (Exception e) {
            StorageSystem.getInstance().getLogger().warning("Failed to read bus filter at " + dropper.getLocation());
        }
        return items;
    }

    public static void setFilterItems(Dropper dropper, List<ItemStack> items) {
        dropper.getPersistentDataContainer().set(FILTER_KEY, PersistentDataType.STRING, Base64Util.toBase64(items.toArray(new ItemStack[0])));
        dropper.update();
    }

    public static BusFilter getFilter(Dropper dropper) {
        return new BusFilter(getType(dropper), getFilterItems(dropper), isBlacklist(dropper));
    }
}
