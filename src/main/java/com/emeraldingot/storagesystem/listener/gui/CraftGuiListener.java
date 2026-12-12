package com.emeraldingot.storagesystem.listener.gui;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.gui.CraftHolder;
import com.emeraldingot.storagesystem.gui.terminal.pages.TerminalCraftPage;
import com.emeraldingot.storagesystem.gui.terminal.pages.TerminalItemsPage;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class CraftGuiListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof CraftHolder holder) || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        ItemStack[] ghosts = holder.getGhosts();

        // Cliques no inventário do jogador funcionam normalmente (para pegar o item no cursor),
        // exceto os que mexeriam na tela de cima
        if (event.getClickedInventory() != top) {
            if (event.getAction() != InventoryAction.MOVE_TO_OTHER_INVENTORY
                    && event.getAction() != InventoryAction.COLLECT_TO_CURSOR) {
                // O inventário muda: atualiza o resultado no tick seguinte
                Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> TerminalCraftPage.refresh(holder));
                return;
            }
            event.setCancelled(true);
            // Shift-click num item do inventário coloca um fantasma na primeira casa livre da grade
            if (event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
                ItemStack current = event.getCurrentItem();
                if (current != null && !current.getType().isAir()) {
                    for (int i = 0; i < ghosts.length; i++) {
                        if (ghosts[i] == null) {
                            ghosts[i] = current.clone();
                            ghosts[i].setAmount(1);
                            TerminalCraftPage.refresh(holder);
                            break;
                        }
                    }
                }
            }
            return;
        }

        // Tudo na tela de cima é virtual: nada pode ser retirado (barreira, resultado, painéis...)
        event.setCancelled(true);

        int slot = event.getSlot();

        for (int i = 0; i < TerminalCraftPage.GRID.length; i++) {
            if (TerminalCraftPage.GRID[i] != slot) {
                continue;
            }
            ItemStack cursor = event.getCursor();
            if (cursor.getType().isAir()) {
                ghosts[i] = null;
            } else {
                ghosts[i] = cursor.clone();
                ghosts[i].setAmount(1);
            }
            TerminalCraftPage.refresh(holder);
            return;
        }

        if (slot == TerminalCraftPage.RESULT_SLOT) {
            int times = event.isShiftClick() ? 64 : 1;
            for (int i = 0; i < times; i++) {
                if (!TerminalCraftPage.craftOnce(player, holder)) {
                    break;
                }
            }
            TerminalCraftPage.refresh(holder);
        } else if (slot == TerminalCraftPage.SYSTEM_SLOT) {
            holder.setUseSystem(!holder.isUseSystem());
            TerminalCraftPage.refresh(holder);
        } else if (slot == TerminalCraftPage.RECIPES_SLOT && com.emeraldingot.storagesystem.impl.RecipeBrowserLink.isAvailable()) {
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () ->
                    com.emeraldingot.storagesystem.impl.RecipeBrowserLink.open(player, holder.getStorageCellData()));
        } else if (slot == TerminalCraftPage.CLEAR_SLOT) {
            java.util.Arrays.fill(ghosts, null);
            TerminalCraftPage.refresh(holder);
        } else if (slot == TerminalCraftPage.BACK_SLOT) {
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () ->
                    player.openInventory(new TerminalItemsPage(player, holder.getStorageCellData(), 0).build()));
        }
    }
}
