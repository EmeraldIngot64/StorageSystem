package com.emeraldingot.storagesystem.impl;

import com.emeraldingot.storagesystem.item.StorageCell;
import com.emeraldingot.storagesystem.listener.gui.TerminalGuiClickListener;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// Ferramentas de admin para células cujo item sumiu mas cujo conteúdo continua no banco
public final class CellRecovery {
    private CellRecovery() {}

    // Menor tier em que o conteúdo cabe; se nenhum couber, o maior
    public static StorageCellType chooseTier(int bytesUsed) {
        StorageCellType[] types = StorageCellType.values();
        for (StorageCellType type : types) {
            if (type.getCapacity() >= bytesUsed) {
                return type;
            }
        }
        return types[types.length - 1];
    }

    // Bytes ocupados segundo o banco (mesma conta usada ao guardar itens)
    public static int bytesUsedInDatabase(UUID uuid) {
        int bytes = 0;
        for (ItemStack stack : DatabaseManager.getInstance().getItemsByCellUUID(uuid)) {
            bytes += TerminalGuiClickListener.getScaledByteValue(stack);
        }
        return bytes;
    }

    private static UUID uuidOf(ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return null;
        }
        String raw = item.getItemMeta().getPersistentDataContainer().get(StorageCell.CELL_UUID_KEY, PersistentDataType.STRING);
        if (raw == null) {
            return null;
        }
        try {
            UUID uuid = UUID.fromString(raw);
            return uuid.equals(StorageCell.EMPTY_UUID) ? null : uuid;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Células que dá para localizar agora: inventários e baús de ender de quem está online, e as células dos
     * controllers (e drives ligados) em chunks carregados. Células em baús comuns ou em chunks descarregados
     * não aparecem aqui, então "não localizada" não quer dizer "perdida".
     */
    public static Set<UUID> findLocatedCells() {
        Set<UUID> located = new HashSet<>();

        for (Player player : Bukkit.getOnlinePlayers()) {
            addAll(located, player.getInventory().getContents());
            addAll(located, player.getEnderChest().getContents());
            addAll(located, new ItemStack[]{player.getItemOnCursor()});
        }

        for (Location controller : ControllerManager.getInstance().getControllerLocations()) {
            if (controller.getWorld() == null || !controller.getWorld().isChunkLoaded(controller.getBlockX() >> 4, controller.getBlockZ() >> 4)) {
                continue;
            }
            try {
                List<ItemStack> cells = ControllerManager.getInstance().getCells(controller);
                addAll(located, cells.toArray(new ItemStack[0]));
            } catch (RuntimeException ignored) {
                // controller quebrado ou removido: ignora
            }
        }
        return located;
    }

    private static void addAll(Set<UUID> located, ItemStack[] items) {
        for (ItemStack item : items) {
            UUID uuid = uuidOf(item);
            if (uuid != null) {
                located.add(uuid);
            }
        }
    }
}
