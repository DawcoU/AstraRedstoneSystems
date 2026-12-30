package pl.dawcou.astraRS.gates.types.computer.components;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.data.GateRecords;
import pl.dawcou.astraRS.gates.types.computer.PowerNetwork;
import pl.dawcou.astraRS.gates.utils.GateUtils;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public final class MotherboardGate {

    private static final Set<BlockFace> HORIZONTAL_FACES = Set.of(
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    );

    private final Map<String, Boolean> motherboardBooted = new HashMap<>();
    private final Map<String, Boolean> lastPowerButtonState = new HashMap<>();

    public boolean isBooted(String key) {
        return motherboardBooted.getOrDefault(key, false);
    }

    public void shutdown(String key) {
        motherboardBooted.put(key, false);
        lastPowerButtonState.put(key, true);
    }

    public void restart(String key) {
        motherboardBooted.put(key, true);
    }

    public void run(
            GateDataManager manager,
            PowerNetwork network,
            PowerCableGate cableGate,
            Queue<String> queue,
            Map<String, Long> cablePower
    ) {
        JsonObject gates = manager.getGates();
        if (gates == null) return;

        for (Map.Entry<String, JsonElement> entry : gates.entrySet()) {
            String key = entry.getKey();
            if (!"MOTHERBOARD".equals(GateRecords.type(key))) continue;
            JsonObject moboObj = manager.getGate(key);
            if (moboObj == null) continue;
            Location loc = GateRecords.location(moboObj);
            if (loc == null || !loc.getChunk().isLoaded()) continue;

            Block moboBlock = loc.getBlock();
            boolean hasPower = network.hasPinPoweredComponent(key, moboBlock, manager);
            manager.setGateField(moboObj, "power", hasPower ? 1L : 0L);

            BlockFace front = directionOf(moboObj, manager);
            BlockFace back = front.getOppositeFace();
            boolean buttonPressed = GateUtils.getPowerAt(moboBlock.getRelative(back)) > 0;
            boolean prevButton = lastPowerButtonState.getOrDefault(key, false);

            boolean booted = motherboardBooted.getOrDefault(key, false);
            if (!hasPower) {
                booted = false;
                lastPowerButtonState.put(key, false);
            } else {
                if (buttonPressed && !prevButton) {
                    booted = true;
                }
                lastPowerButtonState.put(key, buttonPressed);
            }
            motherboardBooted.put(key, booted);
            manager.setGateField(moboObj, "booted", booted);

            if (hasPower && booted) {
                BlockFace right = GateUtils.rotate90(front);
                BlockFace left = right.getOppositeFace();
                Set<BlockFace> outFaces = Set.of(front, left, right);

                long incomingPower = maxAdjacentCablePower(moboBlock, back, gates, cablePower);
                long propagatedPower = incomingPower > 1L
                        ? incomingPower - 1L
                        : PowerCableGate.MAX_CABLE_POWER - 1L;

                for (BlockFace face : outFaces) {
                    Block neighbor = moboBlock.getRelative(face);
                    String nKey = GateRecords.keyAt(gates, neighbor.getLocation());
                    if ("POWER_CABLE".equals(GateRecords.type(nKey))) {
                        long prev = cablePower.getOrDefault(nKey, 0L);
                        if (propagatedPower > prev) {
                            cablePower.put(nKey, propagatedPower);
                            queue.add(nKey);
                        }
                    }
                }
            }
        }

        cableGate.drainQueue(manager, gates, queue, cablePower);
    }

    private long maxAdjacentCablePower(
            Block moboBlock,
            BlockFace back,
            JsonObject gates,
            Map<String, Long> cablePower
    ) {
        long best = 0L;
        for (BlockFace face : HORIZONTAL_FACES) {
            if (face == back) continue;
            Block neighbor = moboBlock.getRelative(face);
            String nKey = GateRecords.keyAt(gates, neighbor.getLocation());
            if ("POWER_CABLE".equals(GateRecords.type(nKey))) {
                best = Math.max(best, cablePower.getOrDefault(nKey, 0L));
            }
        }
        return best;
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
