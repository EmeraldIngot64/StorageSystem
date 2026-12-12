package com.emeraldingot.storagesystem.integration;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.crafting.AutoCraft;
import com.emeraldingot.storagesystem.crafting.CraftingPattern;
import com.emeraldingot.storagesystem.crafting.KeepStock;
import com.emeraldingot.storagesystem.crafting.PatternEncoding;
import com.emeraldingot.storagesystem.crafting.PatternEncoding.Encoded;
import com.emeraldingot.storagesystem.crafting.PatternRecipe;
import com.emeraldingot.storagesystem.crafting.PatternRecipeFactory;
import com.emeraldingot.storagesystem.impl.DatabaseManager;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import com.emeraldingot.storagesystem.impl.StorageCellType;
import com.emeraldingot.storagesystem.item.BlankPattern;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.StonecuttingRecipe;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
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

        Bukkit.addRecipe(new StonecuttingRecipe(new NamespacedKey(plugin, "t_stairs"), new ItemStack(Material.STONE_STAIRS),
                new RecipeChoice.MaterialChoice(Material.STONE)));
        Bukkit.addRecipe(new StonecuttingRecipe(new NamespacedKey(plugin, "t_slab"), new ItemStack(Material.STONE_SLAB, 2),
                new RecipeChoice.MaterialChoice(Material.STONE)));
        Bukkit.addRecipe(new FurnaceRecipe(new NamespacedKey(plugin, "t_smelt_iron"), new ItemStack(Material.IRON_INGOT),
                new RecipeChoice.MaterialChoice(Material.RAW_IRON), 1f, 200));
        ShapelessRecipe planks = new ShapelessRecipe(new NamespacedKey(plugin, "t_planks"), new ItemStack(Material.OAK_PLANKS, 4));
        planks.addIngredient(Material.OAK_LOG);
        Bukkit.addRecipe(planks);
    }

    @AfterEach
    void tearDown() throws Exception {
        database.closeConnection();
        MockBukkit.unmock();
    }

    private StorageCellData storage(ItemStack... contents) throws Exception {
        UUID uuid = UUID.randomUUID();
        database.addStorageCell(uuid);
        StorageCellData data = new StorageCellData(null, List.of(StorageCellType.CELL_4K.getCell().getStack(0, uuid)), List.of());
        for (ItemStack item : contents) {
            data.add(item);
        }
        return data;
    }

    private static int amountOf(StorageCellData data, Material material) {
        return data.getItems().stream().filter(i -> i.getType() == material).mapToInt(ItemStack::getAmount).sum();
    }

    @Test
    void stonecutterEncodesTheChosenResult() {
        Encoded slab = PatternEncoding.stonecutting(new ItemStack(Material.STONE), new ItemStack(Material.STONE_SLAB));
        assertNotNull(slab);
        assertEquals("Stonecutter", slab.station());
        assertEquals("STONE_SLAB", slab.recipe().output());
        assertEquals(2, slab.recipe().outputAmount());

        assertEquals("STONE_STAIRS", PatternEncoding.stonecutting(new ItemStack(Material.STONE), new ItemStack(Material.STONE_STAIRS)).recipe().output());
        assertNull(PatternEncoding.stonecutting(new ItemStack(Material.STONE), null), "no result chosen yet");
        assertNull(PatternEncoding.stonecutting(new ItemStack(Material.DIRT), new ItemStack(Material.STONE_SLAB)));
    }

    @Test
    void onlyCraftingTableAndStonecutterAreStations() {
        assertEquals(List.of("CRAFTING", "STONECUTTER"),
                java.util.Arrays.stream(PatternEncoding.Station.values()).map(Enum::name).toList());
    }

    @Test
    void cookingRecipesAreNoLongerSupported() {
        assertNull(PatternRecipeFactory.fromKey(new NamespacedKey(plugin, "t_smelt_iron")));
        assertTrue(PatternRecipeFactory.recipesFor(Material.IRON_INGOT).stream().noneMatch(e -> e.getValue() instanceof FurnaceRecipe));
    }

    @Test
    void encodedItemsKeepTheirRecipeAndCanBeResolvedAgain() {
        Encoded encoded = PatternEncoding.stonecutting(new ItemStack(Material.STONE), new ItemStack(Material.STONE_SLAB));
        ItemStack item = PatternEncoding.toItem(encoded);
        assertTrue(CraftingPattern.isPattern(item));
        assertFalse(BlankPattern.isBlank(item));
        assertEquals(encoded.recipe(), CraftingPattern.resolve(item));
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
    void autocraftRunsStonecuttingPatterns() throws Exception {
        StorageCellData data = storage(new ItemStack(Material.STONE, 10));
        PatternRecipe slab = PatternEncoding.stonecutting(new ItemStack(Material.STONE), new ItemStack(Material.STONE_SLAB)).recipe();

        assertTrue(AutoCraft.run(data, List.of(slab), Material.STONE_SLAB, 6).success());
        assertEquals(6, amountOf(data, Material.STONE_SLAB));
        assertEquals(7, amountOf(data, Material.STONE));
    }

    // ---------- Manter em estoque ----------

    @Test
    void stockTargetsSurviveEncodeDecodeAndIgnoreGarbage() {
        Map<Material, Integer> targets = new LinkedHashMap<>();
        targets.put(Material.STICK, 64);
        targets.put(Material.STONE_SLAB, 128);
        assertEquals(targets, KeepStock.decode(KeepStock.encode(targets)));

        assertEquals(Map.of(Material.STICK, 5), KeepStock.decode("STICK=5,NOPE=3,DIRT=abc,STONE=0,BAD"));
        assertTrue(KeepStock.decode(null).isEmpty());
        assertEquals(KeepStock.MAX_AMOUNT, KeepStock.decode("STICK=99999999").get(Material.STICK));
    }

    @Test
    void shortfallsOnlyListWhatIsBelowTheTarget() {
        Map<Material, Integer> targets = new LinkedHashMap<>();
        targets.put(Material.STICK, 64);
        targets.put(Material.OAK_PLANKS, 10);
        Map<Material, Integer> missing = KeepStock.shortfalls(targets, Map.of("STICK", 30, "OAK_PLANKS", 10));
        assertEquals(Map.of(Material.STICK, 34), missing);
    }

    @Test
    void restockCraftsOnlyTheDifference() throws Exception {
        StorageCellData data = storage(new ItemStack(Material.OAK_LOG, 10), new ItemStack(Material.OAK_PLANKS, 6));
        PatternRecipe planks = PatternRecipeFactory.fromKey(new NamespacedKey(plugin, "t_planks"));

        int restocked = KeepStock.restock(data, List.of(planks), Map.of(Material.OAK_PLANKS, 16), 64);

        assertEquals(1, restocked);
        assertEquals(18, amountOf(data, Material.OAK_PLANKS), "6 + 3 crafts of 4: the leftover stays in storage");
        assertEquals(7, amountOf(data, Material.OAK_LOG));
    }

    @Test
    void restockDoesNothingWhenTheTargetIsAlreadyMet() throws Exception {
        StorageCellData data = storage(new ItemStack(Material.OAK_LOG, 10), new ItemStack(Material.OAK_PLANKS, 20));
        PatternRecipe planks = PatternRecipeFactory.fromKey(new NamespacedKey(plugin, "t_planks"));

        assertEquals(0, KeepStock.restock(data, List.of(planks), Map.of(Material.OAK_PLANKS, 16), 64));
        assertEquals(10, amountOf(data, Material.OAK_LOG));
    }

    @Test
    void restockRespectsTheCycleLimitAndMissingIngredients() throws Exception {
        StorageCellData data = storage(new ItemStack(Material.OAK_LOG, 100));
        PatternRecipe planks = PatternRecipeFactory.fromKey(new NamespacedKey(plugin, "t_planks"));

        KeepStock.restock(data, List.of(planks), Map.of(Material.OAK_PLANKS, 1000), 8);
        assertEquals(8, amountOf(data, Material.OAK_PLANKS), "at most 8 per cycle");

        StorageCellData empty = storage();
        assertEquals(0, KeepStock.restock(empty, List.of(planks), Map.of(Material.OAK_PLANKS, 10), 64), "no logs: nothing changes");
        assertEquals(0, amountOf(empty, Material.OAK_PLANKS));
    }
}
