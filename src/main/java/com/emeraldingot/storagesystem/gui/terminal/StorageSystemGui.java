package com.emeraldingot.storagesystem.gui.terminal;

import com.emeraldingot.storagesystem.gui.GuiButton;
import com.emeraldingot.storagesystem.gui.terminal.pages.TerminalItemsPage;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.HashMap;

public class StorageSystemGui {
    // Chave = ID do botão
    private static HashMap<Player, HashMap<String, GuiButton>> buttonItems = new HashMap<>();

    public static Inventory getInventory(Player player, StorageCellData storageCellData) {

        TerminalItemsPage terminalItemsPage = new TerminalItemsPage(player, storageCellData, 0);

        return terminalItemsPage.build();
    }

    public static HashMap<String, GuiButton> getButtonItems(Player player) {
        if (!buttonItems.containsKey(player)) {
            buttonItems.put(player, new HashMap<>());
        }

        return buttonItems.get(player);
    }

    public static void registerButton(Player player, GuiButton button) {
        getButtonItems(player).put(button.getId(), button);
    }

    public static GuiButton getButton(Player player, ItemStack itemStack) {
        String id = GuiButton.getId(itemStack);
        return id == null ? null : getButtonItems(player).get(id);
    }
}
