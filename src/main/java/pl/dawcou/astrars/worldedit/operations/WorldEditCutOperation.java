package pl.dawcou.astrars.worldedit.operations;

import org.bukkit.entity.Player;
import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.worldedit.WorldEditGateData;
import pl.dawcou.astrars.worldedit.WorldEditGateData.SelectionSnapshot;

public class WorldEditCutOperation {

    private final AstraRS plugin;
    private final WorldEditGateData gateData;

    public WorldEditCutOperation(
            AstraRS plugin,
            WorldEditGateData gateData
    ) {
        this.plugin = plugin;
        this.gateData = gateData;
    }

    public void execute(Player player) {
        SelectionSnapshot snapshot = gateData.captureSelection(player);

        plugin.getSchedulerManager().runSync(() -> {
            if (!player.isOnline() || snapshot == null) {
                return;
            }

            gateData.saveClipboardMetadata(player, snapshot);
            gateData.removeSelectionData(snapshot);
        });
    }
}