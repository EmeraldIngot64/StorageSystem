package com.emeraldingot.storagesystem.langauge;

import org.bukkit.ChatColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.io.File;

public class Language {
    public static final String INDICATOR_LORE = ChatColor.DARK_GRAY + "Indicator";
    public static final String SEARCH_ITEMS = ChatColor.RED + "Search";
    public static final String BACK_BUTTON = ChatColor.RED + "Back";
    public static final String STORAGE_CONTROLLER_ITEM = ChatColor.YELLOW + "Storage Controller";
    // Drive: bloco que guarda células e se liga ao controlador encostado
    public static final String STORAGE_DRIVE_ITEM = ChatColor.YELLOW + "Storage Drive";
    // Buses de import/export e a GUI de filtro
    public static final String STORAGE_IMPORT_BUS_ITEM = ChatColor.YELLOW + "Storage Import Bus";
    public static final String STORAGE_EXPORT_BUS_ITEM = ChatColor.YELLOW + "Storage Export Bus";
    public static final String STORAGE_STORAGE_BUS_ITEM = ChatColor.YELLOW + "Storage Bus";
    public static final String STORAGE_BUS_TITLE = ChatColor.YELLOW + "Storage Bus Filter";
    public static final String BUS_MODE_WHITELIST = ChatColor.GREEN + "Mode: Whitelist";
    public static final String BUS_MODE_BLACKLIST = ChatColor.RED + "Mode: Blacklist";
    public static final String BUS_FACING = ChatColor.AQUA + "Facing: ";
    // Rede de cabos, terminal de bloco, busca por bigorna e craft
    public static final String SEARCH_TITLE = "Storage Search";
    public static final String SEARCH_HINT = ChatColor.GRAY + "Type the text, then click the result";
    public static final String SEARCH_RESULT = ChatColor.GREEN + "Search: ";
    public static final String CRAFT_BUTTON = ChatColor.GOLD + "Crafting";
    public static final String CRAFT_TITLE = ChatColor.YELLOW + "Storage Crafting";
    public static final String CRAFT_CLEAR = ChatColor.RED + "Clear grid";
    public static String CRAFT_MISSING = ChatColor.RED + "Missing ingredients in the system";
    public static String CRAFT_READY = ChatColor.GREEN + "Click to craft (shift: up to 64 times)";
    public static String CRAFT_NO_RECIPE = ChatColor.RED + "No valid recipe in the grid";
    public static String CRAFT_MISSING_INVENTORY = ChatColor.RED + "Missing ingredients in your inventory";
    public static final String CRAFT_RECIPES = ChatColor.AQUA + "Recipes (RecipeBrowser)";
    public static String CRAFT_NO_CELLS = ChatColor.RED + "Storage cells cannot be crafted here";
    public static String CRAFT_CELL_CENTER = ChatColor.RED + "Put the previous storage cell in the center of the grid";
    public static String CRAFT_CELL_MISSING = ChatColor.RED + "You need the previous storage cell in your inventory";
    public static String NO_CONTROLLER_CONNECTED = ChatColor.DARK_RED + "" + ChatColor.BOLD + "StorageSystem " + ChatColor.RESET + ChatColor.RED + "No controller is connected to this block!";
    public static String TWO_CONTROLLERS = ChatColor.DARK_RED + "" + ChatColor.BOLD + "StorageSystem " + ChatColor.RESET + ChatColor.RED + "A network can only have one controller!";
    public static final String WIRELESS_TITLE = ChatColor.YELLOW + "Wireless Access Point";
    public static final String STORAGE_TERMINAL_ITEM =ChatColor.YELLOW + "Storage Terminal";
    public static final String STORAGE_SYSTEM_TITLE = ChatColor.YELLOW + "Storage System";
    public static final String STORAGE_SYSTEM_ITEMS_TITLE = ChatColor.RED + "StorageSystem Items";
    public static final String STORAGE_SYSTEM_LORE_TAG = ChatColor.DARK_GRAY + "StorageSystem";
    public static String NO_PAIRED_CONTROLLER_MESSAGE = ChatColor.DARK_RED + "" + ChatColor.BOLD + "StorageSystem " + ChatColor.RESET + ChatColor.RED + "You must pair this terminal with a controller first!";
    public static final String FIRST_PAGE = ChatColor.RED + "First Page";
    public static final String PREVIOUS_PAGE = ChatColor.RED + "Previous Page";
    public static final String NEXT_PAGE = ChatColor.RED + "Next Page";
    public static final String LAST_PAGE = ChatColor.RED + "Last Page";
    public static String REMOVED_CONTROLLER_MESSAGE = ChatColor.DARK_RED + "" + ChatColor.BOLD + "StorageSystem " + ChatColor.RESET + ChatColor.RED + "The paired controller no longer exists!";
    public static String PAIRED_CONTROLLER_OFFLINE_MESSAGE = ChatColor.DARK_RED + "" + ChatColor.BOLD + "StorageSystem " + ChatColor.RESET + ChatColor.RED + "The paired controller is offline!";
    public static String PAIRED_WITH_CONTROLLER_MESSAGE = ChatColor.DARK_AQUA + "" + ChatColor.BOLD + "StorageSystem " + ChatColor.RESET + ChatColor.AQUA + "Successfully paired with controller!";
    public static String PAIRED_CONTROLLER_RANGE_MESSAGE = ChatColor.DARK_RED + "" + ChatColor.BOLD + "StorageSystem " + ChatColor.RESET + ChatColor.RED + "The paired controller is too far away!";
    public static String NO_PERMISSION = ChatColor.DARK_RED + "" + ChatColor.BOLD + "StorageSystem " + ChatColor.RESET + ChatColor.RED + "You do not have permission to use this!";
    public static String NETWORK_PRIVATE = ChatColor.DARK_RED + "" + ChatColor.BOLD + "StorageSystem " + ChatColor.RESET + ChatColor.RED + "This storage network belongs to another player!";
    public static String CONTROLLER_IN_USE_MESSAGE = ChatColor.DARK_RED + "" + ChatColor.BOLD + "StorageSystem " + ChatColor.RESET + ChatColor.RED + "The paired controller is already in use!";

