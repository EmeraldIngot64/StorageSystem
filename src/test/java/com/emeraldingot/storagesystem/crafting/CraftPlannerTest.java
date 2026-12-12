package com.emeraldingot.storagesystem.crafting;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CraftPlannerTest {
    // 1 tronco -> 4 tábuas (qualquer tronco)
    private static final PatternRecipe PLANKS = new PatternRecipe("planks", "PLANKS", 4, List.of(List.of("LOG")));
    // 2 tábuas -> 4 gravetos
    private static final PatternRecipe STICKS = new PatternRecipe("sticks", "STICK", 4,
            List.of(List.of("PLANKS", "BIRCH_PLANKS"), List.of("PLANKS", "BIRCH_PLANKS")));
    // picareta: 3 diamantes + 2 gravetos
    private static final PatternRecipe PICKAXE = new PatternRecipe("pickaxe", "DIAMOND_PICKAXE", 1,
            List.of(List.of("DIAMOND"), List.of("DIAMOND"), List.of("DIAMOND"), List.of("STICK"), List.of("STICK")));
    private static final List<PatternRecipe> ALL = List.of(PLANKS, STICKS, PICKAXE);

    private static CraftPlan plan(String target, int amount, Map<String, Integer> stock) {
        return CraftPlanner.plan(target, amount, stock, ALL, 1000);
    }

    @Test
    void usesStockBeforeCrafting() {
        CraftPlan plan = plan("STICK", 4, Map.of("PLANKS", 2));
        assertTrue(plan.success());
        assertEquals(1, plan.crafts());
        assertEquals(Map.of("PLANKS", 2), plan.consumed());
        assertEquals(Map.of("STICK", 4), plan.produced());
    }

    @Test
    void craftsIntermediatesWhenTheStockIsMissing() {
        // 8 gravetos = 2 receitas = 4 tábuas = 1 tronco
        CraftPlan plan = plan("STICK", 8, Map.of("LOG", 1));
        assertTrue(plan.success());
        assertEquals(3, plan.crafts());
        assertEquals(Map.of("LOG", 1), plan.consumed());
        assertEquals(Map.of("STICK", 8), plan.produced());
    }

    @Test
    void leftoversOfARecipeAreReturnedToTheStorage() {
        // 1 graveto: a receita rende 4, e o tronco rende 4 tábuas das quais 2 sobram
        CraftPlan plan = plan("STICK", 1, Map.of("LOG", 1));
        assertTrue(plan.success());
        assertEquals(Map.of("LOG", 1), plan.consumed());
        assertEquals(Map.of("STICK", 4, "PLANKS", 2), plan.produced());
    }

    @Test
    void reportsWhatIsMissingInsteadOfCraftingPartially() {
        CraftPlan plan = plan("DIAMOND_PICKAXE", 1, Map.of("LOG", 1, "DIAMOND", 2));
        assertFalse(plan.success());
        assertEquals(Map.of("DIAMOND", 1), plan.missing());
        assertTrue(plan.consumed().isEmpty() && plan.produced().isEmpty(), "a failed plan changes nothing");
    }

    @Test
    void buildsAWholeToolFromRawMaterials() {
        CraftPlan plan = plan("DIAMOND_PICKAXE", 2, Map.of("LOG", 1, "DIAMOND", 6));
        assertTrue(plan.success());
        assertEquals(Map.of("LOG", 1, "DIAMOND", 6), plan.consumed());
        assertEquals(2, plan.produced().get("DIAMOND_PICKAXE"));
    }

    @Test
    void anIngredientThatAcceptsSeveralMaterialsUsesWhatIsInStock() {
        CraftPlan plan = plan("STICK", 4, Map.of("BIRCH_PLANKS", 2));
        assertTrue(plan.success());
        assertEquals(Map.of("BIRCH_PLANKS", 2), plan.consumed());
    }

    @Test
    void anIngredientCanBeSplitAcrossMaterials() {
        CraftPlan plan = plan("STICK", 4, Map.of("PLANKS", 1, "BIRCH_PLANKS", 1));
        assertTrue(plan.success());
        assertEquals(Map.of("PLANKS", 1, "BIRCH_PLANKS", 1), plan.consumed());
    }

    @Test
    void circularPatternsFailInsteadOfLooping() {
        List<PatternRecipe> loop = List.of(
                new PatternRecipe("a", "A", 1, List.of(List.of("B"))),
                new PatternRecipe("b", "B", 1, List.of(List.of("A"))));
        CraftPlan plan = CraftPlanner.plan("A", 1, Map.of(), loop, 1000);
        assertFalse(plan.success());
    }

    @Test
    void refusesChainsWithTooManySteps() {
        CraftPlan plan = CraftPlanner.plan("STICK", 4000, Map.of("LOG", 1000), ALL, 50);
        assertFalse(plan.success());
        assertTrue(plan.reason().contains("50"));
    }

    @Test
    void unknownTargetsAndBadAmountsAreRejected() {
        assertFalse(plan("DIRT", 1, Map.of("DIRT", 10)).success());
        assertFalse(plan("STICK", 0, Map.of("PLANKS", 2)).success());
    }

    @Test
    void theStockPassedInIsNeverModified() {
        Map<String, Integer> stock = new java.util.HashMap<>(Map.of("LOG", 1));
        plan("STICK", 8, stock);
        assertEquals(Map.of("LOG", 1), stock);
    }
}
