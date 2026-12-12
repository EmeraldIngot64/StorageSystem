package com.emeraldingot.storagesystem.listener.bus;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.block.StorageBusBlock;
import com.emeraldingot.storagesystem.block.StorageControllerBlock;
import com.emeraldingot.storagesystem.gui.bus.StorageBusGui;
import com.emeraldingot.storagesystem.gui.bus.StorageBusHolder;
import com.emeraldingot.storagesystem.impl.BusManager;
import com.emeraldingot.storagesystem.impl.NetworkManager;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Dropper;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

public class StorageBusListener implements Listener {

    private static final BlockFace[] FACES = {BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};

    private static boolean isBusInventory(Inventory inventory) {
        return inventory.getHolder() instanceof Dropper dropper && StorageBusBlock.getType(dropper) != null;
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        StorageBusBlock.BusType type = StorageBusBlock.getType(event.getItemInHand());
        if (type == null) {
            return;
        }

        if (!event.getPlayer().hasPermission("storagesystem.use")) {
            event.getPlayer().sendMessage(Language.NO_PERMISSION);
            event.setCancelled(true);
            return;
        }

        Block block = event.getBlock();

        // Aponta para o lado oposto ao controlador encostado; sem controlador, para longe do bloco em que foi apoiado
        BlockFace facing = null;
        for (BlockFace face : FACES) {
            Block neighbor = block.getRelative(face);
            if (StorageControllerBlock.isStorageController(neighbor.getLocation()) || NetworkManager.isCable(neighbor)) {
                facing = face.getOppositeFace();
                break;
            }
        }
        if (facing == null) {
            facing = event.getBlockAgainst().getFace(block);
        }
        if (facing != null) {
            Directional directional = (Directional) block.getBlockData();
            directional.setFacing(facing);
            block.setBlockData(directional);
        }

        StorageBusBlock.initBlock((Dropper) block.getState(), type);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.DROPPER || !BusManager.isBus(block)) {
            return;
        }

