package com.emeraldingot.storagesystem.impl;

import com.emeraldingot.storagesystem.block.StorageBusBlock;
import com.emeraldingot.storagesystem.item.CellSettings;
import com.emeraldingot.storagesystem.item.StorageCell;
import com.emeraldingot.storagesystem.listener.gui.TerminalGuiClickListener;
import com.emeraldingot.storagesystem.util.Base64Util;
import org.bukkit.Location;
import org.bukkit.block.Dropper;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

// Conjunto de células de um controlador (slot 4 + drives) mais os inventários externos dos buses de
// armazenamento; o terminal enxerga tudo como um só armazenamento
public class StorageCellData {
    // Inventário exposto por um bus de armazenamento, com o filtro desse bus
    public record External(Inventory inventory, StorageBusBlock.BusFilter filter) {}

    private final Location controllerLocation;
    private final List<ItemStack> cells;
    private final List<External> externals;
    // Terminal de bloco: mostra o botão da mesa de craft
    private boolean craftEnabled;

    public boolean isCraftEnabled() {
        return craftEnabled;
    }

    public void setCraftEnabled(boolean craftEnabled) {
        this.craftEnabled = craftEnabled;
    }

    public StorageCellData(Location controllerLocation, List<ItemStack> cells) {
        this(controllerLocation, cells, List.of());
    }

    public StorageCellData(Location controllerLocation, List<ItemStack> cells, List<External> externals) {
        this.controllerLocation = controllerLocation;
        this.cells = cells;
        this.externals = externals;
    }

    public static StorageCellData fromController(Location location) {
        List<ItemStack> cells = ControllerManager.getInstance().getCells(location);
        for (ItemStack cell : cells) {
            ControllerManager.getInstance().ensureCellId(cell);
        }
        return new StorageCellData(location, cells, findExternals(location));
    }

    // Inventários para onde os buses de armazenamento da rede apontam (sem repetir o mesmo inventário)
    private static List<External> findExternals(Location controller) {
        List<External> externals = new ArrayList<>();
        Set<Location> seen = new HashSet<>();
        for (Dropper bus : NetworkManager.getBuses(controller)) {
            StorageBusBlock.BusFilter filter = StorageBusBlock.getFilter(bus);
            if (filter.type() != StorageBusBlock.BusType.STORAGE) {
                continue;
            }
            Inventory inventory = BusManager.targetInventory(bus, controller);
            if (inventory == null) {
                continue;
            }
            Location key = inventory.getLocation();
            if (key != null && !seen.add(key)) {
                continue;
            }
            externals.add(new External(inventory, filter));
        }
        return externals;
    }

    // Mesma rede, sem um inventário (o que um import/export bus está movendo agora)
    public StorageCellData excluding(Inventory inventory) {
        Location excluded = inventory.getLocation();
        List<External> remaining = new ArrayList<>();
        for (External external : externals) {
            // Mesmo objeto, ou mesma posição no mundo (cada getInventory() pode devolver um wrapper novo)
            boolean same = external.inventory() == inventory
                    || (excluded != null && excluded.equals(external.inventory().getLocation()));
            if (!same) {
                remaining.add(external);
            }
        }
        StorageCellData copy = new StorageCellData(controllerLocation, cells, remaining);
        copy.craftEnabled = craftEnabled;
        return copy;
    }

    public Location getControllerLocation() {
        return controllerLocation;
    }

    public List<ItemStack> getCells() {
        return cells;
    }

    public List<External> getExternals() {
        return externals;
    }

    private static void merge(Map<String, ItemStack> merged, ItemStack item) {
        String key = item.getType() + ":" + Base64Util.toBase64(item.getItemMeta());
        ItemStack existing = merged.get(key);
        if (existing == null) {
            merged.put(key, item);
        } else {
            existing.setAmount(existing.getAmount() + item.getAmount());
        }
    }

    // Itens de todas as células e dos inventários externos, somando os iguais
    public List<ItemStack> getItems() {
        Map<String, ItemStack> merged = new LinkedHashMap<>();

        for (ItemStack cell : cells) {
            for (ItemStack item : DatabaseManager.getInstance().getItemsByCellUUID(StorageCell.getUuid(cell))) {
                merge(merged, item);
            }
        }

        for (External external : externals) {
            for (ItemStack stack : external.inventory().getContents()) {
                if (stack == null || stack.getType().isAir() || !external.filter().allows(stack)) {
                    continue;
                }
                merge(merged, stack.clone());
            }
        }

        List<ItemStack> items = new ArrayList<>(merged.values());
        items.sort(Comparator.comparing(ItemStack::getType));
        return items;
    }

    private static int bytesLeft(ItemStack cell) {
        return Math.max(0, StorageCell.getCapacity(cell) - StorageCell.getBytesUsed(cell));
    }

