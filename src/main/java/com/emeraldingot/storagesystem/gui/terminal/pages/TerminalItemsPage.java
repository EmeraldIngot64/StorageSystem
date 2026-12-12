package com.emeraldingot.storagesystem.gui.terminal.pages;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.gui.GuiButton;
import com.emeraldingot.storagesystem.gui.StorageSystemHolder;
import com.emeraldingot.storagesystem.gui.terminal.StorageSystemGui;
import com.emeraldingot.storagesystem.gui.search.AnvilSearch;
import com.emeraldingot.storagesystem.impl.DatabaseManager;
import com.emeraldingot.storagesystem.impl.SearchData;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.langauge.Language;
import com.emeraldingot.storagesystem.util.SkullUtil;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.net.MalformedURLException;
import java.util.ArrayList;
import java.util.List;

public class TerminalItemsPage extends AbstractTerminalPage {

    public static final int[] NAVIGATION_BAR = {45, 46, 47, 48, 49, 50, 51, 52, 53};
    public static final int FINAL_PAGE_SLOT = 44;

    private static final String PREVIOUS_PAGE_TEXTURE = "http://textures.minecraft.net/texture/528b8cf405eaf606a0210f0303b013179f8f12eaa95824129ebeef9e44b68230";
    private static final String FIRST_PAGE_TEXTURE = "http://textures.minecraft.net/texture/902ac2617482f61bad194f7bcb8b993431040eb40bd1b663ad41e98f3b324d26";
    private static final String NEXT_PAGE_TEXTURE = "http://textures.minecraft.net/texture/5dcda6e3c6dca7e9b8b6ba3febf5cd0917f997b64b2aef18c3f773765e3a579";
    private static final String LAST_PAGE_TEXTURE = "http://textures.minecraft.net/texture/6befd502ee9cce11fcf8c5713fc02b49787bd9ab8b10ed129043f6ca8f4e207d";

    // First item slot is 0, e.g. 0 to 44 is 45 stacks
    private static final int STACKS_PER_PAGE = FINAL_PAGE_SLOT + 1;

    int pageNumber;

    public TerminalItemsPage(Player player, StorageCellData storageCellData, int pageNumber) {
        super(player, storageCellData);

        this.pageNumber = pageNumber;
    }

    @Override
    public Inventory build() {
//        Inventory inventory = Bukkit.createInventory(new StorageSystemHolder(), 54, Language.STORAGE_SYSTEM_TITLE);
        List<ItemStack> cellItems = com.emeraldingot.storagesystem.gui.terminal.StackDisplay.group(storageCellData.getItems(), player);
        int pageCount = getPageCount(cellItems);

        // first page is index 0, add 1 to look correct in the UI
        String title = Language.STORAGE_SYSTEM_TITLE + " (" + (pageNumber + 1) + "/" + pageCount + ")";
        Inventory inventory = Bukkit.createInventory(new StorageSystemHolder(storageCellData, pageNumber), 54, title);

        ItemStack spacer = new ItemStack(Material.WHITE_STAINED_GLASS_PANE);
        ItemMeta spacerMeta = spacer.getItemMeta();
        spacerMeta.setHideTooltip(true);
        spacer.setItemMeta(spacerMeta);


        for (int slot : NAVIGATION_BAR) {
            inventory.setItem(slot, spacer);
        }

        ItemStack searchSign = new ItemStack(Material.SPRUCE_SIGN);
        ItemMeta signMeta = searchSign.getItemMeta();
        signMeta.setItemName(Language.SEARCH_ITEMS);
        searchSign.setItemMeta(signMeta);

        GuiButton searchButton = new GuiButton(
                searchSign,
                event -> {
                    // Abre no tick seguinte, depois do clique ser cancelado
                    Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () ->
                            AnvilSearch.open(player, storageCellData));
                }
        );
        StorageSystemGui.registerButton(player, searchButton);

        inventory.setItem(49, searchSign);

