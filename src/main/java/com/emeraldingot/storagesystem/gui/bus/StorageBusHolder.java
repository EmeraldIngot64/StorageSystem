package com.emeraldingot.storagesystem.gui.bus;

import org.bukkit.Location;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public class StorageBusHolder implements InventoryHolder {

    private final Location busLocation;

    public StorageBusHolder(Location busLocation) {
        this.busLocation = busLocation;
    }

    public Location getBusLocation() {
        return busLocation;
    }

    @Override
    public Inventory getInventory() {
        return null;
    }
}
