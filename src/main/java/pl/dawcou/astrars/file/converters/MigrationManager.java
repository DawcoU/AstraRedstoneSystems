package pl.dawcou.astrars.file.converters;

import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.file.converters.file.FileMigration;
import pl.dawcou.astrars.file.converters.file.migrations.GateSchemaMigration;
import pl.dawcou.astrars.file.converters.file.migrations.YamlToJsonMigration;

import java.util.List;
import java.util.logging.Level;

public class MigrationManager {
    private final AstraRS plugin;
    private final List<FileMigration> migrations;

    public MigrationManager(AstraRS plugin) {
        this.plugin = plugin;
        this.migrations = List.of(
                new YamlToJsonMigration(plugin),
                new GateSchemaMigration(plugin)
        );
    }

    public void migrate() {
        // Check each migration after the previous one has completed.
        // The YAML migration can create the JSON required by the schema migration.
        for (FileMigration migration : migrations) {
            String name = migration.getClass().getSimpleName();
            try {
                if (!migration.needsMigration()) continue;
                plugin.getLogger().info("Running migration: " + name);
                migration.migrate();
            } catch (Exception exception) {
                plugin.getLogger().log(Level.SEVERE, "Migration failed: " + name, exception);
                throw new IllegalStateException("Cannot continue file migrations", exception);
            }
        }
    }
}
