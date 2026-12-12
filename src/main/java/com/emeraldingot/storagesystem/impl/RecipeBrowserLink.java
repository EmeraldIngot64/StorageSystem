package com.emeraldingot.storagesystem.impl;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.gui.CraftHolder;
import com.emeraldingot.storagesystem.gui.terminal.pages.TerminalCraftPage;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

// Ligação opcional com o RecipeBrowser (por reflexão): escolher uma receita lá e puxá-la para a grade da mesa de craft
public final class RecipeBrowserLink {
    private RecipeBrowserLink() {}

    // Jogadores que saíram da mesa para o navegador; o controlador continua em uso para eles
    private static final Set<UUID> browsing = new HashSet<>();

    public static boolean isBrowsing(Player player) {
        return browsing.contains(player.getUniqueId());
    }

    private static Plugin plugin() {
        Plugin browser = Bukkit.getPluginManager().getPlugin("RecipeBrowser");
        return browser != null && browser.isEnabled() ? browser : null;
    }

    private static Method method(Plugin browser) {
        try {
            return browser.getClass().getMethod("openWithTransfer", Player.class, Consumer.class, Consumer.class, Runnable.class);
        } catch (NoSuchMethodException e) {
            return null; // versão antiga do RecipeBrowser
        }
    }

    public static boolean isAvailable() {
        Plugin browser = plugin();
        return browser != null && method(browser) != null;
    }

    public static void open(Player player, StorageCellData data) {
        Plugin browser = plugin();
        Method open = browser == null ? null : method(browser);
        if (open == null) {
            return;
        }
        Location controller = data.getControllerLocation();

        Consumer<List<List<ItemStack>>> accept = grid -> {
            browsing.remove(player.getUniqueId());
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> reopenWithRecipe(player, data, grid));
        };
        Consumer<Player> back = p -> {
            browsing.remove(p.getUniqueId());
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> reopenWithRecipe(p, data, null));
        };
        Runnable end = () -> {
            browsing.remove(player.getUniqueId());
            ControllerManager manager = ControllerManager.getInstance();
            if (player.equals(manager.getPlayerUsing(controller))) {
                manager.closeController(controller);
            }
        };

        browsing.add(player.getUniqueId());
        try {
            open.invoke(null, player, accept, back, end);
        } catch (ReflectiveOperationException | RuntimeException e) {
            browsing.remove(player.getUniqueId());
            StorageSystem.getInstance().getLogger().warning("Could not open RecipeBrowser: " + e.getMessage());
        }
    }

    // Reabre a mesa de craft; com uma receita, preenche a grade com os itens que o jogador/sistema têm
    private static void reopenWithRecipe(Player player, StorageCellData data, List<List<ItemStack>> grid) {
        Inventory inventory = new TerminalCraftPage(player, data).build();
        if (grid != null && inventory.getHolder() instanceof CraftHolder holder) {
            ItemStack[] ghosts = holder.getGhosts();
            for (int i = 0; i < ghosts.length && i < grid.size(); i++) {
                ghosts[i] = pick(grid.get(i), player, data);
            }
            TerminalCraftPage.refresh(holder);
        }
        player.openInventory(inventory);
    }

    // Entre as opções de um lugar da grade, prefere uma que o jogador tem, depois uma do sistema
    private static ItemStack pick(List<ItemStack> options, Player player, StorageCellData data) {
        if (options == null || options.isEmpty()) {
            return null;
        }
        ItemStack chosen = null;
        for (ItemStack option : options) {
            if (hasInInventory(player, option)) {
                chosen = option;
                break;
            }
        }
        if (chosen == null) {
            for (ItemStack option : options) {
                for (ItemStack stored : data.getItems()) {
                    if (stored.isSimilar(option)) {
                        chosen = option;
                        break;
                    }
                }
                if (chosen != null) {
                    break;
                }
            }
        }
        if (chosen == null) {
            chosen = options.get(0);
        }
        ItemStack ghost = chosen.clone();
        ghost.setAmount(1);
        return ghost;
    }

    private static boolean hasInInventory(Player player, ItemStack option) {
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item != null && item.isSimilar(option)) {
                return true;
            }
        }
        return false;
    }
}
