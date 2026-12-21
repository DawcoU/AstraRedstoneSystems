package pl.dawcou.astrars.worldedit;

import com.google.gson.JsonObject;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.BuiltInClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardWriter;
import com.sk89q.worldedit.session.ClipboardHolder;
import org.bukkit.Bukkit;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import pl.dawcou.astrars.AstraRS;

import java.io.*;
import java.nio.file.*;
import java.util.Map;
import java.util.UUID;

public class WorldEditSchematicManager {

    private final AstraRS plugin;
    private final WorldEditGateData gateData;

    public WorldEditSchematicManager(AstraRS plugin, WorldEditGateData gateData) {
        this.plugin = plugin;
        this.gateData = gateData;
    }

    public boolean handleCommand(
            Player player,
            String[] args
    ) {
        if (args.length < 2) {
            return false;
        }

        String operation = args[1].toLowerCase();

        switch (operation) {
            case "save" -> {
                save(player, args);
                return true;
            }

            case "load" -> {
                load(player, args);
                return true;
            }

            default -> {
                return false;
            }
        }
    }

    private void save(Player player, String[] args) {
        int index = 2;
        boolean overwrite = false;

        if (index < args.length && args[index].equalsIgnoreCase("-f")) {
            overwrite = true;
            index++;
        }

        if (index >= args.length) {
            return;
        }

        String name = args[index++];

        if (index < args.length
                && !args[index].equalsIgnoreCase("sponge")) {
            player.sendMessage(
                    plugin.getLanguageManager().getWithPrefix(
                            player,
                            "schematic.unsupported-format"
                    )
            );
            return;
        }

        Path file;

        try {
            file = resolveFile(name);
        } catch (Exception exception) {
            plugin.getLogger().warning(
                    "Unable to resolve schematic path: "
                            + exception.getMessage()
            );
            return;
        }

        if (Files.exists(file) && !overwrite) {
            player.sendMessage(
                    plugin.getLanguageManager().getWithPrefix(
                            player,
                            "schematic.already-exists"
                    ).replace("%name%", name)
            );
            return;
        }

        LocalSession session = gateData.getSession(player);

        if (session == null) {
            return;
        }

        Clipboard clipboard;

        try {
            clipboard = session.getClipboard().getClipboard();
        } catch (Exception exception) {
            return;
        }

        Map<String, JsonObject> metadata =
                gateData.getClipboardMetadata(player.getUniqueId());

        JsonObject gates = new JsonObject();

        for (Map.Entry<String, JsonObject> entry : metadata.entrySet()) {
            gates.add(entry.getKey(), entry.getValue().deepCopy());
        }

        byte[] clipboardBytes;

        try {
            ByteArrayOutputStream outputBytes =
                    new ByteArrayOutputStream();

            try (ClipboardWriter writer =
                         BuiltInClipboardFormat.SPONGE_V3_SCHEMATIC
                                 .getWriter(outputBytes)) {

                writer.write(clipboard);
            }

            clipboardBytes = outputBytes.toByteArray();

        } catch (Exception exception) {
            plugin.getLogger().warning(
                    "Unable to serialize schematic: "
                            + exception.getMessage()
            );

            player.sendMessage(
                    plugin.getLanguageManager().getWithPrefix(
                            player,
                            "schematic.error.prepare"
                    )
            );
            return;
        }

        plugin.getSchedulerManager().runAsync(() -> {
            try {
                byte[] result = SchematicNBTManager.write(
                        clipboardBytes,
                        gates
                );

                Files.createDirectories(file.getParent());

                Path temporary = Files.createTempFile(
                        file.getParent(),
                        "astrars-",
                        ".tmp"
                );

                try {
                    Files.write(temporary, result);

                    try {
                        Files.move(
                                temporary,
                                file,
                                StandardCopyOption.REPLACE_EXISTING,
                                StandardCopyOption.ATOMIC_MOVE
                        );
                    } catch (AtomicMoveNotSupportedException exception) {
                        Files.move(
                                temporary,
                                file,
                                StandardCopyOption.REPLACE_EXISTING
                        );
                    }
                } finally {
                    Files.deleteIfExists(temporary);
                }

                String message = plugin.getLanguageManager().getWithPrefix(
                        player,
                        "schematic.success.save"
                ).replace("%name%", name);

                if (!gates.isEmpty()) {
                    message += plugin.getLanguageManager().getMessage(
                            "schematic.success.save-metadata"
                    );
                }

                String finalMessage = message;
                plugin.getSchedulerManager().runForEntity(
                        player,
                        () -> player.sendMessage(finalMessage)
                );

            } catch (Exception exception) {
                plugin.getLogger().warning(
                        "Failed to save AstraRS schematic: "
                                + exception.getMessage()
                );

                plugin.getSchedulerManager().runForEntity(
                        player,
                        () -> player.sendMessage(
                                plugin.getLanguageManager().getWithPrefix(
                                        player,
                                        "schematic.error.save"
                                )
                        )
                );
            }
        });
    }

