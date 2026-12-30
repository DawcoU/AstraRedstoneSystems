package pl.dawcou.astraRS.gates.types.computer.components;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;

import org.bukkit.Bukkit;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.types.computer.astraASM.device.DeviceRegistry;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.ComputerPacket;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.PacketManager;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.text.SectorCodec;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public class HDDGate {

    private static final int SECTOR_COUNT = 50;

    private final AstraRS plugin;
    private final Map<String, String> debugStates = new HashMap<>();

    public HDDGate(AstraRS plugin) {
        this.plugin = plugin;
    }

    // --------------------------------------------------
    // Run disk polling and command execution
    // --------------------------------------------------

    public void run(
            String diskKey,
            GateDataManager manager
    ) {
        JsonObject diskObj = manager.getGate(diskKey);

        if (diskObj == null || !manager.has(diskObj, "id")) {
            debugState(
                    diskKey,
                    "MISSING_ID",
                    "§bHDD §cdevice ID missing §7at §e" + diskKey
            );
            return;
        }

        String diskId = manager.getString(diskObj, "id", "");

        DeviceRegistry.DeviceLookup lookup =
                plugin.getDeviceRegistry().findById(diskId);

        if (lookup.status() != DeviceRegistry.LookupStatus.FOUND
                || !diskKey.equals(lookup.gateKey())) {
            debugState(
                    diskKey,
                    "INVALID_ID",
                    "§bHDD §cdevice ID unavailable §7at §e" + diskKey
            );
            return;
        }

        debugStates.remove(diskKey);

        PacketManager packetManager = plugin.getPacketManager();
        if (packetManager == null) return;

        while (true) {
            Optional<ComputerPacket> optionalPacket = packetManager.receive(diskId);
            if (optionalPacket.isEmpty()) break;

            ComputerPacket packet = optionalPacket.get();

            if (packet.getType() != ComputerPacket.PacketType.REQUEST) continue;
            if (!"VALUE".equalsIgnoreCase(packet.getOperation())) continue;

            JsonArray arguments = packet.getArguments();

            if (arguments.isEmpty()) continue;

            JsonElement commandElement = arguments.get(0);

            if (commandElement == null
                    || commandElement.isJsonNull()
                    || !commandElement.isJsonPrimitive()) {
                sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                continue;
            }

            String command = commandElement.getAsString().trim();

            if (command.isBlank()) continue;

            handleCommand(
                    diskKey,
                    diskId,
                    packet,
                    command,
                    arguments,
                    diskObj,
                    manager,
                    packetManager
            );
        }
    }

    // --------------------------------------------------
    // Parse and execute WRITE / READ / DELETE commands
    // --------------------------------------------------

    private void handleCommand(
            String diskKey,
            String diskId,
            ComputerPacket packet,
            String command,
            JsonArray arguments,
            JsonObject diskObj,
            GateDataManager manager,
            PacketManager packetManager
    ) {
        String[] parts = command.trim().split("\\s+");
        String action = parts[0].toUpperCase(Locale.ROOT);

        switch (action) {

            case "WRITE" -> {
                if (parts.length != 4
                        || !"IN".equalsIgnoreCase(parts[2])) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                String sectorKey = parseSectorKey(parts[3]);

                if (sectorKey == null) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                String argumentToken = parts[1];

                if (!argumentToken.matches("%ARG[1-9][0-9]*%")) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                int argumentIndex;

                try {
                    argumentIndex = Integer.parseInt(
                            argumentToken.substring(4, argumentToken.length() - 1)
                    );
                } catch (NumberFormatException ex) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                if (argumentIndex >= arguments.size()) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                JsonElement value = arguments.get(argumentIndex);

                if (value == null || value.isJsonNull()) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                AstraValue decodedValue = AstraValue.fromJson(value);
                JsonObject encodedSector = SectorCodec.encode(decodedValue);

                if (encodedSector == null) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                manager.setExplicit(encodedSector, "gates", diskKey, "sectors", sectorKey);

                sendReplyIfPossible(
                        packetManager,
                        diskId,
                        packet,
                        JsonNull.INSTANCE
                );
            }

            case "READ" -> {
                if (parts.length != 2) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                String sectorKey = parseSectorKey(parts[1]);

                JsonElement sectorsElement = manager.getElement(diskObj, "sectors");
                if (sectorKey == null || sectorsElement == null || !sectorsElement.isJsonObject()) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                JsonObject sectorsObj = sectorsElement.getAsJsonObject();

                JsonElement encodedSector = manager.getElement(sectorsObj, sectorKey);
                if (encodedSector == null) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                AstraValue decoded = SectorCodec.decode(encodedSector, manager);
                if (decoded == null) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                sendReplyIfPossible(
                        packetManager,
                        diskId,
                        packet,
                        AstraValue.toJson(decoded)
                );
            }

            case "DELETE" -> {
                if (parts.length != 2) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                String sectorKey = parseSectorKey(parts[1]);

                JsonElement sectorsElement = manager.getElement(diskObj, "sectors");
                if (sectorKey == null || sectorsElement == null || !sectorsElement.isJsonObject()) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                JsonObject sectorsObj = sectorsElement.getAsJsonObject();

                if (manager.has(sectorsObj, sectorKey)) {
                    manager.removeExplicit("gates", diskKey, "sectors", sectorKey);
                }

                sendReplyIfPossible(
                        packetManager,
                        diskId,
                        packet,
                        JsonNull.INSTANCE
                );
            }

            default -> sendReplyIfPossible(
                    packetManager,
                    diskId,
                    packet,
                    JsonNull.INSTANCE
            );
        }
    }

    // --------------------------------------------------
    // Sector helpers on HDD gate JSON object
    // --------------------------------------------------

    private String parseSectorKey(String raw) {
        try {
            int sector = Integer.parseInt(raw);

            if (sector < 1 || sector > SECTOR_COUNT) {
                return null;
            }

            return String.valueOf(sector);

        } catch (NumberFormatException ex) {
            return null;
        }
    }

    // --------------------------------------------------
    // Packet replies
    // --------------------------------------------------

    private void sendReplyIfPossible(
            PacketManager packetManager,
            String diskId,
            ComputerPacket requestPacket,
            JsonElement payload
    ) {
        if (requestPacket.getSender() != null
                && requestPacket.getRequestId() != null) {

            packetManager.sendReply(
                    diskId,
                    requestPacket.getSender(),
                    requestPacket.getRequestId(),
                    payload
            );
        }
    }

    // --------------------------------------------------
    // Debug
    // --------------------------------------------------

    private void debugState(String diskKey, String state, String message) {
        if (!plugin.isDebugEnabled()) return;
        if (state.equals(debugStates.get(diskKey))) return;

        debugStates.put(diskKey, state);

        Bukkit.getConsoleSender().sendMessage(
                AstraRS.DEBUG_PREFIX + message
        );
    }
}
