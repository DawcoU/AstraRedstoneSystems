package pl.dawcou.astrars.worldedit.operations;

import org.bukkit.entity.Player;
import pl.dawcou.astrars.worldedit.WorldEditGateData;

public class WorldEditRedoOperation {

    private final WorldEditGateData gateData;

    public WorldEditRedoOperation(WorldEditGateData gateData) {
        this.gateData = gateData;
    }

    public void execute(Player player) {
        gateData.redo(player.getUniqueId());
    }
}