    // Só mensagens de chat/lore de ajuda podem ser traduzidas. Nomes de itens, tags de lore e títulos de GUI
    // NÃO entram aqui: o plugin os compara para reconhecer itens e inventários já existentes.
    private static final String[] TRANSLATABLE = {
            "NO_CONTROLLER_CONNECTED", "TWO_CONTROLLERS", "NO_PAIRED_CONTROLLER_MESSAGE", "REMOVED_CONTROLLER_MESSAGE",
            "PAIRED_CONTROLLER_OFFLINE_MESSAGE", "PAIRED_WITH_CONTROLLER_MESSAGE", "PAIRED_CONTROLLER_RANGE_MESSAGE",
            "NO_PERMISSION", "NETWORK_PRIVATE", "CONTROLLER_IN_USE_MESSAGE", "CRAFT_MISSING", "CRAFT_MISSING_INVENTORY",
            "CRAFT_NO_RECIPE", "CRAFT_NO_CELLS", "CRAFT_CELL_CENTER", "CRAFT_CELL_MISSING", "CRAFT_READY"
    };

    // Lê plugins/StorageSystem/messages/<messages-language>.yml. Sem o arquivo ou com en_US, ficam os textos padrão.
    public static void load(Plugin plugin) {
        for (String bundled : new String[]{"pt_BR.yml"}) {
            if (!new File(plugin.getDataFolder(), "messages/" + bundled).exists()) {
                try {
                    plugin.saveResource("messages/" + bundled, false);
                } catch (IllegalArgumentException ignored) {
                    // recurso ausente no jar
                }
            }
        }

        String code = plugin.getConfig().getString("messages-language", "en_US");
        if (code.equals("en_US")) {
            return;
        }

        File file = new File(plugin.getDataFolder(), "messages/" + code + ".yml");
        if (!file.isFile()) {
            plugin.getLogger().warning("messages/" + code + ".yml not found, using English messages");
            return;
        }

        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String key : TRANSLATABLE) {
            String value = yaml.getString(key);
            if (value == null || value.isEmpty()) {
                continue;
            }
            try {
                Language.class.getField(key).set(null, ChatColor.translateAlternateColorCodes('&', value));
            } catch (ReflectiveOperationException e) {
                plugin.getLogger().warning("Could not apply message " + key);
            }
        }
    }
}
