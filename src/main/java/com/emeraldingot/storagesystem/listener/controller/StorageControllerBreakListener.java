package com.emeraldingot.storagesystem.listener.controller;


import com.emeraldingot.storagesystem.block.StorageControllerBlock;
import com.emeraldingot.storagesystem.impl.ControllerManager;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Dispenser;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.sql.SQLException;

public class StorageControllerBreakListener implements Listener {
    @EventHandler
    public void onBlockPlace(BlockBreakEvent event) throws SQLException {

        Block block = event.getBlock();
        if (block.getType() != Material.DISPENSER) {
            return;
        }


//        Dispenser dispenser = (Dispenser) block.getState();

        if (!StorageControllerBlock.isStorageController(block.getLocation())) {
            return;
        }

        if (!event.getPlayer().hasPermission("storagesystem.use")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Language.NO_PERMISSION);
            return;
        }

        if (!com.emeraldingot.storagesystem.impl.NetworkAccess.checkAndWarn(event.getPlayer(), java.util.List.of(block.getLocation()))) {
            event.setCancelled(true);
            return;
        }


        event.setDropItems(false);
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            block.getWorld().dropItemNaturally(block.getLocation(), StorageControllerBlock.getStack());
        }

        Inventory inventory = ((Dispenser) block.getState()).getInventory();
        StorageControllerBlock.clearStatusSlots(inventory);

        // Dropa a célula explicitamente (setDropItems(false) pode engolir o conteúdo, e em creative ela sumiria)
        ItemStack cell = inventory.getItem(4);
        if (cell != null && cell.getType() != Material.AIR) {
            block.getWorld().dropItemNaturally(block.getLocation(), cell);
            inventory.setItem(4, null);
        }

        if (ControllerManager.getInstance().isInUse(block.getLocation())) {
            Player player = ControllerManager.getInstance().getPlayerUsing(block.getLocation());
            player.closeInventory();
            ControllerManager.getInstance().closeController(block.getLocation());
        }

        ControllerManager.getInstance().removeController(block.getLocation());


    }


}
