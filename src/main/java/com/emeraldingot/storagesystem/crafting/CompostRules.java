package com.emeraldingot.storagesystem.crafting;

import org.bukkit.Material;
import org.bukkit.Tag;

import java.util.HashMap;
import java.util.Map;

/**
 * A composteira é aleatória; o padrão usa o valor esperado: são precisos 7 sucessos para gerar 1 farinha de osso,
 * então gastam-se ceil(7 / chance) itens. As chances seguem a tabela do jogo.
 */
public final class CompostRules {
    public static final String OUTPUT = "BONE_MEAL";
    private static final Map<Material, Integer> PERCENT = new HashMap<>();

    static {
        tier(30, "KELP", "DRIED_KELP", "WHEAT_SEEDS", "BEETROOT_SEEDS", "MELON_SEEDS", "PUMPKIN_SEEDS",
                "TORCHFLOWER_SEEDS", "PITCHER_POD", "SWEET_BERRIES", "GLOW_BERRIES", "HANGING_ROOTS", "MANGROVE_ROOTS",
                "MOSS_CARPET", "SHORT_GRASS", "GRASS", "SEAGRASS");
        tier(50, "CACTUS", "DRIED_KELP_BLOCK", "MELON_SLICE", "SUGAR_CANE", "TALL_GRASS", "VINE", "WEEPING_VINES",
                "TWISTING_VINES", "NETHER_SPROUTS", "SMALL_DRIPLEAF", "GLOW_LICHEN");
        tier(65, "APPLE", "AZALEA", "FLOWERING_AZALEA", "BEETROOT", "BIG_DRIPLEAF", "CARROT", "COCOA_BEANS", "FERN",
                "LARGE_FERN", "LILY_PAD", "MELON", "MOSS_BLOCK", "BROWN_MUSHROOM", "RED_MUSHROOM", "MUSHROOM_STEM",
                "NETHER_WART", "POTATO", "PUMPKIN", "CARVED_PUMPKIN", "SEA_PICKLE", "SHROOMLIGHT", "SPORE_BLOSSOM",
                "WHEAT", "CRIMSON_FUNGUS", "WARPED_FUNGUS", "CRIMSON_ROOTS", "WARPED_ROOTS");
        tier(85, "BAKED_POTATO", "BREAD", "COOKIE", "HAY_BLOCK", "BROWN_MUSHROOM_BLOCK", "RED_MUSHROOM_BLOCK",
                "NETHER_WART_BLOCK", "WARPED_WART_BLOCK");
        tier(100, "CAKE", "PUMPKIN_PIE");
    }

    private CompostRules() {}

    private static void tier(int percent, String... names) {
        for (String name : names) {
            Material material = Material.matchMaterial(name);
            if (material != null) {
                PERCENT.put(material, percent);
            }
        }
    }

    // 0 = não compostável
    public static int percent(Material material) {
        Integer value = PERCENT.get(material);
        if (value != null) {
            return value;
        }
        if (Tag.LEAVES.isTagged(material) || Tag.SAPLINGS.isTagged(material)) {
            return 30;
        }
        if (Tag.FLOWERS.isTagged(material)) {
            return 65;
        }
        return 0;
    }

    public static boolean isCompostable(Material material) {
        return percent(material) > 0;
    }

    // Quantos itens rendem 1 farinha de osso
    public static int itemsPerBoneMeal(Material material) {
        int percent = percent(material);
        if (percent <= 0) {
            throw new IllegalArgumentException(material + " is not compostable");
        }
        return (700 + percent - 1) / percent;
    }
}
