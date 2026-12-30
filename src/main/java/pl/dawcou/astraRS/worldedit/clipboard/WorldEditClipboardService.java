package pl.dawcou.astraRS.worldedit.clipboard;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.entity.Player;
import com.sk89q.worldedit.extension.input.ParserContext;
import com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.function.block.BlockReplace;
import com.sk89q.worldedit.function.mask.Mask;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.function.pattern.Pattern;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.Region;
import com.sk89q.worldedit.regions.selector.CuboidRegionSelector;
import com.sk89q.worldedit.session.ClipboardHolder;
import com.sk89q.worldedit.world.World;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.worldedit.data.WorldEditGateData.Entry;
import pl.dawcou.astraRS.worldedit.data.WorldEditGateData.Template;
import pl.dawcou.astraRS.worldedit.data.WorldEditGateData;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class WorldEditClipboardService extends WorldEditOperationSupport {
    private final WorldEditTransformOperations transforms;

    private final WorldEditHistoryOperations history;

    public WorldEditClipboardService(AstraRS plugin, WorldEditGateData data) {
        super(plugin, data);

        transforms = new WorldEditTransformOperations(plugin, data);

        history = new WorldEditHistoryOperations(plugin, data);
    }

    // --------------------------------------------------
    // Command dispatch
    // --------------------------------------------------

    public void execute(org.bukkit.entity.Player player, String[] args, Runnable next) {
        try {
            Player actor = BukkitAdapter.adapt(player);

            LocalSession session = data.getSession(player);

            String command = args[0].toLowerCase(Locale.ROOT);

            String permission = switch (command) {
                case "copy", "cut", "paste", "rotate", "flip" -> "worldedit.clipboard." + command;

                case "undo", "redo" -> "worldedit.history." + command + ".self";

                default -> throw new IllegalArgumentException("Unknown command.");
            };

            if (!command.equals("undo") && !command.equals("redo") && !actor.hasPermission(permission)) {
                message(player, "denied");

                next.run();

                return;
            }

            if ((command.equals("undo") || command.equals("redo")) && !actor.hasPermission(permission)
                    && !actor.hasPermission("worldedit.history." + command)) {
                message(player, "denied");

                next.run();

                return;
            }

            switch (command) {
                case "copy", "cut" -> copy(player, actor, session, args, command.equals("cut"), next);

                case "paste" -> paste(player, actor, session, args, next);

                case "rotate", "flip" -> {
                    transforms.execute(player, session, args);

                    next.run();
                }

                case "undo", "redo" -> history.execute(player, actor, session, args, command.equals("undo"), next);

                default -> throw new IllegalArgumentException("Unknown command.");
            }
        } catch (Exception e) {
            message(player, "error", "%error%", String.valueOf(e.getMessage()));

            next.run();
        }
    }

    // --------------------------------------------------
    // Copy and cut
    // --------------------------------------------------

    private void copy(org.bukkit.entity.Player player, Player actor, LocalSession session,
                      String[] args, boolean cut, Runnable next) throws Exception {
        Options opts = options(args, "eb");

        if ((!cut && !opts.arguments().isEmpty()) || opts.arguments().size() > 1) {
            throw new IllegalArgumentException("Invalid copy/cut arguments.");
        }

        World world = session.getSelectionWorld();

        if (world == null) {
            throw new IllegalArgumentException("No selection is set.");
        }

        Region region = session.getSelection(world);

        int limit = session.getBlockChangeLimit();

        if (limit >= 0 && region.getBoundingBox().getVolume() >= limit) {
            throw new IllegalArgumentException("The selection exceeds the WorldEdit limit.");
        }

        if (!BukkitAdapter.adapt(world).equals(player.getWorld())) {
            throw new IllegalArgumentException("The selection must be in the player’s world.");
        }

        org.bukkit.World bukkitWorld = BukkitAdapter.adapt(world);

        Map<BlockVector3, Entry> original = data.entries(bukkitWorld, region);

        EditSession edit = session.createEditSession(actor);

        if (!world.equals(edit.getWorld())) {
            edit.close();

            throw new IllegalArgumentException("The WorldEdit session world differs from the selection world.");
        }

        ParserContext context = parser(actor, session, edit);

        Mask mask = opts.mask() == null ? null
                : WorldEdit.getInstance().getMaskFactory().parseFromInput(opts.mask(), context);

        Pattern pattern = cut ? WorldEdit.getInstance().getPatternFactory().parseFromInput(
                opts.arguments().isEmpty() ? "air" : opts.arguments().get(0), context) : null;

        BlockArrayClipboard clipboard = new BlockArrayClipboard(region);

        clipboard.setOrigin(session.getPlacementPosition(actor));

        Set<BlockVector3> touched = new HashSet<>();

        boolean[] success = {false};

        runEdit(() -> {
            try (edit) {
                RecordingExtent recording = new RecordingExtent(edit, original.keySet(), touched);

                ForwardExtentCopy copy = new ForwardExtentCopy(
                        cut ? recording : edit, region, clipboard, region.getMinimumPoint());

                copy.setCopyingEntities(opts.has('e'));

                copy.setCopyingBiomes(opts.has('b'));

                if (mask != null) {
                    copy.setSourceMask(mask);
                }

                if (cut) {
                    copy.setSourceFunction(new BlockReplace(recording, pattern));

                    copy.setRemovingEntities(true);
                }

                Operations.complete(copy);
            }

            success[0] = true;
        }, () -> {
            if (cut) {
                var delta = data.apply(bukkitWorld, touched, Map.of());

                session.remember(edit);

                data.remember(edit, delta);
            }

            if (success[0]) {
                Map<BlockVector3, Template> templates = new HashMap<>();

                original.forEach((pos, entry) -> {
                    if (!clipboard.getBlock(pos).getBlockType().getMaterial().isAir()) {
                        templates.put(pos, entry.template());
                    }
                });

                data.attach(clipboard, templates);

                session.setClipboard(new ClipboardHolder(clipboard));

                message(player, "copied");
            }
        }, error -> message(player, "error", "%error%", String.valueOf(error.getMessage())), next);
    }

    // --------------------------------------------------
    // Paste
    // --------------------------------------------------

    private void paste(org.bukkit.entity.Player player, Player actor, LocalSession session,
                       String[] args, Runnable next) throws Exception {
        Options opts = options(args, "avosneb");

        if (!opts.arguments().isEmpty()) {
            throw new IllegalArgumentException("Invalid paste arguments.");
        }

        ClipboardHolder holder = session.getClipboard();

        Clipboard clipboard = holder.getClipboard();

        BlockVector3 target = opts.has('o') ? clipboard.getOrigin() : session.getPlacementPosition(actor);

        Map<BlockVector3, Template> templates = data.templates(clipboard);

        if (!opts.has('n') && !templates.isEmpty()) {
            WorldEditTransforms.requireBlockTransform(holder.getTransform());
        }

        Map<BlockVector3, Template> replacements = new HashMap<>();

        if (!opts.has('n')) {
            templates.forEach((pos, template) -> replacements.put(
                    WorldEditTransforms.transformPosition(holder.getTransform(), pos.subtract(clipboard.getOrigin()), target),
                    WorldEditTransforms.transformTemplate(template, holder.getTransform())));
        }

        Mask mask = opts.mask() == null ? null : WorldEdit.getInstance().getMaskFactory().parseFromInput(
                opts.mask(), parser(actor, session, clipboard));

        EditSession edit = session.createEditSession(actor);

        World world = edit.getWorld();

        org.bukkit.World bukkitWorld = BukkitAdapter.adapt(world);

        Set<BlockVector3> interesting = new HashSet<>(data.keys(bukkitWorld).keySet());

        interesting.addAll(replacements.keySet());

        Set<BlockVector3> touched = new HashSet<>();

        boolean[] success = {false};

        runEdit(() -> {
            try (edit) {
                if (!opts.has('n')) {
                    RecordingExtent recording = new RecordingExtent(edit, interesting, touched);

                    Operations.complete(holder.createPaste(recording)
                            .to(target)
                            .ignoreAirBlocks(opts.has('a'))
                            .ignoreStructureVoidBlocks(!opts.has('v'))
                            .copyEntities(opts.has('e'))
                            .copyBiomes(opts.has('b'))
                            .maskSource(mask)
                            .build());
                }
            }

            success[0] = true;
        }, () -> {
            if (!opts.has('n')) {
                var delta = data.apply(bukkitWorld, touched, replacements);

                session.remember(edit);

                data.remember(edit, delta);
            }

            if (!success[0]) {
                return;
            }

            if (opts.has('s') || opts.has('n')) {
                WorldEditTransforms.Bounds bounds = WorldEditTransforms.bounds(
                        holder.getTransform(), clipboard.getRegion(), clipboard.getOrigin(), target);

                session.setRegionSelector(world, new CuboidRegionSelector(world, bounds.min(), bounds.max()));
            }

            message(player, opts.has('n') ? "selected" : "pasted");
        }, error -> message(player, "error", "%error%", String.valueOf(error.getMessage())), next);
    }
}
