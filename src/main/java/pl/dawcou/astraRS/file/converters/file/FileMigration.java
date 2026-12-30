package pl.dawcou.astraRS.file.converters.file;

public interface FileMigration {
    boolean needsMigration();

    void migrate();
}
