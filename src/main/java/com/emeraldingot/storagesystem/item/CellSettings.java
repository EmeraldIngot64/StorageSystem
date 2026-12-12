package com.emeraldingot.storagesystem.item;

import com.emeraldingot.storagesystem.StorageSystem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Prioridade e filtro de uma célula, gravados no PDC do próprio item (nada no banco).
 * Célula sem essas chaves = prioridade 0 e sem filtro, ou seja, o comportamento de sempre.
 */
public final class CellSettings {
    public static final int MIN_PRIORITY = -1000;
    public static final int MAX_PRIORITY = 1000;
    private static final String PRIORITY_LORE = ChatColor.GRAY + "Priority: ";
    private static final String FILTER_LORE = ChatColor.GRAY + "Only stores: ";

    private CellSettings() {}

    private static NamespacedKey filterKey() {
        return new NamespacedKey(StorageSystem.getInstance(), "cell_filter");
    }

    private static NamespacedKey priorityKey() {
        return new NamespacedKey(StorageSystem.getInstance(), "cell_priority");
    }

    // ---- regras puras (testáveis sem servidor) ----

    // Filtro vazio aceita tudo
    public static boolean accepts(Set<String> filter, String materialName) {
        return filter.isEmpty() || filter.contains(materialName);
    }

    public static String encode(Set<String> filter) {
        return String.join(",", filter);
    }

    public static Set<String> decode(String raw) {
        Set<String> result = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) {
            return result;
        }
        for (String part : raw.split(",")) {
            String name = part.trim();
            if (!name.isEmpty()) {
                result.add(name);
            }
        }
        return result;
    }

    public static int clampPriority(int priority) {
        return Math.max(MIN_PRIORITY, Math.min(MAX_PRIORITY, priority));
    }

    // Maior prioridade primeiro; empates mantêm a ordem original
    public static <T> List<T> sortByPriority(List<T> items, java.util.function.ToIntFunction<T> priorityOf) {
        List<T> sorted = new ArrayList<>(items);
        sorted.sort((a, b) -> Integer.compare(priorityOf.applyAsInt(b), priorityOf.applyAsInt(a)));
        return sorted;
    }

    // ---- leitura e escrita no item ----

    public static Set<String> getFilter(ItemStack cell) {
        if (cell == null || !cell.hasItemMeta()) {
            return new LinkedHashSet<>();
        }
        return decode(cell.getItemMeta().getPersistentDataContainer().get(filterKey(), PersistentDataType.STRING));
    }

    public static int getPriority(ItemStack cell) {
        if (cell == null || !cell.hasItemMeta()) {
            return 0;
        }
        Integer value = cell.getItemMeta().getPersistentDataContainer().get(priorityKey(), PersistentDataType.INTEGER);
        return value == null ? 0 : value;
    }

    public static boolean accepts(ItemStack cell, Material material) {
        return accepts(getFilter(cell), material.toString());
    }

    public static void setFilter(ItemStack cell, Set<String> filter) {
        ItemMeta meta = cell.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        if (filter.isEmpty()) {
            pdc.remove(filterKey());
        } else {
            pdc.set(filterKey(), PersistentDataType.STRING, encode(filter));
        }
        cell.setItemMeta(meta);
        refreshLore(cell);
    }

    public static void setPriority(ItemStack cell, int priority) {
        ItemMeta meta = cell.getItemMeta();
        if (priority == 0) {
            meta.getPersistentDataContainer().remove(priorityKey());
        } else {
            meta.getPersistentDataContainer().set(priorityKey(), PersistentDataType.INTEGER, clampPriority(priority));
        }
        cell.setItemMeta(meta);
        refreshLore(cell);
    }

    // Passa filtro e prioridade da célula antiga para a nova (upgrade de tier)
    public static void copy(ItemStack from, ItemStack to) {
        Set<String> filter = getFilter(from);
        int priority = getPriority(from);
        if (filter.isEmpty() && priority == 0) {
            return;
        }
        ItemMeta meta = to.getItemMeta();
        if (!filter.isEmpty()) {
            meta.getPersistentDataContainer().set(filterKey(), PersistentDataType.STRING, encode(filter));
        }
        if (priority != 0) {
            meta.getPersistentDataContainer().set(priorityKey(), PersistentDataType.INTEGER, priority);
        }
        to.setItemMeta(meta);
        refreshLore(to);
    }

    // As linhas 0-2 do lore são das células (usadas na migração); prioridade e filtro vão depois delas
    private static void refreshLore(ItemStack cell) {
        ItemMeta meta = cell.getItemMeta();
        List<String> lore = meta.getLore() == null ? new ArrayList<>() : new ArrayList<>(meta.getLore());
        lore.removeIf(line -> line.startsWith(PRIORITY_LORE) || line.startsWith(FILTER_LORE));

        int priority = getPriority(cell);
        if (priority != 0) {
            lore.add(PRIORITY_LORE + ChatColor.WHITE + priority);
        }
        Set<String> filter = getFilter(cell);
        if (!filter.isEmpty()) {
            lore.add(FILTER_LORE + ChatColor.WHITE + String.join(", ", filter));
        }
        meta.setLore(lore);
        cell.setItemMeta(meta);
    }
}
