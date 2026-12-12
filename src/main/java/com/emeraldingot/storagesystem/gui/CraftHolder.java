package com.emeraldingot.storagesystem.gui;

import com.emeraldingot.storagesystem.impl.StorageCellData;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

// Tela de craft do terminal de bloco; a grade guarda itens "fantasma" (o jogador não perde nada ao posicionar)
public class CraftHolder extends StorageSystemHolder {
    private final ItemStack[] ghosts = new ItemStack[9];
    private Inventory inventory;
    private org.bukkit.entity.Player player;
    private boolean useSystem = true;

    public CraftHolder(StorageCellData storageCellData) {
        super(storageCellData, 0);
    }

    public org.bukkit.entity.Player getPlayer() {
        return player;
    }

    public void setPlayer(org.bukkit.entity.Player player) {
        this.player = player;
    }

    // Se os ingredientes que faltam no inventário podem sair do sistema
    public boolean isUseSystem() {
        return useSystem;
    }

    public void setUseSystem(boolean useSystem) {
        this.useSystem = useSystem;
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
