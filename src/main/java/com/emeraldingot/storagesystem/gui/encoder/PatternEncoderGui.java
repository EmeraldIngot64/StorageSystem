package com.emeraldingot.storagesystem.gui.encoder;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.crafting.CompostRules;
import com.emeraldingot.storagesystem.crafting.PatternEncoding;
import com.emeraldingot.storagesystem.crafting.PatternEncoding.Encoded;
import com.emeraldingot.storagesystem.crafting.PatternEncoding.Station;
import com.emeraldingot.storagesystem.item.BlankPattern;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.CraftingInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Codificador de padrões, aberto pelo terminal. Usa as telas de verdade do Minecraft (mesa de craft, fornalha...),
 * então o recipe book e o JEI preenchem a grade normalmente. Ao fechar a tela, a receita montada é gravada num
 * Blank Pattern do inventário do jogador.
 */
public class PatternEncoderGui implements Listener {

    private static final int[] STATION_SLOTS = {10, 11, 12, 14, 15, 16};
    private static final int COMPOSTER_INPUT = 13;

    private static final class ChooserHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private static final class ComposterHolder implements InventoryHolder {
        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private record Session(Station station, Inventory top) {}

    private static final Map<UUID, Session> sessions = new HashMap<>();

    public static boolean isEncoding(Player player) {
        return sessions.containsKey(player.getUniqueId());
    }

    // ---------- Abertura ----------

    public static void openChooser(Player player) {
        if (!hasBlank(player)) {
            player.sendMessage(ChatColor.RED + "You need a Blank Pattern in your inventory (craft one with a Storage Core in the center).");
            return;
        }
        Inventory inventory = Bukkit.createInventory(new ChooserHolder(), 27, ChatColor.DARK_GRAY + "Pattern Encoder");
        Station[] stations = Station.values();
        for (int i = 0; i < stations.length; i++) {
            ItemStack icon = new ItemStack(stations[i].icon);
            ItemMeta meta = icon.getItemMeta();
            meta.setItemName(ChatColor.YELLOW + stations[i].label);
            meta.setLore(List.of(ChatColor.GRAY + "Set up the recipe, then close the screen",
                    ChatColor.GRAY + "to write it on a Blank Pattern."));
            icon.setItemMeta(meta);
            inventory.setItem(STATION_SLOTS[i], icon);
        }
        player.openInventory(inventory);
    }

    private static void openStation(Player player, Station station) {
        String title = ChatColor.DARK_GRAY + "Encode: " + station.label;
        if (station == Station.COMPOSTER) {
            Inventory inventory = Bukkit.createInventory(new ComposterHolder(), 27, title);
            ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
            ItemMeta meta = filler.getItemMeta();
            meta.setHideTooltip(true);
            filler.setItemMeta(meta);
            for (int i = 0; i < 27; i++) {
                inventory.setItem(i, filler);
            }
            inventory.setItem(COMPOSTER_INPUT, null);
            sessions.put(player.getUniqueId(), new Session(station, inventory));
            player.openInventory(inventory);
            player.sendMessage(ChatColor.YELLOW + "Click a compostable item to choose it, then close the screen.");
            return;
        }

        var view = switch (station) {
            case CRAFTING -> MenuType.CRAFTING.create(player, title);
            case FURNACE -> MenuType.FURNACE.create(player, title);
            case BLAST_FURNACE -> MenuType.BLAST_FURNACE.create(player, title);
            case SMOKER -> MenuType.SMOKER.create(player, title);
            default -> MenuType.STONECUTTER.create(player, title);
        };
        sessions.put(player.getUniqueId(), new Session(station, view.getTopInventory()));
        player.openInventory(view);
        player.sendMessage(ChatColor.YELLOW + "Set up the recipe (JEI and the recipe book work here), then close the screen.");
    }

    // ---------- Eventos ----------

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        Inventory top = event.getView().getTopInventory();

        if (top.getHolder() instanceof ChooserHolder) {
            event.setCancelled(true);
            if (event.getClickedInventory() != top) {
                return;
            }
            Station[] stations = Station.values();
            for (int i = 0; i < stations.length; i++) {
                if (STATION_SLOTS[i] == event.getSlot()) {
                    Station chosen = stations[i];
                    Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> openStation(player, chosen));
                }
            }
            return;
        }

        Session session = sessions.get(player.getUniqueId());
        if (session == null || session.top() != top) {
            return;
        }

