package com.emeraldingot.storagesystem.gui.terminal.pages;

import com.emeraldingot.storagesystem.gui.CraftHolder;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.item.StorageCell;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemCraftResult;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

// Grade 3x3 que cria itens usando os ingredientes guardados no sistema
public class TerminalCraftPage extends AbstractTerminalPage {
    public static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
    public static final int RESULT_SLOT = 24;
    public static final int BACK_SLOT = 40;
    public static final int CLEAR_SLOT = 38;

    public TerminalCraftPage(Player player, StorageCellData storageCellData) {
        super(player, storageCellData);
    }

    @Override
    public Inventory build() {
        CraftHolder holder = new CraftHolder(storageCellData);
        Inventory inventory = Bukkit.createInventory(holder, 45, Language.CRAFT_TITLE);
        holder.setInventory(inventory);

        ItemStack pane = new ItemStack(Material.WHITE_STAINED_GLASS_PANE);
        ItemMeta paneMeta = pane.getItemMeta();
        paneMeta.setHideTooltip(true);
        pane.setItemMeta(paneMeta);
        for (int i = 0; i < 45; i++) {
            inventory.setItem(i, pane);
        }
        for (int slot : GRID) {
            inventory.setItem(slot, null);
        }
        inventory.setItem(RESULT_SLOT, null);
        inventory.setItem(BACK_SLOT, named(Material.ARROW, Language.BACK_BUTTON));
        inventory.setItem(CLEAR_SLOT, named(Material.BARRIER, Language.CRAFT_CLEAR));

        refresh(holder);
        return inventory;
    }

    private static ItemStack named(Material material, String name) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setItemName(name);
        item.setItemMeta(meta);
        return item;
    }

    public static boolean isCell(ItemStack item) {
        return item != null && item.hasItemMeta()
                && item.getItemMeta().getPersistentDataContainer().has(StorageCell.CELL_TYPE_KEY, PersistentDataType.STRING);
    }

    // Redesenha a grade e o resultado a partir dos itens fantasma
    public static void refresh(CraftHolder holder) {
        Inventory inventory = holder.getInventory();
        ItemStack[] ghosts = holder.getGhosts();
        for (int i = 0; i < GRID.length; i++) {
            inventory.setItem(GRID[i], ghosts[i]);
        }

        Recipe recipe = Bukkit.getCraftingRecipe(copy(ghosts), holder.getStorageCellData().getControllerLocation().getWorld());
        if (recipe == null) {
            inventory.setItem(RESULT_SLOT, null);
            return;
        }

        ItemStack result = recipe.getResult().clone();
        ItemMeta meta = result.getItemMeta();
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();

        if (isCell(result)) {
            result = named(Material.BARRIER, Language.CRAFT_NO_CELLS);
        } else {
            lore.add(needed(holder.getStorageCellData(), ghosts) != null ? Language.CRAFT_READY : Language.CRAFT_MISSING);
            meta.setLore(lore);
            result.setItemMeta(meta);
        }
        inventory.setItem(RESULT_SLOT, result);
    }

    private static ItemStack[] copy(ItemStack[] ghosts) {
        ItemStack[] copy = new ItemStack[ghosts.length];
        for (int i = 0; i < ghosts.length; i++) {
            copy[i] = ghosts[i] == null ? null : ghosts[i].clone();
        }
        return copy;
    }

    // Ingredientes pedidos pela grade (modelo do item guardado no sistema, com a quantidade necessária); null se algo falta
    public static List<ItemStack> needed(StorageCellData data, ItemStack[] ghosts) {
        List<ItemStack> needs = new ArrayList<>();
        for (ItemStack ghost : ghosts) {
            if (ghost == null || ghost.getType().isAir()) {
                continue;
            }
            boolean found = false;
            for (ItemStack need : needs) {
                if (need.isSimilar(ghost)) {
                    need.setAmount(need.getAmount() + 1);
                    found = true;
                    break;
                }
            }
            if (!found) {
                ItemStack need = ghost.clone();
                need.setAmount(1);
                needs.add(need);
            }
        }

        List<ItemStack> stored = data.getItems();
        List<ItemStack> templates = new ArrayList<>();
        for (ItemStack need : needs) {
            ItemStack match = null;
            for (ItemStack item : stored) {
                if (item.isSimilar(need)) {
                    match = item;
                    break;
                }
            }
            if (match == null || match.getAmount() < need.getAmount()) {
                return null;
            }
            ItemStack template = match.clone();
            template.setAmount(need.getAmount());
            templates.add(template);
        }
        return templates;
    }

    // Faz um craft: tira os ingredientes do sistema e entrega o resultado ao jogador
    public static boolean craftOnce(Player player, CraftHolder holder) {
        StorageCellData data = holder.getStorageCellData();
        ItemStack[] ghosts = holder.getGhosts();

        List<ItemStack> templates = needed(data, ghosts);
        if (templates == null || templates.isEmpty()) {
            return false;
        }

        ItemCraftResult craft = Bukkit.craftItemResult(copy(ghosts), player.getWorld(), player);
        ItemStack result = craft.getResult();
        if (result == null || result.getType().isAir() || isCell(result)) {
            return false;
        }

        for (ItemStack template : templates) {
            data.remove(template);
        }

        give(player, result);
        for (ItemStack remainder : craft.getResultingMatrix()) {
            if (remainder != null && !remainder.getType().isAir()) {
                give(player, remainder);
            }
        }
        for (ItemStack overflow : craft.getOverflowItems()) {
            give(player, overflow);
        }
        return true;
    }

    private static void give(Player player, ItemStack item) {
        player.getInventory().addItem(item).values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
    }
}
