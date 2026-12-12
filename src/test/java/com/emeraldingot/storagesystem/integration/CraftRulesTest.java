package com.emeraldingot.storagesystem.integration;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.impl.StorageCellType;
import com.emeraldingot.storagesystem.item.StorageCell;
import com.emeraldingot.storagesystem.item.StorageCore;
import com.emeraldingot.storagesystem.listener.crafting.PrepareCraftItemsListener;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.lang.reflect.Method;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// Reproduz a classe de bug do 3.4: a receita de um tier não pode aceitar o centro de outro
class CraftRulesTest {

    @BeforeEach
    void setUp() {
        MockBukkit.mock();
        MockBukkit.load(StorageSystem.class);
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    private static boolean allowed(StorageCellType result, ItemStack center) throws Exception {
        Method method = PrepareCraftItemsListener.class.getDeclaredMethod("isCellRecipeAllowed", StorageCellType.class, ItemStack.class);
        method.setAccessible(true);
        return (boolean) method.invoke(null, result, center);
    }

    private static ItemStack cell(StorageCellType type) {
        return type.getCell().getStack();
    }

    @Test
    void everyTierNeedsExactlyThePreviousOne() throws Exception {
        StorageCellType[] types = StorageCellType.values();
        for (int i = 1; i < types.length; i++) {
            StorageCellType result = types[i];
            for (StorageCellType center : types) {
                boolean expected = center == types[i - 1];
                assertEquals(expected, allowed(result, cell(center)),
                        "result " + result + " with center " + center);
            }
        }
    }

    @Test
    void the1kCellNeedsTheStorageCoreInTheCenter() throws Exception {
        assertTrue(allowed(StorageCellType.CELL_1K, StorageCore.getStack()));
        assertFalse(allowed(StorageCellType.CELL_1K, cell(StorageCellType.CELL_4K)));
        assertFalse(allowed(StorageCellType.CELL_1K, new ItemStack(Material.PLAYER_HEAD)));
        assertFalse(allowed(StorageCellType.CELL_1K, null));
    }

    @Test
    void anEmptyCenterNeverAllowsAnUpgrade() throws Exception {
        for (StorageCellType type : StorageCellType.values()) {
            assertFalse(allowed(type, null), type.toString());
            assertFalse(allowed(type, new ItemStack(Material.AIR)), type.toString());
        }
    }

    @Test
    void cellItemsCarryTheirTypeNameAndContent() {
        UUID uuid = UUID.randomUUID();
        for (StorageCellType type : StorageCellType.values()) {
            ItemStack stack = type.getCell().getStack(300, uuid);
            assertEquals(Material.PLAYER_HEAD, stack.getType());
            assertEquals(type, PrepareCraftItemsListener.class.cast(null) == null ? typeOf(stack) : null);
            assertEquals(300, StorageCell.getBytesUsed(stack), "bytes_used must follow filledBytes, not reset to 0");
            assertEquals(uuid, StorageCell.getUuid(stack));
            assertEquals(type.getCapacity(), StorageCell.getCapacity(stack));
            assertTrue(stack.getItemMeta().getDisplayName().toLowerCase().contains(type.getConfigName() + " storage cell"));
        }
    }

    private static StorageCellType typeOf(ItemStack stack) {
        String name = stack.getItemMeta().getPersistentDataContainer().get(StorageCell.CELL_TYPE_KEY, org.bukkit.persistence.PersistentDataType.STRING);
        return StorageCellType.valueOf(name);
    }
}
