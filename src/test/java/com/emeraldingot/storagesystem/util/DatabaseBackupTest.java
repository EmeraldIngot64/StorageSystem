package com.emeraldingot.storagesystem.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseBackupTest {
    private final Logger logger = Logger.getLogger("test");

    @TempDir
    File dataFolder;

    @Test
    void doesNothingWithoutADatabase() {
        DatabaseBackup.backup(dataFolder, logger);
        assertFalse(new File(dataFolder, "backups").exists());
    }

    @Test
    void copiesTheDatabaseByteForByte() throws Exception {
        byte[] content = {1, 2, 3, 4, 5};
        Files.write(new File(dataFolder, "database.db").toPath(), content);

        DatabaseBackup.backup(dataFolder, logger);

        File[] backups = new File(dataFolder, "backups").listFiles();
        assertNotNull(backups);
        assertEquals(1, backups.length);
        assertArrayEquals(content, Files.readAllBytes(backups[0].toPath()));
        // o original continua intacto
        assertArrayEquals(content, Files.readAllBytes(new File(dataFolder, "database.db").toPath()));
    }

    @Test
    void keepsOnlyTheFiveNewestBackups() throws Exception {
        Files.write(new File(dataFolder, "database.db").toPath(), new byte[]{9});
        File backups = new File(dataFolder, "backups");
        assertTrue(backups.mkdirs());
        for (int day = 1; day <= 7; day++) {
            Files.write(new File(backups, "database-2020010" + day + "-000000.db").toPath(), new byte[]{1});
        }

        DatabaseBackup.backup(dataFolder, logger);

        String[] names = backups.list();
        assertNotNull(names);
        Arrays.sort(names);
        assertEquals(5, names.length);
        assertFalse(Arrays.asList(names).contains("database-20200101-000000.db"));
        assertFalse(Arrays.asList(names).contains("database-20200102-000000.db"));
        assertTrue(Arrays.asList(names).contains("database-20200107-000000.db"));
    }

    @Test
    void emptyDatabaseFileIsNotBackedUp() throws Exception {
        Files.write(new File(dataFolder, "database.db").toPath(), new byte[0]);
        DatabaseBackup.backup(dataFolder, logger);
        assertFalse(new File(dataFolder, "backups").exists());
    }
}
