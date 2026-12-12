package com.emeraldingot.storagesystem.gui.autocraft;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.crafting.AutoCraft;
import com.emeraldingot.storagesystem.crafting.AutoCraftService;
import com.emeraldingot.storagesystem.crafting.KeepStock;
import com.emeraldingot.storagesystem.crafting.PatternRecipe;
import com.emeraldingot.storagesystem.crafting.PatternStorage;
import com.emeraldingot.storagesystem.gui.StorageSystemHolder;
import com.emeraldingot.storagesystem.gui.terminal.pages.TerminalItemsPage;
import com.emeraldingot.storagesystem.impl.ControllerManager;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.view.AnvilView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Tela de craft automático do terminal: lista o que os padrões da rede sabem fazer; clicar abre uma bigorna onde
 * o jogador digita a quantidade (clique esquerdo: fabricar agora; direito: manter essa quantidade em estoque).
 */
public class AutocraftGui implements Listener {

    private static final int PER_PAGE = 45;
    private static final int PREVIOUS = 45;
    private static final int BACK = 49;
    private static final int NEXT = 53;

    private static final class ListHolder implements InventoryHolder {
        final StorageCellData data;
        final int page;
        final List<Material> entries;

        ListHolder(StorageCellData data, int page, List<Material> entries) {
            this.data = data;
            this.page = page;
            this.entries = entries;
        }

        @Override
        public Inventory getInventory() {
            return null;
        }
    }

    private enum Mode { CRAFT, KEEP }

    private record Prompt(StorageCellData data, Material material, Mode mode, int page) {}

    private static final Map<UUID, Prompt> prompts = new HashMap<>();

    // O terminal não pode soltar o controlador enquanto o jogador está numa destas telas
    public static boolean isOpen(Player player) {
        return prompts.containsKey(player.getUniqueId())
                || player.getOpenInventory().getTopInventory().getHolder() instanceof ListHolder;
    }

    // ---------- Lista ----------

    public static void openList(Player player, StorageCellData data, int page) {
        Location controller = data.getControllerLocation();
        List<PatternRecipe> recipes = PatternStorage.collect(controller);

        // Uma entrada por item que algum padrão produz
        TreeMap<String, Material> outputs = new TreeMap<>();
        for (PatternRecipe recipe : recipes) {
            Material material = Material.matchMaterial(recipe.output());
            if (material != null && material.isItem() && !material.isAir()) {
                outputs.put(material.name(), material);
            }
        }
        List<Material> entries = new ArrayList<>(outputs.values());
        int pages = Math.max(1, (int) Math.ceil(entries.size() / (double) PER_PAGE));
        int current = Math.max(0, Math.min(page, pages - 1));

        Inventory inventory = Bukkit.createInventory(new ListHolder(data, current, entries), 54,
                ChatColor.DARK_GRAY + "Autocraft (" + (current + 1) + "/" + pages + ")");

        Map<String, Integer> stock = AutoCraft.stockOf(data);
        Map<Material, Integer> targets = KeepStock.get(controller);

        for (int i = 0; i < PER_PAGE; i++) {
            int index = current * PER_PAGE + i;
            if (index >= entries.size()) {
                break;
            }
            Material material = entries.get(index);
            ItemStack icon = new ItemStack(material);
            ItemMeta meta = icon.getItemMeta();
            meta.setLore(List.of(
                    ChatColor.GRAY + "In storage: " + ChatColor.WHITE + stock.getOrDefault(material.name(), 0),
                    targets.containsKey(material)
                            ? ChatColor.GRAY + "Kept in stock: " + ChatColor.GREEN + targets.get(material)
                            : ChatColor.GRAY + "Kept in stock: " + ChatColor.DARK_GRAY + "no",
                    "",
                    ChatColor.YELLOW + "Left click: " + ChatColor.WHITE + "craft an amount now",
                    ChatColor.YELLOW + "Right click: " + ChatColor.WHITE + "set the amount to keep in stock"));
            icon.setItemMeta(meta);
            inventory.setItem(i, icon);
        }

        inventory.setItem(BACK, named(Material.ARROW, ChatColor.YELLOW + "Back to the terminal"));
        if (current > 0) {
            inventory.setItem(PREVIOUS, named(Material.SPECTRAL_ARROW, ChatColor.YELLOW + "Previous page"));
        }
        if (current < pages - 1) {
            inventory.setItem(NEXT, named(Material.SPECTRAL_ARROW, ChatColor.YELLOW + "Next page"));
        }
        if (entries.isEmpty()) {
            inventory.setItem(22, named(Material.BARRIER, ChatColor.RED + "No patterns in this network",
                    ChatColor.GRAY + "Encode one with the Pattern Encoder",
                    ChatColor.GRAY + "and put it in a Storage Drive."));
        }
        player.openInventory(inventory);
    }

