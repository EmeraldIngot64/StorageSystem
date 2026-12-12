package com.emeraldingot.storagesystem.command;

import com.emeraldingot.storagesystem.impl.ItemsGUI;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class StorageSystemCommand implements CommandExecutor {


    @Override
    public boolean onCommand(CommandSender commandSender, Command command, String s, String[] strings) {
        if (!commandSender.hasPermission("storagesystem.admin")) {
            commandSender.sendMessage(ChatColor.RED + "You do not have permission to use this command!");
            // returning false will show the command description, which is not necessary
            return true;
        }

        if (strings.length < 1) {
            commandSender.sendMessage(ChatColor.RED + "You must provide at least one argument!");
            return false;
        }

        if (strings[0].equals("items")) {
            ((Player) commandSender).openInventory(ItemsGUI.getInventory());
        }

        // Diagnóstico: mostra o que a rede enxerga a partir do bloco que o jogador está olhando
        if (strings[0].equals("network") && commandSender instanceof Player player) {
            org.bukkit.block.Block target = player.getTargetBlockExact(8);
            if (target == null) {
                player.sendMessage(ChatColor.RED + "Look at a block.");
                return true;
            }
            player.sendMessage(ChatColor.YELLOW + "Block: " + target.getType() + " @ " + target.getX() + "," + target.getY() + "," + target.getZ()
                    + " node=" + com.emeraldingot.storagesystem.block.StorageNetworkBlock.getType(target));
            java.util.Set<org.bukkit.Location> controllers = com.emeraldingot.storagesystem.impl.NetworkManager.findControllers(target);
            player.sendMessage(ChatColor.YELLOW + "Controllers found: " + controllers.size());
            for (org.bukkit.Location controller : controllers) {
                player.sendMessage(ChatColor.GRAY + " controller " + controller.getBlockX() + "," + controller.getBlockY() + "," + controller.getBlockZ()
                        + " cables=" + com.emeraldingot.storagesystem.impl.NetworkManager.cableNetwork(
                                com.emeraldingot.storagesystem.impl.NetworkManager.adjacentBlocks(controller)).size()
                        + " drives=" + com.emeraldingot.storagesystem.impl.NetworkManager.getDrives(controller).size()
                        + " buses=" + com.emeraldingot.storagesystem.impl.NetworkManager.getBuses(controller).size()
                        + " wireless=" + com.emeraldingot.storagesystem.impl.NetworkManager.getWirelessNodes(controller).size()
                        + " cells=" + com.emeraldingot.storagesystem.impl.ControllerManager.getInstance().getCells(controller).size());
            }
        }

        return true;
    }

}