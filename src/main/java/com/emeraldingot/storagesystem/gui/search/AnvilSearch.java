package com.emeraldingot.storagesystem.gui.search;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.gui.terminal.pages.TerminalItemsPage;
import com.emeraldingot.storagesystem.gui.terminal.pages.TerminalSearchPage;
import com.emeraldingot.storagesystem.impl.ControllerManager;
import com.emeraldingot.storagesystem.impl.SearchData;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.view.AnvilView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Busca digitada na tela da bigorna, aberta por cima do terminal
public class AnvilSearch implements Listener {

    private record Session(StorageCellData data) {}

    private static final Map<UUID, Session> sessions = new HashMap<>();

    public static boolean hasSession(Player player) {
        return sessions.containsKey(player.getUniqueId());
    }

    public static void open(Player player, StorageCellData data) {
        AnvilView view = MenuType.ANVIL.create(player, Language.SEARCH_TITLE);
        sessions.put(player.getUniqueId(), new Session(data));
        player.openInventory(view);

        // Nome em branco: o campo de texto começa vazio para o jogador só digitar
        ItemStack input = new ItemStack(Material.PAPER);
        ItemMeta meta = input.getItemMeta();
        meta.setDisplayName(" ");
        meta.setLore(List.of(Language.SEARCH_HINT));
        input.setItemMeta(meta);
        view.getTopInventory().setItem(0, input);
        view.getTopInventory().setItem(2, resultItem(""));
        view.setRepairCost(0);
    }

    private static ItemStack resultItem(String text) {
        ItemStack result = new ItemStack(Material.PAPER);
        ItemMeta meta = result.getItemMeta();
        meta.setDisplayName(Language.SEARCH_RESULT + text.strip());
        meta.setLore(List.of(Language.SEARCH_HINT));
        result.setItemMeta(meta);
        return result;
    }

    @EventHandler
    public void onPrepare(PrepareAnvilEvent event) {
        if (!(event.getView() instanceof AnvilView view) || !sessions.containsKey(event.getView().getPlayer().getUniqueId())) {
            return;
        }
        String text = view.getRenameText() == null ? "" : view.getRenameText();
        event.setResult(resultItem(text));
        view.setRepairCost(0);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView() instanceof AnvilView view) || !(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        Session session = sessions.get(player.getUniqueId());
        if (session == null) {
            return;
        }

        event.setCancelled(true);

        // Clicar no papel ou no resultado confirma a busca
        if (event.getClickedInventory() != view.getTopInventory() || (event.getSlot() != 0 && event.getSlot() != 2)) {
            return;
        }

        String text = view.getRenameText() == null ? "" : view.getRenameText().strip();
        sessions.remove(player.getUniqueId());
        Inventory top = view.getTopInventory();
        top.setItem(0, null);
        top.setItem(2, null);

        StorageCellData data = session.data();
        Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> {
            if (text.isBlank()) {
                player.openInventory(new TerminalItemsPage(player, data, 0).build());
            } else {
                player.openInventory(new TerminalSearchPage(player, data, 0, new SearchData(text, true, true)).build());
            }
        });
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView() instanceof AnvilView && sessions.containsKey(event.getWhoClicked().getUniqueId())) {
            event.setCancelled(true);
        }
    }

    // Esc na bigorna: nada do papel vai para o jogador e o terminal volta
    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getView() instanceof AnvilView) || !(event.getPlayer() instanceof Player player)) {
            return;
        }
        Session session = sessions.remove(player.getUniqueId());
        if (session == null) {
            return;
        }

        event.getInventory().setItem(0, null);
        event.getInventory().setItem(2, null);

        StorageCellData data = session.data();
        Location controller = data.getControllerLocation();
        Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> {
            ControllerManager manager = ControllerManager.getInstance();
            // Só volta se o jogador ainda é quem está usando o controlador
            if (player.isOnline() && player.equals(manager.getPlayerUsing(controller))) {
                player.openInventory(new TerminalItemsPage(player, data, 0).build());
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sessions.remove(event.getPlayer().getUniqueId());
        ControllerManager.getInstance().closeAllFor(event.getPlayer());
    }
}
