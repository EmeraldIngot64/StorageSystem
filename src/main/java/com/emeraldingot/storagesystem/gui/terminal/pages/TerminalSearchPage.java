package com.emeraldingot.storagesystem.gui.terminal.pages;

import com.emeraldingot.storagesystem.gui.GuiButton;
import com.emeraldingot.storagesystem.gui.StorageSystemHolder;
import com.emeraldingot.storagesystem.gui.terminal.StorageSystemGui;
import com.emeraldingot.storagesystem.impl.DatabaseManager;
import com.emeraldingot.storagesystem.impl.SearchData;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.langauge.Language;
import com.emeraldingot.storagesystem.util.LocaleUtil;
import com.google.common.reflect.TypeToken;
import com.google.gson.Gson;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.Reader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TerminalSearchPage extends AbstractTerminalPage {

    private int pageNumber;
    private SearchData searchData;
    private static final Type localeDataType = new TypeToken<Map<String, String>>() {
    }.getType();
    private static final Map<String, Map<String, String>> localeCache = new HashMap<>();
    private static final Gson gson = new Gson();

    public TerminalSearchPage(Player player, StorageCellData storageCellData, int pageNumber, SearchData searchData) {
        super(player, storageCellData);

        this.pageNumber = pageNumber;
        this.searchData = searchData;
    }

    @Override
    public Inventory build() {

        String searchTerm = searchData.query();
        searchTerm = searchTerm.strip();
        boolean byMaterial = searchData.material();
        boolean byItemName = searchData.itemName();

        List<ItemStack> cellItems = storageCellData.getItems();
        List<ItemStack> filteredList = com.emeraldingot.storagesystem.gui.terminal.StackDisplay.group(
                filterList(cellItems, player.getLocale(), searchData), player);


        int pageCount = TerminalItemsPage.getPageCount(filteredList);

        // first page is index 0, add 1 to look correct in the UI
        String title = ChatColor.YELLOW + "Search: \"" + searchTerm + "\" (" + (pageNumber + 1) + "/" + pageCount + ")";
        StorageSystemHolder holder = new StorageSystemHolder(storageCellData, pageNumber);
        holder.setSearchData(searchData);
        Inventory inventory = Bukkit.createInventory(holder, 54, title);

        ItemStack spacer = new ItemStack(Material.WHITE_STAINED_GLASS_PANE);
        ItemMeta spacerMeta = spacer.getItemMeta();
        spacerMeta.setHideTooltip(true);
        spacer.setItemMeta(spacerMeta);


        for (int slot : TerminalItemsPage.NAVIGATION_BAR) {
            inventory.setItem(slot, spacer);
        }


        ItemStack backArrow = new ItemStack(Material.ARROW);
        ItemMeta backArrowMeta = backArrow.getItemMeta();
        backArrowMeta.setItemName(Language.BACK_BUTTON);
        backArrow.setItemMeta(backArrowMeta);

        GuiButton backButton = new GuiButton(
                backArrow,
                event -> {
                    TerminalItemsPage terminalItemsPage = new TerminalItemsPage(player, storageCellData, pageNumber);
                    player.openInventory(terminalItemsPage.build());
                }
        );
        StorageSystemGui.registerButton(player, backButton);

        inventory.setItem(49, backArrow);


        TerminalItemsPage.populateItems(inventory, filteredList, pageNumber);

        TerminalItemsPage.createNavigationButtons(inventory, player, storageCellData, pageCount, pageNumber, searchData);

        return inventory;
    }


    public static List<ItemStack> filterList(List<ItemStack> itemStacks, String playerLocale, SearchData search) {
        return filterList(itemStacks, playerLocale, search.query().strip(), search.material(), search.itemName(), search.details());
    }

    public static List<ItemStack> filterList(List<ItemStack> itemStacks, String playerLocale, String searchTerm, boolean byMaterial, boolean byItemName) {
        return filterList(itemStacks, playerLocale, searchTerm, byMaterial, byItemName, false);
    }

    public static List<ItemStack> filterList(List<ItemStack> itemStacks, String playerLocale, String searchTerm, boolean byMaterial, boolean byItemName, boolean byDetails) {
        String normalizedTerm = searchTerm.toLowerCase();

        List<ItemStack> filteredList = new ArrayList<>();
        // List is already alphabetized, so further sorting is not needed
        if (!localeCache.containsKey(playerLocale)) {
            // Se o idioma não puder ser lido, cai para o nome do material em vez de quebrar a busca
            Map<String, String> translations = new HashMap<>();
            try {
                java.nio.file.Path langFile = LocaleUtil.getLangFile(playerLocale);
                if (langFile != null) {
                    try (Reader reader = Files.newBufferedReader(langFile, StandardCharsets.UTF_8)) {
                        Map<String, String> loaded = gson.fromJson(reader, localeDataType);
                        if (loaded != null) {
                            translations = loaded;
                        }
                    }
                }
            } catch (Exception e) {
                // fica com o mapa vazio
            }
            localeCache.put(playerLocale, translations);
        }

        for (ItemStack itemStack : itemStacks) {
            String itemName = "";
            if (byItemName) {
                if (itemStack.getItemMeta().hasDisplayName()) {
                    itemName = itemStack.getItemMeta().getDisplayName();
                } else if (itemStack.getItemMeta().hasItemName()) {
                    itemName = itemStack.getItemMeta().getItemName();
                } else {
                    String translationKey = itemStack.getTranslationKey();
                    itemName = localeCache.get(playerLocale).get(translationKey);
                    if (itemName == null) {
                        itemName = itemStack.getType().toString().replace("_", " ");
                    }
                }

                itemName = itemName.toLowerCase();

                if (itemName.contains(normalizedTerm)) {
                    filteredList.add(itemStack);
                    // Even though byMaterial may be set, we don't want the item to get added to the list twice
                    continue;
                }
            }

            if (byMaterial) {
                itemName = itemStack.getType().toString().replace("_", " ");
                itemName = itemName.toLowerCase();
                if (itemName.contains(normalizedTerm)) {
                    filteredList.add(itemStack);
                    continue;
                }
            }

            if (byDetails && matchesDetails(itemStack, normalizedTerm, localeCache.get(playerLocale))) {
                filteredList.add(itemStack);
            }

        }

        return filteredList;
    }


    // Encantamentos (inclusive de livro), lore e poção: cada um é um texto; todas as palavras da busca têm de estar no mesmo
    private static boolean matchesDetails(ItemStack itemStack, String term, Map<String, String> translations) {
        String[] words = term.split("\s+");
        for (String candidate : detailTexts(itemStack, translations)) {
            boolean all = true;
            for (String word : words) {
                if (!candidate.contains(word)) {
                    all = false;
                    break;
                }
            }
            if (all) {
                return true;
            }
        }
        return false;
    }

    public static List<String> detailTexts(ItemStack itemStack, Map<String, String> translations) {
        List<String> texts = new ArrayList<>();
        ItemMeta meta = itemStack.getItemMeta();
        if (meta == null) {
            return texts;
        }
        Map<org.bukkit.enchantments.Enchantment, Integer> enchants = new java.util.LinkedHashMap<>(meta.getEnchants());
        if (meta instanceof org.bukkit.inventory.meta.EnchantmentStorageMeta storage) {
            enchants.putAll(storage.getStoredEnchants());
        }
        for (Map.Entry<org.bukkit.enchantments.Enchantment, Integer> e : enchants.entrySet()) {
            String key = e.getKey().getKey().getKey();
            String translated = translations == null ? null : translations.get("enchantment." + e.getKey().getKey().getNamespace() + "." + key);
            int level = e.getValue();
            String base = key.replace("_", " ") + (translated == null ? "" : " " + translated.toLowerCase());
            texts.add(base + " " + level + " " + roman(level));
        }
        if (meta.hasLore() && meta.getLore() != null) {
            for (String line : meta.getLore()) {
                texts.add(ChatColor.stripColor(line).toLowerCase());
            }
        }
        if (meta instanceof org.bukkit.inventory.meta.PotionMeta potion) {
            if (potion.getBasePotionType() != null) {
                texts.add(potion.getBasePotionType().getKey().getKey().replace("_", " "));
            }
            for (org.bukkit.potion.PotionEffect effect : potion.getCustomEffects()) {
                texts.add(effect.getType().getKey().getKey().replace("_", " "));
            }
        }
        return texts;
    }

    private static String roman(int n) {
        String[] r = {"", "i", "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x"};
        return n >= 0 && n < r.length ? r[n] : "";
    }
}
