package com.emeraldingot.storagesystem.integration;

import com.emeraldingot.storagesystem.StorageSystem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginSmokeTest {
    private ServerMock server;

    @BeforeEach
    void setUp() {
        server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown() {
        MockBukkit.unmock();
    }

    @Test
    void pluginLoadsAndEnables() {
        StorageSystem plugin = MockBukkit.load(StorageSystem.class);
        assertTrue(plugin.isEnabled());
    }
}
