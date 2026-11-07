package com.emeraldingot.storagesystem.impl;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.block.StorageBusBlock;
import com.emeraldingot.storagesystem.block.StorageControllerBlock;
import com.emeraldingot.storagesystem.block.StorageDriveBlock;
import com.emeraldingot.storagesystem.block.StorageNetworkBlock;
import com.emeraldingot.storagesystem.item.WirelessUpgrade;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Barrel;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Dropper;
import org.bukkit.block.Skull;
import org.bukkit.entity.Player;

import java.util.*;

// Descobre o que está ligado a um controlador: blocos encostados nele ou em cabos conectados a ele
public final class NetworkManager {
    private NetworkManager() {}

    public static final BlockFace[] FACES = {BlockFace.UP, BlockFace.DOWN, BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};

    private static int maxCables() {
        return StorageSystem.getInstance().getConfig().getInt("cable-max-length", 128);
    }

    private static boolean loaded(Block block) {
        World world = block.getWorld();
        return world.isChunkLoaded(block.getX() >> 4, block.getZ() >> 4);
    }

    public static boolean isCable(Block block) {
        return loaded(block) && StorageNetworkBlock.getType(block) == StorageNetworkBlock.NodeType.CABLE;
    }

    private static List<Block> neighbors(Block block) {
        List<Block> list = new ArrayList<>(6);
        for (BlockFace face : FACES) {
            list.add(block.getRelative(face));
        }
        return list;
    }

    // Todos os cabos ligados (direta ou indiretamente) aos blocos iniciais, limitado por cable-max-length
    public static Set<Block> cableNetwork(Collection<Block> starts) {
        Set<Block> seen = new LinkedHashSet<>();
        Deque<Block> queue = new ArrayDeque<>();
        for (Block start : starts) {
            if (isCable(start) && seen.add(start)) {
                queue.add(start);
            }
        }

        int limit = maxCables();
        while (!queue.isEmpty() && seen.size() < limit) {
            Block cable = queue.poll();
            for (Block neighbor : neighbors(cable)) {
                if (!seen.contains(neighbor) && isCable(neighbor)) {
                    seen.add(neighbor);
                    queue.add(neighbor);
                }
            }
        }
        return seen;
    }

    // Blocos encostados no controlador ou em algum cabo da sua rede (exclui os próprios cabos e o controlador)
    public static List<Block> adjacentBlocks(Location controller) {
        Block controllerBlock = controller.getBlock();
        Set<Block> members = new HashSet<>(cableNetwork(neighbors(controllerBlock)));
        members.add(controllerBlock);

        Set<Block> result = new LinkedHashSet<>();
        for (Block member : members) {
            for (Block neighbor : neighbors(member)) {
                if (!members.contains(neighbor) && loaded(neighbor)) {
                    result.add(neighbor);
                }
            }
        }
        return new ArrayList<>(result);
    }

    public static List<Barrel> getDrives(Location controller) {
        List<Barrel> drives = new ArrayList<>();
        for (Block block : adjacentBlocks(controller)) {
            if (block.getType() == Material.BARREL && StorageDriveBlock.isStorageDrive((Barrel) block.getState())) {
                drives.add((Barrel) block.getState());
            }
        }
        return drives;
    }

    public static List<Dropper> getBuses(Location controller) {
        List<Dropper> buses = new ArrayList<>();
        for (Block block : adjacentBlocks(controller)) {
            if (block.getType() == Material.DROPPER && StorageBusBlock.getType((Dropper) block.getState()) != null) {
                buses.add((Dropper) block.getState());
            }
        }
        return buses;
    }

    public static List<Skull> getWirelessNodes(Location controller) {
        List<Skull> nodes = new ArrayList<>();
        for (Block block : adjacentBlocks(controller)) {
            if (StorageNetworkBlock.isHead(block) && block.getState() instanceof Skull skull
                    && StorageNetworkBlock.getType(skull) == StorageNetworkBlock.NodeType.WIRELESS) {
                nodes.add(skull);
            }
        }
        return nodes;
    }

    // Controladores alcançados por um bloco: encostados nele ou em cabos ligados a ele
    public static Set<Location> findControllers(Block start) {
        return collectControllers(start, true);
    }

    // Só controladores alcançados através de cabos (usado ao posicionar um controlador)
    public static Set<Location> findControllersViaCables(Block start) {
        return collectControllers(start, false);
    }

    private static Set<Location> collectControllers(Block start, boolean includeStart) {
        List<Block> seeds = neighbors(start);
        seeds.add(start);
        Set<Block> sources = new LinkedHashSet<>(cableNetwork(seeds));
        if (includeStart) {
            sources.add(start);
        }

        Set<Location> controllers = new LinkedHashSet<>();
        for (Block source : sources) {
            for (Block neighbor : neighbors(source)) {
                if (neighbor.equals(start) || neighbor.getType() != Material.DISPENSER || !loaded(neighbor)) {
                    continue;
                }
                if (StorageControllerBlock.isStorageController(neighbor.getLocation())) {
                    controllers.add(neighbor.getLocation());
                }
            }
        }
        return controllers;
    }

    // Algum wireless com upgrade da rede cobre a posição do jogador
    public static boolean wirelessCovers(Location controller, Player player) {
        for (Skull node : getWirelessNodes(controller)) {
            int tier = WirelessUpgrade.getTier(StorageNetworkBlock.getUpgrade(node));
            if (tier <= 0) {
                continue;
            }

            int range = WirelessUpgrade.getRange(tier);
            if (range < 0) {
                return true;
            }

            Location nodeLocation = node.getLocation();
            if (nodeLocation.getWorld() == player.getWorld()
                    && nodeLocation.distanceSquared(player.getLocation()) <= (double) range * range) {
                return true;
            }
        }
        return false;
    }
}
