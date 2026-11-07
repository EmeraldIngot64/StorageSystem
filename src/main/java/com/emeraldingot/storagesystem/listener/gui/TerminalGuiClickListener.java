package com.emeraldingot.storagesystem.listener.gui;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.gui.GuiButton;
import com.emeraldingot.storagesystem.gui.StorageSystemHolder;
import com.emeraldingot.storagesystem.gui.terminal.StorageSystemGui;
import com.emeraldingot.storagesystem.gui.terminal.pages.TerminalItemsPage;
import com.emeraldingot.storagesystem.gui.util.InventoryActionUtil;
import com.emeraldingot.storagesystem.impl.DatabaseManager;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.item.StorageCell;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashMap;
import java.util.UUID;

public class TerminalGuiClickListener implements Listener {


    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();

        if (!(holder instanceof StorageSystemHolder storageSystemHolder)) {
            return;
        }

        // A tela de craft tem o próprio listener
        if (holder instanceof com.emeraldingot.storagesystem.gui.CraftHolder) {
            return;
        }

        StorageCellData storageCellData = storageSystemHolder.getStorageCellData();

        if (event.getClickedInventory() == event.getView().getTopInventory()) {

            GuiButton button = StorageSystemGui.getButton((Player) event.getWhoClicked(), event.getCurrentItem());

            if (button != null) {
                // Cancela antes de agir, para o item não ir pro cursor
                event.setCancelled(true);

                // This setup ensures that you cannot right-click regular buttons
                // Left-click button
                if (event.isLeftClick()) {
                    playSound(event);
                    button.click(event);
                }
                return;
            }

            if (event.getCursor() == null && event.getCurrentItem() == null) {
                event.setCancelled(true);
                return;
            }


            for (int slot : TerminalItemsPage.NAVIGATION_BAR) {
                if (slot == event.getSlot()) {
                    event.setCancelled(true);
                    return;
                }
            }

            if (InventoryActionUtil.isSwapAction(event.getAction())) {
                event.setCancelled(true);
                return;
            }

            if (event.getAction().equals(InventoryAction.COLLECT_TO_CURSOR)) {
                event.setCancelled(true);
            }


            // At this point whatever was clicked is an item


            // Single item type remove actions
            if (actionEquals(event, InventoryAction.PICKUP_SOME)) {
                event.setCancelled(true);
                return;
            }

            if (actionEquals(event, InventoryAction.PICKUP_ONE)) {
                ItemStack removedStack = event.getCursor().clone();
                removedStack.setAmount(1);
                storageCellData.remove(removedStack);
            }

            if (actionEquals(event, InventoryAction.PICKUP_HALF)) {
                ItemStack removedStack = event.getCurrentItem().clone();
                int amount = removedStack.getAmount();

                int newAmount = (int) Math.ceil(amount / 2d);

                removedStack.setAmount(newAmount);
                storageCellData.remove(removedStack);
            }

            if (actionEquals(event, InventoryAction.PICKUP_ALL)) {
                ItemStack removedStack = event.getCurrentItem();

                storageCellData.remove(removedStack);
            }


            // Single item type add actions
            if (actionEquals(event, InventoryAction.PLACE_SOME)) {
                event.setCancelled(true);
                return;
            }

            if (actionEquals(event, InventoryAction.PLACE_ONE)) {
                ItemStack addedStack = event.getCursor().clone();
                addedStack.setAmount(1);

                if (!storageCellData.canFit(addedStack)) {
                    event.setCancelled(true);
                    return;
                }

                storageCellData.add(addedStack);
            }

            if (actionEquals(event, InventoryAction.PLACE_ALL)) {
                ItemStack addedStack = event.getCursor();

                if (!storageCellData.canFit(addedStack)) {
                    event.setCancelled(true);
                    return;
                }
                storageCellData.add(addedStack);
            }

            // Other actions
            if (event.getAction().equals(InventoryAction.MOVE_TO_OTHER_INVENTORY)) {

                ItemStack removedStack = event.getCurrentItem();
                storageCellData.remove(removedStack);
            }

            if (InventoryActionUtil.isDropAction(event.getAction())) {
                event.setCancelled(true);
                return;
            }


        }

        if (event.getClickedInventory() == event.getView().getBottomInventory()) {


            if (event.getAction().equals(InventoryAction.COLLECT_TO_CURSOR)) {
                event.setCancelled(true);
            }


            if (event.getAction().equals(InventoryAction.MOVE_TO_OTHER_INVENTORY)) {

                ItemStack addedStack = event.getCurrentItem().clone();

                if (!storageCellData.canFit(addedStack)) {
                    event.setCancelled(true);
                    return;
                }

                boolean refreshPage = false;

                // If the inventory is full, a new page needs to be added
                // The item also needs to be manually removed from the client since it has nowhere to go
                if (event.getView().getTopInventory().firstEmpty() == -1) {
                    refreshPage = true;
                    event.getWhoClicked().getInventory().setItem(event.getSlot(), null);
                }

                storageCellData.add(addedStack);

                if (refreshPage) {
                    TerminalItemsPage terminalItemsPage = new TerminalItemsPage((Player) event.getWhoClicked(), storageCellData, storageSystemHolder.getPageNumber());
                    event.getWhoClicked().openInventory(terminalItemsPage.build());
                }

            }
        }

//        event.setCancelled(true);

    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {

        if (!(event.getView().getTopInventory().getHolder() instanceof StorageSystemHolder)) {
            return;
        }
        event.setCancelled(true);
    }

    private static void playSound(InventoryClickEvent event) {
        Player player = (Player) event.getWhoClicked();
        player.playSound(player.getLocation(), Sound.BLOCK_LEVER_CLICK, 1f, 1f);
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof StorageSystemHolder)) {
            return;
        }

        Player player = (Player) event.getPlayer();

        // Clear out the player's button map after they close the inventory
        Bukkit.getScheduler().runTaskLater(StorageSystem.getInstance(), () -> {
            if (!(player.getOpenInventory().getTopInventory().getHolder() instanceof StorageSystemHolder)) {
                StorageSystemGui.getButtonItems(player).clear();
            }

        }, 1L); // Delay 1 tick

    }

    private static boolean actionEquals(InventoryClickEvent event, InventoryAction action) {
        return event.getAction().equals(action);
    }

    public static int getScaledByteValue(ItemStack itemStack) {
        int maxStackSize = itemStack.getMaxStackSize();
        int bytesPerItem = 64 / maxStackSize;

        return itemStack.getAmount() * bytesPerItem;
    }

}
