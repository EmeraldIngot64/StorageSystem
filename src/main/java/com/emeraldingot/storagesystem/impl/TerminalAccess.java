package com.emeraldingot.storagesystem.impl;

import com.emeraldingot.storagesystem.block.StorageControllerBlock;
import com.emeraldingot.storagesystem.gui.terminal.StorageSystemGui;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Location;
import org.bukkit.entity.Player;

// Verificações e abertura do terminal, comuns ao item wireless e ao terminal de bloco
public final class TerminalAccess {
    private TerminalAccess() {}

    public static boolean open(Player player, Location controller, boolean craftEnabled) {
        ControllerManager manager = ControllerManager.getInstance();

        if (!StorageControllerBlock.isStorageController(controller)) {
            player.sendMessage(Language.REMOVED_CONTROLLER_MESSAGE);
            manager.removeController(controller);
            return false;
        }

        if (!NetworkAccess.checkAndWarn(player, java.util.List.of(controller))) {
            return false;
        }

        if (!manager.isOnline(controller)) {
            player.sendMessage(Language.PAIRED_CONTROLLER_OFFLINE_MESSAGE);
            return false;
        }

        // Drive aberto por outro jogador: as células podem sair enquanto o terminal usa
        if (manager.isInUse(controller) || manager.isDriveOpen(controller)) {
            player.sendMessage(Language.CONTROLLER_IN_USE_MESSAGE);
            return false;
        }

        StorageCellData data = StorageCellData.fromController(controller);
        data.setCraftEnabled(craftEnabled);
        player.openInventory(StorageSystemGui.getInventory(player, data));
        manager.openController(controller, player);
        return true;
    }
}
