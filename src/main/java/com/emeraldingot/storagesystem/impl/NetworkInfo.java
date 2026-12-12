package com.emeraldingot.storagesystem.impl;

import org.bukkit.ChatColor;

// Formatação do /storagesystem info; sem Bukkit além de ChatColor, para poder ser testada
public final class NetworkInfo {
    private NetworkInfo() {}

    public static int percent(long used, long capacity) {
        if (capacity <= 0) {
            return 0;
        }
        long value = used * 100 / capacity;
        return (int) Math.max(0, Math.min(100, value));
    }

    // Barra de largura fixa: ██████░░░░
    public static String bar(long used, long capacity, int width) {
        int filled = (int) Math.round(width * percent(used, capacity) / 100.0);
        // Qualquer uso aparece, mesmo que menos de uma casa
        if (used > 0 && filled == 0) {
            filled = 1;
        }
        filled = Math.min(filled, width);
        return "█".repeat(filled) + "░".repeat(width - filled);
    }

    // Verde até 70%, amarelo até 90%, vermelho acima
    public static ChatColor colorFor(int percent) {
        if (percent >= 90) {
            return ChatColor.RED;
        }
        if (percent >= 70) {
            return ChatColor.YELLOW;
        }
        return ChatColor.GREEN;
    }
}
