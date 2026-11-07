package com.emeraldingot.storagesystem.listener.terminal;


import com.emeraldingot.storagesystem.block.StorageControllerBlock;
import com.emeraldingot.storagesystem.gui.terminal.StorageSystemGui;
import com.emeraldingot.storagesystem.impl.ControllerManager;
import com.emeraldingot.storagesystem.impl.NetworkManager;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.impl.TerminalAccess;
import com.emeraldingot.storagesystem.item.StorageCell;
import com.emeraldingot.storagesystem.item.StorageTerminal;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Location;
import org.bukkit.block.TileState;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;

public class TerminalInteractListener implements Listener {
    @EventHandler
    public void onPlayerNormalInteract(PlayerInteractEvent event) {
//        System.out.println("test");
        if (event.getHand() == null) {
            return;
        }

        if (event.getHand().equals(EquipmentSlot.OFF_HAND)) {
            return;
        }

        if (event.getItem() == null) {
            return;
        }


        if (!StorageTerminal.isStorageTerminal(event.getItem())) {
            return;
        }

        if (!(event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            return;
        }

        if (!event.getPlayer().hasPermission("storagesystem.use")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Language.NO_PERMISSION);
            return;
        }

        if (event.getPlayer().isSneaking()) {
            return;
        }

        // Could have possibly clicked on another block which will open its own inventory
        // This won't catch things like crafting tables, but TerminalGuiCloseListener handles edge cases
        if (event.getClickedBlock() != null) {
            if (event.getClickedBlock().getState() instanceof TileState) {
                return;
            }

        }

        if (!StorageTerminal.isPaired(event.getItem())) {
            event.getPlayer().sendMessage(Language.NO_PAIRED_CONTROLLER_MESSAGE);
            return;
        }

        Location location = StorageTerminal.getPairedLocation(event.getItem());

        // The block was removed but the controller is still paired
        if (!StorageControllerBlock.isStorageController(location)) {
            event.getPlayer().sendMessage(Language.REMOVED_CONTROLLER_MESSAGE);
            ControllerManager.getInstance().removeController(location);
            StorageTerminal.unpair(event.getItem());
            return;
        }

        // Perto do controlador, ou coberto por um Wireless Access Point com upgrade na rede dele
        boolean inRange = event.getPlayer().getWorld() == location.getWorld()
                && event.getPlayer().getLocation().distanceSquared(location) <= Math.pow(StorageTerminal.TERMINAL_RANGE, 2);
        if (!inRange) {
            inRange = NetworkManager.wirelessCovers(location, event.getPlayer());
        }
        if (!inRange) {
            event.getPlayer().sendMessage(Language.PAIRED_CONTROLLER_RANGE_MESSAGE);
            return;
        }

        TerminalAccess.open(event.getPlayer(), location, false);


    }


    @EventHandler
    public void onPlayerSneakInteract(PlayerInteractEvent event) {
//        System.out.println("test");
        if (event.getHand() == null) {
            return;
        }

        if (event.getHand().equals(EquipmentSlot.OFF_HAND)) {
            return;
        }

        if (event.getItem() == null) {
            return;
        }

        if (!StorageTerminal.isStorageTerminal(event.getItem())) {
            return;
        }

        if (!event.getPlayer().isSneaking()) {
            return;
        }

        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }


        if (event.getClickedBlock() == null) {
            return;
        }

        Location location = event.getClickedBlock().getLocation();

        if (StorageControllerBlock.isStorageController(location)) {
            StorageTerminal.setPairedLocation(event.getItem(), location);
            event.getPlayer().sendMessage(Language.PAIRED_WITH_CONTROLLER_MESSAGE);
        }


    }


}
