package com.emeraldingot.storagesystem.impl;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class NetworkAccessTest {
    private final UUID owner = UUID.randomUUID();
    private final UUID friend = UUID.randomUUID();
    private final UUID stranger = UUID.randomUUID();

    @Test
    void networkWithoutOwnerStaysOpenForLegacyControllers() {
        assertTrue(NetworkAccess.allows(null, Set.of(), stranger, false));
    }

    @Test
    void ownerAndTrustedPlayersGetIn() {
        assertTrue(NetworkAccess.allows(owner, Set.of(friend), owner, false));
        assertTrue(NetworkAccess.allows(owner, Set.of(friend), friend, false));
    }

    @Test
    void strangersAreRefusedUnlessAdmin() {
        assertFalse(NetworkAccess.allows(owner, Set.of(friend), stranger, false));
        assertTrue(NetworkAccess.allows(owner, Set.of(friend), stranger, true));
    }

    @Test
    void trustedListSurvivesEncodingAndIgnoresGarbage() {
        Set<UUID> ids = new LinkedHashSet<>(Set.of(owner, friend));
        assertEquals(ids, NetworkAccess.decode(NetworkAccess.encode(ids)));
        assertTrue(NetworkAccess.decode(null).isEmpty());
        assertTrue(NetworkAccess.decode("").isEmpty());
        assertEquals(Set.of(friend), NetworkAccess.decode("not-a-uuid," + friend));
    }
}
