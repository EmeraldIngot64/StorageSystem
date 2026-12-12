package com.emeraldingot.storagesystem.command;

import com.emeraldingot.storagesystem.block.StorageNetworkBlock;
import com.emeraldingot.storagesystem.impl.CellRecovery;
import com.emeraldingot.storagesystem.item.CellSettings;
import com.emeraldingot.storagesystem.impl.ControllerManager;
import com.emeraldingot.storagesystem.impl.DatabaseManager;
import com.emeraldingot.storagesystem.impl.ItemsGUI;
import com.emeraldingot.storagesystem.impl.NetworkAccess;
import com.emeraldingot.storagesystem.impl.NetworkInfo;
import com.emeraldingot.storagesystem.impl.NetworkManager;
import com.emeraldingot.storagesystem.impl.StorageCellType;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.hover.content.Text;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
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
    // Subcomandos que jogadores comuns (storagesystem.use) podem usar sobre a própria rede
    private static final Set<String> PLAYER_SUBCOMMANDS = Set.of("trust", "untrust", "owner", "info", "priority", "filter", "autocraft", "keep");

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean playerSubcommand = args.length > 0 && PLAYER_SUBCOMMANDS.contains(args[0].toLowerCase());
        if (!sender.hasPermission(playerSubcommand ? "storagesystem.use" : "storagesystem.admin")) {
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
            case "trust" -> trust(sender, args, true);
            case "untrust" -> trust(sender, args, false);
            case "owner" -> owner(sender);
            case "info" -> info(sender);
            case "priority" -> priority(sender, args);
            case "filter" -> filter(sender, args);
            case "claim" -> claim(sender, args);
            case "unclaim" -> unclaim(sender);
            case "pattern" -> pattern(sender, args);
            case "autocraft" -> autocraft(sender, args);
            case "keep" -> keep(sender, args);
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

    // ---------- Redes privadas ----------

    // Controller da rede que o jogador está olhando (o próprio controller, um cabo, drive, bus...)
    private Location targetController(Player player) {
        Block target = player.getTargetBlockExact(8);
        if (target == null) {
            player.sendMessage(ChatColor.RED + "Look at a block of the storage network.");
            return null;
        }
        Set<Location> controllers = NetworkManager.findControllers(target);
        if (controllers.isEmpty()) {
            player.sendMessage(ChatColor.RED + "That block is not connected to a controller.");
            return null;
        }
        return controllers.iterator().next();
    }

    private String nameOf(UUID uuid) {
        if (uuid == null) {
            return "nobody";
        }
        String name = Bukkit.getOfflinePlayer(uuid).getName();
        return name != null ? name : uuid.toString();
    }

    // /storagesystem owner -> dono e jogadores de confiança da rede à vista
    private void owner(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this subcommand.");
            return;
        }
        Location controller = targetController(player);
        if (controller == null) {
            return;
        }
        UUID owner = NetworkAccess.getOwner(controller);
        if (owner == null) {
            player.sendMessage(ChatColor.YELLOW + "This network has no owner: anyone can use it.");
            return;
        }
        StringBuilder trusted = new StringBuilder();
        for (UUID id : NetworkAccess.getTrusted(controller)) {
            if (trusted.length() > 0) {
                trusted.append(", ");
            }
            trusted.append(nameOf(id));
        }
        player.sendMessage(ChatColor.YELLOW + "Owner: " + ChatColor.WHITE + nameOf(owner)
                + ChatColor.YELLOW + "  Trusted: " + ChatColor.WHITE + (trusted.length() == 0 ? "none" : trusted));
    }

    // /storagesystem trust|untrust <jogador> -> só o dono (ou admin) mexe na lista
    private void trust(CommandSender sender, String[] args, boolean add) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this subcommand.");
            return;
        }
        if (args.length < 2) {
            player.sendMessage(ChatColor.RED + "Usage: /storagesystem " + args[0] + " <player>");
            return;
        }
        Location controller = targetController(player);
        if (controller == null) {
            return;
        }

        UUID owner = NetworkAccess.getOwner(controller);
        if (owner == null) {
            player.sendMessage(ChatColor.YELLOW + "This network has no owner, so it is open to everyone. Ask an admin to /storagesystem claim it.");
            return;
        }
        if (!owner.equals(player.getUniqueId()) && !player.hasPermission("storagesystem.admin")) {
            player.sendMessage(ChatColor.RED + "Only the owner of this network can change who is trusted.");
            return;
        }

        org.bukkit.OfflinePlayer target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            target = Bukkit.getOfflinePlayer(args[1]);
            if (!target.hasPlayedBefore()) {
                player.sendMessage(ChatColor.RED + "Player " + args[1] + " has never joined this server.");
                return;
            }
        }
        if (target.getUniqueId().equals(owner)) {
            player.sendMessage(ChatColor.RED + "The owner always has access.");
            return;
        }

        Set<UUID> trusted = NetworkAccess.getTrusted(controller);
        boolean changed = add ? trusted.add(target.getUniqueId()) : trusted.remove(target.getUniqueId());
        if (!changed) {
            player.sendMessage(ChatColor.YELLOW + args[1] + (add ? " is already trusted." : " was not trusted."));
            return;
        }
        NetworkAccess.setTrusted(controller, trusted);
        player.sendMessage(ChatColor.GREEN + args[1] + (add ? " can now use this network." : " can no longer use this network."));
    }

    // /storagesystem claim [jogador] -> admin define o dono de uma rede (ex.: controllers antigos, sem dono)
    private void claim(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this subcommand.");
            return;
        }
        Location controller = targetController(player);
        if (controller == null) {
            return;
        }

        UUID newOwner = player.getUniqueId();
        if (args.length > 1) {
            org.bukkit.OfflinePlayer target = Bukkit.getPlayerExact(args[1]);
            if (target == null) {
                target = Bukkit.getOfflinePlayer(args[1]);
                if (!target.hasPlayedBefore()) {
                    player.sendMessage(ChatColor.RED + "Player " + args[1] + " has never joined this server.");
                    return;
                }
            }
            newOwner = target.getUniqueId();
        }

        NetworkAccess.setOwner(controller, newOwner);
        player.sendMessage(ChatColor.GREEN + "Network owner is now " + nameOf(newOwner) + ".");
        Bukkit.getLogger().info("[StorageSystem] " + player.getName() + " set the owner of the controller at "
                + controller.getBlockX() + "," + controller.getBlockY() + "," + controller.getBlockZ() + " to " + nameOf(newOwner));
    }

    // /storagesystem unclaim -> admin abre a rede a todos de novo
    private void unclaim(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this subcommand.");
            return;
        }
        Location controller = targetController(player);
        if (controller == null) {
            return;
        }
        NetworkAccess.setOwner(controller, null);
        player.sendMessage(ChatColor.GREEN + "This network is open to everyone again.");
    }

    // ---------- Status da rede ----------

    // /storagesystem info -> resumo da rede à vista: dono, online, células, ocupação e peças ligadas
    private void info(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this subcommand.");
            return;
        }
        Location controller = targetController(player);
        if (controller == null) {
            return;
        }
        if (!NetworkAccess.checkAndWarn(player, java.util.List.of(controller))) {
            return;
        }

        ControllerManager manager = ControllerManager.getInstance();
        List<ItemStack> cells = manager.getCells(controller);

        UUID owner = NetworkAccess.getOwner(controller);
        player.sendMessage(ChatColor.GOLD + "" + ChatColor.BOLD + "Storage network"
                + ChatColor.RESET + ChatColor.GRAY + " @ " + controller.getBlockX() + "," + controller.getBlockY() + "," + controller.getBlockZ());
        player.sendMessage(ChatColor.YELLOW + "Status: " + (cells.isEmpty() ? ChatColor.RED + "OFFLINE (no cells)" : ChatColor.GREEN + "ONLINE")
                + ChatColor.YELLOW + "   Owner: " + ChatColor.WHITE + (owner == null ? "none (open)" : nameOf(owner)));
        player.sendMessage(ChatColor.YELLOW + "Cables: " + ChatColor.WHITE
                + NetworkManager.cableNetwork(NetworkManager.adjacentBlocks(controller)).size()
                + ChatColor.YELLOW + "  Drives: " + ChatColor.WHITE + NetworkManager.getDrives(controller).size()
                + ChatColor.YELLOW + "  Buses: " + ChatColor.WHITE + NetworkManager.getBuses(controller).size()
                + ChatColor.YELLOW + "  Wireless: " + ChatColor.WHITE + NetworkManager.getWirelessNodes(controller).size());

        long totalUsed = 0;
        long totalCapacity = 0;
        int index = 1;
        for (ItemStack cell : cells) {
            int used = com.emeraldingot.storagesystem.item.StorageCell.getBytesUsed(cell);
            int capacity = com.emeraldingot.storagesystem.item.StorageCell.getCapacity(cell);
            totalUsed += used;
            totalCapacity += capacity;

            int percent = NetworkInfo.percent(used, capacity);
            String type = cell.getItemMeta().getPersistentDataContainer().get(
                    com.emeraldingot.storagesystem.item.StorageCell.CELL_TYPE_KEY, org.bukkit.persistence.PersistentDataType.STRING);
            player.sendMessage(ChatColor.GRAY + " " + index++ + ". " + ChatColor.WHITE + (type == null ? "?" : type.replace("CELL_", ""))
                    + " " + NetworkInfo.colorFor(percent) + NetworkInfo.bar(used, capacity, 12)
                    + ChatColor.GRAY + " " + percent + "% (" + used + "/" + capacity + ")");
        }

        if (!cells.isEmpty()) {
            int percent = NetworkInfo.percent(totalUsed, totalCapacity);
            player.sendMessage(ChatColor.YELLOW + "Total: " + NetworkInfo.colorFor(percent) + NetworkInfo.bar(totalUsed, totalCapacity, 20)
                    + ChatColor.GRAY + " " + percent + "% (" + totalUsed + "/" + totalCapacity + " bytes)");
        }
    }

    // ---------- Prioridade e filtro da célula na mão ----------

    private ItemStack heldCell(Player player) {
        ItemStack held = player.getInventory().getItemInMainHand();
        if (!com.emeraldingot.storagesystem.item.StorageCell.isStorageCell(held)) {
            player.sendMessage(ChatColor.RED + "Hold a storage cell in your main hand.");
            return null;
        }
        return held;
    }

    // /storagesystem priority <numero>  -> células de maior prioridade recebem os itens primeiro (padrão 0)
    private void priority(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this subcommand.");
            return;
        }
        ItemStack cell = heldCell(player);
        if (cell == null) {
            return;
        }
        if (args.length < 2) {
            player.sendMessage(ChatColor.YELLOW + "Priority of this cell: " + CellSettings.getPriority(cell)
                    + ChatColor.GRAY + "  (/storagesystem priority <" + CellSettings.MIN_PRIORITY + ".." + CellSettings.MAX_PRIORITY + ">)");
            return;
        }
        int value;
        try {
            value = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            player.sendMessage(ChatColor.RED + "Priority must be a whole number.");
            return;
        }
        CellSettings.setPriority(cell, value);
        player.getInventory().setItemInMainHand(cell);
        player.sendMessage(ChatColor.GREEN + "Priority set to " + CellSettings.getPriority(cell) + ". Higher priority cells receive items first.");
    }

    // /storagesystem filter add|remove [material] | clear | list  -> a célula só recebe os materiais do filtro
    private void filter(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this subcommand.");
            return;
        }
        ItemStack cell = heldCell(player);
        if (cell == null) {
            return;
        }
        String action = args.length > 1 ? args[1].toLowerCase() : "list";
        Set<String> filter = CellSettings.getFilter(cell);

        switch (action) {
            case "list" -> player.sendMessage(ChatColor.YELLOW + "Filter: " + ChatColor.WHITE
                    + (filter.isEmpty() ? "none (accepts everything)" : String.join(", ", filter)));
            case "clear" -> {
                CellSettings.setFilter(cell, new java.util.LinkedHashSet<>());
                player.getInventory().setItemInMainHand(cell);
                player.sendMessage(ChatColor.GREEN + "Filter cleared: this cell accepts everything again.");
            }
            case "add", "remove" -> {
                org.bukkit.Material material = null;
                if (args.length > 2) {
                    material = org.bukkit.Material.matchMaterial(args[2]);
                } else {
                    ItemStack offHand = player.getInventory().getItemInOffHand();
                    if (!offHand.getType().isAir()) {
                        material = offHand.getType();
                    }
                }
                if (material == null || !material.isItem() || material.isAir()) {
                    player.sendMessage(ChatColor.RED + "Give a valid item name, or hold the item in your off hand.");
                    return;
                }
                boolean add = action.equals("add");
                boolean changed = add ? filter.add(material.toString()) : filter.remove(material.toString());
                if (!changed) {
                    player.sendMessage(ChatColor.YELLOW + material.toString() + (add ? " is already in the filter." : " was not in the filter."));
                    return;
                }
                CellSettings.setFilter(cell, filter);
                player.getInventory().setItemInMainHand(cell);
                player.sendMessage(ChatColor.GREEN + (add ? "Added " : "Removed ") + material.toString()
                        + ". Items already stored stay in the cell; the filter only affects new items.");
            }
            default -> player.sendMessage(ChatColor.RED + "Usage: /storagesystem filter <add|remove|clear|list> [item]");
        }
    }

    // ---------- Padrões e craft automático ----------

    private static Material parseMaterial(String name) {
        Material material = Material.matchMaterial(name);
        return material != null && material.isItem() && !material.isAir() ? material : null;
    }

    // /storagesystem pattern <item> [receita]  -> (admin) cria um padrão pronto, sem gastar Blank Pattern; jogadores usam o codificador do terminal
    private void pattern(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this subcommand.");
            return;
        }
        if (args.length < 2) {
            player.sendMessage(ChatColor.YELLOW + "Usage: /storagesystem pattern <item> [recipe number]");
            return;
        }
        Material material = parseMaterial(args[1]);
        if (material == null) {
            player.sendMessage(ChatColor.RED + "Unknown item: " + args[1]);
            return;
        }

        var options = com.emeraldingot.storagesystem.crafting.PatternRecipeFactory.recipesFor(material);
        if (options.isEmpty()) {
            player.sendMessage(ChatColor.RED + "There is no simple crafting recipe for " + material.name().toLowerCase() + ".");
            return;
        }

        int index = 0;
        if (args.length >= 3) {
            try {
                index = Integer.parseInt(args[2]) - 1;
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "The recipe number must be a whole number.");
                return;
            }
        }
        if (index < 0 || index >= options.size()) {
            player.sendMessage(ChatColor.RED + "Choose a recipe from 1 to " + options.size() + ".");
            return;
        }
        if (args.length < 3 && options.size() > 1) {
            player.sendMessage(ChatColor.YELLOW + "" + options.size() + " recipes make this item; using #1. "
                    + "Use /storagesystem pattern " + args[1] + " <2.." + options.size() + "> for another.");
        }

        var chosen = options.get(index);
        ItemStack pattern = com.emeraldingot.storagesystem.crafting.CraftingPattern.create(chosen.getValue(), chosen.getKey());
        var leftover = player.getInventory().addItem(pattern);
        leftover.values().forEach(item -> player.getWorld().dropItem(player.getLocation(), item));
        player.sendMessage(ChatColor.GREEN + "Pattern created. Put it in a Storage Drive of the network.");
    }

    // /storagesystem autocraft <item> [quantidade]  -> fabrica usando os padrões da rede e o que há guardado
    private void autocraft(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this subcommand.");
            return;
        }
        if (args.length < 2) {
            player.sendMessage(ChatColor.YELLOW + "Usage: /storagesystem autocraft <item> [amount]");
            return;
        }
        Material material = parseMaterial(args[1]);
        if (material == null) {
            player.sendMessage(ChatColor.RED + "Unknown item: " + args[1]);
            return;
        }
        int amount = 1;
        if (args.length >= 3) {
            try {
                amount = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "The amount must be a whole number.");
                return;
            }
        }
        if (amount < 1 || amount > 100_000) {
            player.sendMessage(ChatColor.RED + "The amount must be between 1 and 100000.");
            return;
        }

        Location controller = targetController(player);
        if (controller == null) {
            return;
        }
        if (!NetworkAccess.checkAndWarn(player, List.of(controller))) {
            return;
        }
        if (!ControllerManager.getInstance().isOnline(controller)) {
            player.sendMessage(ChatColor.RED + "The network is offline: it has no storage cell.");
            return;
        }
        if (ControllerManager.getInstance().isDriveOpen(controller)
                || ControllerManager.getInstance().getControllersInUse().contains(controller)) {
            player.sendMessage(ChatColor.RED + "The network is in use right now. Try again in a moment.");
            return;
        }

        var recipes = com.emeraldingot.storagesystem.crafting.PatternStorage.collect(controller);
        if (recipes.isEmpty()) {
            player.sendMessage(ChatColor.RED + "No crafting patterns in this network. Encode one in the terminal (Pattern Encoder button) and put it in a drive.");
            return;
        }

        var data = com.emeraldingot.storagesystem.impl.StorageCellData.fromController(controller);
        var result = com.emeraldingot.storagesystem.crafting.AutoCraft.run(data, recipes, material, amount);
        var plan = result.plan();
        if (!result.success()) {
            player.sendMessage(ChatColor.RED + plan.reason());
            plan.missing().forEach((name, missing) -> player.sendMessage(ChatColor.GRAY + " - missing "
                    + ChatColor.WHITE + missing + "x " + name.toLowerCase().replace('_', ' ')));
            return;
        }

        player.sendMessage(ChatColor.GREEN + "Crafted " + amount + "x " + material.name().toLowerCase().replace('_', ' ')
                + ChatColor.GRAY + " in " + plan.crafts() + " crafting step(s).");
        for (ItemStack item : result.overflow()) {
            player.getInventory().addItem(item).values().forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
        }
        if (!result.overflow().isEmpty()) {
            player.sendMessage(ChatColor.YELLOW + "The storage is full: some of the result was given to you.");
        }
    }

    // /storagesystem keep <item> <quantidade> | keep remove <item> | keep list
    // A rede mantém essa quantidade do item em estoque, fabricando a diferença com os padrões
    private void keep(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can use this subcommand.");
            return;
        }
        Location controller = targetController(player);
        if (controller == null || !NetworkAccess.checkAndWarn(player, List.of(controller))) {
            return;
        }
        var targets = com.emeraldingot.storagesystem.crafting.KeepStock.get(controller);

        if (args.length < 2 || args[1].equalsIgnoreCase("list")) {
            if (targets.isEmpty()) {
                player.sendMessage(ChatColor.YELLOW + "No stock targets. Use /storagesystem keep <item> <amount>.");
                return;
            }
            player.sendMessage(ChatColor.YELLOW + "The network keeps in stock:");
            targets.forEach((material, amount) -> player.sendMessage(ChatColor.GRAY + " - " + ChatColor.WHITE + amount + "x "
                    + material.name().toLowerCase().replace('_', ' ')));
            return;
        }

        boolean remove = args[1].equalsIgnoreCase("remove");
        String name = remove ? (args.length > 2 ? args[2] : "") : args[1];
        Material material = parseMaterial(name);
        if (material == null) {
            player.sendMessage(ChatColor.RED + "Usage: /storagesystem keep <item> <amount>  |  keep remove <item>  |  keep list");
            return;
        }

        int amount = 0;
        if (!remove) {
            if (args.length < 3) {
                player.sendMessage(ChatColor.RED + "Usage: /storagesystem keep <item> <amount>");
                return;
            }
            try {
                amount = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                player.sendMessage(ChatColor.RED + "The amount must be a whole number.");
                return;
            }
        }

        if (!com.emeraldingot.storagesystem.crafting.KeepStock.set(controller, material, amount)) {
            player.sendMessage(ChatColor.RED + "A network can keep at most "
                    + com.emeraldingot.storagesystem.crafting.KeepStock.MAX_TARGETS + " items in stock.");
            return;
        }
        String pretty = material.name().toLowerCase().replace('_', ' ');
        if (amount <= 0) {
            player.sendMessage(ChatColor.GREEN + "The network no longer keeps " + pretty + " in stock.");
        } else {
            player.sendMessage(ChatColor.GREEN + "The network will keep " + Math.min(amount, com.emeraldingot.storagesystem.crafting.KeepStock.MAX_AMOUNT)
                    + "x " + pretty + " in stock" + ChatColor.GRAY + " (it crafts the difference from the patterns in the drives).");
        }
    }
}
