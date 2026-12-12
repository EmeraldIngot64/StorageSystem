package com.emeraldingot.storagesystem.crafting;

import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

// Converte receitas do Minecraft em PatternRecipe. Só aceita receitas simples (shaped/shapeless) cujo
// resultado e ingredientes são itens comuns, sem meta; o resto devolve null.
public final class PatternRecipeFactory {
    private PatternRecipeFactory() {}

    public static PatternRecipe from(Recipe recipe) {
        if (!(recipe instanceof Keyed keyed)) {
            return null;
        }

        ItemStack result = recipe.getResult();
        // Resultado "comum": igual a um item recém-criado do mesmo material (hasItemMeta pode ser true só por componentes padrão)
        if (result.getType().isAir() || !result.isSimilar(new ItemStack(result.getType()))) {
            return null;
        }

        List<RecipeChoice> choices = new ArrayList<>();
        if (recipe instanceof ShapedRecipe shaped) {
            Map<Character, RecipeChoice> map = shaped.getChoiceMap();
            for (String row : shaped.getShape()) {
                for (char symbol : row.toCharArray()) {
                    if (symbol == ' ') {
                        continue;
                    }
                    RecipeChoice choice = map.get(symbol);
                    if (choice != null) {
                        choices.add(choice);
                    }
                }
            }
        } else if (recipe instanceof ShapelessRecipe shapeless) {
            choices.addAll(shapeless.getChoiceList());
        } else if (recipe instanceof org.bukkit.inventory.CookingRecipe<?> cooking) {
            choices.add(cooking.getInputChoice());
        } else if (recipe instanceof org.bukkit.inventory.StonecuttingRecipe stonecutting) {
            choices.add(stonecutting.getInputChoice());
        } else {
            return null;
        }

        List<List<String>> ingredients = new ArrayList<>();
        for (RecipeChoice choice : choices) {
            List<String> materials = materialsOf(choice);
            if (materials == null || materials.isEmpty()) {
                return null;
            }
            ingredients.add(materials);
        }
        if (ingredients.isEmpty()) {
            return null;
        }

        return new PatternRecipe(keyed.getKey().toString(), result.getType().name(), result.getAmount(), ingredients);
    }

    private static List<String> materialsOf(RecipeChoice choice) {
        List<String> materials = new ArrayList<>();
        if (choice instanceof RecipeChoice.MaterialChoice materialChoice) {
            for (Material material : materialChoice.getChoices()) {
                materials.add(material.name());
            }
            return materials;
        }
        if (choice instanceof RecipeChoice.ExactChoice exactChoice) {
            for (ItemStack stack : exactChoice.getChoices()) {
                if (!stack.isSimilar(new ItemStack(stack.getType()))) {
                    return null; // item com meta não existe no armazenamento como "item comum"
                }
                materials.add(stack.getType().name());
            }
            return materials;
        }
        return null;
    }

    public static PatternRecipe fromKey(NamespacedKey key) {
        Recipe recipe = Bukkit.getRecipe(key);
        return recipe == null ? null : from(recipe);
    }

    // Receitas suportadas que produzem o material, com a chave de cada uma
    public static List<Map.Entry<NamespacedKey, Recipe>> recipesFor(Material material) {
        List<Map.Entry<NamespacedKey, Recipe>> found = new ArrayList<>();
        Iterator<Recipe> iterator = Bukkit.recipeIterator();
        while (iterator.hasNext()) {
            Recipe recipe = iterator.next();
            if (recipe.getResult().getType() == material && recipe instanceof Keyed keyed && from(recipe) != null) {
                found.add(Map.entry(keyed.getKey(), recipe));
            }
        }
        return found;
    }

    // Nome da estação que executa a receita (aparece na descrição do padrão)
    public static String station(Recipe recipe) {
        if (recipe instanceof org.bukkit.inventory.BlastingRecipe) {
            return "Blast Furnace";
        }
        if (recipe instanceof org.bukkit.inventory.SmokingRecipe) {
            return "Smoker";
        }
        if (recipe instanceof org.bukkit.inventory.CampfireRecipe) {
            return "Campfire";
        }
        if (recipe instanceof org.bukkit.inventory.FurnaceRecipe) {
            return "Furnace";
        }
        if (recipe instanceof org.bukkit.inventory.StonecuttingRecipe) {
            return "Stonecutter";
        }
        return "Crafting Table";
    }

    public static final String COMPOSTER_PREFIX = "composter:";

    // Composteira: N itens iguais viram 1 farinha de osso (valor esperado, ver CompostRules)
    public static PatternRecipe composter(Material material) {
        if (!CompostRules.isCompostable(material)) {
            return null;
        }
        List<List<String>> ingredients = new ArrayList<>();
        for (int i = 0; i < CompostRules.itemsPerBoneMeal(material); i++) {
            ingredients.add(List.of(material.name()));
        }
        return new PatternRecipe(COMPOSTER_PREFIX + material.name(), CompostRules.OUTPUT, 1, ingredients);
    }
}
