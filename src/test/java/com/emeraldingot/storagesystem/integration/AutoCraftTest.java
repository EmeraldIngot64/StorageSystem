package com.emeraldingot.storagesystem.integration;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.crafting.AutoCraft;
import com.emeraldingot.storagesystem.crafting.CraftingPattern;
import com.emeraldingot.storagesystem.crafting.PatternRecipe;
import com.emeraldingot.storagesystem.crafting.PatternRecipeFactory;
import com.emeraldingot.storagesystem.impl.DatabaseManager;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.impl.StorageCellType;
import com.emeraldingot.storagesystem.item.StorageCell;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.File;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

// Craft automático ponta a ponta: receitas do Bukkit -> padrões -> plano -> células com banco de verdade
class AutoCraftTest {

    @TempDir
    File dir;

    private DatabaseManager database;
    private PatternRecipe planks;
    private PatternRecipe sticks;

    @BeforeEach
    void setUp() throws Exception {
        MockBukkit.mock();
        StorageSystem plugin = MockBukkit.load(StorageSystem.class);
        database = new DatabaseManager(new File(dir, "test.db").getAbsolutePath());
        StorageCellType.resetCapacities();

        ShapelessRecipe planksRecipe = new ShapelessRecipe(new NamespacedKey(plugin, "t_planks"), new ItemStack(Material.OAK_PLANKS, 4));
        planksRecipe.addIngredient(Material.OAK_LOG);
        ShapedRecipe sticksRecipe = new ShapedRecipe(new NamespacedKey(plugin, "t_sticks"), new ItemStack(Material.STICK, 4));
        sticksRecipe.shape("P", "P").setIngredient('P', Material.OAK_PLANKS);
        Bukkit.addRecipe(planksRecipe);
        Bukkit.addRecipe(sticksRecipe);

        planks = PatternRecipeFactory.from(planksRecipe);
        sticks = PatternRecipeFactory.from(sticksRecipe);
    }

    @AfterEach
    void tearDown() throws Exception {
        database.closeConnection();
        MockBukkit.unmock();
    }

    private StorageCellData storage(StorageCellType type, ItemStack... contents) throws Exception {
        UUID uuid = UUID.randomUUID();
        database.addStorageCell(uuid);
        ItemStack cell = type.getCell().getStack(0, uuid);
        StorageCellData data = new StorageCellData(null, List.of(cell), List.of());
        for (ItemStack item : contents) {
            data.add(item);
        }
        return data;
    }

    private static int amountOf(StorageCellData data, Material material) {
        return data.getItems().stream().filter(i -> i.getType() == material).mapToInt(ItemStack::getAmount).sum();
    }

    @Test
    void bukkitRecipesBecomePatternRecipes() {
        assertNotNull(planks);
        assertEquals("OAK_PLANKS", planks.output());
        assertEquals(4, planks.outputAmount());
        assertEquals(List.of(List.of("OAK_LOG")), planks.ingredients());

        assertEquals(List.of(List.of("OAK_PLANKS"), List.of("OAK_PLANKS")), sticks.ingredients());
    }

    @Test
    void aPatternItemPointsBackToItsRecipe() {
        ShapelessRecipe recipe = (ShapelessRecipe) Bukkit.getRecipe(new NamespacedKey(StorageSystem.getInstance(), "t_planks"));
        ItemStack pattern = CraftingPattern.create(recipe, recipe.getKey());

        assertEquals(Material.PAPER, pattern.getType());
        assertTrue(CraftingPattern.isPattern(pattern));
        assertEquals(recipe.getKey(), CraftingPattern.getRecipeKey(pattern));
        assertNotNull(PatternRecipeFactory.fromKey(CraftingPattern.getRecipeKey(pattern)));
        assertFalse(CraftingPattern.isPattern(new ItemStack(Material.PAPER)));
        assertFalse(CraftingPattern.isPattern(null));
    }

