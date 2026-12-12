package com.emeraldingot.storagesystem.integration;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.crafting.AutoCraft;
import com.emeraldingot.storagesystem.crafting.CompostRules;
import com.emeraldingot.storagesystem.crafting.CraftingPattern;
import com.emeraldingot.storagesystem.crafting.PatternEncoding;
import com.emeraldingot.storagesystem.crafting.PatternEncoding.Encoded;
import com.emeraldingot.storagesystem.crafting.PatternEncoding.Station;
import com.emeraldingot.storagesystem.crafting.PatternRecipe;
import com.emeraldingot.storagesystem.impl.DatabaseManager;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.impl.StorageCellType;
import com.emeraldingot.storagesystem.item.BlankPattern;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.BlastingRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.StonecuttingRecipe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.File;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PatternEncodingTest {

    @TempDir
    File dir;

    private StorageSystem plugin;
    private DatabaseManager database;

    @BeforeEach
    void setUp() throws Exception {
        MockBukkit.mock();
        plugin = MockBukkit.load(StorageSystem.class);
        database = new DatabaseManager(new File(dir, "test.db").getAbsolutePath());
        StorageCellType.resetCapacities();

        Bukkit.addRecipe(new FurnaceRecipe(new NamespacedKey(plugin, "t_smelt_iron"), new ItemStack(Material.IRON_INGOT),
                new RecipeChoice.MaterialChoice(Material.RAW_IRON), 1f, 200));
        Bukkit.addRecipe(new BlastingRecipe(new NamespacedKey(plugin, "t_blast_iron"), new ItemStack(Material.IRON_INGOT),
                new RecipeChoice.MaterialChoice(Material.RAW_IRON), 1f, 100));
        Bukkit.addRecipe(new StonecuttingRecipe(new NamespacedKey(plugin, "t_stairs"), new ItemStack(Material.STONE_STAIRS),
                new RecipeChoice.MaterialChoice(Material.STONE)));
        Bukkit.addRecipe(new StonecuttingRecipe(new NamespacedKey(plugin, "t_slab"), new ItemStack(Material.STONE_SLAB, 2),
                new RecipeChoice.MaterialChoice(Material.STONE)));
    }

    @AfterEach
    void tearDown() throws Exception {
        database.closeConnection();
        MockBukkit.unmock();
    }

    @Test
    void furnaceEncodesTheSmeltingRecipeOfTheInput() {
        Encoded encoded = PatternEncoding.cooking(Station.FURNACE, new ItemStack(Material.RAW_IRON));
        assertNotNull(encoded);
        assertEquals("Furnace", encoded.station());
        assertEquals("IRON_INGOT", encoded.recipe().output());
        assertEquals(List.of(List.of("RAW_IRON")), encoded.recipe().ingredients());
        assertTrue(encoded.id().endsWith("t_smelt_iron"));
    }

    @Test
    void eachStationOnlyLooksAtItsOwnKindOfRecipe() {
        assertTrue(PatternEncoding.cooking(Station.BLAST_FURNACE, new ItemStack(Material.RAW_IRON)).id().endsWith("t_blast_iron"));
        assertNull(PatternEncoding.cooking(Station.SMOKER, new ItemStack(Material.RAW_IRON)), "no smoking recipe for iron");
        assertNull(PatternEncoding.cooking(Station.FURNACE, new ItemStack(Material.DIRT)));
        assertNull(PatternEncoding.cooking(Station.FURNACE, null));
    }

    @Test
    void stonecutterEncodesTheChosenResult() {
        Encoded slab = PatternEncoding.stonecutting(new ItemStack(Material.STONE), new ItemStack(Material.STONE_SLAB));
        assertNotNull(slab);
        assertEquals("STONE_SLAB", slab.recipe().output());
        assertEquals(2, slab.recipe().outputAmount());

        assertEquals("STONE_STAIRS", PatternEncoding.stonecutting(new ItemStack(Material.STONE), new ItemStack(Material.STONE_STAIRS)).recipe().output());
        assertNull(PatternEncoding.stonecutting(new ItemStack(Material.STONE), null), "no result chosen yet");
        assertNull(PatternEncoding.stonecutting(new ItemStack(Material.DIRT), new ItemStack(Material.STONE_SLAB)));
    }

    @Test
    void composterNeedsAnExpectedNumberOfItemsPerBoneMeal() {
        assertEquals(24, CompostRules.itemsPerBoneMeal(Material.WHEAT_SEEDS), "7 successes at 30%");
        assertEquals(11, CompostRules.itemsPerBoneMeal(Material.WHEAT), "7 successes at 65%");
        assertEquals(7, CompostRules.itemsPerBoneMeal(Material.CAKE));

        Encoded encoded = PatternEncoding.composter(new ItemStack(Material.WHEAT));
        assertNotNull(encoded);
        assertEquals("BONE_MEAL", encoded.recipe().output());
        assertEquals(11, encoded.recipe().ingredients().size());

        assertNull(PatternEncoding.composter(new ItemStack(Material.DIRT)), "not compostable");
        assertThrows(IllegalArgumentException.class, () -> CompostRules.itemsPerBoneMeal(Material.DIRT));
    }

    @Test
    void encodedItemsKeepTheirRecipeAndCanBeResolvedAgain() {
        for (Encoded encoded : List.of(
                PatternEncoding.cooking(Station.FURNACE, new ItemStack(Material.RAW_IRON)),
                PatternEncoding.stonecutting(new ItemStack(Material.STONE), new ItemStack(Material.STONE_SLAB)),
                PatternEncoding.composter(new ItemStack(Material.WHEAT)))) {
            ItemStack item = PatternEncoding.toItem(encoded);
            assertTrue(CraftingPattern.isPattern(item));
            assertFalse(BlankPattern.isBlank(item));
            PatternRecipe resolved = CraftingPattern.resolve(item);
            assertNotNull(resolved);
            assertEquals(encoded.recipe(), resolved);
        }
    }

    @Test
    void blankPatternsAreNotEncodedPatterns() {
        ItemStack blank = BlankPattern.getStack();
        assertTrue(BlankPattern.isBlank(blank));
        assertFalse(CraftingPattern.isPattern(blank));
        assertNull(CraftingPattern.resolve(blank));
        assertFalse(BlankPattern.isBlank(new ItemStack(Material.PAPER)));
    }

    @Test
    void theBlankPatternRecipeIsRegisteredAndNeedsTheCore() {
        var recipe = (org.bukkit.inventory.ShapedRecipe) Bukkit.getRecipe(new NamespacedKey(plugin, "blank_pattern"));
        assertNotNull(recipe);
        assertEquals(4, recipe.getResult().getAmount());
        assertTrue(BlankPattern.isBlank(recipe.getResult()));
        assertTrue(recipe.getChoiceMap().get('C') instanceof RecipeChoice.ExactChoice);
    }

    @Test
    void autocraftRunsSmeltingAndComposting() throws Exception {
        UUID uuid = UUID.randomUUID();
        database.addStorageCell(uuid);
        ItemStack cell = StorageCellType.CELL_4K.getCell().getStack(0, uuid);
        StorageCellData data = new StorageCellData(null, List.of(cell), List.of());
        data.add(new ItemStack(Material.RAW_IRON, 5));
        data.add(new ItemStack(Material.WHEAT, 30));

        PatternRecipe smelt = PatternEncoding.cooking(Station.FURNACE, new ItemStack(Material.RAW_IRON)).recipe();
        PatternRecipe compost = PatternEncoding.composter(new ItemStack(Material.WHEAT)).recipe();

        assertTrue(AutoCraft.run(data, List.of(smelt, compost), Material.IRON_INGOT, 5).success());
        assertTrue(AutoCraft.run(data, List.of(smelt, compost), Material.BONE_MEAL, 2).success());

        assertEquals(5, amountOf(data, Material.IRON_INGOT));
        assertEquals(0, amountOf(data, Material.RAW_IRON));
        assertEquals(2, amountOf(data, Material.BONE_MEAL));
        assertEquals(8, amountOf(data, Material.WHEAT), "30 - 2 * 11");

        assertFalse(AutoCraft.run(data, List.of(smelt, compost), Material.BONE_MEAL, 1).success(), "not enough wheat left");
    }

    private static int amountOf(StorageCellData data, Material material) {
        return data.getItems().stream().filter(i -> i.getType() == material).mapToInt(ItemStack::getAmount).sum();
    }
}
