package com.emeraldingot.storagesystem.crafting;

import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.BlastingRecipe;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.FurnaceRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.SmokingRecipe;
import org.bukkit.inventory.StonecuttingRecipe;

import java.util.Iterator;

/**
 * Transforma o que o jogador montou numa estação (grade, fornalha, cortador de pedra, composteira) na receita que
 * o padrão vai guardar. Só lê: quem cria o item é {@link #toItem}.
 */
public final class PatternEncoding {
    private PatternEncoding() {}

    public enum Station {
        CRAFTING("Crafting Table", Material.CRAFTING_TABLE),
        FURNACE("Furnace", Material.FURNACE),
        BLAST_FURNACE("Blast Furnace", Material.BLAST_FURNACE),
        SMOKER("Smoker", Material.SMOKER),
        STONECUTTER("Stonecutter", Material.STONECUTTER),
        COMPOSTER("Composter", Material.COMPOSTER);

        public final String label;
        public final Material icon;

        Station(String label, Material icon) {
            this.label = label;
            this.icon = icon;
        }
    }

    public record Encoded(String id, String station, PatternRecipe recipe) {}

    public static ItemStack toItem(Encoded encoded) {
        return CraftingPattern.create(encoded.id(), encoded.station(), encoded.recipe());
    }

    private static boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir();
    }

    private static Encoded of(Recipe recipe, Station station) {
        if (!(recipe instanceof Keyed keyed)) {
            return null;
        }
        PatternRecipe parsed = PatternRecipeFactory.from(recipe);
        return parsed == null ? null : new Encoded(keyed.getKey().toString(), station.label, parsed);
    }

    // Grade 3x3 (ou 2x2) como o jogador deixou; null se não forma uma receita simples
    public static Encoded crafting(ItemStack[] matrix, World world) {
        boolean any = false;
        for (ItemStack item : matrix) {
            any |= !isEmpty(item);
        }
        if (!any) {
            return null;
        }
        ItemStack[] copy = new ItemStack[matrix.length];
        for (int i = 0; i < matrix.length; i++) {
            copy[i] = matrix[i] == null ? null : matrix[i].clone();
        }
        Recipe recipe = Bukkit.getCraftingRecipe(copy, world);
        return recipe == null ? null : of(recipe, Station.CRAFTING);
    }

    // Fornalha, alto-forno e defumador: a receita que cozinha o item colocado na entrada
    public static Encoded cooking(Station station, ItemStack input) {
        if (isEmpty(input)) {
            return null;
        }
        Iterator<Recipe> iterator = Bukkit.recipeIterator();
        while (iterator.hasNext()) {
            Recipe recipe = iterator.next();
            boolean matches = switch (station) {
                case FURNACE -> recipe instanceof FurnaceRecipe;
                case BLAST_FURNACE -> recipe instanceof BlastingRecipe;
                case SMOKER -> recipe instanceof SmokingRecipe;
                default -> false;
            };
            if (matches && ((CookingRecipe<?>) recipe).getInputChoice().test(input)) {
                Encoded encoded = of(recipe, station);
                if (encoded != null) {
                    return encoded;
                }
            }
        }
        return null;
    }

    // Cortador de pedra: vários resultados por entrada, então o jogador escolhe o resultado na tela
    public static Encoded stonecutting(ItemStack input, ItemStack chosenResult) {
        if (isEmpty(input) || isEmpty(chosenResult)) {
            return null;
        }
        Iterator<Recipe> iterator = Bukkit.recipeIterator();
        while (iterator.hasNext()) {
            Recipe recipe = iterator.next();
            if (recipe instanceof StonecuttingRecipe cutting
                    && cutting.getResult().getType() == chosenResult.getType()
                    && cutting.getInputChoice().test(input)) {
                Encoded encoded = of(recipe, Station.STONECUTTER);
                if (encoded != null) {
                    return encoded;
                }
            }
        }
        return null;
    }

    public static Encoded composter(ItemStack input) {
        if (isEmpty(input)) {
            return null;
        }
        PatternRecipe recipe = PatternRecipeFactory.composter(input.getType());
        return recipe == null ? null : new Encoded(recipe.id(), Station.COMPOSTER.label, recipe);
    }
}
