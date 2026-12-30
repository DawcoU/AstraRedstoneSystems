package pl.dawcou.astraRS.worldedit.schematic;

import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.entity.Player;
import com.sk89q.worldedit.extent.clipboard.io.BuiltInClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.session.ClipboardHolder;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.worldedit.clipboard.WorldEditClipboardMaterializer;
import pl.dawcou.astraRS.worldedit.data.WorldEditGateData.Template;
import pl.dawcou.astraRS.worldedit.data.WorldEditGateData;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class WorldEditSchematicManager {
    private final AstraRS plugin;

    private final WorldEditGateData data;

    public WorldEditSchematicManager(AstraRS plugin, WorldEditGateData data) {
        this.plugin = plugin;

        this.data = data;
    }

    // --------------------------------------------------
    // Command arguments and dispatch
    // --------------------------------------------------

    public void execute(org.bukkit.entity.Player player, String[] args, Runnable next) {
        try {
            boolean save = args[1].equalsIgnoreCase("save");

            Player actor = BukkitAdapter.adapt(player);

            String kind = save ? "save" : "load";

            if (!actor.hasPermission("worldedit.clipboard." + kind)
                    && !actor.hasPermission("worldedit.schematic." + kind)) {
                throw new IllegalArgumentException("Missing WorldEdit permission.");
            }

            List<String> positional = new ArrayList<>();

            boolean overwrite = false;

            for (int i = 2; i < args.length; i++) {
                if (save && args[i].equalsIgnoreCase("-f")) {
                    overwrite = true;
                } else {
                    positional.add(args[i]);
                }
            }

            if (positional.isEmpty() || positional.size() > 2) {
                throw new IllegalArgumentException("Provide a file name and an optional format.");
            }

            String name = positional.get(0);

            ClipboardFormat format = positional.size() == 2
                    ? ClipboardFormats.findByAlias(positional.get(1))
                    : BuiltInClipboardFormat.SPONGE_V3_SCHEMATIC;

            if (format == null) {
                throw new IllegalArgumentException("Unknown schematic format.");
            }

            WorldEdit worldEdit = WorldEdit.getInstance();

            File directory = worldEdit.getWorkingDirectoryPath(worldEdit.getConfiguration().saveDir).toFile();

            LocalSession session = data.getSession(player);

            if (save) {
                save(player, actor, session, directory, name, format, overwrite, next);
            } else {
                load(player, actor, session, directory, name, format, next);
            }
        } catch (Exception e) {
            player.sendMessage("§cWorldEdit: " + e.getMessage());

            next.run();
        }
    }

    // --------------------------------------------------
    // Save schematics
    // --------------------------------------------------

    private void save(org.bukkit.entity.Player player, Player actor, LocalSession session, File directory,
                      String name, ClipboardFormat format, boolean overwrite, Runnable next) throws Exception {
        File file = WorldEdit.getInstance().getSafeSaveFile(actor, directory, name, format.getPrimaryFileExtension());

        if (file.exists() && (!overwrite || !actor.hasPermission("worldedit.schematic.delete"))) {
            throw new IllegalArgumentException("The file already exists. Overwriting requires -f and delete permission.");
        }

        ClipboardHolder original = session.getClipboard();

        ClipboardHolder holder = new ClipboardHolder(original.getClipboard());

        holder.setTransform(original.getTransform());

        Map<BlockVector3, Template> templates = data.templates(holder.getClipboard());

        if (!templates.isEmpty() && format != BuiltInClipboardFormat.SPONGE_V2_SCHEMATIC
                && format != BuiltInClipboardFormat.SPONGE_V3_SCHEMATIC) {
            throw new IllegalArgumentException("Gate metadata requires Sponge v2 or v3.");
        }

        plugin.getSchedulerManager().runAsync(() -> {
            Exception error = null;

            try {
                var snapshot = WorldEditClipboardMaterializer.materialize(holder, templates);

                var gates = data.exportMetadata(snapshot.clipboard(), snapshot.templates());

                WorldEditSchematicFiles.write(file.toPath(), format, snapshot.clipboard(), gates, overwrite);
            } catch (Exception e) {
                error = e;
            }

            finish(player, name, true, error, next);
        });
    }

    // --------------------------------------------------
    // Load schematics
    // --------------------------------------------------

    private void load(org.bukkit.entity.Player player, Player actor, LocalSession session, File directory,
                      String name, ClipboardFormat format, Runnable next) throws Exception {
        File file = WorldEdit.getInstance().getSafeOpenFile(
                actor, directory, name, "schem", ClipboardFormats.getFileExtensionArray());

        if (!file.isFile()) {
            throw new IllegalArgumentException("Schematic not found.");
        }

        player.sendMessage(plugin.getLanguageManager().getWithPrefix(player, "schematic.loading"));

        plugin.getSchedulerManager().runAsync(() -> {
            WorldEditSchematicFiles.Loaded loaded = null;

            Exception error = null;

            try {
                loaded = WorldEditSchematicFiles.read(file.toPath(), format);
            } catch (Exception e) {
                error = e;
            }

            WorldEditSchematicFiles.Loaded result = loaded;

            Exception failure = error;

            plugin.getSchedulerManager().runSync(() -> finishLoad(player, session, name, result, failure, next));
        });
    }

    private void finishLoad(org.bukkit.entity.Player player, LocalSession session, String name,
                            WorldEditSchematicFiles.Loaded loaded, Exception error, Runnable next) {
        try {
            if (error == null && player.isOnline()) {
                data.attach(loaded.clipboard(), data.importMetadata(loaded.clipboard(), loaded.gates()));

                session.setClipboard(new ClipboardHolder(loaded.clipboard()));
            }
        } catch (Exception e) {
            error = e;
        } finally {
            report(player, name, false, error, loaded == null ? 0 : loaded.gates().size());

            next.run();
        }
    }

    // --------------------------------------------------
    // Completion messages
    // --------------------------------------------------

    private void finish(org.bukkit.entity.Player player, String name, boolean save, Exception error, Runnable next) {
        plugin.getSchedulerManager().runSync(() -> {
            try {
                report(player, name, save, error, 0);
            } finally {
                next.run();
            }
        });
    }

    private void report(org.bukkit.entity.Player player, String name, boolean save, Exception error, int count) {
        if (!player.isOnline()) {
            return;
        }

        if (error != null) {
            plugin.getLogger().warning("Schematic operation failed: " + error);

            String key = save ? "schematic.error.save" : "schematic.error.load";

            player.sendMessage(plugin.getLanguageManager().getWithPrefix(player, key));

            return;
        }

        String key = save ? "schematic.success.save"
                : count == 0 ? "schematic.success.load-empty" : "schematic.success.load";

        player.sendMessage(plugin.getLanguageManager().getWithPrefix(player, key)
                .replace("%name%", name)
                .replace("%count%", String.valueOf(count)));
    }
}