    private void load(Player player, String[] args) {
        if (args.length < 3) {
            return;
        }

        String name = args[2];

        if (args.length > 3
                && !args[3].equalsIgnoreCase("sponge")) {
            player.sendMessage(
                    plugin.getLanguageManager().getWithPrefix(
                            player,
                            "schematic.unsupported-format"
                    )
            );
            return;
        }

        Path file;

        try {
            file = resolveFile(name);
        } catch (Exception exception) {
            plugin.getLogger().warning(
                    "Unable to resolve schematic path: "
                            + exception.getMessage()
            );
            return;
        }

        if (!Files.isRegularFile(file)) {
            return;
        }

        UUID playerUUID = player.getUniqueId();

        player.sendMessage(
                plugin.getLanguageManager().getWithPrefix(
                        player,
                        "schematic.loading"
                )
        );

        plugin.getSchedulerManager().runAsync(() -> {
            try {
                byte[] schematicBytes = Files.readAllBytes(file);

                JsonObject gates =
                        SchematicNBTManager.read(schematicBytes);

                Clipboard clipboard;

                try (ClipboardReader reader =
                             BuiltInClipboardFormat.SPONGE_V3_SCHEMATIC
                                     .getReader(
                                             new ByteArrayInputStream(
                                                     schematicBytes
                                             )
                                     )) {

                    clipboard = reader.read();
                }

                Map<String, JsonObject> metadata =
                        gateData.parseClipboardMetadata(gates);

                plugin.getSchedulerManager().runForEntity(
                        player,
                        () -> {
                            if (!player.isOnline()) {
                                return;
                            }

                            LocalSession session =
                                    gateData.getSession(player);

                            if (session == null) {
                                return;
                            }

                            session.setClipboard(
                                    new ClipboardHolder(clipboard)
                            );

                            gateData.replaceClipboardMetadata(
                                    playerUUID,
                                    metadata
                            );

                            String message;

                            if (metadata.isEmpty()) {
                                message = plugin.getLanguageManager().getWithPrefix(
                                        player,
                                        "schematic.success.load-empty"
                                ).replace("%name%", name);
                            } else {
                                message = plugin.getLanguageManager().getWithPrefix(
                                                player,
                                                "schematic.success.load"
                                        )
                                        .replace("%name%", name)
                                        .replace("%count%", String.valueOf(metadata.size()));
                            }

                            player.sendMessage(message);
                        }
                );

            } catch (Exception exception) {
                plugin.getLogger().warning(
                        "Failed to load AstraRS schematic: "
                                + exception.getMessage()
                );

                plugin.getSchedulerManager().runForEntity(
                        player,
                        () -> player.sendMessage(
                                plugin.getLanguageManager().getWithPrefix(
                                        player,
                                        "schematic.error.load"
                                )
                        )
                );
            }
        });
    }

    private Path resolveFile(String name) throws IOException {
        Plugin worldEdit = Bukkit.getPluginManager()
                .getPlugin("WorldEdit");

        if (worldEdit == null || !worldEdit.isEnabled()) {
            worldEdit = Bukkit.getPluginManager()
                    .getPlugin("FastAsyncWorldEdit");
        }

        if (worldEdit == null || !worldEdit.isEnabled()) {
            throw new IOException("WorldEdit is unavailable.");
        }

        File configFile = new File(
                worldEdit.getDataFolder(),
                "config.yml"
        );

        YamlConfiguration config =
                YamlConfiguration.loadConfiguration(configFile);

        String saveDir = config.getString(
                "saveDir",
                "schematics"
        );

        Path base = worldEdit.getDataFolder()
                .toPath()
                .resolve(saveDir)
                .toAbsolutePath()
                .normalize();

        String filename = name.endsWith(".schem")
                ? name
                : name + ".schem";

        Path file = base.resolve(filename)
                .normalize();

        if (!file.startsWith(base)) {
            throw new IOException("Invalid schematic path.");
        }

        return file;
    }
}