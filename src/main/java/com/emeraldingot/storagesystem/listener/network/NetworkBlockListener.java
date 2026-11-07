package com.emeraldingot.storagesystem.listener.network;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.block.StorageNetworkBlock;
import com.emeraldingot.storagesystem.block.StorageNetworkBlock.NodeType;
import com.emeraldingot.storagesystem.gui.wireless.WirelessGui;
import com.emeraldingot.storagesystem.gui.wireless.WirelessHolder;
import com.emeraldingot.storagesystem.impl.ControllerManager;
import com.emeraldingot.storagesystem.impl.NetworkManager;
import com.emeraldingot.storagesystem.impl.TerminalAccess;
import com.emeraldingot.storagesystem.item.WirelessUpgrade;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.Skull;
import org.bukkit.block.BlockState;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDropItemEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// Cabo, terminal de bloco e wireless access point
public class NetworkBlockListener implements Listener {

    // ---------- Colocar ----------
    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        NodeType type = StorageNetworkBlock.getType(event.getItemInHand());
        if (type == null) {
            return;
        }

        Player player = event.getPlayer();
        if (!player.hasPermission("storagesystem.use")) {
            player.sendMessage(Language.NO_PERMISSION);
            event.setCancelled(true);
            return;
        }

        Block block = event.getBlock();

        if (type == NodeType.CABLE) {
            Set<Location> controllers = NetworkManager.findControllers(block);
            if (controllers.size() > 1) {
                player.sendMessage(Language.TWO_CONTROLLERS);
                event.setCancelled(true);
                return;
            }
            StorageNetworkBlock.init(block, type);
            updateLater(controllers);
            return;
        }