        if (session.station() == Station.COMPOSTER) {
            event.setCancelled(true);
            ItemStack picked = null;
            if (event.getClickedInventory() == top) {
                if (event.getSlot() == COMPOSTER_INPUT) {
                    picked = event.getCursor() != null && !event.getCursor().getType().isAir() ? event.getCursor() : null;
                    if (picked == null) {
                        top.setItem(COMPOSTER_INPUT, null);
                        return;
                    }
                }
            } else {
                picked = event.getCurrentItem();
            }
            if (picked == null || picked.getType().isAir()) {
                return;
            }
            if (!CompostRules.isCompostable(picked.getType())) {
                player.sendMessage(ChatColor.RED + "That item cannot be composted.");
                return;
            }
            ItemStack ghost = new ItemStack(picked.getType());
            ItemMeta meta = ghost.getItemMeta();
            meta.setLore(List.of(ChatColor.GRAY + "" + CompostRules.itemsPerBoneMeal(picked.getType()) + " of these make 1 bone meal"));
            ghost.setItemMeta(meta);
            top.setItem(COMPOSTER_INPUT, ghost);
            return;
        }

        // O resultado é só uma prévia: não pode ser retirado
        if (event.getClickedInventory() == top && event.getSlot() == resultSlot(session.station())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (top.getHolder() instanceof ChooserHolder || top.getHolder() instanceof ComposterHolder) {
            event.setCancelled(true);
            return;
        }
        Session session = sessions.get(event.getWhoClicked().getUniqueId());
        if (session != null && session.top() == top && event.getRawSlots().contains(resultSlot(session.station()))) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        Session session = sessions.get(player.getUniqueId());
        if (session == null || session.top() != event.getView().getTopInventory()) {
            return;
        }
        sessions.remove(player.getUniqueId());

        Inventory top = session.top();
        Encoded encoded = switch (session.station()) {
            case CRAFTING -> PatternEncoding.crafting(((CraftingInventory) top).getMatrix(), player.getWorld());
            case FURNACE, BLAST_FURNACE, SMOKER -> PatternEncoding.cooking(session.station(), top.getItem(0));
            case STONECUTTER -> PatternEncoding.stonecutting(top.getItem(0), top.getItem(1));
            case COMPOSTER -> PatternEncoding.composter(top.getItem(COMPOSTER_INPUT));
        };

        // A fornalha não devolve o que ficou nela ao fechar; o resto o próprio jogo devolve
        if (session.station() == Station.FURNACE || session.station() == Station.BLAST_FURNACE || session.station() == Station.SMOKER) {
            for (int slot = 0; slot < 2; slot++) {
                ItemStack left = top.getItem(slot);
                if (left != null && !left.getType().isAir()) {
                    top.setItem(slot, null);
                    give(player, left);
                }
            }
        }

        if (encoded == null) {
            player.sendMessage(ChatColor.RED + "No valid recipe was set up, so nothing was encoded. "
                    + "Only simple recipes with plain items are supported.");
            return;
        }
        finish(player, encoded);
    }

    private static void finish(Player player, Encoded encoded) {
        ItemStack[] contents = player.getInventory().getStorageContents();
        for (int slot = 0; slot < contents.length; slot++) {
            if (BlankPattern.isBlank(contents[slot])) {
                ItemStack blank = contents[slot];
                blank.setAmount(blank.getAmount() - 1);
                player.getInventory().setItem(slot, blank.getAmount() <= 0 ? null : blank);
                give(player, PatternEncoding.toItem(encoded));
                player.sendMessage(ChatColor.GREEN + "Pattern encoded: " + encoded.recipe().outputAmount() + "x "
                        + encoded.recipe().output().toLowerCase().replace('_', ' ') + " (" + encoded.station() + "). "
                        + "Put it in a Storage Drive of the network.");
                return;
            }
        }
        player.sendMessage(ChatColor.RED + "You no longer have a Blank Pattern, so nothing was encoded.");
    }

    private static void give(Player player, ItemStack item) {
        player.getInventory().addItem(item).values().forEach(rest -> player.getWorld().dropItem(player.getLocation(), rest));
    }

    private static boolean hasBlank(Player player) {
        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (BlankPattern.isBlank(item)) {
                return true;
            }
        }
        return false;
    }

    private static int resultSlot(Station station) {
        return switch (station) {
            case CRAFTING -> 0;
            case FURNACE, BLAST_FURNACE, SMOKER -> 2;
            case STONECUTTER -> 1;
            case COMPOSTER -> -1;
        };
    }
}
