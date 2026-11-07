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

        event.setCancelled(true);
        ItemStack[] ghosts = holder.getGhosts();

        // Shift-click num item do inventário coloca um fantasma na primeira casa livre da grade
        if (event.getClickedInventory() != top) {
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
        } else if (slot == TerminalCraftPage.CLEAR_SLOT) {
            java.util.Arrays.fill(ghosts, null);
            TerminalCraftPage.refresh(holder);
        } else if (slot == TerminalCraftPage.BACK_SLOT) {
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () ->
                    player.openInventory(new TerminalItemsPage(player, holder.getStorageCellData(), 0).build()));
        }
    }
}
