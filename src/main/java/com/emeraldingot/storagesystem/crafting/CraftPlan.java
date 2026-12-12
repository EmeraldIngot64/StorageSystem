package com.emeraldingot.storagesystem.crafting;

import java.util.Map;

/**
 * Resultado de um planejamento.
 *
 * @param success   a cadeia inteira é possível com o que há no armazenamento
 * @param crafts    quantas execuções de receita foram necessárias, somando todas as etapas
 * @param consumed  o que sai do armazenamento (já descontando intermediários feitos e usados no caminho)
 * @param produced  o que entra no armazenamento: o pedido e as sobras das receitas
 * @param missing   quando falha, o que faltou (ingredientes sem receita e sem estoque)
 * @param reason    quando falha, o motivo em uma frase
 */
public record CraftPlan(boolean success, int crafts, Map<String, Integer> consumed, Map<String, Integer> produced,
                        Map<String, Integer> missing, String reason) {
}
