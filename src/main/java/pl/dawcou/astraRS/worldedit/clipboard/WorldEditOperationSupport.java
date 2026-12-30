package pl.dawcou.astraRS.worldedit.clipboard;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.entity.Player;
import com.sk89q.worldedit.extension.input.ParserContext;
import com.sk89q.worldedit.extent.AbstractDelegateExtent;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.world.block.BlockStateHolder;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.worldedit.data.WorldEditGateData;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

abstract class WorldEditOperationSupport {
    protected final AstraRS plugin;

    protected final WorldEditGateData data;

    protected WorldEditOperationSupport(AstraRS plugin, WorldEditGateData data) {
        this.plugin = plugin;

        this.data = data;
    }

    // --------------------------------------------------
    // Messages and command arguments
    // --------------------------------------------------

    protected void message(org.bukkit.entity.Player player, String key, String... replacements) {
        String text = plugin.getLanguageManager().getWithPrefix(player, "worldedit." + key);

        for (int i = 0; i + 1 < replacements.length; i += 2) {
            text = text.replace(replacements[i], replacements[i + 1]);
        }

        player.sendMessage(text);
    }

    protected record Options(Set<Character> flags, String mask, List<String> arguments) {
        boolean has(char flag) { return flags.contains(flag); }
    }

    protected Options options(String[] args, String allowed) {
        Set<Character> flags = new HashSet<>();

        List<String> positional = new ArrayList<>();

        String mask = null;

        for (int i = 1; i < args.length; i++) {
            String arg = args[i];

            if (arg.startsWith("-") && arg.length() > 1 && !arg.matches("-\\d+(\\.\\d+)?")) {
                for (int j = 1; j < arg.length(); j++) {
                    char flag = arg.charAt(j);

                    if (flag == 'm') {
                        if (j != arg.length() - 1 || ++i >= args.length) {
                            throw new IllegalArgumentException("Missing mask after -m.");
                        }

                        mask = args[i];
                    } else if (allowed.indexOf(flag) >= 0) {
                        flags.add(flag);
                    } else {
                        throw new IllegalArgumentException("Unsupported flag: -" + flag);
                    }
                }
            } else {
                positional.add(arg);
            }
        }

        return new Options(flags, mask, positional);
    }

    // --------------------------------------------------
    // WorldEdit parser context
    // --------------------------------------------------

    protected ParserContext parser(Player actor, LocalSession session, com.sk89q.worldedit.extent.Extent extent) {
        ParserContext context = new ParserContext();

        context.setActor(actor);

        context.setSession(session);

        context.setWorld(actor.getWorld());

        context.setExtent(extent);

        context.setRestricted(true);

        return context;
    }

    // --------------------------------------------------
    // Track gate positions touched by an edit
    // --------------------------------------------------

    protected static final class RecordingExtent extends AbstractDelegateExtent {
        private final EditSession edit;

        private final Set<BlockVector3> interesting;

        private final Set<BlockVector3> touched;

        RecordingExtent(EditSession edit, Set<BlockVector3> interesting, Set<BlockVector3> touched) {
            super(edit);

            this.edit = edit;

            this.interesting = interesting;

            this.touched = touched;
        }

        @Override
        public <T extends BlockStateHolder<T>> boolean setBlock(BlockVector3 pos, T block) throws WorldEditException {
            boolean same = interesting.contains(pos) && edit.getBlock(pos).equals(block.toImmutableState())
                    && (edit.getMask() == null || edit.getMask().test(pos));

            boolean changed = super.setBlock(pos, block);

            if (interesting.contains(pos) && (changed || same)) {
                touched.add(pos);
            }

            return changed;
        }
    }

    // --------------------------------------------------
    // Run edits and finish on the server thread
    // --------------------------------------------------

    @FunctionalInterface
    protected interface EditWork { void run() throws Exception; }

    protected void runEdit(EditWork work, Runnable finish,
                         java.util.function.Consumer<Throwable> failed, Runnable next) {
        Runnable task = () -> {
            Throwable error = null;

            try {
                work.run();
            } catch (Exception e) {
                error = e;
            }

            Throwable result = error;

            Runnable complete = () -> {
                try {
                    finish.run();

                    if (result != null) {
                        failed.accept(result);
                    }
                } catch (RuntimeException e) {
                    plugin.getLogger().warning("WorldEdit metadata update failed: " + e);

                    failed.accept(e);
                } finally {
                    next.run();
                }
            };

            if (org.bukkit.Bukkit.isPrimaryThread()) {
                complete.run();
            } else {
                plugin.getSchedulerManager().runSync(complete);
            }
        };

        if (org.bukkit.Bukkit.getPluginManager().isPluginEnabled("FastAsyncWorldEdit")) {
            plugin.getSchedulerManager().runAsync(task);
        } else {
            task.run();
        }
    }
}
