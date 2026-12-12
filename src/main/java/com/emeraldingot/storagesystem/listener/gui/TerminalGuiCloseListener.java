package com.emeraldingot.storagesystem.listener.gui;


import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.gui.StorageSystemHolder;
import com.emeraldingot.storagesystem.gui.search.AnvilSearch;
import com.emeraldingot.storagesystem.impl.ControllerManager;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.InventoryHolder;

public class TerminalGuiCloseListener implements Listener {
    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {

        InventoryHolder inventoryHolder = event.getView().getTopInventory().getHolder();

        if (!(inventoryHolder instanceof StorageSystemHolder storageSystemHolder)) {
            return;
        }

        StorageCellData storageCellData = storageSystemHolder.getStorageCellData();

        Location controllerLocation = storageCellData.getControllerLocation();

        ControllerManager.getInstance().recalculateUsed(controllerLocation);

        // Trocar de página (ou abrir a busca/craft) fecha a tela antiga; só libera o controlador
        // se, no tick seguinte, o jogador não estiver em outra tela do mesmo terminal
        Player player = (Player) event.getPlayer();
        Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> {
            InventoryHolder now = player.getOpenInventory().getTopInventory().getHolder();
            if (now instanceof StorageSystemHolder other
                    && other.getStorageCellData().getControllerLocation().equals(controllerLocation)) {
                return;
            }
            if (AnvilSearch.hasSession(player) || com.emeraldingot.storagesystem.gui.autocraft.AutocraftGui.isOpen(player) || com.emeraldingot.storagesystem.impl.RecipeBrowserLink.isBrowsing(player)) {
                return;
            }
            ControllerManager manager = ControllerManager.getInstance();
            // Outro jogador pode já ter assumido o controlador
            if (player.equals(manager.getPlayerUsing(controllerLocation))) {
                manager.closeController(controllerLocation);
            }
        });


    }


}
