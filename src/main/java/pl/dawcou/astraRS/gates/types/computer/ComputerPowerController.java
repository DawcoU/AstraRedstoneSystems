package pl.dawcou.astraRS.gates.types.computer;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.data.GateRecords;
import pl.dawcou.astraRS.gates.types.computer.astraASM.device.DeviceRegistry;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.ComputerPacket;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.PacketManager;
import pl.dawcou.astraRS.gates.types.computer.components.CPUGate;
import pl.dawcou.astraRS.gates.types.computer.components.MonitorGate;

import java.util.Map;
import java.util.Set;
import java.util.Locale;

public final class ComputerPowerController {

    private static final Set<String> RESETTABLE_TYPES = Set.of(
            "CPU", "ROM", "HDD", "MONITOR",
            "GPIO", "DATA_GPIO", "KEYBOARD"
    );

    private final AstraRS plugin;
    private final PowerNetwork powerNetwork;
    private final CPUGate cpuGate;
    private final MonitorGate monitorGate;

    public ComputerPowerController(
            AstraRS plugin,
            PowerNetwork powerNetwork,
            CPUGate cpuGate,
            MonitorGate monitorGate
    ) {
        this.plugin = plugin;
        this.powerNetwork = powerNetwork;
        this.cpuGate = cpuGate;
        this.monitorGate = monitorGate;
    }

    public void run(GateDataManager manager) {
        JsonObject gates = manager.getGates();
        if (gates == null) return;

        PacketManager packetManager = plugin.getPacketManager();
        if (packetManager == null) return;

        for (Map.Entry<String, JsonElement> entry : gates.entrySet()) {
            String motherboardKey = entry.getKey();

            if (!"MOTHERBOARD".equals(GateRecords.type(motherboardKey))) continue;

            JsonObject motherboard = manager.getGate(motherboardKey);
            if (motherboard == null || !manager.has(motherboard, "id")) continue;

            String motherboardId = manager.getString(motherboard, "id", "");

            DeviceRegistry.DeviceLookup lookup =
                    plugin.getDeviceRegistry().findById(motherboardId);

            if (lookup.status() != DeviceRegistry.LookupStatus.FOUND
                    || !motherboardKey.equals(lookup.gateKey())) {
                continue;
            }

            Location motherboardLocation = GateRecords.location(motherboard);
            if (motherboardLocation == null || !motherboardLocation.getChunk().isLoaded()) continue;

            Block motherboardBlock = motherboardLocation.getBlock();

            if (!powerNetwork.hasPinPoweredComponent(motherboardKey, motherboardBlock, manager)) {
                continue;
            }

            while (true) {
                var optionalPacket = packetManager.receive(motherboardId);
                if (optionalPacket.isEmpty()) break;

                ComputerPacket packet = optionalPacket.get();

                if (packet.getType() != ComputerPacket.PacketType.REQUEST
                        || !"VALUE".equalsIgnoreCase(packet.getOperation())) {
                    continue;
                }

                JsonArray arguments = packet.getArguments();
                if (arguments == null || arguments.isEmpty()
                        || !arguments.get(0).isJsonPrimitive()) {
                    continue;
                }

                String command = arguments.get(0).getAsString()
                        .trim()
                        .toUpperCase(Locale.ROOT);

                if (!command.equals("SHUTDOWN") && !command.equals("RESTART")) continue;

                DeviceRegistry.DeviceLookup senderLookup =
                        plugin.getDeviceRegistry().findById(packet.getSender());

                if (senderLookup.status() != DeviceRegistry.LookupStatus.FOUND
                        || !"CPU".equals(GateRecords.type(senderLookup.gateKey()))) {
                    continue;
                }

                JsonObject senderGate = manager.getGate(senderLookup.gateKey());
                if (senderGate == null) continue;

                Location senderLocation = GateRecords.location(senderGate);
                if (senderLocation == null || !senderLocation.getChunk().isLoaded()) continue;

                Block senderBlock = senderLocation.getBlock();

                if (!powerNetwork.hasAdjacentPin(senderBlock, manager)
                        || !powerNetwork.hasPinPoweredComponent(
                        senderLookup.gateKey(), senderBlock, manager
                )) {
                    continue;
                }

                if (!powerNetwork.areConnectedViaPowerCables(
                        motherboardBlock,
                        senderBlock,
                        manager
                )) {
                    continue;
                }

                flushConnectedMonitorQueues(motherboardBlock, manager);
                resetConnectedComputerState(
                        motherboardBlock,
                        motherboardId,
                        manager,
                        packetManager
                );

                if (command.equals("SHUTDOWN")) {
                    powerNetwork.getMotherboardGate().shutdown(motherboardKey);
                } else {
                    powerNetwork.getMotherboardGate().restart(motherboardKey);
                }
            }
        }
    }

    private void flushConnectedMonitorQueues(
            Block motherboardBlock,
            GateDataManager manager
    ) {
        JsonObject gates = manager.getGates();
        if (gates == null) return;

        for (Map.Entry<String, JsonElement> entry : gates.entrySet()) {
            String key = entry.getKey();
            if (!"MONITOR".equals(GateRecords.type(key))) continue;

            JsonObject monitor = manager.getGate(key);
            if (monitor == null) continue;

            Location location = GateRecords.location(monitor);
            if (location == null || !location.getChunk().isLoaded()) continue;

            Block gateBlock = location.getBlock();

            BlockFace front = BlockFace.valueOf(
                    manager.getString(monitor, "direction", "NORTH")
                            .toUpperCase(Locale.ROOT)
            );

            Block monitorBlock = gateBlock.getRelative(front.getOppositeFace());

            if (!powerNetwork.areConnectedViaPowerCables(
                    motherboardBlock,
                    gateBlock,
                    manager
            )) {
                continue;
            }

            if (!powerNetwork.hasAdjacentPin(gateBlock, manager)
                    || !powerNetwork.hasPinPoweredComponent(key, gateBlock, manager)) {
                continue;
            }

            monitorGate.run(key, monitorBlock, manager);
        }
    }

    private void resetConnectedComputerState(
            Block motherboardBlock,
            String motherboardId,
            GateDataManager manager,
            PacketManager packetManager
    ) {
        JsonObject gates = manager.getGates();
        if (gates == null) return;

        for (Map.Entry<String, JsonElement> entry : gates.entrySet()) {
            String key = entry.getKey();
            String type = GateRecords.type(key);

            if (!RESETTABLE_TYPES.contains(type)) continue;

            JsonObject gate = manager.getGate(key);
            if (gate == null) continue;

            Location location = GateRecords.location(gate);
            if (location == null || !location.getChunk().isLoaded()) continue;

            if (!powerNetwork.areConnectedViaPowerCables(
                    motherboardBlock,
                    location.getBlock(),
                    manager
            )) {
                continue;
            }

            if ("CPU".equals(type)) {
                cpuGate.resetForMotherboard(key);
            }

            if (manager.has(gate, "id")) {
                String deviceId = manager.getString(gate, "id", "");

                if (!deviceId.isBlank() && !deviceId.equalsIgnoreCase(motherboardId)) {
                    packetManager.clearDeviceTraffic(deviceId);
                }
            }
        }
    }
}