        if (!event.getPlayer().hasPermission("storagesystem.use")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Language.NO_PERMISSION);
            return;
        }

        if (!com.emeraldingot.storagesystem.impl.NetworkAccess.checkAndWarn(event.getPlayer(), com.emeraldingot.storagesystem.impl.NetworkManager.findControllers(block))) {
            event.setCancelled(true);
            return;
        }

        StorageBusBlock.BusType type = StorageBusBlock.getType((Dropper) block.getState());
        event.setDropItems(false);
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            block.getWorld().dropItemNaturally(block.getLocation(), StorageBusBlock.getStack(type));
        }
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent event) {
        for (int i = 0; i < event.blockList().size(); i++) {
            Block block = event.blockList().get(i);
            if (block.getType() != Material.DROPPER || !BusManager.isBus(block)) {
                continue;
            }

            StorageBusBlock.BusType type = StorageBusBlock.getType((Dropper) block.getState());
            block.getWorld().dropItemNaturally(block.getLocation(), StorageBusBlock.getStack(type));
            block.setType(Material.AIR);
            event.blockList().remove(i);
            i--;
        }
    }

    // Redstone não faz o bus soltar itens
    @EventHandler
    public void onDispense(BlockDispenseEvent event) {
        if (BusManager.isBus(event.getBlock())) {
            event.setCancelled(true);
        }
    }

    // Enquanto um terminal usa a rede, o inventário externo de um bus de armazenamento não pode mudar por fora
    @EventHandler
    public void onOpenExternal(InventoryOpenEvent event) {
        if (event.getInventory().getLocation() != null && BusManager.isInUseExternal(event.getInventory().getLocation())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Language.CONTROLLER_IN_USE_MESSAGE);
        }
    }

    // Hopper não mexe no bus
    @EventHandler
    public void onMove(InventoryMoveItemEvent event) {
        if (isBusInventory(event.getSource()) || isBusInventory(event.getDestination())) {
            event.setCancelled(true);
            return;
        }
        // Hoppers também não mexem no inventário externo enquanto o terminal usa a rede
        if (!com.emeraldingot.storagesystem.impl.ControllerManager.getInstance().getControllersInUse().isEmpty()
                && (BusManager.isInUseExternal(event.getSource().getLocation())
                || BusManager.isInUseExternal(event.getDestination().getLocation()))) {
            event.setCancelled(true);
        }
    }

    // Clicar no bus abre a GUI de filtro no lugar do inventário do dropper
    @EventHandler
    public void onOpen(InventoryOpenEvent event) {
        if (!(event.getInventory().getHolder() instanceof Dropper dropper) || StorageBusBlock.getType(dropper) == null) {
            return;
        }

        event.setCancelled(true);

        Player player = (Player) event.getPlayer();
        if (!player.hasPermission("storagesystem.use")) {
            player.sendMessage(Language.NO_PERMISSION);
            return;
        }

        if (!com.emeraldingot.storagesystem.impl.NetworkAccess.checkAndWarn(player, com.emeraldingot.storagesystem.impl.NetworkManager.findControllers(dropper.getBlock()))) {
            return;
        }

        Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> StorageBusGui.open(player, dropper.getLocation()));
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof StorageBusHolder holder)) {
            return;
        }

        Dropper dropper = getBus(holder);
        if (dropper == null) {
            event.setCancelled(true);
            return;
        }

        // Clique na parte de baixo: só atalho de shift adiciona ao filtro
        if (event.getClickedInventory() != top) {
            if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
                event.setCancelled(true);
            } else if (event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
                event.setCancelled(true);
                addToFilter(top, dropper, event.getCurrentItem());
            }
            return;
        }

        event.setCancelled(true);
        int slot = event.getSlot();

        if (slot < StorageBusGui.FILTER_SLOTS) {
            // Item fantasma: o do cursor é copiado e o cursor não é consumido
            ItemStack cursor = event.getCursor();
            if (cursor.getType() == Material.AIR) {
                top.setItem(slot, null);
            } else {
                ItemStack ghost = cursor.clone();
                ghost.setAmount(1);
                top.setItem(slot, ghost);
            }
            StorageBusGui.saveFilter(top, dropper);
        } else if (slot == StorageBusGui.MODE_SLOT) {
            StorageBusBlock.setBlacklist(dropper, !StorageBusBlock.isBlacklist(dropper));
            StorageBusGui.refreshButtons(top, getBus(holder));
        } else if (slot == StorageBusGui.FACING_SLOT) {
            StorageBusGui.rotateFacing(dropper.getBlock());
            StorageBusGui.refreshButtons(top, getBus(holder));
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof StorageBusHolder)) {
            return;
        }

        for (int slot : event.getRawSlots()) {
            if (slot < top.getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }

    // Estado atualizado do bloco; null se o bus sumiu
    private static Dropper getBus(StorageBusHolder holder) {
        Block block = holder.getBusLocation().getBlock();
        if (block.getType() != Material.DROPPER || !BusManager.isBus(block)) {
            return null;
        }
        return (Dropper) block.getState();
    }

    private static void addToFilter(Inventory top, Dropper dropper, ItemStack itemStack) {
        if (itemStack == null || itemStack.getType() == Material.AIR) {
            return;
        }

        for (int slot = 0; slot < StorageBusGui.FILTER_SLOTS; slot++) {
            ItemStack existing = top.getItem(slot);
            if (existing != null && existing.getType() != Material.AIR && existing.isSimilar(itemStack)) {
                return;
            }
        }

        for (int slot = 0; slot < StorageBusGui.FILTER_SLOTS; slot++) {
            ItemStack existing = top.getItem(slot);
            if (existing == null || existing.getType() == Material.AIR) {
                ItemStack ghost = itemStack.clone();
                ghost.setAmount(1);
                top.setItem(slot, ghost);
                StorageBusGui.saveFilter(top, dropper);
                return;
            }
        }
    }
}
