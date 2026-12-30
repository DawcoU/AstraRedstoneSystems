package pl.dawcou.astraRS.gates.types.computer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.data.GateRecords;
import pl.dawcou.astraRS.gates.types.computer.components.MotherboardGate;
import pl.dawcou.astraRS.gates.types.computer.components.PowerCableGate;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public final class PowerNetwork {

    private static final Set<String> PIN_REQUIRED_TYPES = Set.of(
            "CPU", "ROM", "HDD", "KEYBOARD", "MONITOR", "GPIO", "DATA_GPIO", "MOTHERBOARD"
    );
    private static final Set<BlockFace> HORIZONTAL_FACES = Set.of(
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
    );

    private final AstraRS plugin;
    private final PowerCableGate powerCableGate = new PowerCableGate();
    private final MotherboardGate motherboardGate = new MotherboardGate();
    private final Map<String, Boolean> poweredCables = new HashMap<>();

    public PowerNetwork(AstraRS plugin) {
        this.plugin = plugin;
    }

    public PowerCableGate getPowerCableGate() {
        return powerCableGate;
    }

    public MotherboardGate getMotherboardGate() {
        return motherboardGate;
    }

    public void run(GateDataManager manager) {
        poweredCables.clear();
        JsonObject gates = manager.getGates();
        if (gates == null) return;

        Queue<String> queue = new ArrayDeque<>();
        Map<String, Long> cablePower = new HashMap<>();

        powerCableGate.propagate(manager, queue, cablePower);
        powerCableGate.syncPoweredMap(cablePower, poweredCables);

        motherboardGate.run(manager, this, powerCableGate, queue, cablePower);
        powerCableGate.syncAndRender(manager, cablePower, poweredCables);
    }

    public boolean hasAdjacentPin(Block gateBlock, GateDataManager manager) {
        JsonObject gates = manager.getGates();
        if (gates == null || gateBlock == null) return false;
        for (BlockFace face : HORIZONTAL_FACES) {
            String nKey = GateRecords.keyAt(gates, gateBlock.getRelative(face).getLocation());
            if ("PIN".equals(GateRecords.type(nKey))) {
                return true;
            }
        }
        return false;
    }

    public boolean isPinPowered(Block pinBlock, GateDataManager manager) {
        JsonObject gates = manager.getGates();
        if (gates == null || pinBlock == null) return false;
        for (BlockFace face : HORIZONTAL_FACES) {
            Block neighbor = pinBlock.getRelative(face);
            String nKey = GateRecords.keyAt(gates, neighbor.getLocation());
            JsonObject nObj = nKey == null ? null : manager.getGate(nKey);
            if (nObj == null) continue;
            String nType = GateRecords.type(nKey);
            if ("POWER_CABLE".equals(nType) && poweredCables.getOrDefault(nKey, false)) {
                return true;
            }
            if ("PSU".equals(nType) && manager.getLong(nObj, "power", 0L) > 0L) {
                return true;
            }
        }
        return false;
    }

    public boolean hasPinPoweredComponent(String gateKey, Block gateBlock, GateDataManager manager) {
        if (!PIN_REQUIRED_TYPES.contains(GateRecords.type(gateKey))) return true;
        JsonObject gates = manager.getGates();
        if (gates == null || gateBlock == null) return false;
        for (BlockFace face : HORIZONTAL_FACES) {
            Block pinBlock = gateBlock.getRelative(face);
            String pinKey = GateRecords.keyAt(gates, pinBlock.getLocation());
            if ("PIN".equals(GateRecords.type(pinKey)) && isPinPowered(pinBlock, manager)) {
                return true;
            }
        }
        return false;
    }

    public boolean isDevicePoweredById(String deviceId) {
        if (deviceId == null) return false;
        var lookup = plugin.getDeviceRegistry().findById(deviceId);
        if (lookup.status() != pl.dawcou.astraRS.gates.types.computer.astraASM.device.DeviceRegistry.LookupStatus.FOUND) {
            return false;
        }
        JsonObject gateObj = lookup.gate();
        Location loc = GateRecords.location(gateObj);
        if (loc == null || !loc.getChunk().isLoaded()) return false;
        return hasPinPoweredComponent(lookup.gateKey(), loc.getBlock(), plugin.getGateDataManager());
    }

    public boolean isCpuReadyToBoot(String cpuKey, Block cpuBlock, Block romBlock, GateDataManager manager) {
        if (cpuBlock == null || romBlock == null) return false;

        JsonObject gates = manager.getGates();
        if (gates == null) return false;

        String romKey = GateRecords.keyAt(gates, romBlock.getLocation());

        boolean adjPinCpu = hasAdjacentPin(cpuBlock, manager);
        boolean adjPinRom = hasAdjacentPin(romBlock, manager);

        boolean pinPoweredCpu = hasPinPoweredComponent(cpuKey, cpuBlock, manager);
        boolean pinPoweredRom = romKey != null
                && "ROM".equals(GateRecords.type(romKey))
                && hasPinPoweredComponent(romKey, romBlock, manager);

        if (!adjPinCpu || !adjPinRom || !pinPoweredCpu || !pinPoweredRom) {
            return false;
        }

        String motherboardKey = findConnectedMotherboardKey(cpuBlock, manager);

        return motherboardKey != null && motherboardGate.isBooted(motherboardKey);
    }

    public boolean areConnectedViaPowerCables(Block startBlock, Block targetBlock, GateDataManager manager) {
        JsonObject gates = manager.getGates();
        if (gates == null || startBlock == null || targetBlock == null) return false;
        if (!startBlock.getWorld().equals(targetBlock.getWorld())) return false;

        Set<String> targetNodes = collectAdjacentPowerNodes(targetBlock, gates);
        if (targetNodes.isEmpty()) return false;

        ArrayDeque<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();

        for (String nodeKey : collectAdjacentPowerNodes(startBlock, gates)) {
            if (targetNodes.contains(nodeKey)) return true;
            if (visited.add(nodeKey)) queue.add(nodeKey);
        }

        while (!queue.isEmpty()) {
            String currentKey = queue.poll();
            JsonObject currentObj = manager.getGate(currentKey);
            if (currentObj == null) continue;

            Location loc = GateRecords.location(currentObj);
            if (loc == null || !loc.getChunk().isLoaded()) continue;

            Block currentBlock = loc.getBlock();

            for (BlockFace face : HORIZONTAL_FACES) {
                Block neighbor = currentBlock.getRelative(face);
                String nKey = GateRecords.keyAt(gates, neighbor.getLocation());
                if (nKey == null) continue;

                String nType = GateRecords.type(nKey);

                if (!"POWER_CABLE".equals(nType)
                        && !"PIN".equals(nType)
                        && !"PSU".equals(nType)) {
                    continue;
                }

                if (targetNodes.contains(nKey)) return true;

                if (visited.add(nKey)) {
                    queue.add(nKey);
                }
            }
        }

        return false;
    }

    public Block findConnectedRomBlock(Block cpuBlock, Block fallbackBlock, GateDataManager manager) {
        JsonObject gates = manager.getGates();
        if (gates == null || cpuBlock == null) return fallbackBlock;

        for (Map.Entry<String, JsonElement> entry : gates.entrySet()) {
            String key = entry.getKey();
            if (!"ROM".equals(GateRecords.type(key))) continue;

            JsonObject romObj = manager.getGate(key);
            if (romObj == null) continue;
            Location romLoc = GateRecords.location(romObj);
            if (romLoc == null || !romLoc.getWorld().equals(cpuBlock.getWorld()) || !romLoc.getChunk().isLoaded()) {
                continue;
            }

            Block romBlock = romLoc.getBlock();
            if (areConnectedViaPowerCables(cpuBlock, romBlock, manager)) {
                return romBlock;
            }
        }

        return fallbackBlock;
    }

    public String findConnectedMotherboardKey(Block deviceBlock, GateDataManager manager) {
        JsonObject gates = manager.getGates();
        if (gates == null || deviceBlock == null) return null;

        String connectedKey = null;

        for (Map.Entry<String, JsonElement> entry : gates.entrySet()) {
            String key = entry.getKey();

            if (!"MOTHERBOARD".equals(GateRecords.type(key))) continue;

            JsonObject motherboard = manager.getGate(key);
            if (motherboard == null) continue;

            Location location = GateRecords.location(motherboard);
            if (location == null || !location.getChunk().isLoaded()) continue;
            if (!location.getWorld().equals(deviceBlock.getWorld())) continue;

            if (!areConnectedViaPowerCables(deviceBlock, location.getBlock(), manager)) {
                continue;
            }

            // Jednoznaczne przypisanie: dwa motherboardy w tej samej
            // sieci oznaczają niejednoznaczne połączenie.
            if (connectedKey != null) return null;

            connectedKey = key;
        }

        return connectedKey;
    }

    private Set<String> collectAdjacentPowerNodes(Block block, JsonObject gates) {
        Set<String> nodes = new HashSet<>();

        for (BlockFace face : HORIZONTAL_FACES) {
            String key = GateRecords.keyAt(gates, block.getRelative(face).getLocation());
            String type = GateRecords.type(key);

            if ("PIN".equals(type) || "POWER_CABLE".equals(type)) {
                nodes.add(key);
            }
        }

        return nodes;
    }
}
