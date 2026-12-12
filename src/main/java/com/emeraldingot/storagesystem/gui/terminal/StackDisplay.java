package com.emeraldingot.storagesystem.gui.terminal;

import com.emeraldingot.storagesystem.StorageSystem;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Um slot por tipo de item: junta todas as variações (nome, encantamentos, NBT) do mesmo material.
// O item mostrado é a variação mais numerosa, com o total no lore.
public final class StackDisplay {
    private StackDisplay() {}

    private static NamespacedKey totalKey() {
        return new NamespacedKey(StorageSystem.getInstance(), "display_total");
    }

    private static NamespacedKey variantKey() {
        return new NamespacedKey(StorageSystem.getInstance(), "display_variant_count");
    }

    private static NamespacedKey variantsKey() {
        return new NamespacedKey(StorageSystem.getInstance(), "display_variants");
    }

    private static NamespacedKey extraKey() {
        return new NamespacedKey(StorageSystem.getInstance(), "display_extra_lines");
    }

    // Agrupa os itens (já somados por material+meta) em um item de exibição por material
    public static List<ItemStack> group(List<ItemStack> items, org.bukkit.entity.Player player) {
        Map<Material, List<ItemStack>> byType = new LinkedHashMap<>();
        for (ItemStack item : items) {
            byType.computeIfAbsent(item.getType(), k -> new ArrayList<>()).add(item);
        }

        record Entry(ItemStack main, int total, int variants) {}
        List<Entry> entries = new ArrayList<>();
        for (List<ItemStack> variants : byType.values()) {
            ItemStack main = variants.get(0);
            int total = 0;
            for (ItemStack variant : variants) {
                total += variant.getAmount();
                if (variant.getAmount() > main.getAmount()) {
                    main = variant;
                }
            }
            entries.add(new Entry(main, total, variants.size()));
        }

        java.util.Comparator<Entry> byName = java.util.Comparator.comparing(e -> e.main().getType().name());
        switch (SortMode.get(player)) {
            case QUANTITY_DESC -> entries.sort(java.util.Comparator.comparingInt(Entry::total).reversed().thenComparing(byName));
            case QUANTITY_ASC -> entries.sort(java.util.Comparator.comparingInt(Entry::total).thenComparing(byName));
            case NAME -> entries.sort(byName);
        }

        List<ItemStack> result = new ArrayList<>();
        for (Entry entry : entries) {
            result.add(toDisplay(entry.main(), entry.total(), entry.variants()));
        }
        return result;
    }

    public static ItemStack toDisplay(ItemStack main, int total, int variants) {
        ItemStack display = main.clone();
        int variantCount = main.getAmount();
        display.setAmount(Math.max(1, Math.min(variantCount, display.getMaxStackSize())));

        ItemMeta meta = display.getItemMeta();
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();
        int before = lore.size();
        lore.add("");
        lore.add(ChatColor.GRAY + "Total: " + ChatColor.WHITE + String.format("%,d", total));
        if (variants > 1) {
            lore.add(ChatColor.GRAY + "Variants: " + ChatColor.WHITE + variants);
        }
        meta.setLore(lore);

        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(totalKey(), PersistentDataType.INTEGER, total);
        pdc.set(variantKey(), PersistentDataType.INTEGER, variantCount);
        pdc.set(variantsKey(), PersistentDataType.INTEGER, variants);
        pdc.set(extraKey(), PersistentDataType.INTEGER, lore.size() - before);
        display.setItemMeta(meta);
        return display;
    }

    // Variação mais numerosa de um material nos itens guardados (a mesma que group() mostra)
    public static ItemStack mainVariant(List<ItemStack> stored, Material type) {
        ItemStack main = null;
        for (ItemStack item : stored) {
            if (item.getType() == type && (main == null || item.getAmount() > main.getAmount())) {
                main = item;
            }
        }
        return main;
    }

    public static boolean isDisplay(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(extraKey(), PersistentDataType.INTEGER);
    }

    // Quantas variações (nome, encantamentos...) o item mostrado reúne
    public static int variants(ItemStack display) {
        if (display == null || !display.hasItemMeta()) {
            return 1;
        }
        Integer count = display.getItemMeta().getPersistentDataContainer().get(variantsKey(), PersistentDataType.INTEGER);
        return count == null ? 1 : count;
    }

    // Quantidade da variação mostrada (o que dá para retirar de uma vez dessa variação)
    public static int variantCount(ItemStack display) {
        Integer count = display.getItemMeta().getPersistentDataContainer().get(variantKey(), PersistentDataType.INTEGER);
        return count == null ? display.getAmount() : count;
    }

    // Item exatamente como está guardado (sem o lore e as marcas de exibição), com quantidade 1
    public static ItemStack original(ItemStack display) {
        ItemStack item = display.clone();
        item.setAmount(1);
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        Integer extra = pdc.get(extraKey(), PersistentDataType.INTEGER);

        if (extra != null && meta.hasLore()) {
            List<String> lore = new ArrayList<>(meta.getLore());
            int keep = Math.max(0, lore.size() - extra);
            lore = new ArrayList<>(lore.subList(0, keep));
            meta.setLore(lore.isEmpty() ? null : lore);
        }
        pdc.remove(totalKey());
        pdc.remove(variantKey());
        pdc.remove(variantsKey());
        pdc.remove(extraKey());
        item.setItemMeta(meta);
        return item;
    }
}