        StorageNetworkBlock.init(block, type);
    }

    // ---------- Quebrar ----------
    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        NodeType type = StorageNetworkBlock.getType(block);
        if (type == null) {
            return;
        }

        if (!event.getPlayer().hasPermission("storagesystem.use")) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(Language.NO_PERMISSION);
            return;
        }

        if (type == NodeType.CABLE) {
            Set<Location> controllers = NetworkManager.findControllers(block);
            closeTerminals(controllers);
            updateLater(controllers);
        } else if (type == NodeType.WIRELESS) {
            closeWirelessViewers(block.getLocation());
        }
    }

    // Troca o drop vanilla (cabeça comum) pelo item do bloco; o wireless devolve o upgrade
    @EventHandler
    public void onDrop(BlockDropItemEvent event) {
        BlockState state = event.getBlockState();
        if (!(state instanceof Skull skull)) {
            return;
        }
        NodeType type = StorageNetworkBlock.getType(skull);
        if (type == null) {
            return;
        }

        event.getItems().clear();
        Location location = event.getBlock().getLocation();
        location.getWorld().dropItemNaturally(location, StorageNetworkBlock.getStack(type));
        ItemStack upgrade = StorageNetworkBlock.getUpgrade(skull);
        if (upgrade != null) {
            location.getWorld().dropItemNaturally(location, upgrade);
        }
    }

    @EventHandler
    public void onExplode(EntityExplodeEvent event) {
        Set<Location> controllers = new LinkedHashSet<>();

        for (int i = 0; i < event.blockList().size(); i++) {
            Block block = event.blockList().get(i);
            if (!StorageNetworkBlock.isHead(block)) {
                continue;
            }
            NodeType type = StorageNetworkBlock.getType(block);
            if (type == null) {
                continue;
            }

            if (type == NodeType.CABLE) {
                controllers.addAll(NetworkManager.findControllers(block));
            } else if (type == NodeType.WIRELESS) {
                closeWirelessViewers(block.getLocation());
                ItemStack upgrade = StorageNetworkBlock.getUpgrade((Skull) block.getState());
                if (upgrade != null) {
                    block.getWorld().dropItemNaturally(block.getLocation(), upgrade);
                }
            }

            block.getWorld().dropItemNaturally(block.getLocation(), StorageNetworkBlock.getStack(type));
            block.setType(org.bukkit.Material.AIR);
            event.blockList().remove(i);
            i--;
        }

        if (!controllers.isEmpty()) {
            closeTerminals(controllers);
            updateLater(controllers);
        }
    }

    // Pistões não movem os blocos da rede
    @EventHandler
    public void onPistonExtend(BlockPistonExtendEvent event) {
        for (Block block : event.getBlocks()) {
            if (StorageNetworkBlock.getType(block) != null) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onPistonRetract(BlockPistonRetractEvent event) {
        for (Block block : event.getBlocks()) {
            if (StorageNetworkBlock.getType(block) != null) {
                event.setCancelled(true);
                return;
            }
        }
    }

    // ---------- Usar ----------
    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null || !StorageNetworkBlock.isHead(block)) {
            return;
        }
        NodeType type = StorageNetworkBlock.getType(block);
        if (type == null) {
            return;
        }

        Player player = event.getPlayer();
        // Agachado com item na mão: deixa colocar blocos encostados
        if (player.isSneaking() && event.getItem() != null) {
            return;
        }

        event.setCancelled(true);
        if (!player.hasPermission("storagesystem.use")) {
            player.sendMessage(Language.NO_PERMISSION);
            return;
        }

        switch (type) {
            case TERMINAL -> {
                Set<Location> controllers = NetworkManager.findControllers(block);
                if (controllers.isEmpty()) {
                    player.sendMessage(Language.NO_CONTROLLER_CONNECTED);
                    return;
                }
                TerminalAccess.open(player, controllers.iterator().next(), true);
            }
            case WIRELESS -> WirelessGui.open(player, block.getLocation());
            case CABLE -> {
                Set<Location> controllers = NetworkManager.findControllers(block);
                player.sendMessage(controllers.isEmpty()
                        ? Language.NO_CONTROLLER_CONNECTED
                        : org.bukkit.ChatColor.GREEN + "Cable connected to a controller.");
            }
        }
    }

    // ---------- GUI do wireless ----------
    @EventHandler
    public void onWirelessClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof WirelessHolder holder)) {
            return;
        }

        InventoryAction action = event.getAction();
        if (action == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }

        if (event.getClickedInventory() != top) {
            // Shift-click de um upgrade no inventário vai para o slot do upgrade
            if (action == InventoryAction.MOVE_TO_OTHER_INVENTORY) {
                event.setCancelled(true);
                ItemStack current = event.getCurrentItem();
                if (WirelessUpgrade.getTier(current) > 0 && top.getItem(WirelessGui.UPGRADE_SLOT) == null) {
                    top.setItem(WirelessGui.UPGRADE_SLOT, current.clone());
                    event.setCurrentItem(null);
                    saveLater(holder, top);
                }
            }
            return;
        }

        if (event.getSlot() != WirelessGui.UPGRADE_SLOT) {
            event.setCancelled(true);
            return;
        }

        // Só upgrades entram no slot
        ItemStack incoming = null;
        if (action == InventoryAction.HOTBAR_SWAP || action == InventoryAction.HOTBAR_MOVE_AND_READD) {
            incoming = event.getWhoClicked().getInventory().getItem(event.getHotbarButton());
        } else {
            incoming = event.getCursor();
        }
        if (incoming != null && !incoming.getType().isAir() && WirelessUpgrade.getTier(incoming) == 0) {
            event.setCancelled(true);
            return;
        }

        saveLater(holder, top);
    }

    @EventHandler
    public void onWirelessDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof WirelessHolder)) {
            return;
        }
        for (int slot : event.getRawSlots()) {
            if (slot < top.getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onWirelessClose(InventoryCloseEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof WirelessHolder holder)) {
            return;
        }

        if (!WirelessGui.save(holder, top)) {
            // O bloco sumiu com o menu aberto: devolve o upgrade ao jogador
            ItemStack upgrade = top.getItem(WirelessGui.UPGRADE_SLOT);
            if (upgrade != null && WirelessUpgrade.getTier(upgrade) > 0) {
                Player player = (Player) event.getPlayer();
                player.getInventory().addItem(upgrade).values()
                        .forEach(left -> player.getWorld().dropItemNaturally(player.getLocation(), left));
            }
        }
    }

    // ---------- Auxiliares ----------
    private static void saveLater(WirelessHolder holder, Inventory inventory) {
        Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> WirelessGui.save(holder, inventory));
    }

    private static void closeWirelessViewers(Location location) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof WirelessHolder holder
                    && holder.getLocation().equals(location)) {
                player.closeInventory();
            }
        }
    }

    // Fecha o terminal de quem usa os controladores afetados, pois as células ligadas mudaram
    private static void closeTerminals(Set<Location> controllers) {
        ControllerManager manager = ControllerManager.getInstance();
        for (Location controller : controllers) {
            if (manager.isInUse(controller)) {
                Player player = manager.getPlayerUsing(controller);
                player.closeInventory();
                manager.closeController(controller);
            }
        }
    }

    private static void updateLater(Set<Location> controllers) {
        List<Location> list = List.copyOf(controllers);
        Bukkit.getScheduler().runTaskLater(StorageSystem.getInstance(), () -> {
            for (Location controller : list) {
                if (com.emeraldingot.storagesystem.block.StorageControllerBlock.isStorageController(controller)) {
                    ControllerManager.getInstance().updateState(controller);
                }
            }
        }, 2L);
    }
}
