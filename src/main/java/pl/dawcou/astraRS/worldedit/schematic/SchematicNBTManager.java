package pl.dawcou.astraRS.worldedit.schematic;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.enginehub.linbus.stream.LinBinaryIO;
import org.enginehub.linbus.stream.LinStream;
import org.enginehub.linbus.tree.LinCompoundTag;
import org.enginehub.linbus.tree.LinIntTag;
import org.enginehub.linbus.tree.LinRootEntry;
import org.enginehub.linbus.tree.LinStringTag;
import org.enginehub.linbus.tree.LinTagType;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class SchematicNBTManager {

    private static final String METADATA_KEY = "AstraRS";

    private static final String VERSION_KEY = "Version";

    private static final String GATES_KEY = "GatesJson";

    private SchematicNBTManager() {}

    // --------------------------------------------------
    // Write AstraRS metadata
    // --------------------------------------------------

    public static byte[] write(
            byte[] schematic,
            JsonObject gates
    ) throws IOException {

        LinRootEntry rootEntry;

        try (DataInputStream input = new DataInputStream(
                new GZIPInputStream(
                        new ByteArrayInputStream(schematic)
                )
        )) {
            LinStream stream = LinBinaryIO.read(input);

            rootEntry = LinRootEntry.readFrom(stream);
        }

        LinCompoundTag container = rootEntry.value();

        LinCompoundTag nestedSchematic = container.findTag(
                "Schematic",
                LinTagType.compoundTag()
        );

        boolean nested = nestedSchematic != null;

        LinCompoundTag schematicTag = nested
                ? nestedSchematic
                : container;

        LinCompoundTag metadata = schematicTag.findTag(
                "Metadata",
                LinTagType.compoundTag()
        );

        LinCompoundTag.Builder metadataBuilder = metadata != null
                ? metadata.toBuilder()
                : LinCompoundTag.builder();

        if (gates == null || gates.isEmpty()) {
            metadataBuilder.remove(METADATA_KEY);
        } else {
            LinCompoundTag astraMetadata = LinCompoundTag.builder()
                    .putInt(VERSION_KEY, 1)
                    .putString(GATES_KEY, gates.toString())
                    .build();

            metadataBuilder.put(
                    METADATA_KEY,
                    astraMetadata
            );
        }

        LinCompoundTag updatedMetadata = metadataBuilder.build();

        LinCompoundTag.Builder schematicBuilder =
                schematicTag.toBuilder();

        if (updatedMetadata.value().isEmpty()) {
            schematicBuilder.remove("Metadata");
        } else {
            schematicBuilder.put(
                    "Metadata",
                    updatedMetadata
            );
        }

        LinCompoundTag updatedSchematic = schematicBuilder.build();

        LinCompoundTag updatedRoot;

        if (nested) {
            updatedRoot = container.toBuilder()
                    .put("Schematic", updatedSchematic)
                    .build();
        } else {
            updatedRoot = updatedSchematic;
        }

        ByteArrayOutputStream outputBytes =
                new ByteArrayOutputStream();

        try (GZIPOutputStream gzip =
                     new GZIPOutputStream(outputBytes);

             DataOutputStream output =
                     new DataOutputStream(gzip)) {

            LinBinaryIO.write(
                    output,
                    new LinRootEntry(
                            rootEntry.name(),
                            updatedRoot
                    )
            );
        }

        return outputBytes.toByteArray();
    }

    // --------------------------------------------------
    // Read AstraRS metadata
    // --------------------------------------------------

    public static JsonObject read(byte[] schematic)
            throws IOException {

        LinRootEntry rootEntry;

        try (DataInputStream input = new DataInputStream(
                new GZIPInputStream(
                        new ByteArrayInputStream(schematic)
                )
        )) {
            LinStream stream = LinBinaryIO.read(input);

            rootEntry = LinRootEntry.readFrom(stream);
        }

        LinCompoundTag schematicTag = getSchematicTag(rootEntry);

        LinCompoundTag metadata = schematicTag.findTag(
                "Metadata",
                LinTagType.compoundTag()
        );

        if (metadata == null) {
            return new JsonObject();
        }

        LinCompoundTag astraMetadata = metadata.findTag(
                METADATA_KEY,
                LinTagType.compoundTag()
        );

        if (astraMetadata == null) {
            return new JsonObject();
        }

        LinIntTag version = astraMetadata.findTag(
                VERSION_KEY,
                LinTagType.intTag()
        );

        if (version == null || version.valueAsInt() != 1) {
            throw new IOException("Unsupported AstraRS schematic metadata version.");
        }

        LinStringTag gates = astraMetadata.findTag(
                GATES_KEY,
                LinTagType.stringTag()
        );

        if (gates == null) {
            throw new IOException("Missing AstraRS schematic gate data.");
        }

        try {
            JsonElement parsed = JsonParser.parseString(
                    gates.value()
            );

            if (!parsed.isJsonObject()) {
                throw new IOException("Invalid AstraRS schematic gate data.");
            }

            return parsed.getAsJsonObject();

        } catch (RuntimeException exception) {
            throw new IOException(
                    "Invalid AstraRS schematic metadata.",
                    exception
            );
        }
    }

    private static LinCompoundTag getSchematicTag(
            LinRootEntry rootEntry
    ) {
        LinCompoundTag root = rootEntry.value();

        LinCompoundTag nested = root.findTag(
                "Schematic",
                LinTagType.compoundTag()
        );

        return nested != null ? nested : root;
    }
}
