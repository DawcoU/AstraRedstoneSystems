package pl.dawcou.astrars.worldedit.operations;

import org.bukkit.entity.Player;
import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.worldedit.WorldEditGateData;

public class WorldEditRotateOperation {

    private final AstraRS plugin;
    private final WorldEditGateData gateData;

    public WorldEditRotateOperation(
            AstraRS plugin,
            WorldEditGateData gateData
    ) {
        this.plugin = plugin;
        this.gateData = gateData;
    }

    public void execute(Player player, String[] args) {
        if (args.length < 2) {
            return;
        }

        int degrees;

        try {
            degrees = Integer.parseInt(args[1]);
        } catch (NumberFormatException exception) {
            return;
        }

        if (degrees % 90 != 0) {
            return;
        }

        plugin.getSchedulerManager().runSync(() -> {
            if (!player.isOnline()) {
                return;
            }

            gateData.rotateClipboardOutputs(
                    player.getUniqueId(),
                    degrees
            );
        });
    }
}