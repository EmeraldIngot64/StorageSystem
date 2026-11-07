package com.emeraldingot.storagesystem.gui.wireless;

import org.bukkit.Location;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class WirelessHolder implements InventoryHolder {
    private final Location location;
    private Inventory inventory;

    public WirelessHolder(Location location) {
        this.location = location;
    }

    public Location getLocation() {
        return location;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
