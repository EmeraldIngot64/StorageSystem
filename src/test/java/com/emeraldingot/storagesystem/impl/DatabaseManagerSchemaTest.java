package com.emeraldingot.storagesystem.impl;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

// Garante que abrir um banco que já tem itens guardados não altera nenhuma linha
class DatabaseManagerSchemaTest {

    @TempDir
    File dir;

    private String url() {
        return "jdbc:sqlite:" + new File(dir, "database.db").getAbsolutePath();
    }

    private void createOldDatabase() throws Exception {
        try (Connection c = DriverManager.getConnection(url()); Statement s = c.createStatement()) {
            s.execute("CREATE TABLE storage_cells (cell_id TEXT UNIQUE, PRIMARY KEY(cell_id))");
            s.execute("CREATE TABLE items (item_id INTEGER PRIMARY KEY AUTOINCREMENT, cell_id TEXT, material TEXT, " +
                    "item_meta TEXT, count INTEGER, FOREIGN KEY (cell_id) REFERENCES storage_cells(cell_id) ON DELETE CASCADE)");
            s.execute("CREATE TABLE metadata (data_version INTEGER PRIMARY KEY)");
            s.execute("INSERT INTO metadata (data_version) VALUES (1)");
            s.execute("INSERT INTO storage_cells (cell_id) VALUES ('11111111-1111-1111-1111-111111111111')");
            s.execute("INSERT INTO items (cell_id, material, item_meta, count) VALUES " +
                    "('11111111-1111-1111-1111-111111111111', 'DIAMOND', 'META-A', 123456)");
            s.execute("INSERT INTO items (cell_id, material, item_meta, count) VALUES " +
                    "('11111111-1111-1111-1111-111111111111', 'OAK_LOG', 'META-B', 7)");
        }
    }

    @Test
    void openingAnExistingDatabaseKeepsEveryStoredItem() throws Exception {
        createOldDatabase();

        DatabaseManager manager = new DatabaseManager(new File(dir, "database.db").getAbsolutePath());
        manager.closeConnection();
        // abrir de novo (próximo restart) também não pode mudar nada
        manager = new DatabaseManager(new File(dir, "database.db").getAbsolutePath());
        manager.closeConnection();

        try (Connection c = DriverManager.getConnection(url()); Statement s = c.createStatement()) {
            try (ResultSet rs = s.executeQuery("SELECT material, item_meta, count FROM items ORDER BY item_id")) {
                assertTrue(rs.next());
                assertEquals("DIAMOND", rs.getString("material"));
                assertEquals("META-A", rs.getString("item_meta"));
                assertEquals(123456, rs.getInt("count"));
                assertTrue(rs.next());
                assertEquals("OAK_LOG", rs.getString("material"));
                assertEquals(7, rs.getInt("count"));
                assertFalse(rs.next());
            }
            try (ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM storage_cells")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
            try (ResultSet rs = s.executeQuery("SELECT data_version FROM metadata")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1));
            }
        }
    }

    @Test
    void createsTheLookupIndex() throws Exception {
        createOldDatabase();
        new DatabaseManager(new File(dir, "database.db").getAbsolutePath()).closeConnection();

        try (Connection c = DriverManager.getConnection(url()); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT name FROM sqlite_master WHERE type = 'index' AND name = 'idx_items_cell_material'")) {
            assertTrue(rs.next());
        }
    }

    @Test
    void createsAFreshDatabaseWithAllTables() throws Exception {
        new DatabaseManager(new File(dir, "database.db").getAbsolutePath()).closeConnection();

        try (Connection c = DriverManager.getConnection(url()); Statement s = c.createStatement();
             ResultSet rs = s.executeQuery("SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' " +
                     "AND name IN ('storage_cells', 'items', 'metadata')")) {
            assertTrue(rs.next());
            assertEquals(3, rs.getInt(1));
        }
    }

    @Test
    void summarisesCellsOrderedByTotalItems() throws Exception {
        createOldDatabase();
        try (Connection c = DriverManager.getConnection(url()); Statement s = c.createStatement()) {
            s.execute("INSERT INTO storage_cells (cell_id) VALUES ('22222222-2222-2222-2222-222222222222')");
            s.execute("INSERT INTO items (cell_id, material, item_meta, count) VALUES " +
                    "('22222222-2222-2222-2222-222222222222', 'STONE', 'META-C', 999999)");
        }

        DatabaseManager manager = new DatabaseManager(new File(dir, "database.db").getAbsolutePath());
        java.util.List<DatabaseManager.CellSummary> summaries = manager.getCellSummaries();
        manager.closeConnection();

        assertEquals(2, summaries.size());
        assertEquals(java.util.UUID.fromString("22222222-2222-2222-2222-222222222222"), summaries.get(0).uuid());
        assertEquals(999999, summaries.get(0).totalItems());
        assertEquals(2, summaries.get(1).stacks());
        assertEquals(123463, summaries.get(1).totalItems());
    }
}
