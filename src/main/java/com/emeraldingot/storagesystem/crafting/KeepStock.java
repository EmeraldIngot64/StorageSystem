package com.emeraldingot.storagesystem.crafting;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.block.StorageControllerBlock;
import com.emeraldingot.storagesystem.impl.ControllerManager;
import com.emeraldingot.storagesystem.impl.StorageCellData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Dispenser;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * "Manter em estoque": a rede guarda uma meta por item (ex.: 64 gravetos) e, sempre que o estoque cai abaixo dela,
 * fabrica a diferença sozinha usando os padrões. As metas ficam no PDC do controller, ao lado do dono da rede.
 */
public final class KeepStock {
    public static final int MAX_TARGETS = 20;
    public static final int MAX_AMOUNT = 100_000;

    private KeepStock() {}

    private static NamespacedKey key() {
        return new NamespacedKey(StorageSystem.getInstance(), "keep_stock");
    }

    // ---------- Formato gravado: "MATERIAL=quantidade,MATERIAL=quantidade" ----------

    public static String encode(Map<Material, Integer> targets) {
        StringBuilder builder = new StringBuilder();
        targets.forEach((material, amount) -> {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(material.name()).append('=').append(amount);
        });
        return builder.toString();
    }

    public static Map<Material, Integer> decode(String raw) {
        Map<Material, Integer> targets = new LinkedHashMap<>();
        if (raw == null || raw.isBlank()) {
            return targets;
        }
        for (String part : raw.split(",")) {
            String[] pair = part.split("=");
            if (pair.length != 2) {
                continue;
            }
            Material material = Material.matchMaterial(pair[0]);
            try {
                int amount = Integer.parseInt(pair[1].trim());
                if (material != null && amount > 0) {
                    targets.put(material, Math.min(amount, MAX_AMOUNT));
                }
            } catch (NumberFormatException ignored) {
                // entrada corrompida: ignora só ela
            }
        }
        return targets;
    }

    // ---------- Metas do controller ----------

    private static Dispenser dispenser(Location controller) {
        return controller.getBlock().getState() instanceof Dispenser d ? d : null;
    }

    public static Map<Material, Integer> get(Location controller) {
        Dispenser dispenser = dispenser(controller);
        return dispenser == null ? new LinkedHashMap<>()
                : decode(dispenser.getPersistentDataContainer().get(key(), PersistentDataType.STRING));
    }

    private static void save(Location controller, Map<Material, Integer> targets) {
        Dispenser dispenser = dispenser(controller);
        if (dispenser == null) {
            return;
        }
        if (targets.isEmpty()) {
            dispenser.getPersistentDataContainer().remove(key());
        } else {
            dispenser.getPersistentDataContainer().set(key(), PersistentDataType.STRING, encode(targets));
        }
        dispenser.update();
    }

    /** @return false se passaria do limite de metas */
    public static boolean set(Location controller, Material material, int amount) {
        Map<Material, Integer> targets = get(controller);
        if (amount <= 0) {
            targets.remove(material);
        } else {
            if (!targets.containsKey(material) && targets.size() >= MAX_TARGETS) {
                return false;
            }
            targets.put(material, Math.min(amount, MAX_AMOUNT));
        }
        save(controller, targets);
        return true;
    }

    // ---------- Reposição ----------

    // O que falta para cada meta (só os itens abaixo da meta)
    public static Map<Material, Integer> shortfalls(Map<Material, Integer> targets, Map<String, Integer> stock) {
        Map<Material, Integer> result = new LinkedHashMap<>();
        targets.forEach((material, target) -> {
            int missing = target - stock.getOrDefault(material.name(), 0);
            if (missing > 0) {
                result.put(material, missing);
            }
        });
        return result;
    }

    /**
     * Repõe o que falta em uma rede. Fabrica só o que cabe no armazenamento, no máximo {@code maxPerCycle} por item
     * por vez, e não faz nada se faltar ingrediente (o plano falha sem tocar em nada).
     *
     * @return quantas metas foram repostas
     */
    public static int restock(StorageCellData data, List<PatternRecipe> recipes, Map<Material, Integer> targets, int maxPerCycle) {
        int restocked = 0;
        for (Map.Entry<Material, Integer> entry : shortfalls(targets, AutoCraft.stockOf(data)).entrySet()) {
            Material material = entry.getKey();
            int amount = Math.min(entry.getValue(), maxPerCycle);
            amount = Math.min(amount, data.fitAmount(new ItemStack(material)));
            if (amount <= 0) {
                continue;
            }
            AutoCraft.Result result = AutoCraft.run(data, recipes, material, amount);
            if (result.success()) {
                restocked++;
            }
        }
        return restocked;
    }

    // ---------- Agendador ----------

    public static void start(StorageSystem plugin) {
        int interval = Math.max(20, plugin.getConfig().getInt("keep-stock-interval-ticks", 100));
        int maxPerCycle = Math.max(1, plugin.getConfig().getInt("keep-stock-max-per-cycle", 64));
        Bukkit.getScheduler().runTaskTimer(plugin, () -> tick(maxPerCycle), interval, interval);
    }

    private static void tick(int maxPerCycle) {
        ControllerManager manager = ControllerManager.getInstance();
        for (Location controller : new ArrayList<>(manager.getControllerLocations())) {
            World world = controller.getWorld();
            if (world == null || !world.isChunkLoaded(controller.getBlockX() >> 4, controller.getBlockZ() >> 4)
                    || !StorageControllerBlock.isStorageController(controller)) {
                continue;
            }
            Map<Material, Integer> targets = get(controller);
            if (targets.isEmpty()) {
                continue;
            }
            // Terminal ou drive abertos têm as células "em mãos"; mexer agora duplicaria itens
            if (manager.isInUse(controller) || manager.isDriveOpen(controller) || !manager.isOnline(controller)) {
                continue;
            }
            List<PatternRecipe> recipes = PatternStorage.collect(controller);
            if (recipes.isEmpty()) {
                continue;
            }
            StorageCellData data = StorageCellData.fromController(controller);
            if (restock(data, recipes, targets, maxPerCycle) > 0) {
                manager.recalculateUsed(controller);
            }
        }
    }
}
