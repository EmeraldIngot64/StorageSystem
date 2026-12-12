package com.emeraldingot.storagesystem.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.logging.Level;
import java.util.logging.Logger;

// Copia o database.db para plugins/StorageSystem/backups antes de abrir a conexão (antes de qualquer migração)
public final class DatabaseBackup {
    private static final int KEEP = 5;

    private DatabaseBackup() {
    }

    public static void backup(File dataFolder, Logger logger) {
        File database = new File(dataFolder, "database.db");
        if (!database.isFile() || database.length() == 0) {
            return;
        }

        try {
            File backups = new File(dataFolder, "backups");
            if (!backups.exists() && !backups.mkdirs()) {
                return;
            }

            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
            Files.copy(database.toPath(), new File(backups, "database-" + stamp + ".db").toPath(),
                    StandardCopyOption.REPLACE_EXISTING);

            File[] old = backups.listFiles((dir, name) -> name.startsWith("database-") && name.endsWith(".db"));
            if (old != null && old.length > KEEP) {
                Arrays.sort(old); // o nome carrega a data, então ordem alfabética = cronológica
                for (int i = 0; i < old.length - KEEP; i++) {
                    old[i].delete();
                }
            }
        } catch (IOException | RuntimeException e) {
            // Backup nunca pode impedir o plugin de iniciar
            logger.log(Level.WARNING, "Could not back up database.db", e);
        }
    }
}
