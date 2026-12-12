package com.emeraldingot.storagesystem.listener.gui;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.gui.GuiButton;
import com.emeraldingot.storagesystem.gui.StorageSystemHolder;
import com.emeraldingot.storagesystem.gui.terminal.StackDisplay;
import com.emeraldingot.storagesystem.gui.terminal.StorageSystemGui;
import com.emeraldingot.storagesystem.gui.terminal.pages.TerminalItemsPage;
import com.emeraldingot.storagesystem.gui.util.InventoryActionUtil;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Map;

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

        Player player = (Player) event.getWhoClicked();
        Inventory top = event.getView().getTopInventory();
        StorageCellData storageCellData = storageSystemHolder.getStorageCellData();

        // Nada aqui mexe no vanilla: tudo é feito à mão e a grade é redesenhada no fim
        boolean touchesTop = event.getClickedInventory() == top;

        // O servidor não enxerga Ctrl+clique; Q, Ctrl+Q ou o botão do meio abrem as variações do material
        if (touchesTop && storageSystemHolder.getVariantsOf() == null
                && (event.getClick() == org.bukkit.event.inventory.ClickType.DROP
                || event.getClick() == org.bukkit.event.inventory.ClickType.CONTROL_DROP
                || event.getClick() == org.bukkit.event.inventory.ClickType.MIDDLE)) {
            event.setCancelled(true);
            ItemStack shown = event.getCurrentItem();
            if (event.getSlot() < TerminalItemsPage.NAVIGATION_BAR[0] && StackDisplay.isDisplay(shown) && StackDisplay.variants(shown) > 1) {
                org.bukkit.Material material = shown.getType();
                com.emeraldingot.storagesystem.impl.SearchData origin = storageSystemHolder.getSearchData();
                playSound(event);
                Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> player.openInventory(
                        new com.emeraldingot.storagesystem.gui.terminal.pages.TerminalVariantsPage(
                                player, storageCellData, material, 0, origin, origin).build()));
            }
            return;
        }
        if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR
                || (touchesTop && (InventoryActionUtil.isSwapAction(event.getAction())
                || InventoryActionUtil.isDropAction(event.getAction())))) {
            event.setCancelled(true);
            return;
        }

        if (event.getClickedInventory() == top) {

            GuiButton button = StorageSystemGui.getButton(player, event.getCurrentItem());

            if (button != null) {
                // Cancela antes de agir, para o item não ir pro cursor
                event.setCancelled(true);

                // Botões só respondem ao clique esquerdo
                if (event.isLeftClick()) {
                    playSound(event);
                    button.click(event);
                }
                return;
            }

            event.setCancelled(true);

            // Barra de navegação e o resto da tela não guardam itens
            if (event.getSlot() >= TerminalItemsPage.NAVIGATION_BAR[0]) {
                return;
            }

            ItemStack cursor = event.getCursor();
            boolean cursorEmpty = cursor == null || cursor.getType().isAir();

            if (cursorEmpty) {
                ItemStack shown = event.getCurrentItem();
                ItemStack stored = null;
                if (StackDisplay.isDisplay(shown)) {
                    // Na página de variações o slot é uma variação exata; na lista, a mais numerosa do material
                    stored = storageSystemHolder.getVariantsOf() != null
                            ? com.emeraldingot.storagesystem.gui.terminal.pages.TerminalVariantsPage.at(player, storageSystemHolder, event.getSlot())
                            : StackDisplay.mainVariant(storageCellData.getItems(), shown.getType());
                }
                withdraw(event, player, storageCellData, stored);
            } else {
                deposit(event, player, storageCellData, cursor);
            }

            refreshLater(player, storageSystemHolder, top);
            return;
        }

        if (event.getClickedInventory() == event.getView().getBottomInventory()) {

            // Shift-clique no inventário guarda o item no sistema
            if (event.getAction().equals(InventoryAction.MOVE_TO_OTHER_INVENTORY)) {
                event.setCancelled(true);

                ItemStack addedStack = event.getCurrentItem();
                if (addedStack == null || addedStack.getType().isAir() || !storageCellData.canFit(addedStack)) {
                    return;
                }

                storageCellData.add(addedStack.clone());
                event.setCurrentItem(null);
                refreshLater(player, storageSystemHolder, top);
            }
        }
    }

    // Retirar: esquerdo = um stack, direito = metade de um stack, shift = um stack direto para o inventário
    private static void withdraw(InventoryClickEvent event, Player player, StorageCellData storageCellData, ItemStack original) {
        // original = o item exatamente como está guardado (e não o reconstruído a partir do que aparece na tela)
        if (original == null) {
            return;
        }
        int amount = Math.min(original.getMaxStackSize(), original.getAmount());

        InventoryAction action = event.getAction();
        if (action == InventoryAction.PICKUP_HALF) {
            amount = (int) Math.ceil(amount / 2d);
        } else if (action != InventoryAction.PICKUP_ALL && action != InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            return;
        }
        if (amount <= 0) {
            return;
        }

        ItemStack taken = original.clone();
        taken.setAmount(amount);
        storageCellData.remove(taken);
        // Só entrega se realmente saiu do sistema
        if (storageCellData.getItems().stream().anyMatch(i -> i.getType() == taken.getType() && i.getAmount() >= original.getAmount()
                && i.isSimilar(original))) {
            return;
        }

        if (action == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            // O que não couber no inventário volta para o sistema
            for (ItemStack left : player.getInventory().addItem(taken).values()) {
                storageCellData.add(left);
            }
        } else {
            player.setItemOnCursor(taken);
        }
    }

    // Guardar o que está no cursor: esquerdo = tudo, direito = um item
    private static void deposit(InventoryClickEvent event, Player player, StorageCellData storageCellData, ItemStack cursor) {
        InventoryAction action = event.getAction();
        boolean single = event.isRightClick();

        ItemStack added = cursor.clone();
        if (single) {
            added.setAmount(1);
        }

        if (!storageCellData.canFit(added)) {
            return;
        }
        storageCellData.add(added);

        if (single && cursor.getAmount() > 1) {
            ItemStack rest = cursor.clone();
            rest.setAmount(cursor.getAmount() - 1);
            player.setItemOnCursor(rest);
        } else {
            player.setItemOnCursor(null);
        }
    }

    // Redesenha no tick seguinte, quando o servidor já terminou de tratar o clique
    private static void refreshLater(Player player, StorageSystemHolder holder, Inventory top) {
        Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> {
            if (player.getOpenInventory().getTopInventory() == top) {
                TerminalItemsPage.refreshGrid(player, holder, top);
            }
        });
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

    public static int getScaledByteValue(ItemStack itemStack) {
        int maxStackSize = itemStack.getMaxStackSize();
        int bytesPerItem = 64 / maxStackSize;

        return itemStack.getAmount() * bytesPerItem;
    }

}
