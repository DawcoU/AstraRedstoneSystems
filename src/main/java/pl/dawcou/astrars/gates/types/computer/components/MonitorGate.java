package pl.dawcou.astrars.gates.types.computer.components;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.file.GateDataManager;
import pl.dawcou.astrars.gates.types.computer.device.DeviceRegistry;
import pl.dawcou.astrars.gates.types.computer.packet.ComputerPacket;
import pl.dawcou.astrars.gates.types.computer.packet.PacketManager;
import pl.dawcou.astrars.gates.types.computer.parser.text.PlaceholderResolver;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public class MonitorGate {

    private static final double SCAN_RADIUS = 3.0;

    private final AstraRS plugin;
    private final Map<String, String> debugStates = new HashMap<>();

    public MonitorGate(AstraRS plugin) {
        this.plugin = plugin;
    }

    // --------------------------------------------------
    // Run monitor packet polling and nearby player messaging
    // --------------------------------------------------

    public void run(
            String monitorKey,
            Block monitorBlock,
            GateDataManager manager
    ) {
        JsonObject monitorObj = manager.getGate(monitorKey);

        if (monitorObj == null || !monitorObj.has("id")) {
            debugState(
                    monitorKey,
                    "MISSING_ID",
                    "§bMONITOR §cdevice ID missing §7at §e" + monitorKey
            );
            return;
        }

        String monitorId = monitorObj.get("id").getAsString();

        DeviceRegistry.DeviceLookup lookup =
                plugin.getDeviceRegistry().findById(monitorId);

        if (lookup.status() != DeviceRegistry.LookupStatus.FOUND
                || !monitorKey.equals(lookup.gateKey())) {
            debugState(
                    monitorKey,
                    "INVALID_ID",
                    "§bMONITOR §cdevice ID unavailable §7at §e" + monitorKey
            );
            return;
        }

        debugStates.remove(monitorKey);

        PacketManager packetManager = plugin.getPacketManager();
        if (packetManager == null) return;

        while (true) {
            Optional<ComputerPacket> optionalPacket = packetManager.receive(monitorId);
            if (optionalPacket.isEmpty()) break;

            ComputerPacket packet = optionalPacket.get();
            if (packet.getType() != ComputerPacket.PacketType.REQUEST) continue;
            if (!"VALUE".equalsIgnoreCase(packet.getOperation())) continue;

            String rawContent = extractRawContent(packet.getArguments());
            if (rawContent == null) continue;

            String trimmed = rawContent.trim();
            if (!trimmed.regionMatches(true, 0, "PRINT ", 0, 6)) continue;

            String messageBody = unwrapQuotes(trimmed.substring(6).trim());
            String formattedMessage = formatMessage(messageBody);
            if (formattedMessage.isEmpty()) continue;

            sendToNearbyPlayers(monitorBlock, formattedMessage);
        }
    }

    private String extractRawContent(JsonArray arguments) {
        if (arguments == null || arguments.isEmpty()) {
            return null;
        }

        JsonElement command = arguments.get(0);

        if (command == null
                || command.isJsonNull()
                || !command.isJsonPrimitive()) {
            return null;
        }

        return PlaceholderResolver.resolveArguments(
                command.getAsString(),
                arguments
        );
    }

    private String unwrapQuotes(String text) {
        if (text.length() >= 2 && text.startsWith("\"") && text.endsWith("\"")) {
            String inner = text.substring(1, text.length() - 1);
            if (!inner.contains("\"")) {
                return inner;
            }
        }
        return text;
    }

    private String formatMessage(String rawMessage) {
        if (rawMessage == null || rawMessage.isEmpty()) {
            return "";
        }

        String withSection = rawMessage.replace('&', '§');
        return ChatColor.translateAlternateColorCodes('§', withSection);
    }

    // --------------------------------------------------
    // Scan players within 3 blocks and send formatted message
    // --------------------------------------------------

    private void sendToNearbyPlayers(Block monitorBlock, String message) {
        Location center = monitorBlock.getLocation().add(0.5, 0.5, 0.5);
        World world = center.getWorld();
        if (world == null) return;

        double radiusSquared = SCAN_RADIUS * SCAN_RADIUS;

        for (Player player : world.getPlayers()) {
            if (!player.isOnline()) continue;
            if (player.getLocation().distanceSquared(center) <= radiusSquared) {
                player.sendMessage(message);
            }
        }
    }

    private void debugState(String monitorKey, String state, String message) {
        if (!plugin.isDebugEnabled()) return;
        if (state.equals(debugStates.get(monitorKey))) return;

        debugStates.put(monitorKey, state);

        Bukkit.getConsoleSender().sendMessage(
                AstraRS.DEBUG_PREFIX + message
        );
    }
}