        // Terminal de bloco: abre a mesa de craft ligada ao sistema
        if (storageCellData.isCraftEnabled()) {
            ItemStack craftItem = new ItemStack(Material.CRAFTING_TABLE);
            ItemMeta craftMeta = craftItem.getItemMeta();
            craftMeta.setItemName(Language.CRAFT_BUTTON);
            craftItem.setItemMeta(craftMeta);

            GuiButton craftButton = new GuiButton(
                    craftItem,
                    event -> Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () ->
                            player.openInventory(new TerminalCraftPage(player, storageCellData).build()))
            );
            StorageSystemGui.registerButton(player, craftButton);
            inventory.setItem(47, craftItem);
        }

        ItemStack autocraftItem = new ItemStack(Material.KNOWLEDGE_BOOK);
        ItemMeta autocraftMeta = autocraftItem.getItemMeta();
        autocraftMeta.setItemName(org.bukkit.ChatColor.GOLD + "Autocraft");
        autocraftMeta.setLore(List.of(org.bukkit.ChatColor.GRAY + "Craft from the network's patterns", org.bukkit.ChatColor.GRAY + "or keep an amount in stock"));
        autocraftItem.setItemMeta(autocraftMeta);
        GuiButton autocraftButton = new GuiButton(
                autocraftItem,
                event -> Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () ->
                        com.emeraldingot.storagesystem.gui.autocraft.AutocraftGui.openList(player, storageCellData, 0))
        );
        StorageSystemGui.registerButton(player, autocraftButton);
        inventory.setItem(48, autocraftItem);

        ItemStack encoderItem = new ItemStack(Material.WRITABLE_BOOK);
        ItemMeta encoderMeta = encoderItem.getItemMeta();
        encoderMeta.setItemName(org.bukkit.ChatColor.YELLOW + "Pattern Encoder");
        encoderMeta.setLore(List.of(org.bukkit.ChatColor.GRAY + "Write a recipe on a Blank Pattern"));
        encoderItem.setItemMeta(encoderMeta);
        GuiButton encoderButton = new GuiButton(
                encoderItem,
                event -> Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () ->
                        com.emeraldingot.storagesystem.gui.encoder.PatternEncoderGui.openChooser(player))
        );
        StorageSystemGui.registerButton(player, encoderButton);
        inventory.setItem(51, encoderItem);

        populateItems(inventory, cellItems, pageNumber);

        createNavigationButtons(inventory, player, storageCellData, pageCount, pageNumber, null);


        return inventory;
    }

    // Cada tipo de item ocupa um slot (a lista já vem agrupada por StackDisplay.group)
    public static int getPageCount(List<ItemStack> itemStacks) {
        return Math.max(1, (int) Math.ceil(itemStacks.size() / (double) STACKS_PER_PAGE));
    }

    // Redesenha só a grade de itens, mantendo a tela aberta (e o item no cursor do jogador)
    public static void refreshGrid(Player player, StorageSystemHolder holder, Inventory top) {
        if (holder.getVariantsOf() != null) {
            TerminalVariantsPage.populate(top, player, holder);
            return;
        }
        List<ItemStack> items = holder.getStorageCellData().getItems();
        SearchData search = holder.getSearchData();
        if (search != null) {
            items = TerminalSearchPage.filterList(items, player.getLocale(), search);
        }
        for (int slot = 0; slot < STACKS_PER_PAGE; slot++) {
            top.setItem(slot, null);
        }
        populateItems(top, com.emeraldingot.storagesystem.gui.terminal.StackDisplay.group(items, player), holder.getPageNumber());
    }

    public static void populateItems(Inventory inventory, List<ItemStack> itemStacks, int pageNumber) {

        List<ItemStack> items = itemStacks;

        // subtract one because first page should start at index 0
        // since last page index is 44, 1 * 45 is onto the next page
        int startIndex = pageNumber * STACKS_PER_PAGE;
        // either the rest of the list or the start + a whole new page
        int endIndex = Math.min(items.size(), startIndex + STACKS_PER_PAGE);


        for (int i = startIndex; i < endIndex; i++) {
            // i will be the absolute position in the list
            // this is done so that it sets items at the top of the inventory
            int distanceFromStart = i - startIndex;
            inventory.setItem(distanceFromStart, items.get(i));
        }

    }

    public static java.util.function.IntFunction<Inventory> opener(Player player, StorageCellData storageCellData, SearchData searchData) {
        return page -> searchData == null
                ? new TerminalItemsPage(player, storageCellData, page).build()
                : new TerminalSearchPage(player, storageCellData, page, searchData).build();
    }

    public static void createPageNavButton(Inventory inventory, Player player, StorageCellData storageCellData, int pageNumber, String url, String name, SearchData searchData, int slot) {
        createPageNavButton(inventory, player, pageNumber, url, name, opener(player, storageCellData, searchData), slot);
    }

    public static void createPageNavButton(Inventory inventory, Player player, int pageNumber, String url, String name, java.util.function.IntFunction<Inventory> opener, int slot) {
        ItemStack navigationItem;
        try {
            navigationItem = SkullUtil.createPlayerHead(url);
        } catch (MalformedURLException e) {
            throw new RuntimeException(e);
        }

        ItemMeta itemMeta = navigationItem.getItemMeta();
        itemMeta.setDisplayName(name);

        navigationItem.setItemMeta(itemMeta);
        GuiButton navigationButton = new GuiButton(navigationItem, event -> player.openInventory(opener.apply(pageNumber)));

        StorageSystemGui.registerButton(player, navigationButton);

        inventory.setItem(slot, navigationItem);
    }

    // Botão que alterna a ordem da lista: quantidade (maior→menor), quantidade (menor→maior) e nome
    private static void createSortButton(Inventory inventory, Player player, int pageNumber, java.util.function.IntFunction<Inventory> opener) {
        com.emeraldingot.storagesystem.gui.terminal.SortMode current = com.emeraldingot.storagesystem.gui.terminal.SortMode.get(player);

        ItemStack sortItem = new ItemStack(Material.COMPARATOR);
        ItemMeta sortMeta = sortItem.getItemMeta();
        sortMeta.setItemName(org.bukkit.ChatColor.AQUA + "Sort: " + org.bukkit.ChatColor.WHITE + current.label);
        List<String> lore = new ArrayList<>();
        for (com.emeraldingot.storagesystem.gui.terminal.SortMode mode : com.emeraldingot.storagesystem.gui.terminal.SortMode.values()) {
            lore.add((mode == current ? org.bukkit.ChatColor.GREEN + "> " : org.bukkit.ChatColor.GRAY + "  ") + mode.label);
        }
        lore.add("");
        lore.add(org.bukkit.ChatColor.GRAY + "Click to change");
        sortMeta.setLore(lore);
        sortItem.setItemMeta(sortMeta);

        GuiButton sortButton = new GuiButton(
                sortItem,
                event -> {
                    com.emeraldingot.storagesystem.gui.terminal.SortMode.set(player, current.next());
                    player.openInventory(opener.apply(pageNumber));
                }
        );
        StorageSystemGui.registerButton(player, sortButton);
        inventory.setItem(50, sortItem);
    }

    public static void createNavigationButtons(Inventory inventory, Player player, StorageCellData storageCellData, int pageCount, int pageNumber, SearchData searchData) {
        createNavigationButtons(inventory, player, pageCount, pageNumber, opener(player, storageCellData, searchData));
    }

    public static void createNavigationButtons(Inventory inventory, Player player, int pageCount, int pageNumber, java.util.function.IntFunction<Inventory> opener) {

        createSortButton(inventory, player, pageNumber, opener);

        // Button rules:
        // - Should only show first page button when there is more than 1 page before the current
        // - Should only show last page button when there is more than 1 page after the current
        // - Should only show next page button if there is at least 1 page after the current
        // - Should only show previous page button if there is at least 1 page before the current


        if (pageCount > 1) {

            // these could point to invalid indexes
            int firstPage = 0;
            int previousPage = pageNumber - 1;
            int nextPage = pageNumber + 1;
            int lastPage = pageCount - 1;

            if (pageNumber == lastPage) {
                if (previousPage != firstPage) {
                    createPageNavButton(inventory, player, firstPage, FIRST_PAGE_TEXTURE, Language.FIRST_PAGE, opener, 45);
                }
                createPageNavButton(inventory, player, previousPage, PREVIOUS_PAGE_TEXTURE, Language.PREVIOUS_PAGE, opener, 46);
            } else if (pageNumber == firstPage) {
                createPageNavButton(inventory, player, nextPage, NEXT_PAGE_TEXTURE, Language.NEXT_PAGE, opener, 52);
                if (nextPage != lastPage) {
                    createPageNavButton(inventory, player, lastPage, LAST_PAGE_TEXTURE, Language.LAST_PAGE, opener, 53);
                }
            }
            // must be in middle
            else {
                if (previousPage != firstPage) {
                    createPageNavButton(inventory, player, firstPage, FIRST_PAGE_TEXTURE, Language.FIRST_PAGE, opener, 45);
                }
                createPageNavButton(inventory, player, previousPage, PREVIOUS_PAGE_TEXTURE, Language.PREVIOUS_PAGE, opener, 46);
                createPageNavButton(inventory, player, nextPage, NEXT_PAGE_TEXTURE, Language.NEXT_PAGE, opener, 52);
                if (nextPage != lastPage) {
                    createPageNavButton(inventory, player, lastPage, LAST_PAGE_TEXTURE, Language.LAST_PAGE, opener, 53);
                }
            }


        }
    }

}
