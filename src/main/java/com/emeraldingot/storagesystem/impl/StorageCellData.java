package com.emeraldingot.storagesystem.impl;

import com.emeraldingot.storagesystem.item.CellSettings;
import com.emeraldingot.storagesystem.item.StorageCell;
import com.emeraldingot.storagesystem.listener.gui.TerminalGuiClickListener;
import com.emeraldingot.storagesystem.util.Base64Util;
import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Conjunto de células de um controlador (slot 4 + drives); o terminal enxerga tudo como um só armazenamento
public class StorageCellData {
    private final Location controllerLocation;
    private final List<ItemStack> cells;
    // Terminal de bloco: mostra o botão da mesa de craft
    private boolean craftEnabled;

    public boolean isCraftEnabled() {
        return craftEnabled;
    }

    public void setCraftEnabled(boolean craftEnabled) {
        this.craftEnabled = craftEnabled;
    }

    public StorageCellData(Location controllerLocation, List<ItemStack> cells) {
        this.controllerLocation = controllerLocation;
        this.cells = cells;
    }

    public static StorageCellData fromController(Location location) {
        List<ItemStack> cells = ControllerManager.getInstance().getCells(location);
        for (ItemStack cell : cells) {
            ControllerManager.getInstance().ensureCellId(cell);
        }
        return new StorageCellData(location, cells);
    }

    public Location getControllerLocation() {
        return controllerLocation;
    }

    public List<ItemStack> getCells() {
        return cells;
    }

    // Itens de todas as células, somando os iguais
    public List<ItemStack> getItems() {
        Map<String, ItemStack> merged = new LinkedHashMap<>();

        for (ItemStack cell : cells) {
            for (ItemStack item : DatabaseManager.getInstance().getItemsByCellUUID(StorageCell.getUuid(cell))) {
                String key = item.getType() + ":" + Base64Util.toBase64(item.getItemMeta());
                ItemStack existing = merged.get(key);
                if (existing == null) {
                    merged.put(key, item);
                } else {
                    existing.setAmount(existing.getAmount() + item.getAmount());
                }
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

    // Quantos itens desse tipo ainda cabem no conjunto (só em células que aceitam o item)
    public int fitAmount(ItemStack itemStack) {
        int fits = 0;
        for (ItemStack cell : cellsFor(itemStack)) {
            fits += bytesLeft(cell) / bytesPerItem(itemStack);
        }
        return fits;
    }

    // Guarda na célula de maior prioridade que aceita o item e tem espaço, passando para a próxima quando enche.
    // Se ainda sobrar, um filtro nunca impede o item de voltar para uma célula que já o guarda.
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
    }

    // Retira das células que têm o item, na ordem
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
    }

    private static void changeBytesUsed(ItemStack cell, int delta) {
        ItemMeta cellMeta = cell.getItemMeta();
        int bytesUsed = StorageCell.getBytesUsed(cell);
        cellMeta.getPersistentDataContainer().set(StorageCell.BYTES_USED_KEY, PersistentDataType.INTEGER, bytesUsed + delta);
        cell.setItemMeta(cellMeta);
    }
}
