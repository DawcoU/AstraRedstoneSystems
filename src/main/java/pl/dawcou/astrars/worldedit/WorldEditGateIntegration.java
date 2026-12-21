package pl.dawcou.astrars.worldedit;

import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.file.GateDataManager;
import pl.dawcou.astrars.worldedit.operations.*;

import java.util.Locale;
import java.util.UUID;

public class WorldEditGateIntegration implements Listener {

    private final AstraRS plugin;
    private final WorldEditGateData gateData;

    private final WorldEditCopyOperation copyOperation;
    private final WorldEditCutOperation cutOperation;
    private final WorldEditPasteOperation pasteOperation;
    private final WorldEditRotateOperation rotateOperation;
    private final WorldEditUndoOperation undoOperation;
    private final WorldEditRedoOperation redoOperation;

    private final WorldEditSchematicManager schematicManager;

    private final boolean available;

    public WorldEditGateIntegration(AstraRS plugin, GateDataManager dataManager) {
        this.plugin = plugin;

        if ((Bukkit.getPluginManager().getPlugin("WorldEdit") == null
                || !Bukkit.getPluginManager().isPluginEnabled("WorldEdit"))
                && (Bukkit.getPluginManager().getPlugin("FastAsyncWorldEdit") == null
                || !Bukkit.getPluginManager().isPluginEnabled("FastAsyncWorldEdit"))) {

            plugin.getLogger().warning(
                    "WorldEdit not found! Gate moving will not be available."
            );

            this.gateData = null;
            this.copyOperation = null;
            this.cutOperation = null;
            this.pasteOperation = null;
            this.rotateOperation = null;
            this.undoOperation = null;
            this.redoOperation = null;
            this.schematicManager = null;
            this.available = false;
            return;
        }

        this.gateData = new WorldEditGateData(plugin, dataManager);

        this.copyOperation = new WorldEditCopyOperation(plugin, gateData);
        this.cutOperation = new WorldEditCutOperation(plugin, gateData);
        this.pasteOperation = new WorldEditPasteOperation(plugin, gateData);
        this.rotateOperation = new WorldEditRotateOperation(plugin, gateData);
        this.undoOperation = new WorldEditUndoOperation(gateData);
        this.redoOperation = new WorldEditRedoOperation(gateData);
        this.schematicManager = new WorldEditSchematicManager(
                plugin,
                gateData
        );

        this.available = true;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onWorldEditCommand(PlayerCommandPreprocessEvent event) {
        if (!available) {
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

        String operation = args[0].toLowerCase(Locale.ROOT);
        org.bukkit.entity.Player player = event.getPlayer();
        UUID playerUUID = player.getUniqueId();

        switch (operation) {
            case "copy" -> copyOperation.execute(player);

            case "cut" -> {
                JsonObject before = gateData.captureGateState();

                cutOperation.execute(player);

                plugin.getSchedulerManager().runSync(() ->
                        gateData.recordChange(playerUUID, before)
                );
            }

            case "paste" -> {
                JsonObject before = gateData.captureGateState();

                pasteOperation.execute(player);

                plugin.getSchedulerManager().runSync(() ->
                        gateData.recordChange(playerUUID, before)
                );
            }

            case "rotate" -> rotateOperation.execute(player, args);

            case "undo" -> plugin.getSchedulerManager().runSync(() ->
                    undoOperation.execute(player)
            );

            case "redo" -> plugin.getSchedulerManager().runSync(() ->
                    redoOperation.execute(player)
            );

            case "schem", "schematic" -> {
                if (schematicManager.handleCommand(player, args)) {
                    event.setCancelled(true);
                }
            }
        }
    }
}