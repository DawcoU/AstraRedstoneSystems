package pl.dawcou.astrars.gates.types.computer.components;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;

import org.bukkit.Bukkit;

import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.file.GateDataManager;
import pl.dawcou.astrars.gates.types.computer.device.DeviceRegistry;
import pl.dawcou.astrars.gates.types.computer.packet.ComputerPacket;
import pl.dawcou.astrars.gates.types.computer.packet.PacketManager;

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

        if (diskObj == null || !diskObj.has("id")) {
            debugState(
                    diskKey,
                    "MISSING_ID",
                    "§bHDD §cdevice ID missing §7at §e" + diskKey
            );
            return;
        }

        String diskId = diskObj.get("id").getAsString();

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
                    diskId,
                    packet,
                    command,
                    arguments,
                    diskObj,
                    packetManager
            );
        }
    }

    // --------------------------------------------------
    // Parse and execute WRITE / READ / DELETE commands
    // --------------------------------------------------

    private void handleCommand(
            String diskId,
            ComputerPacket packet,
            String command,
            JsonArray arguments,
            JsonObject diskObj,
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

                // Resolve %ARG1%, %ARG2%, etc. to packet arguments.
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

                // arguments[0] contains the command.
                // ARG1 therefore corresponds to arguments[1].
                if (argumentIndex >= arguments.size()) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                JsonElement value = arguments.get(argumentIndex);

                if (value == null || value.isJsonNull()) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                // Create sectors only after all validation succeeds.
                JsonObject sectorsObj = getOrCreateSectors(diskObj);
                sectorsObj.add(sectorKey, value.deepCopy());

                plugin.saveGates();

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

                if (sectorKey == null
                        || !diskObj.has("sectors")
                        || !diskObj.get("sectors").isJsonObject()) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                JsonObject sectorsObj = diskObj.getAsJsonObject("sectors");

                if (!sectorsObj.has(sectorKey)) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                JsonElement stored = sectorsObj.get(sectorKey);

                sendReplyIfPossible(
                        packetManager,
                        diskId,
                        packet,
                        stored.deepCopy()
                );
            }

            case "DELETE" -> {
                if (parts.length != 2) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                String sectorKey = parseSectorKey(parts[1]);

                if (sectorKey == null
                        || !diskObj.has("sectors")
                        || !diskObj.get("sectors").isJsonObject()) {
                    sendReplyIfPossible(packetManager, diskId, packet, JsonNull.INSTANCE);
                    return;
                }

                JsonObject sectorsObj = diskObj.getAsJsonObject("sectors");

                sectorsObj.remove(sectorKey);

                plugin.saveGates();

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

    private JsonObject getOrCreateSectors(JsonObject diskObj) {
        if (!diskObj.has("sectors") || !diskObj.get("sectors").isJsonObject()) {
            JsonObject created = new JsonObject();
            diskObj.add("sectors", created);
            return created;
        }

        return diskObj.getAsJsonObject("sectors");
    }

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