    private static int bytesPerItem(ItemStack itemStack) {
        return 64 / itemStack.getMaxStackSize();
    }

    // Quantos itens desse tipo ainda cabem num inventário externo
    private static int freeSpace(Inventory inventory, ItemStack item) {
        int max = item.getMaxStackSize();
        int space = 0;
        for (ItemStack slot : inventory.getStorageContents()) {
            if (slot == null || slot.getType().isAir()) {
                space += max;
            } else if (slot.isSimilar(item)) {
                space += Math.max(0, max - slot.getAmount());
            }
        }
        return space;
    }

    private static int sum(Map<Integer, ItemStack> leftovers) {
        return leftovers.values().stream().mapToInt(ItemStack::getAmount).sum();
    }

    // Cabe inteiro, considerando que pode ser dividido entre células
    public boolean canFit(ItemStack itemStack) {
        return fitAmount(itemStack) >= itemStack.getAmount();
    }

    // Células que aceitam o item (filtro), da maior para a menor prioridade
    private List<ItemStack> cellsFor(ItemStack itemStack) {
        List<ItemStack> accepting = new ArrayList<>();
        for (ItemStack cell : cells) {
            if (CellSettings.accepts(cell, itemStack.getType())) {
                accepting.add(cell);
            }
        }
        return CellSettings.sortByPriority(accepting, CellSettings::getPriority);
    }

    // Quantos itens desse tipo ainda cabem no conjunto (só em células que aceitam o item, mais os externos)
    public int fitAmount(ItemStack itemStack) {
        int fits = 0;
        for (ItemStack cell : cellsFor(itemStack)) {
            fits += bytesLeft(cell) / bytesPerItem(itemStack);
        }
        for (External external : externals) {
            if (external.filter().allows(itemStack)) {
                fits += freeSpace(external.inventory(), itemStack);
            }
        }
        return fits;
    }

    // Guarda na célula de maior prioridade que aceita o item e tem espaço, passando para a próxima quando enche.
    // Se ainda sobrar, um filtro nunca impede o item de voltar para uma célula que já o guarda; o que restar
    // vai para os inventários externos.
    public void add(ItemStack itemStack) {
        int remaining = itemStack.getAmount();

        List<ItemStack> candidates = cellsFor(itemStack);
        for (ItemStack cell : cells) {
            if (!candidates.contains(cell) && DatabaseManager.getInstance().getCount(StorageCell.getUuid(cell), itemStack) > 0) {
                candidates.add(cell);
            }
        }

        for (ItemStack cell : candidates) {
            if (remaining <= 0) {
                break;
            }

            int amount = Math.min(bytesLeft(cell) / bytesPerItem(itemStack), remaining);
            if (amount <= 0) {
                continue;
            }

            ItemStack part = itemStack.clone();
            part.setAmount(amount);
            changeBytesUsed(cell, TerminalGuiClickListener.getScaledByteValue(part));
            DatabaseManager.getInstance().addItemsToCell(StorageCell.getUuid(cell), part);
            remaining -= amount;
        }

        for (External external : externals) {
            if (remaining <= 0) {
                break;
            }
            if (!external.filter().allows(itemStack)) {
                continue;
            }
            ItemStack part = itemStack.clone();
            part.setAmount(remaining);
            remaining = sum(external.inventory().addItem(part));
        }
    }

    // Retira das células que têm o item, na ordem, e depois dos inventários externos
    public void remove(ItemStack itemStack) {
        int remaining = itemStack.getAmount();

        for (ItemStack cell : cells) {
            if (remaining <= 0) {
                break;
            }

            UUID uuid = StorageCell.getUuid(cell);
            int amount = Math.min(DatabaseManager.getInstance().getCount(uuid, itemStack), remaining);
            if (amount <= 0) {
                continue;
            }

            ItemStack part = itemStack.clone();
            part.setAmount(amount);
            changeBytesUsed(cell, -TerminalGuiClickListener.getScaledByteValue(part));
            DatabaseManager.getInstance().removeItemsFromCell(uuid, part);
            remaining -= amount;
        }

        for (External external : externals) {
            if (remaining <= 0) {
                break;
            }
            if (!external.filter().allows(itemStack)) {
                continue;
            }
            ItemStack part = itemStack.clone();
            part.setAmount(remaining);
            // removeItem devolve o que NÃO conseguiu tirar; só conta o que de fato saiu
            remaining = sum(external.inventory().removeItem(part));
        }
    }

    private static void changeBytesUsed(ItemStack cell, int delta) {
        ItemMeta cellMeta = cell.getItemMeta();
        int bytesUsed = StorageCell.getBytesUsed(cell);
        cellMeta.getPersistentDataContainer().set(StorageCell.BYTES_USED_KEY, PersistentDataType.INTEGER, bytesUsed + delta);
        cell.setItemMeta(cellMeta);
    }
}
