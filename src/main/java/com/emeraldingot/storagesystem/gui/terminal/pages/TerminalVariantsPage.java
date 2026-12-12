package com.emeraldingot.storagesystem.gui.terminal.pages;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.gui.GuiButton;
import com.emeraldingot.storagesystem.gui.StorageSystemHolder;
import com.emeraldingot.storagesystem.gui.search.AnvilSearch;
import com.emeraldingot.storagesystem.gui.terminal.SortMode;
import com.emeraldingot.storagesystem.gui.terminal.StackDisplay;
import com.emeraldingot.storagesystem.gui.terminal.StorageSystemGui;
import com.emeraldingot.storagesystem.impl.SearchData;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

// Todas as variações guardadas de um material (ex: cada livro encantado), uma por slot
public class TerminalVariantsPage extends AbstractTerminalPage {
    private static final int PER_PAGE = TerminalItemsPage.FINAL_PAGE_SLOT + 1;

    private final Material material;
    private final int pageNumber;
    // Filtro dentro do material (null = todas)
    private final SearchData filter;
    // Lista de onde veio (o botão Voltar volta para ela)
    private final SearchData origin;

    public TerminalVariantsPage(Player player, StorageCellData data, Material material, int pageNumber, SearchData filter, SearchData origin) {
        super(player, data);
        this.material = material;
        this.pageNumber = pageNumber;
        this.filter = filter;
        this.origin = origin;
    }

    // Variações guardadas, filtradas e na ordem escolhida pelo jogador (a mesma que a tela mostra)
    public static List<ItemStack> entries(Player player, StorageCellData data, Material material, SearchData filter) {
        List<ItemStack> list = new ArrayList<>();
        for (ItemStack item : data.getItems()) {
            if (item.getType() == material) {
                list.add(item);
            }
        }
        if (filter != null) {
            list = new ArrayList<>(TerminalSearchPage.filterList(list, player.getLocale(), filter));
        }
        Comparator<ItemStack> byName = Comparator.comparing(i -> com.emeraldingot.storagesystem.gui.terminal.pages.TerminalVariantsPage.label(i));
        switch (SortMode.get(player)) {
            case QUANTITY_DESC -> list.sort(Comparator.comparingInt(ItemStack::getAmount).reversed().thenComparing(byName));
            case QUANTITY_ASC -> list.sort(Comparator.comparingInt(ItemStack::getAmount).thenComparing(byName));
            case NAME -> list.sort(byName);
        }
        return list;
    }

    private static String label(ItemStack item) {
        ItemMeta meta = item.getItemMeta();
        List<String> parts = TerminalSearchPage.detailTexts(item, null);
        String name = meta != null && meta.hasDisplayName() ? ChatColor.stripColor(meta.getDisplayName()) : "";
        return (name + " " + String.join(" ", parts)).toLowerCase();
    }

    // Item guardado que está num slot da página
    public static ItemStack at(Player player, StorageSystemHolder holder, int slot) {
        List<ItemStack> list = entries(player, holder.getStorageCellData(), holder.getVariantsOf(), holder.getSearchData());
        int index = holder.getPageNumber() * PER_PAGE + slot;
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    public static void populate(Inventory inventory, Player player, StorageSystemHolder holder) {
        for (int slot = 0; slot < PER_PAGE; slot++) {
            inventory.setItem(slot, null);
        }
        List<ItemStack> list = entries(player, holder.getStorageCellData(), holder.getVariantsOf(), holder.getSearchData());
        int start = holder.getPageNumber() * PER_PAGE;
        for (int i = start; i < Math.min(list.size(), start + PER_PAGE); i++) {
            ItemStack item = list.get(i);
            inventory.setItem(i - start, StackDisplay.toDisplay(item, item.getAmount(), 1));
        }
    }

    @Override
    public Inventory build() {
        List<ItemStack> list = entries(player, storageCellData, material, filter);
        int pageCount = TerminalItemsPage.getPageCount(list);
        int page = Math.min(pageNumber, pageCount - 1);

        String name = material.name().toLowerCase().replace('_', ' ');
        String title = ChatColor.GOLD + name + " (" + (page + 1) + "/" + pageCount + ")";
        StorageSystemHolder holder = new StorageSystemHolder(storageCellData, page);
        holder.setVariantsOf(material);
        holder.setSearchData(filter);
        holder.setOriginSearch(origin);
        Inventory inventory = Bukkit.createInventory(holder, 54, title);

        ItemStack spacer = new ItemStack(Material.WHITE_STAINED_GLASS_PANE);
        ItemMeta spacerMeta = spacer.getItemMeta();
        spacerMeta.setHideTooltip(true);
        spacer.setItemMeta(spacerMeta);
        for (int slot : TerminalItemsPage.NAVIGATION_BAR) {
            inventory.setItem(slot, spacer);
        }

        // Voltar para a lista de onde veio
        ItemStack back = new ItemStack(Material.ARROW);
        ItemMeta backMeta = back.getItemMeta();
        backMeta.setItemName(Language.BACK_BUTTON);
        back.setItemMeta(backMeta);
        StorageSystemGui.registerButton(player, new GuiButton(back, event ->
                player.openInventory(TerminalItemsPage.opener(player, storageCellData, origin).apply(0))));
        inventory.setItem(49, back);

        // Pesquisar só dentro deste material (nome, encantamento, lore...)
        ItemStack searchSign = new ItemStack(Material.SPRUCE_SIGN);
        ItemMeta signMeta = searchSign.getItemMeta();
        signMeta.setItemName(Language.SEARCH_ITEMS);
        searchSign.setItemMeta(signMeta);
        StorageSystemGui.registerButton(player, new GuiButton(searchSign, event ->
                Bukkit.getScheduler().runTask(StorageSystem.getInstance(), () ->
                        AnvilSearch.open(player, storageCellData, material, origin))));
        inventory.setItem(47, searchSign);

        populate(inventory, player, holder);

        TerminalItemsPage.createNavigationButtons(inventory, player, pageCount, page,
                p -> new TerminalVariantsPage(player, storageCellData, material, p, filter, origin).build());
        return inventory;
    }
}