    private static ItemStack named(Material material, String name, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.setItemName(name);
        if (lore.length > 0) {
            meta.setLore(List.of(lore));
        }
        item.setItemMeta(meta);
        return item;
    }

    // ---------- Bigorna para digitar a quantidade ----------

    private static void openPrompt(Player player, StorageCellData data, Material material, Mode mode, int page) {
        String title = (mode == Mode.CRAFT ? "Craft: " : "Keep in stock: ") + AutoCraftService.pretty(material);
        AnvilView view = MenuType.ANVIL.create(player, title);
        prompts.put(player.getUniqueId(), new Prompt(data, material, mode, page));
        player.openInventory(view);

        ItemStack input = new ItemStack(Material.PAPER);
        ItemMeta meta = input.getItemMeta();
        meta.setDisplayName(" ");
        meta.setLore(List.of(ChatColor.GRAY + "Type the amount, then click the result",
                mode == Mode.KEEP ? ChatColor.GRAY + "0 stops keeping this item" : ChatColor.GRAY + "Up to " + AutoCraftService.MAX_AMOUNT));
        input.setItemMeta(meta);
        view.getTopInventory().setItem(0, input);
        view.getTopInventory().setItem(2, resultItem(mode, material, ""));
        view.setRepairCost(0);
    }

    static Integer parse(String text, Mode mode) {
        return parseAmount(text, mode == Mode.KEEP);
    }

