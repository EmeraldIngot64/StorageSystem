package com.emeraldingot.storagesystem.impl;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.block.StorageBusBlock;
import com.emeraldingot.storagesystem.block.StorageControllerBlock;
import com.emeraldingot.storagesystem.block.StorageDriveBlock;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Container;
import org.bukkit.block.Dropper;
import org.bukkit.block.data.Directional;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Move itens entre o sistema e o inventário para onde cada bus aponta
public class BusManager {

    private static final BlockFace[] FACES = {BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};
    private static final Set<InventoryType> TARGET_TYPES = EnumSet.of(
            InventoryType.CHEST, InventoryType.BARREL, InventoryType.SHULKER_BOX,
            InventoryType.HOPPER, InventoryType.DROPPER, InventoryType.DISPENSER);

    private static int itemsPerCycle;

    public static void start(StorageSystem plugin) {
        int interval = Math.max(1, plugin.getConfig().getInt("bus-interval-ticks", 20));
        itemsPerCycle = Math.max(1, plugin.getConfig().getInt("bus-items-per-cycle", 64));
        Bukkit.getScheduler().runTaskTimer(plugin, BusManager::tick, interval, interval);
    }

    public static boolean isBus(Block block) {
        return block.getType() == Material.DROPPER && StorageBusBlock.getType((Dropper) block.getState()) != null;
    }

    private static void tick() {
        ControllerManager manager = ControllerManager.getInstance();

        for (Location controller : new ArrayList<>(manager.getControllerLocations())) {
            World world = controller.getWorld();
            if (world == null || !world.isChunkLoaded(controller.getBlockX() >> 4, controller.getBlockZ() >> 4)) {
                continue;
            }
            if (!StorageControllerBlock.isStorageController(controller)) {
                continue;
            }

            List<Dropper> buses = getBuses(controller);
            if (buses.isEmpty()) {
                continue;
            }

            // Terminal ou drive abertos têm as células "em mãos"; mexer agora duplicaria itens
            if (manager.isInUse(controller) || manager.isDriveOpen(controller) || !manager.isOnline(controller)) {
                continue;
            }

            StorageCellData data = StorageCellData.fromController(controller);
            boolean moved = false;
            for (Dropper bus : buses) {
                moved |= runBus(bus, controller, data);
            }

            if (moved) {
                manager.recalculateUsed(controller);
            }
        }
    }

    private static List<Dropper> getBuses(Location controller) {
        return NetworkManager.getBuses(controller);
    }

    // Inventário para onde o bus aponta, ou null se a frente dele não for um alvo válido
    static Inventory targetInventory(Dropper bus, Location controller) {
        Block busBlock = bus.getBlock();
        Block target = busBlock.getRelative(((Directional) busBlock.getBlockData()).getFacing());

        if (target.getLocation().equals(controller)) {
            return null;
        }
        if (!(target.getState() instanceof Container container) || !TARGET_TYPES.contains(container.getInventory().getType())) {
            return null;
        }
        // Partes do próprio sistema não são alvo
        if (StorageControllerBlock.isStorageController(target.getLocation()) || isBus(target)
                || (target.getType() == Material.BARREL && StorageDriveBlock.isStorageDrive(target.getLocation()))) {
            return null;
        }
        return container.getInventory();
    }

    // Inventários externos (bus de armazenamento) da rede de um controller
    public static List<Inventory> externalInventories(Location controller) {
        List<Inventory> result = new ArrayList<>();
        for (Dropper bus : getBuses(controller)) {
            if (StorageBusBlock.getType(bus) != StorageBusBlock.BusType.STORAGE) {
                continue;
            }
            Inventory inventory = targetInventory(bus, controller);
            if (inventory != null) {
                result.add(inventory);
            }
        }
        return result;
    }

    // Algum inventário externo da rede está aberto por um jogador
    public static boolean hasOpenExternal(Location controller) {
        for (Inventory inventory : externalInventories(controller)) {
            if (!inventory.getViewers().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    // Este inventário é externo de algum controller com terminal aberto agora
    public static boolean isInUseExternal(Location inventoryLocation) {
        if (inventoryLocation == null) {
            return false;
        }
        ControllerManager manager = ControllerManager.getInstance();
        for (Location controller : manager.getControllersInUse()) {
            for (Inventory inventory : externalInventories(controller)) {
                if (inventoryLocation.equals(inventory.getLocation())) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean runBus(Dropper bus, Location controller, StorageCellData data) {
        StorageBusBlock.BusFilter filter = StorageBusBlock.getFilter(bus);
        // O bus de armazenamento não move itens: o terminal é que enxerga o inventário dele
        if (filter.type() == StorageBusBlock.BusType.STORAGE) {
            return false;
        }

        Inventory inventory = targetInventory(bus, controller);
        if (inventory == null) {
            return false;
        }

        // Sem laço: o inventário que este bus move não entra na conta como armazenamento externo
        StorageCellData scoped = data.excluding(inventory);
        return filter.type() == StorageBusBlock.BusType.IMPORT
                ? importItems(inventory, scoped, filter)
                : exportItems(inventory, scoped, filter);
    }

    private static boolean importItems(Inventory inventory, StorageCellData data, StorageBusBlock.BusFilter filter) {
        int budget = itemsPerCycle;
        boolean moved = false;

        for (int slot = 0; slot < inventory.getSize() && budget > 0; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType().isAir() || !filter.allows(stack)) {
                continue;
            }

            ItemStack part = stack.clone();
            part.setAmount(Math.min(stack.getAmount(), budget));
            int amount = Math.min(part.getAmount(), data.fitAmount(part));
            if (amount <= 0) {
                continue;
            }
            part.setAmount(amount);

            data.add(part);
            if (amount >= stack.getAmount()) {
                inventory.setItem(slot, null);
            } else {
                stack.setAmount(stack.getAmount() - amount);
                inventory.setItem(slot, stack);
            }
            budget -= amount;
            moved = true;
        }

        return moved;
    }

    private static boolean exportItems(Inventory inventory, StorageCellData data, StorageBusBlock.BusFilter filter) {
        int budget = itemsPerCycle;
        boolean moved = false;

        for (ItemStack stored : data.getItems()) {
            if (budget <= 0) {
                break;
            }
            if (!filter.allows(stored)) {
                continue;
            }

            ItemStack part = stored.clone();
            part.setAmount(Math.min(stored.getAmount(), budget));

            // O que não coube volta como sobra; só o que entrou sai do sistema
            Map<Integer, ItemStack> leftover = inventory.addItem(part.clone());
            int notFit = leftover.values().stream().mapToInt(ItemStack::getAmount).sum();
            int exported = part.getAmount() - notFit;
            if (exported <= 0) {
                continue;
            }

            part.setAmount(exported);
            data.remove(part);
            budget -= exported;
            moved = true;
        }

        return moved;
    }
}
