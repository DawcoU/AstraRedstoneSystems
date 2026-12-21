package pl.dawcou.astrars.worldedit.operations;

import org.bukkit.entity.Player;
import pl.dawcou.astrars.worldedit.WorldEditGateData;

public class WorldEditUndoOperation {

    private final WorldEditGateData gateData;

    public WorldEditUndoOperation(WorldEditGateData gateData) {
        this.gateData = gateData;
    }

    public void execute(Player player) {
        gateData.undo(player.getUniqueId());
    }
}