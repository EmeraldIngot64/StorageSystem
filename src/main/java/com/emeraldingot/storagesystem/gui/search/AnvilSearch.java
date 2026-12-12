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

    private static final class Session {
        final StorageCellData data;
        int mode = 3; // 0 = nome, 1 = material, 2 = encantamentos/lore, 3 = tudo
        // Busca só dentro de um material (página de variações); null = busca em tudo
        Material only;
        SearchData origin;
        Session(StorageCellData data) { this.data = data; }
        StorageCellData data() { return data; }
    }

    private static final String[] MODES = {"Item Name", "Material (Item ID)", "Enchantments / Lore / Potion", "Everything"};

    private static final Map<UUID, Session> sessions = new HashMap<>();

    public static boolean hasSession(Player player) {
        return sessions.containsKey(player.getUniqueId());
    }

    public static void open(Player player, StorageCellData data) {
        open(player, data, null, null);
    }

    public static void open(Player player, StorageCellData data, Material only, SearchData origin) {
        AnvilView view = MenuType.ANVIL.create(player, Language.SEARCH_TITLE);
        Session session = new Session(data);
        session.only = only;
        session.origin = origin;
        sessions.put(player.getUniqueId(), session);
        player.openInventory(view);

        // Nome em branco: o campo de texto começa vazio para o jogador só digitar
        ItemStack input = new ItemStack(Material.PAPER);
        ItemMeta meta = input.getItemMeta();
        meta.setDisplayName(" ");
        meta.setLore(List.of(Language.SEARCH_HINT));
        input.setItemMeta(meta);
        view.getTopInventory().setItem(0, input);
        view.getTopInventory().setItem(1, modeItem(session.mode));
        view.getTopInventory().setItem(2, resultItem(""));
        view.setRepairCost(0);
    }

    // Botão do slot do meio: alterna onde a busca procura (nome, ID do material ou ambos)
    private static ItemStack modeItem(int mode) {
        Material icon = switch (mode) {
            case 1 -> Material.GRASS_BLOCK;
            case 2 -> Material.ENCHANTED_BOOK;
            case 3 -> Material.COMPASS;
            default -> Material.NAME_TAG;
        };
        ItemStack item = new ItemStack(icon);
        ItemMeta meta = item.getItemMeta();
        meta.setDisplayName(org.bukkit.ChatColor.AQUA + "Search by: " + org.bukkit.ChatColor.WHITE + MODES[mode]);
        meta.setLore(List.of(org.bukkit.ChatColor.GRAY + "Click to change"));
        item.setItemMeta(meta);
        return item;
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

        // Clicar no botão do meio troca o modo de busca
        if (event.getClickedInventory() == view.getTopInventory() && event.getSlot() == 1) {
            session.mode = (session.mode + 1) % MODES.length;
            view.getTopInventory().setItem(1, modeItem(session.mode));
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_BUTTON_CLICK, 1f, 1f);
            return;
        }

        // Clicar no papel ou no resultado confirma a busca
        if (event.getClickedInventory() != view.getTopInventory() || (event.getSlot() != 0 && event.getSlot() != 2)) {
            return;
        }

        String text = view.getRenameText() == null ? "" : view.getRenameText().strip();
        sessions.remove(player.getUniqueId());
        Inventory top = view.getTopInventory();
        top.setItem(0, null);
        top.setItem(1, null);
        top.setItem(2, null);
        boolean byMaterial = session.mode == 1 || session.mode == 3;
        boolean byName = session.mode == 0 || session.mode == 3;
        boolean byDetails = session.mode == 2 || session.mode == 3;

        StorageCellData data = session.data();
        Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> {
            try {
                SearchData search = text.isBlank() ? null : new SearchData(text, byMaterial, byName, byDetails);
                if (session.only != null) {
                    player.openInventory(new com.emeraldingot.storagesystem.gui.terminal.pages.TerminalVariantsPage(
                            player, data, session.only, 0, search, session.origin).build());
                } else if (search == null) {
                    player.openInventory(new TerminalItemsPage(player, data, 0).build());
                } else {
                    player.openInventory(new TerminalSearchPage(player, data, 0, search).build());
                }
            } catch (Exception e) {
                // Nunca deixa o controlador preso como "em uso" se a busca falhar
                StorageSystem.getInstance().getLogger().log(java.util.logging.Level.SEVERE, "Search failed", e);
                player.closeInventory();
                ControllerManager manager = ControllerManager.getInstance();
                if (player.equals(manager.getPlayerUsing(data.getControllerLocation()))) {
                    manager.closeController(data.getControllerLocation());
                }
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
        event.getInventory().setItem(1, null);
        event.getInventory().setItem(2, null);

        StorageCellData data = session.data();
        Location controller = data.getControllerLocation();
        Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> {
            ControllerManager manager = ControllerManager.getInstance();
            // Só volta se o jogador ainda é quem está usando o controlador
            if (player.isOnline() && player.equals(manager.getPlayerUsing(controller))) {
                if (session.only != null) {
                    player.openInventory(new com.emeraldingot.storagesystem.gui.terminal.pages.TerminalVariantsPage(
                            player, data, session.only, 0, null, session.origin).build());
                } else {
                    player.openInventory(new TerminalItemsPage(player, data, 0).build());
                }
            }
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Desconectou com a bigorna aberta: limpa os itens de enfeite antes que o vanilla os devolva ao jogador
        if (sessions.remove(event.getPlayer().getUniqueId()) != null
                && event.getPlayer().getOpenInventory() instanceof AnvilView view) {
            view.getTopInventory().clear();
        }
        ControllerManager.getInstance().closeAllFor(event.getPlayer());
    }
}
