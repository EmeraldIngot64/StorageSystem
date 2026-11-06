package com.emeraldingot.storagesystem.gui.bus;

import com.emeraldingot.storagesystem.block.StorageBusBlock;
import com.emeraldingot.storagesystem.block.StorageControllerBlock;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Dropper;
import org.bukkit.block.data.Directional;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;

// GUI do bus: slots 0-8 são o filtro (itens "fantasma"), linha de baixo tem os botões
public class StorageBusGui {

    public static final int FILTER_SLOTS = 9;
    public static final int MODE_SLOT = 12;
    public static final int FACING_SLOT = 14;

    private static final BlockFace[] FACINGS = {BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST, BlockFace.UP, BlockFace.DOWN};

    public static void open(Player player, Location busLocation) {
        Block block = busLocation.getBlock();
        if (!(block.getState() instanceof Dropper dropper) || StorageBusBlock.getType(dropper) == null) {
            return;
        }

        Inventory inventory = Bukkit.createInventory(new StorageBusHolder(busLocation), 18, Language.STORAGE_BUS_TITLE);

        ItemStack spacer = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta spacerMeta = spacer.getItemMeta();
        spacerMeta.setHideTooltip(true);
        spacer.setItemMeta(spacerMeta);
        for (int slot = FILTER_SLOTS; slot < inventory.getSize(); slot++) {
            inventory.setItem(slot, spacer);
        }

        List<ItemStack> filter = StorageBusBlock.getFilterItems(dropper);
        for (int i = 0; i < filter.size() && i < FILTER_SLOTS; i++) {
            inventory.setItem(i, filter.get(i));
        }

        refreshButtons(inventory, dropper);
        player.openInventory(inventory);
    }

    public static void refreshButtons(Inventory inventory, Dropper dropper) {
        boolean blacklist = StorageBusBlock.isBlacklist(dropper);
        inventory.setItem(MODE_SLOT, button(blacklist ? Material.RED_DYE : Material.LIME_DYE,
                blacklist ? Language.BUS_MODE_BLACKLIST : Language.BUS_MODE_WHITELIST));

        BlockFace facing = ((Directional) dropper.getBlock().getBlockData()).getFacing();
        inventory.setItem(FACING_SLOT, button(Material.COMPASS, Language.BUS_FACING + facing.name()));
    }

    // Lê os itens fantasma da GUI e grava no bus
    public static void saveFilter(Inventory inventory, Dropper dropper) {
        List<ItemStack> items = new java.util.ArrayList<>();
        for (int slot = 0; slot < FILTER_SLOTS; slot++) {
            ItemStack item = inventory.getItem(slot);
            if (item != null && item.getType() != Material.AIR) {
                items.add(item);
            }
        }
        StorageBusBlock.setFilterItems(dropper, items);
    }

    // Próxima direção que não aponta para o controlador
    public static void rotateFacing(Block busBlock) {
        Directional directional = (Directional) busBlock.getBlockData();
        int index = java.util.Arrays.asList(FACINGS).indexOf(directional.getFacing());

        for (int i = 1; i <= FACINGS.length; i++) {
            BlockFace candidate = FACINGS[(index + i) % FACINGS.length];
            if (!StorageControllerBlock.isStorageController(busBlock.getRelative(candidate).getLocation())) {
                directional.setFacing(candidate);
                busBlock.setBlockData(directional);
                return;
            }
        }
    }

    private static ItemStack button(Material material, String name) {
        ItemStack itemStack = new ItemStack(material);
        ItemMeta itemMeta = itemStack.getItemMeta();
        itemMeta.setItemName(name);
        itemStack.setItemMeta(itemMeta);
        return itemStack;
    }
}