    @Test
    void aPatternIsNeverMistakenForAStorageCell() {
        ShapelessRecipe recipe = (ShapelessRecipe) Bukkit.getRecipe(new NamespacedKey(StorageSystem.getInstance(), "t_planks"));
        assertFalse(StorageCell.isStorageCell(CraftingPattern.create(recipe, recipe.getKey())));
    }

    @Test
    void craftsAChainAndStoresTheResultAndTheLeftovers() throws Exception {
        StorageCellData data = storage(StorageCellType.CELL_4K, new ItemStack(Material.OAK_LOG, 3));

        AutoCraft.Result result = AutoCraft.run(data, List.of(planks, sticks), Material.STICK, 8);

        assertTrue(result.success());
        assertTrue(result.overflow().isEmpty());
        assertEquals(8, amountOf(data, Material.STICK));
        assertEquals(2, amountOf(data, Material.OAK_LOG), "one log was consumed");
        assertEquals(0, amountOf(data, Material.OAK_PLANKS), "4 planks made, 4 used");
    }

    @Test
    void aFailedRequestLeavesTheStorageUntouched() throws Exception {
        StorageCellData data = storage(StorageCellType.CELL_4K, new ItemStack(Material.OAK_LOG, 1));
        int bytesBefore = StorageCell.getBytesUsed(data.getCells().get(0));

        AutoCraft.Result result = AutoCraft.run(data, List.of(planks, sticks), Material.STICK, 40);

        assertFalse(result.success());
        assertEquals(1, amountOf(data, Material.OAK_LOG));
        assertEquals(0, amountOf(data, Material.STICK));
        assertEquals(bytesBefore, StorageCell.getBytesUsed(data.getCells().get(0)));
    }

    @Test
    void leftoversGoBackToTheStorage() throws Exception {
        StorageCellData data = storage(StorageCellType.CELL_4K, new ItemStack(Material.OAK_LOG, 1));

        AutoCraft.Result result = AutoCraft.run(data, List.of(planks, sticks), Material.STICK, 1);

        assertTrue(result.success());
        assertEquals(4, amountOf(data, Material.STICK));
        assertEquals(2, amountOf(data, Material.OAK_PLANKS));
        assertEquals(0, amountOf(data, Material.OAK_LOG));
    }

    @Test
    void whatDoesNotFitInTheStorageGoesToThePlayerInsteadOfBeingLost() throws Exception {
        // capacidade mínima: 64 bytes. Sobra exatamente espaço para 64 troncos e nada mais
        StorageCellType.applyCapacities(type -> type == StorageCellType.CELL_1K ? 64 : type.getDefaultCapacity());
        StorageCellData data = storage(StorageCellType.CELL_1K, new ItemStack(Material.OAK_LOG, 64));

        // 64 troncos -> 256 tábuas; só cabem 64 itens no total
        AutoCraft.Result result = AutoCraft.run(data, List.of(planks), Material.OAK_PLANKS, 256);

        assertTrue(result.success());
        int stored = amountOf(data, Material.OAK_PLANKS);
        int overflow = result.overflow().stream().mapToInt(ItemStack::getAmount).sum();
        assertEquals(256, stored + overflow, "nothing is created or destroyed");
        assertTrue(overflow > 0);
        assertTrue(result.overflow().stream().allMatch(s -> s.getAmount() <= s.getMaxStackSize()));
    }

    @Test
    void itemsWithMetaAreNotCountedAsIngredients() throws Exception {
        ItemStack renamed = new ItemStack(Material.OAK_LOG, 5);
        var meta = renamed.getItemMeta();
        meta.setDisplayName("Special log");
        renamed.setItemMeta(meta);
        StorageCellData data = storage(StorageCellType.CELL_4K, renamed);

        assertFalse(AutoCraft.run(data, List.of(planks), Material.OAK_PLANKS, 4).success());
        assertEquals(5, amountOf(data, Material.OAK_LOG));
    }
}
