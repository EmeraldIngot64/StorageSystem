package com.emeraldingot.storagesystem.gui;

import com.emeraldingot.storagesystem.impl.StorageCellData;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

// Tela de craft do terminal de bloco; a grade guarda itens "fantasma" (o jogador não perde nada ao posicionar)
public class CraftHolder extends StorageSystemHolder {
    private final ItemStack[] ghosts = new ItemStack[9];
    private Inventory inventory;

    public CraftHolder(StorageCellData storageCellData) {
        super(storageCellData, 0);
    }

    public ItemStack[] getGhosts() {
        return ghosts;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
