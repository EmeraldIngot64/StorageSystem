package com.emeraldingot.storagesystem.listener.drive;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.block.StorageDriveBlock;
import com.emeraldingot.storagesystem.impl.ControllerManager;
import com.emeraldingot.storagesystem.item.StorageCell;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import java.util.List;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class StorageDriveListener implements Listener {

    private static boolean isDriveInventory(Inventory inventory) {
        return inventory.getHolder() instanceof Barrel barrel && StorageDriveBlock.isStorageDrive(barrel);
    }

    // Atualiza os controladores encostados depois que o inventário assentar
    private static void updateControllersLater(Location driveLocation) {
        Bukkit.getScheduler().runTaskLater(StorageSystem.getInstance(),
                () -> ControllerManager.getInstance().updateControllersAround(driveLocation), 2L);
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        if (!StorageDriveBlock.isStorageDriveItem(event.getItemInHand())) {
            return;
        }

        if (!event.getPlayer().hasPermission("storagesystem.use")) {
            event.getPlayer().sendMessage(Language.NO_PERMISSION);
            event.setCancelled(true);
            return;
        }

        Barrel barrel = (Barrel) event.getBlock().getState();
        barrel.getPersistentDataContainer().set(StorageDriveBlock.DRIVE_KEY, PersistentDataType.BYTE, (byte) 0);
        barrel.update();

        updateControllersLater(event.getBlock().getLocation());
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.BARREL || !StorageDriveBlock.isStorageDrive(block.getLocation())) {
            return;
        }

        if (!event.getPlayer().hasPermission("storagesystem.use")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Language.NO_PERMISSION);
            return;
        }

        if (!com.emeraldingot.storagesystem.impl.NetworkAccess.checkAndWarn(event.getPlayer(), ControllerManager.getInstance().getControllersAround(block.getLocation()))) {
            event.setCancelled(true);
            return;
        }

        closeTerminalsAround(block.getLocation());

        // Dropa as células explicitamente: setDropItems(false) pode engolir o conteúdo do barril
        Barrel barrel = (Barrel) block.getState();
        for (ItemStack item : barrel.getInventory().getContents()) {
            if (item != null && item.getType() != Material.AIR) {
                block.getWorld().dropItemNaturally(block.getLocation(), item);
            }
        }
        barrel.getInventory().clear();

        event.setDropItems(false);
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            block.getWorld().dropItemNaturally(block.getLocation(), StorageDriveBlock.getStack());
        }

        updateControllersLater(block.getLocation());
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent event) {
        handleExplosion(event.blockList());
    }

    @EventHandler
    public void onBlockExplode(BlockExplodeEvent event) {
        handleExplosion(event.blockList());
    }

    private static void handleExplosion(List<Block> blocks) {
        for (int i = 0; i < blocks.size(); i++) {
            Block block = blocks.get(i);
            if (block.getType() != Material.BARREL || !StorageDriveBlock.isStorageDrive(block.getLocation())) {
                continue;
            }

            Barrel barrel = (Barrel) block.getState();
            closeTerminalsAround(block.getLocation());

            for (ItemStack item : barrel.getInventory().getContents()) {
                if (item != null) {
                    block.getWorld().dropItemNaturally(block.getLocation(), item);
                }
            }
            barrel.getInventory().clear();
            block.getWorld().dropItemNaturally(block.getLocation(), StorageDriveBlock.getStack());
            block.setType(Material.AIR);
            blocks.remove(i);
            i--;

            updateControllersLater(block.getLocation());
        }
    }

    // Fecha o terminal de quem usa um controlador encostado, pois as células mudaram
    private static void closeTerminalsAround(Location driveLocation) {
        ControllerManager manager = ControllerManager.getInstance();
        for (Location controller : manager.getControllersAround(driveLocation)) {
            if (manager.isInUse(controller)) {
                Player player = manager.getPlayerUsing(controller);
                player.closeInventory();
                manager.closeController(controller);
            }
        }
    }

    @EventHandler
    public void onOpen(InventoryOpenEvent event) {
        if (!isDriveInventory(event.getInventory())) {
            return;
        }

        if (!event.getPlayer().hasPermission("storagesystem.use")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Language.NO_PERMISSION);
            return;
        }

        // Terminal em uso: tirar célula agora quebraria a contagem
        Location location = event.getInventory().getLocation();
        if (event.getPlayer() instanceof Player opener
                && !com.emeraldingot.storagesystem.impl.NetworkAccess.checkAndWarn(opener, ControllerManager.getInstance().getControllersAround(location))) {
            event.setCancelled(true);
            return;
        }
        for (Location controller : ControllerManager.getInstance().getControllersAround(location)) {
            if (ControllerManager.getInstance().isInUse(controller)) {
                event.setCancelled(true);
                event.getPlayer().sendMessage(Language.CONTROLLER_IN_USE_MESSAGE);
                return;
            }
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!isDriveInventory(top)) {
            return;
        }

        InventoryAction action = event.getAction();
        if (action == InventoryAction.HOTBAR_SWAP || action == InventoryAction.HOTBAR_MOVE_AND_READD
                || action == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }

        // Só células e padrões de craft entram no drive
        if (event.getClickedInventory() == top) {
            ItemStack cursor = event.getCursor();
            if (cursor.getType() != Material.AIR && !StorageCell.isStorageCell(cursor)
                    && !com.emeraldingot.storagesystem.crafting.CraftingPattern.isPattern(cursor)) {
                event.setCancelled(true);
                return;
            }
        } else if (action == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
            if (!StorageCell.isStorageCell(event.getCurrentItem())
                    && !com.emeraldingot.storagesystem.crafting.CraftingPattern.isPattern(event.getCurrentItem())) {
                event.setCancelled(true);
                return;
            }
        }

        updateControllersLater(top.getLocation());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!isDriveInventory(top)) {
            return;
        }

        for (int slot : event.getRawSlots()) {
            if (slot < top.getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }

    // Hopper e similares não mexem nas células do drive
    @EventHandler
    public void onMove(InventoryMoveItemEvent event) {
        if (isDriveInventory(event.getSource()) || isDriveInventory(event.getDestination())) {
            event.setCancelled(true);
        }
    }
}
