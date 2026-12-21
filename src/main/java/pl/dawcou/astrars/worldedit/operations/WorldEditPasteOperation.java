package pl.dawcou.astrars.worldedit.operations;

import pl.dawcou.astrars.gates.data.GateRecords;
import com.google.gson.JsonObject;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.math.Vector3;
import com.sk89q.worldedit.session.ClipboardHolder;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.file.GateDataManager;
import pl.dawcou.astrars.gates.utils.GateUtils;
import pl.dawcou.astrars.worldedit.WorldEditGateData;

import java.util.Map;

public class WorldEditPasteOperation {

    private final AstraRS plugin;
    private final GateDataManager dataManager;
    private final WorldEditGateData gateData;

    public WorldEditPasteOperation(
            AstraRS plugin,
            WorldEditGateData gateData
    ) {
        this.plugin = plugin;
        this.dataManager = plugin.getGateDataManager();
        this.gateData = gateData;
    }

    public void execute(Player player) {
        Map<String, JsonObject> snapshot =
                gateData.getClipboardMetadata(player.getUniqueId());

        if (snapshot.isEmpty()) {
            return;
        }

        Location playerTarget =
                player.getLocation().getBlock().getLocation();

        plugin.getSchedulerManager().runSync(() -> {
            if (!player.isOnline()) {
                return;
            }

            pasteGateData(player, snapshot, playerTarget);
        });
    }

    private void pasteGateData(
            Player player,
            Map<String, JsonObject> snapshot,
            Location target
    ) {
        LocalSession session = gateData.getSession(player);

        if (session == null) {
            return;
        }

        try {
            ClipboardHolder holder = session.getClipboard();

            JsonObject gates = dataManager.getGates();

            for (Map.Entry<String, JsonObject> entry : snapshot.entrySet()) {
                String[] metadataKey = entry.getKey().split(":", 2);
                if (metadataKey.length != 2 || metadataKey[1].isBlank()) {
                    plugin.getLogger().warning("Skipping WorldEdit gate metadata without a gate type in its key: " + entry.getKey());
                    continue;
                }
                String[] coordinates = metadataKey[0].split("_");
                if (coordinates.length != 3) continue;

                double x = Integer.parseInt(coordinates[0]);
                double y = Integer.parseInt(coordinates[1]);
                double z = Integer.parseInt(coordinates[2]);

                Vector3 transformed = holder.getTransform().apply(
                        Vector3.at(x, y, z)
                );

                Location destination = target.clone().add(
                        Math.round(transformed.x()),
                        Math.round(transformed.y()),
                        Math.round(transformed.z())
                );

                JsonObject gateDataCopy = entry.getValue().deepCopy();
                gateDataCopy.remove("displayUUID");
                gateDataCopy.remove("hologramUUID");

                String existing = GateRecords.keyAt(gates, destination);
                if (existing != null) {
                    GateUtils.removeDisplay(gates.getAsJsonObject(existing));
                    gates.remove(existing);
                }
                GateRecords.setLocation(gateDataCopy, destination);
                gates.add(GateRecords.nextKey(gates, metadataKey[1]), gateDataCopy);
            }

            dataManager.save();

        } catch (Exception exception) {
            plugin.getLogger().warning(
                    "Failed to paste WorldEdit gate data: "
                            + exception.getMessage()
            );
        }
    }
}
