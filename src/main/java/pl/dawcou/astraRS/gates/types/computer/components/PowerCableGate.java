package pl.dawcou.astraRS.gates.types.computer.components;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.data.GateRecords;
import pl.dawcou.astraRS.gates.utils.GateUtils;

import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public final class PowerCableGate {

    public static final long MAX_CABLE_POWER = 300L;

    private static final Set<BlockFace> HORIZONTAL_FACES = Set.of(
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    );

    public Map<String, Long> propagate(GateDataManager manager, Queue<String> queue, Map<String, Long> cablePower) {
        JsonObject gates = manager.getGates();
        if (gates == null) return cablePower;

        for (Map.Entry<String, JsonElement> entry : gates.entrySet()) {
            String key = entry.getKey();
            if (!"PSU".equals(GateRecords.type(key))) continue;
            JsonObject psuObj = manager.getGate(key);
            if (psuObj == null) continue;
            Location loc = GateRecords.location(psuObj);
            if (loc == null || !loc.getChunk().isLoaded()) continue;

            Block psuBlock = loc.getBlock();
            BlockFace back = directionOf(psuObj, manager).getOppositeFace();
            boolean active = GateUtils.getPowerAt(psuBlock.getRelative(back)) > 0;
            manager.setGateField(psuObj, "power", active ? MAX_CABLE_POWER : 0L);
            if (active) {
                seedFromBlock(psuBlock, MAX_CABLE_POWER - 1L, gates, cablePower, queue);
            }
        }

        drainQueue(manager, gates, queue, cablePower);
        return cablePower;
    }

    public void seedFromBlock(
            Block sourceBlock,
            long power,
            JsonObject gates,
            Map<String, Long> cablePower,
            Queue<String> queue
    ) {
        if (power <= 0L) return;
        for (BlockFace face : HORIZONTAL_FACES) {
            Block neighbor = sourceBlock.getRelative(face);
            String nKey = GateRecords.keyAt(gates, neighbor.getLocation());
            if ("POWER_CABLE".equals(GateRecords.type(nKey))) {
                long prev = cablePower.getOrDefault(nKey, 0L);
                if (power > prev) {
                    cablePower.put(nKey, power);
                    queue.add(nKey);
                }
            }
        }
    }

    public void drainQueue(
            GateDataManager manager,
            JsonObject gates,
            Queue<String> queue,
            Map<String, Long> cablePower
    ) {
        while (!queue.isEmpty()) {
            String key = queue.poll();
            JsonObject cableObj = manager.getGate(key);
            if (cableObj == null) continue;
            Location loc = GateRecords.location(cableObj);
            if (loc == null || !loc.getChunk().isLoaded()) continue;

            long power = cablePower.getOrDefault(key, 0L);
            if (power <= 0L) continue;

            Block cableBlock = loc.getBlock();
            for (BlockFace face : HORIZONTAL_FACES) {
                Block neighbor = cableBlock.getRelative(face);
                String nKey = GateRecords.keyAt(gates, neighbor.getLocation());
                if ("POWER_CABLE".equals(GateRecords.type(nKey))) {
                    long nextPower = power - 1L;
                    if (nextPower > cablePower.getOrDefault(nKey, 0L)) {
                        cablePower.put(nKey, nextPower);
                        queue.add(nKey);
                    }
                }
            }
        }
    }

    public void syncPoweredMap(Map<String, Long> cablePower, Map<String, Boolean> poweredCables) {
        poweredCables.clear();
        for (Map.Entry<String, Long> entry : cablePower.entrySet()) {
            poweredCables.put(entry.getKey(), entry.getValue() != null && entry.getValue() > 0L);
        }
    }

    public void syncAndRender(GateDataManager manager, Map<String, Long> cablePower, Map<String, Boolean> poweredCables) {
        JsonObject gates = manager.getGates();
        if (gates == null) return;

        for (Map.Entry<String, JsonElement> entry : gates.entrySet()) {
            String key = entry.getKey();
            if (!"POWER_CABLE".equals(GateRecords.type(key))) continue;
            JsonObject cableObj = manager.getGate(key);
            if (cableObj == null) continue;
            long power = cablePower.getOrDefault(key, 0L);
            long oldPower = manager.getLong(cableObj, "power", 0L);
            if (power != oldPower) {
                manager.setGateField(cableObj, "power", power);
            }
            poweredCables.put(key, power > 0L);

            if (power > 0L) {
                Location loc = GateRecords.location(cableObj);
                if (loc != null && loc.getChunk().isLoaded()) {
                    Location pLoc = loc.clone().add(0.5, 1.1, 0.5);
                    loc.getWorld().spawnParticle(
                            Particle.REDSTONE, pLoc, 1, 0, 0, 0, 0,
                            new Particle.DustOptions(Color.ORANGE, 1.0F)
                    );
                }
            }
        }
    }

    private BlockFace directionOf(JsonObject gateObj, GateDataManager manager) {
        if (gateObj == null) return BlockFace.NORTH;
        try {
            return BlockFace.valueOf(manager.getString(gateObj, "direction", "NORTH").toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return BlockFace.NORTH;
        }
    }
}
