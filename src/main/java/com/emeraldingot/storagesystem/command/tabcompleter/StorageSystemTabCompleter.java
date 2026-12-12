package com.emeraldingot.storagesystem.command.tabcompleter;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;

public class StorageSystemTabCompleter implements TabCompleter {
    private static final List<String> PLAYER_SUBCOMMANDS = List.of("trust", "untrust", "owner", "info");
    private static final List<String> ADMIN_SUBCOMMANDS = List.of("items", "network", "cells", "restore", "claim", "unclaim");

    @Override
    public List<String> onTabComplete(CommandSender commandSender, Command command, String s, String[] strings) {
        List<String> argumentList = new ArrayList<>();

        boolean admin = commandSender.hasPermission("storagesystem.admin");
        if (!admin && !commandSender.hasPermission("storagesystem.use")) {
            return argumentList;
        }

        if (strings.length == 1) {
            String typed = strings[0].toLowerCase();
            for (String sub : PLAYER_SUBCOMMANDS) {
                if (sub.startsWith(typed)) {
                    argumentList.add(sub);
                }
            }
            if (admin) {
                for (String sub : ADMIN_SUBCOMMANDS) {
                    if (sub.startsWith(typed)) {
                        argumentList.add(sub);
                    }
                }
            }
        } else if (strings.length == 2) {
            String sub = strings[0].toLowerCase();
            if (List.of("trust", "untrust").contains(sub) || (admin && sub.equals("claim"))) {
                return null; // nomes dos jogadores online
            }
            if (admin && sub.equals("cells")) {
                argumentList.add("unlocated");
            }
        } else if (strings.length == 3 && admin && strings[0].equalsIgnoreCase("restore")) {
            argumentList.add("force");
        }

        return argumentList;
    }
}
