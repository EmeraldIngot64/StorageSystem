package com.emeraldingot.storagesystem.gui.terminal.pages;

import com.emeraldingot.storagesystem.gui.CraftHolder;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.impl.StorageCellType;
import com.emeraldingot.storagesystem.item.StorageCell;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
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

// Grade 3x3 que cria itens usando os ingredientes do inventário do jogador e, se a opção estiver ligada,
// os que faltarem saem do sistema
public class TerminalCraftPage extends AbstractTerminalPage {
    public static final int[] GRID = {10, 11, 12, 19, 20, 21, 28, 29, 30};
    public static final int RESULT_SLOT = 24;
    public static final int BACK_SLOT = 40;
    public static final int CLEAR_SLOT = 38;
    public static final int SYSTEM_SLOT = 42;
    public static final int RECIPES_SLOT = 36;

    public TerminalCraftPage(Player player, StorageCellData storageCellData) {
        super(player, storageCellData);
    }

    @Override
    public Inventory build() {
        CraftHolder holder = new CraftHolder(storageCellData);
        Inventory inventory = Bukkit.createInventory(holder, 45, Language.CRAFT_TITLE);
        holder.setInventory(inventory);
        holder.setPlayer(player);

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
        if (com.emeraldingot.storagesystem.impl.RecipeBrowserLink.isAvailable()) {
            inventory.setItem(RECIPES_SLOT, named(Material.BOOK, Language.CRAFT_RECIPES));
        }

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

    // Botão que liga/desliga o uso dos recursos do sistema
    private static ItemStack systemToggleItem(boolean enabled) {
        ItemStack item = new ItemStack(enabled ? Material.LIME_DYE : Material.GRAY_DYE);
        ItemMeta meta = item.getItemMeta();
        meta.setItemName(ChatColor.AQUA + "Use system resources: " + (enabled ? ChatColor.GREEN + "ON" : ChatColor.RED + "OFF"));
        meta.setLore(List.of(
                ChatColor.GRAY + "Ingredients are taken from your inventory first.",
                ChatColor.GRAY + (enabled ? "Missing ones come from the system." : "Missing ones are NOT taken from the system."),
                "",
                ChatColor.GRAY + "Click to change"));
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
        inventory.setItem(SYSTEM_SLOT, systemToggleItem(holder.isUseSystem()));

        Recipe recipe = Bukkit.getCraftingRecipe(copy(ghosts), holder.getStorageCellData().getControllerLocation().getWorld());
        if (recipe == null) {
            inventory.setItem(RESULT_SLOT, null);
            return;
        }

        ItemStack result = recipe.getResult().clone();
        ItemMeta meta = result.getItemMeta();
        List<String> lore = meta.hasLore() ? new ArrayList<>(meta.getLore()) : new ArrayList<>();

        if (isUpgradeCell(result)) {
            String problem = upgradeProblem(holder, result);
            lore.add(problem == null ? Language.CRAFT_READY : problem);
        } else {
            lore.add(plan(holder) != null ? Language.CRAFT_READY : Language.CRAFT_MISSING);
        }
        meta.setLore(lore);
        result.setItemMeta(meta);
        inventory.setItem(RESULT_SLOT, result);
    }

    public static final int CENTER = 4;

    private static StorageCellType cellType(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        String type = item.getItemMeta().getPersistentDataContainer().get(StorageCell.CELL_TYPE_KEY, PersistentDataType.STRING);
        try {
            return type == null ? null : StorageCellType.valueOf(type);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static StorageCellType previousOf(StorageCellType type) {
        return type == null || type.ordinal() == 0 ? null : StorageCellType.values()[type.ordinal() - 1];
    }

    // Células 4K-256K: a célula anterior (com os dados) sai do inventário e passa o conteúdo para a nova
    private static boolean isUpgradeCell(ItemStack result) {
        return isCell(result) && previousOf(cellType(result)) != null;
    }

    // Slot do inventário com uma célula do tipo pedido (migra células antigas, só com lore, para o formato novo)
    private static int findCellSlot(Player player, StorageCellType type) {
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (item != null && StorageCell.isStorageCell(item) && cellType(item) == type) {
                return slot;
            }
        }
        return -1;
    }

    // null se o upgrade pode ser feito; senão a mensagem do que falta
    private static String upgradeProblem(CraftHolder holder, ItemStack result) {
        StorageCellType previous = previousOf(cellType(result));
        if (cellType(holder.getGhosts()[CENTER]) != previous) {
            return Language.CRAFT_CELL_CENTER;
        }
        if (findCellSlot(holder.getPlayer(), previous) < 0) {
            return Language.CRAFT_CELL_MISSING;
        }
        if (plan(holder, true) == null) {
            return holder.isUseSystem() ? Language.CRAFT_MISSING : Language.CRAFT_MISSING_INVENTORY;
        }
        return null;
    }

    // Upgrade de célula: consome a célula anterior do inventário e entrega a nova com o mesmo UUID e bytes usados
    private static boolean craftUpgrade(Player player, CraftHolder holder, ItemStack result) {
        String problem = upgradeProblem(holder, result);
        if (problem != null) {
            player.sendMessage(problem);
            return false;
        }
        StorageCellType previous = previousOf(cellType(result));
        int slot = findCellSlot(player, previous);
        ItemStack oldCell = player.getInventory().getItem(slot);
        Plan plan = plan(holder, true);

        ItemStack migrated = cellType(result).getCell().getStack(StorageCell.getBytesUsed(oldCell), StorageCell.getUuid(oldCell));
        com.emeraldingot.storagesystem.item.CellSettings.copy(oldCell, migrated);

        for (ItemStack template : plan.fromInventory()) {
            removeFromInventory(player, template);
        }
        for (ItemStack template : plan.fromSystem()) {
            holder.getStorageCellData().remove(template);
        }
        // O slot pode ter mudado de conteúdo ao tirar ingredientes iguais; confere antes de consumir
        ItemStack now = player.getInventory().getItem(slot);
        if (now != null && StorageCell.isStorageCell(now) && cellType(now) == previous) {
            player.getInventory().setItem(slot, null);
        } else {
            int again = findCellSlot(player, previous);
            if (again >= 0) {
                player.getInventory().setItem(again, null);
            }
        }
        give(player, migrated);
        return true;
    }

    private static ItemStack[] copy(ItemStack[] ghosts) {
        ItemStack[] copy = new ItemStack[ghosts.length];
        for (int i = 0; i < ghosts.length; i++) {
            copy[i] = ghosts[i] == null ? null : ghosts[i].clone();
        }
        return copy;
    }

    // De onde vem cada ingrediente de um craft: inventário do jogador primeiro, depois o sistema
    public record Plan(List<ItemStack> fromInventory, List<ItemStack> fromSystem) {}

    // null se faltar algum ingrediente (ou se faltar no inventário e o uso do sistema estiver desligado)
    public static Plan plan(CraftHolder holder) {
        return plan(holder, false);
    }

    // skipCenter: ignora o centro da grade (a célula anterior de um upgrade, que sai do inventário do jogador)
    public static Plan plan(CraftHolder holder, boolean skipCenter) {
        Player player = holder.getPlayer();
        StorageCellData data = holder.getStorageCellData();

        List<ItemStack> needs = new ArrayList<>();
        ItemStack[] allGhosts = holder.getGhosts();
        for (int g = 0; g < allGhosts.length; g++) {
            ItemStack ghost = allGhosts[g];
            if (ghost == null || ghost.getType().isAir() || (skipCenter && g == CENTER)) {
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
        if (needs.isEmpty()) {
            return null;
        }

        List<ItemStack> stored = holder.isUseSystem() ? data.getItems() : List.of();
        List<ItemStack> fromInventory = new ArrayList<>();
        List<ItemStack> fromSystem = new ArrayList<>();

        for (ItemStack need : needs) {
            int inInventory = 0;
            for (ItemStack item : player.getInventory().getStorageContents()) {
                if (item != null && item.isSimilar(need)) {
                    inInventory += item.getAmount();
                }
            }

            int fromPlayer = Math.min(inInventory, need.getAmount());
            if (fromPlayer > 0) {
                ItemStack part = need.clone();
                part.setAmount(fromPlayer);
                fromInventory.add(part);
            }

            int missing = need.getAmount() - fromPlayer;
            if (missing <= 0) {
                continue;
            }

            ItemStack match = null;
            for (ItemStack item : stored) {
                if (item.isSimilar(need)) {
                    match = item;
                    break;
                }
            }
            if (match == null || match.getAmount() < missing) {
                return null;
            }
            ItemStack template = match.clone();
            template.setAmount(missing);
            fromSystem.add(template);
        }
        return new Plan(fromInventory, fromSystem);
    }

    // Tira do inventário do jogador a quantidade indicada de itens iguais ao modelo
    private static void removeFromInventory(Player player, ItemStack template) {
        int remaining = template.getAmount();
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int slot = 0; slot < contents.length && remaining > 0; slot++) {
            ItemStack item = contents[slot];
            if (item == null || !item.isSimilar(template)) {
                continue;
            }
            int take = Math.min(item.getAmount(), remaining);
            remaining -= take;
            if (item.getAmount() == take) {
                player.getInventory().setItem(slot, null);
            } else {
                item.setAmount(item.getAmount() - take);
                player.getInventory().setItem(slot, item);
            }
        }
    }

    // Faz um craft: tira os ingredientes (inventário primeiro, depois sistema) e entrega o resultado ao jogador
    public static boolean craftOnce(Player player, CraftHolder holder) {
        StorageCellData data = holder.getStorageCellData();
        ItemStack[] ghosts = holder.getGhosts();

        Recipe matched = Bukkit.getCraftingRecipe(copy(ghosts), player.getWorld());
        if (matched != null && isUpgradeCell(matched.getResult())) {
            return craftUpgrade(player, holder, matched.getResult());
        }

        Plan plan = plan(holder);
        if (plan == null) {
            player.sendMessage(holder.isUseSystem() ? Language.CRAFT_MISSING : Language.CRAFT_MISSING_INVENTORY);
            return false;
        }

        ItemCraftResult craft = null;
        ItemStack result = null;
        try {
            craft = Bukkit.craftItemResult(copy(ghosts), player.getWorld(), player);
            result = craft.getResult();
        } catch (Exception e) {
            com.emeraldingot.storagesystem.StorageSystem.getInstance().getLogger().log(java.util.logging.Level.WARNING, "craftItemResult failed, using recipe result", e);
        }

        // Se a API de craft falhar, usa o resultado da receita (sem sobras como baldes vazios)
        if (result == null || result.getType().isAir()) {
            Recipe recipe = Bukkit.getCraftingRecipe(copy(ghosts), player.getWorld());
            result = recipe == null ? null : recipe.getResult().clone();
            craft = null;
        }
        if (result == null || result.getType().isAir()) {
            player.sendMessage(Language.CRAFT_NO_RECIPE);
            return false;
        }

        for (ItemStack template : plan.fromInventory()) {
            removeFromInventory(player, template);
        }
        for (ItemStack template : plan.fromSystem()) {
            data.remove(template);
        }

        give(player, result);
        if (craft != null) {
            for (ItemStack remainder : craft.getResultingMatrix()) {
                if (remainder != null && !remainder.getType().isAir()) {
                    give(player, remainder);
                }
            }
            for (ItemStack overflow : craft.getOverflowItems()) {
                give(player, overflow);
            }
        }
        return true;
    }

    private static void give(Player player, ItemStack item) {
        player.getInventory().addItem(item).values()
                .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
    }
}
