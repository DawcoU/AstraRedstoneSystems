package pl.dawcou.astrars.file.converters.file;

public interface FileMigration {
    boolean needsMigration();

    void migrate();
}
