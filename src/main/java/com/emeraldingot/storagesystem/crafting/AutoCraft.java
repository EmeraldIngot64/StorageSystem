package com.emeraldingot.storagesystem.crafting;

import com.emeraldingot.storagesystem.impl.StorageCellData;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pedido de craft automático: planeja a cadeia com os padrões da rede e, se for possível, retira os ingredientes
 * do armazenamento e guarda o resultado (mais as sobras) de volta. Nada é fabricado pela metade: ou a cadeia
 * inteira funciona ou o armazenamento não é tocado.
 */
public final class AutoCraft {
    public static final int MAX_CRAFTS = 2000;

    private AutoCraft() {}

    /**
     * @param plan      o plano calculado (também em caso de falha, com o que faltou)
     * @param overflow  itens que não couberam no armazenamento ao guardar o resultado; o chamador entrega ao jogador
     */
    public record Result(CraftPlan plan, List<ItemStack> overflow) {
        public boolean success() {
            return plan.success();
        }
    }

    // Só conta itens comuns (sem meta): é o que as receitas dos padrões enxergam
    public static Map<String, Integer> stockOf(StorageCellData data) {
        Map<String, Integer> stock = new HashMap<>();
        for (ItemStack item : data.getItems()) {
            // isSimilar: itens vindos do banco podem ter meta "vazia", que ainda é um item comum
            if (!item.isSimilar(new ItemStack(item.getType()))) {
                continue;
            }
            stock.merge(item.getType().name(), item.getAmount(), Integer::sum);
        }
        return stock;
    }

    public static Result run(StorageCellData data, List<PatternRecipe> recipes, Material target, int amount) {
        CraftPlan plan = CraftPlanner.plan(target.name(), amount, stockOf(data), recipes, MAX_CRAFTS);
        if (!plan.success()) {
            return new Result(plan, List.of());
        }

        // Tira primeiro tudo o que a cadeia consome; isso também libera espaço para o resultado
        for (Map.Entry<String, Integer> entry : plan.consumed().entrySet()) {
            data.remove(new ItemStack(Material.valueOf(entry.getKey()), entry.getValue()));
        }

        List<ItemStack> overflow = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : plan.produced().entrySet()) {
            Material material = Material.valueOf(entry.getKey());
            int left = entry.getValue();
            // A capacidade é conferida item a item; o que não couber sai para o jogador em vez de se perder
            int fits = Math.min(left, data.fitAmount(new ItemStack(material, 1)));
            if (fits > 0) {
                data.add(new ItemStack(material, fits));
                left -= fits;
            }
            while (left > 0) {
                int stack = Math.min(left, material.getMaxStackSize());
                overflow.add(new ItemStack(material, stack));
                left -= stack;
            }
        }
        return new Result(plan, overflow);
    }
}
