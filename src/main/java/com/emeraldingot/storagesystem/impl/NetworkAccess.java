package com.emeraldingot.storagesystem.impl;

import com.emeraldingot.storagesystem.StorageSystem;
import com.emeraldingot.storagesystem.langauge.Language;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Dispenser;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Redes privadas: o dono e os jogadores de confiança ficam gravados no controller (PDC do dispenser).
 * Controllers sem dono (colocados antes deste recurso) continuam abertos a todos até um admin usar /storagesystem claim.
 */
public final class NetworkAccess {
    private NetworkAccess() {}

    private static NamespacedKey ownerKey() {
        return new NamespacedKey(StorageSystem.getInstance(), "controller_owner");
    }

    private static NamespacedKey trustedKey() {
        return new NamespacedKey(StorageSystem.getInstance(), "controller_trusted");
    }

    public static boolean isEnabled() {
        return StorageSystem.getInstance().getConfig().getBoolean("private-networks", true);
    }

    // Regra pura, sem Bukkit: dono null = rede aberta
    public static boolean allows(UUID owner, Set<UUID> trusted, UUID player, boolean bypass) {
        if (owner == null || bypass) {
            return true;
        }
        return owner.equals(player) || trusted.contains(player);
    }

    // Usado ao colocar o controller: grava no estado já em mãos, o chamador faz o update()
    public static void stampOwner(Dispenser dispenser, UUID owner) {
        dispenser.getPersistentDataContainer().set(ownerKey(), PersistentDataType.STRING, owner.toString());
    }

    public static UUID getOwner(Location controller) {
        Dispenser dispenser = dispenser(controller);
        if (dispenser == null) {
            return null;
        }
        String raw = dispenser.getPersistentDataContainer().get(ownerKey(), PersistentDataType.STRING);
        return parse(raw);
    }

    public static Set<UUID> getTrusted(Location controller) {
        Dispenser dispenser = dispenser(controller);
        if (dispenser == null) {
            return new LinkedHashSet<>();
        }
        return decode(dispenser.getPersistentDataContainer().get(trustedKey(), PersistentDataType.STRING));
    }

    public static void setOwner(Location controller, UUID owner) {
        Dispenser dispenser = dispenser(controller);
        if (dispenser == null) {
            return;
        }
        PersistentDataContainer pdc = dispenser.getPersistentDataContainer();
        if (owner == null) {
            pdc.remove(ownerKey());
            pdc.remove(trustedKey());
        } else {
            pdc.set(ownerKey(), PersistentDataType.STRING, owner.toString());
        }
        dispenser.update();
    }

    public static void setTrusted(Location controller, Set<UUID> trusted) {
        Dispenser dispenser = dispenser(controller);
        if (dispenser == null) {
            return;
        }
        if (trusted.isEmpty()) {
            dispenser.getPersistentDataContainer().remove(trustedKey());
        } else {
            dispenser.getPersistentDataContainer().set(trustedKey(), PersistentDataType.STRING, encode(trusted));
        }
        dispenser.update();
    }

    public static boolean canAccess(Player player, Location controller) {
        if (!isEnabled()) {
            return true;
        }
        return allows(getOwner(controller), getTrusted(controller), player.getUniqueId(), player.hasPermission("storagesystem.admin"));
    }

    // Todos os controllers ligados a um bloco da rede precisam liberar o jogador
    public static boolean canAccessAll(Player player, Collection<Location> controllers) {
        for (Location controller : controllers) {
            if (!canAccess(player, controller)) {
                return false;
            }
        }
        return true;
    }

    // true se liberado; senão avisa o jogador e devolve false
    public static boolean checkAndWarn(Player player, Collection<Location> controllers) {
        if (canAccessAll(player, controllers)) {
            return true;
        }
        player.sendMessage(Language.NETWORK_PRIVATE);
        return false;
    }

    public static String encode(Set<UUID> ids) {
        StringBuilder builder = new StringBuilder();
        for (UUID id : ids) {
            if (builder.length() > 0) {
                builder.append(',');
            }
            builder.append(id);
        }
        return builder.toString();
    }

    public static Set<UUID> decode(String raw) {
        Set<UUID> ids = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) {
            return ids;
        }
        for (String part : raw.split(",")) {
            UUID id = parse(part.trim());
            if (id != null) {
                ids.add(id);
            }
        }
        return ids;
    }

    private static UUID parse(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static Dispenser dispenser(Location controller) {
        if (controller == null || controller.getWorld() == null || controller.getBlock().getType() != Material.DISPENSER) {
            return null;
        }
        return (Dispenser) controller.getBlock().getState();
    }
}
