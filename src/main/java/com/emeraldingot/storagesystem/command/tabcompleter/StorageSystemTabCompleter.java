package com.emeraldingot.storagesystem.command.tabcompleter;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.ArrayList;
import java.util.List;

public class StorageSystemTabCompleter implements TabCompleter {
    private static final List<String> PLAYER_SUBCOMMANDS = List.of("trust", "untrust", "owner", "info", "priority", "filter", "autocraft", "keep");
    private static final List<String> ADMIN_SUBCOMMANDS = List.of("items", "network", "cells", "restore", "claim", "unclaim", "pattern");
    private static final int MAX_SUGGESTIONS = 40;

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
            if (sub.equals("pattern") || sub.equals("autocraft") || sub.equals("keep")) {
                String typed = strings[1].toLowerCase();
                for (Material material : Material.values()) {
                    if (material.isItem() && !material.isAir() && !material.name().startsWith("LEGACY_")
                            && material.name().toLowerCase().startsWith(typed)) {
                        argumentList.add(material.name().toLowerCase());
                        if (argumentList.size() >= MAX_SUGGESTIONS) {
                            break;
                        }
                    }
                }
            }
            if (sub.equals("filter")) {
                for (String action : List.of("add", "remove", "clear", "list")) {
                    if (action.startsWith(strings[1].toLowerCase())) {
                        argumentList.add(action);
                    }
                }
            }
        } else if (strings.length == 3) {
            String sub = strings[0].toLowerCase();
            if (admin && sub.equals("restore")) {
                argumentList.add("force");
            }
            if (sub.equals("filter") && List.of("add", "remove").contains(strings[1].toLowerCase())) {
                String typed = strings[2].toLowerCase();
                for (Material material : Material.values()) {
                    if (material.isItem() && !material.isAir() && !material.name().startsWith("LEGACY_")
                            && material.name().toLowerCase().startsWith(typed)) {
                        argumentList.add(material.name().toLowerCase());
                        if (argumentList.size() >= MAX_SUGGESTIONS) {
                            break;
                        }
                    }
                }
            }
        }

        return argumentList;
    }
}
