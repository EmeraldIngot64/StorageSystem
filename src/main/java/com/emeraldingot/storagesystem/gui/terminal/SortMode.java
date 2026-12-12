package com.emeraldingot.storagesystem.gui.terminal;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

// Ordem da lista do terminal, lembrada por jogador enquanto o servidor está ligado
public enum SortMode {
    QUANTITY_DESC("Quantity (most to least)"),
    QUANTITY_ASC("Quantity (least to most)"),
    NAME("Name (A-Z)");

    public final String label;

    SortMode(String label) {
        this.label = label;
    }

    public SortMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    private static final Map<UUID, SortMode> modes = new HashMap<>();

    public static SortMode get(Player player) {
        return modes.getOrDefault(player.getUniqueId(), QUANTITY_DESC);
    }

    public static void set(Player player, SortMode mode) {
        modes.put(player.getUniqueId(), mode);
    }
}
