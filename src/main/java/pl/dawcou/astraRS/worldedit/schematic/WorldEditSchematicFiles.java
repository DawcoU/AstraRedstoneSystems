package pl.dawcou.astraRS.worldedit.schematic;

import com.google.gson.JsonObject;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.BuiltInClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardWriter;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

final class WorldEditSchematicFiles {
    private WorldEditSchematicFiles() {}

    record Loaded(Clipboard clipboard, JsonObject gates) {}

    // --------------------------------------------------
    // Read schematic and AstraRS metadata
    // --------------------------------------------------

    static Loaded read(Path file, ClipboardFormat fallback) throws IOException {
        byte[] bytes = Files.readAllBytes(file);

        ClipboardFormat detected = ClipboardFormats.findByInputStream(() -> new ByteArrayInputStream(bytes));

        ClipboardFormat format = detected == null ? fallback : detected;

        Clipboard clipboard;

        try (ClipboardReader reader = format.getReader(new ByteArrayInputStream(bytes))) {
            clipboard = reader.read();
        }

        JsonObject gates = new JsonObject();

        if (format == BuiltInClipboardFormat.SPONGE_V1_SCHEMATIC
                || format == BuiltInClipboardFormat.SPONGE_V2_SCHEMATIC
                || format == BuiltInClipboardFormat.SPONGE_V3_SCHEMATIC) {
            gates = SchematicNBTManager.read(bytes);
        }

        return new Loaded(clipboard, gates);
    }

    // --------------------------------------------------
    // Write schematic and AstraRS metadata
    // --------------------------------------------------

    static void write(Path file, ClipboardFormat format, Clipboard clipboard,
                      JsonObject gates, boolean overwrite) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();

        try (ClipboardWriter writer = format.getWriter(bytes)) {
            writer.write(clipboard);
        }

        byte[] output = bytes.toByteArray();

        if (!gates.isEmpty()) {
            output = SchematicNBTManager.write(output, gates);
        }

        Files.createDirectories(file.getParent());

        Path temporary = Files.createTempFile(file.getParent(), "astrars-", ".tmp");

        try {
            Files.write(temporary, output);

            moveIntoPlace(temporary, file, overwrite);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void moveIntoPlace(Path temporary, Path file, boolean overwrite) throws IOException {
        if (!overwrite) {
            Files.move(temporary, file);

            return;
        }

        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
