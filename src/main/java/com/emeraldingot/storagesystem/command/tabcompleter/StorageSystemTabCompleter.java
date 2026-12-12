package com.emeraldingot.storagesystem.command.tabcompleter;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;

public class StorageSystemTabCompleter implements TabCompleter {
    private static final List<String> SUBCOMMANDS = List.of("items", "network", "cells", "restore");

    @Override
    public List<String> onTabComplete(CommandSender commandSender, Command command, String s, String[] strings) {
        List<String> argumentList = new ArrayList<>();

        if (!commandSender.hasPermission("storagesystem.admin")) {
            return argumentList;
        }

        if (strings.length == 1) {
            for (String sub : SUBCOMMANDS) {
                if (sub.startsWith(strings[0].toLowerCase())) {
                    argumentList.add(sub);
                }
            }
        } else if (strings.length == 2 && strings[0].equalsIgnoreCase("cells")) {
            argumentList.add("unlocated");
        } else if (strings.length == 3 && strings[0].equalsIgnoreCase("restore")) {
            argumentList.add("force");
        }

        return argumentList;
    }
}