    // null se não for um número válido; allowZero é o modo "manter em estoque" (0 desliga a meta)
    public static Integer parseAmount(String text, boolean allowZero) {
        try {
            int value = Integer.parseInt(text.strip());
            int min = allowZero ? 0 : 1;
            return value >= min && value <= AutoCraftService.MAX_AMOUNT ? value : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static ItemStack resultItem(Mode mode, Material material, String text) {
        Integer amount = parse(text, mode);
        ItemStack result = new ItemStack(Material.PAPER);
        ItemMeta meta = result.getItemMeta();
        if (amount == null) {
            meta.setDisplayName(ChatColor.RED + "Type a number");
        } else if (mode == Mode.CRAFT) {
            meta.setDisplayName(ChatColor.GREEN + "Craft " + amount + "x " + AutoCraftService.pretty(material));
        } else {
            meta.setDisplayName(amount == 0
                    ? ChatColor.GREEN + "Stop keeping " + AutoCraftService.pretty(material)
                    : ChatColor.GREEN + "Keep " + amount + "x " + AutoCraftService.pretty(material) + " in stock");
        }
        result.setItemMeta(meta);
        return result;
    }

    @EventHandler
    public void onPrepare(PrepareAnvilEvent event) {
        Prompt prompt = prompts.get(event.getView().getPlayer().getUniqueId());
        if (prompt == null || !(event.getView() instanceof AnvilView view)) {
            return;
        }
        event.setResult(resultItem(prompt.mode(), prompt.material(), view.getRenameText() == null ? "" : view.getRenameText()));
        view.setRepairCost(0);
    }

    // ---------- Cliques ----------

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        Prompt prompt = prompts.get(player.getUniqueId());
        if (prompt != null && event.getView() instanceof AnvilView view) {
            event.setCancelled(true);
            if (event.getClickedInventory() != view.getTopInventory() || (event.getSlot() != 0 && event.getSlot() != 2)) {
                return;
            }
            Integer amount = parse(view.getRenameText() == null ? "" : view.getRenameText(), prompt.mode());
            if (amount == null) {
                player.sendMessage(ChatColor.RED + "Type a whole number"
                        + (prompt.mode() == Mode.KEEP ? " from 0 to " : " from 1 to ") + AutoCraftService.MAX_AMOUNT + ".");
                return;
            }
            prompts.remove(player.getUniqueId());
            view.getTopInventory().clear();
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> {
                apply(player, prompt, amount);
                openList(player, prompt.data(), prompt.page());
            });
            return;
        }

        if (!(event.getView().getTopInventory().getHolder() instanceof ListHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }

        int slot = event.getSlot();
        if (slot == BACK) {
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () ->
                    player.openInventory(new TerminalItemsPage(player, holder.data, 0).build()));
        } else if (slot == PREVIOUS && holder.page > 0) {
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> openList(player, holder.data, holder.page - 1));
        } else if (slot == NEXT && (holder.page + 1) * PER_PAGE < holder.entries.size()) {
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> openList(player, holder.data, holder.page + 1));
        } else if (slot < PER_PAGE && holder.page * PER_PAGE + slot < holder.entries.size()) {
            Material material = holder.entries.get(holder.page * PER_PAGE + slot);
            Mode mode = event.getClick() == ClickType.RIGHT || event.getClick() == ClickType.SHIFT_RIGHT ? Mode.KEEP : Mode.CRAFT;
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> openPrompt(player, holder.data, material, mode, holder.page));
        }
    }

    private static void apply(Player player, Prompt prompt, int amount) {
        Location controller = prompt.data().getControllerLocation();
        if (prompt.mode() == Mode.CRAFT) {
            AutoCraftService.run(player, prompt.data(), PatternStorage.collect(controller), prompt.material(), amount);
            return;
        }
        if (!KeepStock.set(controller, prompt.material(), amount)) {
            player.sendMessage(ChatColor.RED + "A network can keep at most " + KeepStock.MAX_TARGETS + " items in stock.");
        } else if (amount == 0) {
            player.sendMessage(ChatColor.GREEN + "The network no longer keeps " + AutoCraftService.pretty(prompt.material()) + " in stock.");
        } else {
            player.sendMessage(ChatColor.GREEN + "The network will keep " + amount + "x " + AutoCraftService.pretty(prompt.material()) + " in stock.");
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (prompts.containsKey(event.getWhoClicked().getUniqueId())
                || event.getView().getTopInventory().getHolder() instanceof ListHolder) {
            event.setCancelled(true);
        }
    }

    // Esc na bigorna: volta para a lista; esc na lista: solta o controlador, a não ser que outra tela tenha aberto
    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        Prompt prompt = prompts.get(player.getUniqueId());

        if (prompt != null && event.getView() instanceof AnvilView) {
            prompts.remove(player.getUniqueId());
            top.clear();
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> {
                if (player.isOnline() && player.equals(ControllerManager.getInstance().getPlayerUsing(prompt.data().getControllerLocation()))) {
                    openList(player, prompt.data(), prompt.page());
                }
            });
            return;
        }

        if (top.getHolder() instanceof ListHolder holder) {
            Location controller = holder.data.getControllerLocation();
            Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () -> {
                InventoryHolder now = player.getOpenInventory().getTopInventory().getHolder();
                boolean elsewhere = now instanceof ListHolder
                        || (now instanceof StorageSystemHolder other && other.getStorageCellData().getControllerLocation().equals(controller))
                        || prompts.containsKey(player.getUniqueId());
                ControllerManager manager = ControllerManager.getInstance();
                if (!elsewhere && player.equals(manager.getPlayerUsing(controller))) {
                    ControllerManager.getInstance().recalculateUsed(controller);
                    manager.closeController(controller);
                }
            });
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Desconectou com a bigorna aberta: limpa os itens de enfeite antes que o vanilla os devolva ao jogador
        if (prompts.remove(event.getPlayer().getUniqueId()) != null && event.getPlayer().getOpenInventory() instanceof AnvilView view) {
            view.getTopInventory().clear();
        }
    }
}
