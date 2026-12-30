package pl.dawcou.astraRS.worldedit;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.worldedit.clipboard.WorldEditClipboardService;
import pl.dawcou.astraRS.worldedit.data.WorldEditGateData;
import pl.dawcou.astraRS.worldedit.schematic.WorldEditSchematicManager;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Set;

public class WorldEditGateIntegration implements Listener {
    private static final Set<String> COMMANDS = Set.of("copy", "cut", "paste", "rotate", "flip", "undo", "redo");

    private final AstraRS plugin;

    private final WorldEditClipboardService clipboard;

    private final WorldEditSchematicManager schematics;

    private final Deque<Runnable> queue = new ArrayDeque<>();

    private boolean running;

    public WorldEditGateIntegration(AstraRS plugin, GateDataManager manager) {
        this.plugin = plugin;

        if (!Bukkit.getPluginManager().isPluginEnabled("WorldEdit")
                && !Bukkit.getPluginManager().isPluginEnabled("FastAsyncWorldEdit")) {
            clipboard = null;

            schematics = null;

            plugin.getLogger().warning("WorldEdit not found; gate clipboard integration is unavailable.");

            return;
        }

        WorldEditGateData data = new WorldEditGateData(plugin, manager);

        clipboard = new WorldEditClipboardService(plugin, data);

        schematics = new WorldEditSchematicManager(plugin, data);
    }

    // --------------------------------------------------
    // Command interception
    // --------------------------------------------------

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onWorldEditCommand(PlayerCommandPreprocessEvent event) {
        if (clipboard == null) {
            return;
        }

        String message = event.getMessage().trim();

        if (!message.startsWith("//")) {
            return;
        }

        String[] args = message.substring(2).split("\\s+");

        if (args.length == 0) {
            return;
        }

        String command = args[0].toLowerCase(Locale.ROOT);

        boolean schematic = (command.equals("schem") || command.equals("schematic")) && args.length > 1
                && (args[1].equalsIgnoreCase("save") || args[1].equalsIgnoreCase("load"));

        if (!COMMANDS.contains(command) && !schematic) {
            return;
        }

        event.setCancelled(true);

        var player = event.getPlayer();

        if (plugin.getSchedulerManager().isFolia()) {
            player.sendMessage(plugin.getLanguageManager().getWithPrefix(player, "worldedit.folia"));

            return;
        }

        queue.add(() -> {
            if (!player.isOnline()) { complete(); return; }
            if (schematic) {
                schematics.execute(player, args, this::complete);
            }
            else clipboard.execute(player, args, this::complete);
        });

        if (!running) {
            running = true;

            startNext();
        }
    }

    // --------------------------------------------------
    // Operation queue
    // --------------------------------------------------

    private void startNext() {
        Runnable task = queue.poll();

        if (task == null) { running = false; return; }
        try { task.run(); }
        catch (RuntimeException e) {
            plugin.getLogger().warning("WorldEdit operation failed: " + e.getMessage());

            complete();
        }
    }

    private void complete() {
        plugin.getSchedulerManager().runSync(this::startNext);
    }
}
