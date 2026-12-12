package com.emeraldingot.storagesystem.command;

import com.emeraldingot.storagesystem.block.StorageNetworkBlock;
import com.emeraldingot.storagesystem.impl.CellRecovery;
import com.emeraldingot.storagesystem.impl.ControllerManager;
import com.emeraldingot.storagesystem.impl.DatabaseManager;
import com.emeraldingot.storagesystem.impl.ItemsGUI;
import com.emeraldingot.storagesystem.impl.NetworkManager;
import com.emeraldingot.storagesystem.impl.StorageCellType;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Set;
import java.util.UUID;

public class StorageSystemCommand implements CommandExecutor {

    private static final int CELLS_PER_LIST = 20;

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("storagesystem.admin")) {
            sender.sendMessage(ChatColor.RED + "You do not have permission to use this command!");
            // returning false will show the command description, which is not necessary
            return true;
        }

        if (args.length < 1) {
            sender.sendMessage(ChatColor.RED + "You must provide at least one argument!");
            return false;
        }

        switch (args[0].toLowerCase()) {
            case "items" -> {
                if (sender instanceof Player player) {
                    player.openInventory(ItemsGUI.getInventory());
                } else {
                    sender.sendMessage(ChatColor.RED + "Only players can open the item list.");
                }
            }
            case "network" -> network(sender);
            case "cells" -> cells(sender, args);
            case "restore" -> restore(sender, args);
            default -> {
                sender.sendMessage(ChatColor.RED + "Unknown subcommand: " + args[0]);
                return false;
            }
        }

        return true;
    }

    // Diagnóstico: mostra o que a rede enxerga a partir do bloco que o jogador está olhando
    private void network(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this subcommand.");
            return;
        }
        Block target = player.getTargetBlockExact(8);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Look at a block.");
            return;
        }
        player.sendMessage(ChatColor.YELLOW + "Block: " + target.getType() + " @ " + target.getX() + "," + target.getY() + "," + target.getZ()
                + " node=" + StorageNetworkBlock.getType(target));
        Set<Location> controllers = NetworkManager.findControllers(target);
        player.sendMessage(ChatColor.YELLOW + "Controllers found: " + controllers.size());
        for (Location controller : controllers) {
            player.sendMessage(ChatColor.GRAY + " controller " + controller.getBlockX() + "," + controller.getBlockY() + "," + controller.getBlockZ()
                    + " cables=" + NetworkManager.cableNetwork(NetworkManager.adjacentBlocks(controller)).size()
                    + " drives=" + NetworkManager.getDrives(controller).size()
                    + " buses=" + NetworkManager.getBuses(controller).size()
                    + " wireless=" + NetworkManager.getWirelessNodes(controller).size()
                    + " cells=" + ControllerManager.getInstance().getCells(controller).size());
        }
    }

    // /storagesystem cells [unlocated]  -> células com itens no banco e se foram localizadas
    private void cells(CommandSender sender, String[] args) {
        boolean onlyUnlocated = args.length > 1 && args[1].equalsIgnoreCase("unlocated");

        List<DatabaseManager.CellSummary> summaries = DatabaseManager.getInstance().getCellSummaries();
        Set<UUID> located = CellRecovery.findLocatedCells();

        int shown = 0;
        int matching = 0;
        sender.sendMessage(ChatColor.YELLOW + "Cells with items in the database"
                + (onlyUnlocated ? " (not located)" : "") + ":");
        for (DatabaseManager.CellSummary summary : summaries) {
            boolean isLocated = located.contains(summary.uuid());
            if (onlyUnlocated && isLocated) {
                continue;
            }
            matching++;
            if (shown >= CELLS_PER_LIST) {
                continue;
            }
            shown++;

            String status = isLocated ? ChatColor.GREEN + "located" : ChatColor.GOLD + "not located";
            String text = ChatColor.GRAY + " " + summary.uuid() + ChatColor.WHITE + "  "
                    + summary.stacks() + " stacks, " + summary.totalItems() + " items  " + status;
            if (sender instanceof Player player) {
                player.spigot().sendMessage(new ComponentBuilder(text)
                        .event(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/storagesystem restore " + summary.uuid()))
                        .event(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new Text("Click to prepare /storagesystem restore")))
                        .create());
            } else {
                sender.sendMessage(text);
            }
        }
        if (matching > shown) {
            sender.sendMessage(ChatColor.GRAY + "... and " + (matching - shown) + " more.");
        }
        sender.sendMessage(ChatColor.DARK_GRAY + "\"Not located\" only means it is not in an online player's inventory/ender chest "
                + "or in a loaded controller; it may be in a chest or an unloaded chunk.");
    }

    // /storagesystem restore <uuid> [force]  -> entrega uma célula com o conteúdo que está no banco
    private void restore(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can receive the restored cell.");
            return;
        }
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /storagesystem restore <cell-uuid> [force]");
            return;
        }

        UUID uuid;
        try {
            uuid = UUID.fromString(args[1]);
        } catch (IllegalArgumentException e) {
            player.sendMessage(ChatColor.RED + "That is not a valid UUID.");
            return;
        }

        if (DatabaseManager.getInstance().getItemsByCellUUID(uuid).isEmpty()) {
            player.sendMessage(ChatColor.RED + "No items are stored for that cell.");
            return;
        }

        boolean force = args.length > 2 && args[2].equalsIgnoreCase("force");
        if (!force && CellRecovery.findLocatedCells().contains(uuid)) {
            player.sendMessage(ChatColor.RED + "That cell still exists in an inventory or controller. A second copy would duplicate its items. "
                    + "Add 'force' only if you are sure the original is gone.");
            return;
        }

        int used = CellRecovery.bytesUsedInDatabase(uuid);
        StorageCellType tier = CellRecovery.chooseTier(used);
        ItemStack cell = tier.getCell().getStack(used, uuid);

        for (ItemStack leftover : player.getInventory().addItem(cell).values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), leftover);
        }

        player.sendMessage(ChatColor.GREEN + "Restored cell " + uuid + " as " + tier.name() + " (" + used + " bytes used).");
        Bukkit.getLogger().info("[StorageSystem] " + player.getName() + " restored cell " + uuid + " as " + tier.name()
                + (force ? " (forced)" : ""));
    }
}
