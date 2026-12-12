package com.emeraldingot.storagesystem.crafting;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Planeja uma cadeia de receitas contra um estoque, sem tocar em nada: devolve o que seria consumido e produzido.
 * Lógica pura (materiais como texto) para ser testada sem servidor.
 */
public final class CraftPlanner {
    public static final int MAX_DEPTH = 10;

    private final Map<String, List<PatternRecipe>> recipesByOutput = new HashMap<>();
    private final Map<String, Integer> original;
    private Map<String, Integer> stock;
    private final Map<String, Integer> missing = new LinkedHashMap<>();
    private final int maxCrafts;
    private int crafts;
    private boolean tooManyCrafts;

    private CraftPlanner(List<PatternRecipe> recipes, Map<String, Integer> available, int maxCrafts) {
        for (PatternRecipe recipe : recipes) {
            recipesByOutput.computeIfAbsent(recipe.output(), key -> new ArrayList<>()).add(recipe);
        }
        this.original = new HashMap<>(available);
        this.stock = new HashMap<>(available);
        this.maxCrafts = maxCrafts;
    }

    public static CraftPlan plan(String target, int amount, Map<String, Integer> available,
                                 List<PatternRecipe> recipes, int maxCrafts) {
        if (amount <= 0) {
            return new CraftPlan(false, 0, Map.of(), Map.of(), Map.of(), "The amount must be positive.");
        }
        CraftPlanner planner = new CraftPlanner(recipes, available, maxCrafts);
        if (!planner.recipesByOutput.containsKey(target)) {
            return new CraftPlan(false, 0, Map.of(), Map.of(), Map.of(), "No pattern in this network produces " + target + ".");
        }
        return planner.run(target, amount);
    }

    private CraftPlan run(String target, int amount) {
        boolean ok = craft(target, amount, 0, new ArrayDeque<>());
        if (!ok) {
            String reason = tooManyCrafts
                    ? "That needs more than " + maxCrafts + " crafting steps."
                    : "Some ingredients are missing and have no pattern.";
            return new CraftPlan(false, crafts, Map.of(), Map.of(), new LinkedHashMap<>(missing), reason);
        }

        // Saldo final por material: negativo saiu do armazenamento, positivo entra (o pedido e as sobras)
        Map<String, Integer> consumed = new LinkedHashMap<>();
        Map<String, Integer> produced = new LinkedHashMap<>();
        Map<String, Integer> all = new HashMap<>(original);
        stock.keySet().forEach(key -> all.putIfAbsent(key, 0));
        for (Map.Entry<String, Integer> entry : all.entrySet()) {
            int delta = stock.getOrDefault(entry.getKey(), 0) - entry.getValue();
            if (delta < 0) {
                consumed.put(entry.getKey(), -delta);
            } else if (delta > 0) {
                produced.put(entry.getKey(), delta);
            }
        }
        return new CraftPlan(true, crafts, consumed, produced, Map.of(), "");
    }

    // Executa ceil(amount / saída) vezes uma receita de `material`, ignorando o estoque do próprio material
    private boolean craft(String material, int amount, int depth, Deque<String> path) {
        List<PatternRecipe> recipes = recipesByOutput.get(material);
        if (recipes == null || depth > MAX_DEPTH || path.contains(material)) {
            return false;
        }

        path.push(material);
        try {
            for (PatternRecipe recipe : recipes) {
                Map<String, Integer> savedStock = new HashMap<>(stock);
                int savedCrafts = crafts;

                if (runRecipe(recipe, amount, depth, path)) {
                    return true;
                }
                stock = savedStock;
                crafts = savedCrafts;
                if (tooManyCrafts) {
                    return false;
                }
            }
            return false;
        } finally {
            path.pop();
        }
    }

    private boolean runRecipe(PatternRecipe recipe, int amount, int depth, Deque<String> path) {
        int times = (amount + recipe.outputAmount() - 1) / recipe.outputAmount();
        if (crafts + times > maxCrafts) {
            tooManyCrafts = true;
            return false;
        }
        crafts += times;

        // Agrupa unidades com as mesmas opções (8 tábuas do mesmo tipo viram uma linha de 8 * vezes)
        Map<List<String>, Integer> needs = new LinkedHashMap<>();
        for (List<String> options : recipe.ingredients()) {
            needs.merge(options, times, Integer::sum);
        }

        for (Map.Entry<List<String>, Integer> need : needs.entrySet()) {
            if (!obtain(need.getKey(), need.getValue(), depth + 1, path)) {
                return false;
            }
        }

        stock.merge(recipe.output(), times * recipe.outputAmount(), Integer::sum);
        return true;
    }

    // Consegue `quantity` unidades de qualquer um dos materiais: primeiro do estoque, depois fabricando
    private boolean obtain(List<String> options, int quantity, int depth, Deque<String> path) {
        int remaining = quantity;

        for (String option : options) {
            int take = Math.min(stock.getOrDefault(option, 0), remaining);
            if (take > 0) {
                stock.merge(option, -take, Integer::sum);
                remaining -= take;
            }
            if (remaining == 0) {
                return true;
            }
        }

        for (String option : options) {
            if (!recipesByOutput.containsKey(option)) {
                continue;
            }
            Map<String, Integer> savedStock = new HashMap<>(stock);
            int savedCrafts = crafts;

            if (craft(option, remaining, depth, path)) {
                int take = Math.min(stock.getOrDefault(option, 0), remaining);
                stock.merge(option, -take, Integer::sum);
                if (take >= remaining) {
                    return true;
                }
            }
            stock = savedStock;
            crafts = savedCrafts;
            if (tooManyCrafts) {
                return false;
            }
        }

        // Sem estoque e sem receita que funcione: registra o que faltou (a primeira opção representa o ingrediente)
        missing.merge(options.get(0), remaining, Integer::sum);
        return false;
    }
}
