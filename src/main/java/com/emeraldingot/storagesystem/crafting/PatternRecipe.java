package com.emeraldingot.storagesystem.crafting;

import java.util.List;

/**
 * Uma receita como o planejador a enxerga, sem depender do Bukkit: o que produz e, para cada unidade de
 * ingrediente, os materiais que servem (ex.: qualquer tábua).
 *
 * @param id             identificador estável (a chave da receita no Minecraft)
 * @param output         material produzido
 * @param outputAmount   quantos itens uma execução produz
 * @param ingredients    um item por unidade consumida; cada item lista os materiais aceitos
 */
public record PatternRecipe(String id, String output, int outputAmount, List<List<String>> ingredients) {
    public PatternRecipe {
        if (outputAmount <= 0) {
            throw new IllegalArgumentException("outputAmount must be positive");
        }
        ingredients = List.copyOf(ingredients);
    }
}
