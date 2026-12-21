package pl.dawcou.astrars.gates.types.computer.components;

import pl.dawcou.astrars.gates.data.GateRecords;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.file.GateDataManager;
import pl.dawcou.astrars.gates.types.computer.device.DeviceRegistry;
import pl.dawcou.astrars.gates.types.computer.packet.ComputerPacket;
import pl.dawcou.astrars.gates.types.computer.packet.PacketManager;
import pl.dawcou.astrars.gates.utils.GateUtils;

import java.util.Locale;
import java.util.Optional;

public class GPIOGate {

    private final AstraRS plugin;

    public GPIOGate(AstraRS plugin) {
        this.plugin = plugin;
    }

    public void run(String gpioKey, Block gpioBlock, GateDataManager manager) {
        JsonObject gpio = manager.getGate(gpioKey);
        if (gpio == null || !gpio.has("id") || gpio.get("id").isJsonNull()) return;
        if ("DATA_GPIO".equals(GateRecords.type(gpioKey)) && gpio.has("out")) {
            gpio.remove("out");
            plugin.saveGates();
        }

        String gpioId = gpio.get("id").getAsString();
        DeviceRegistry.DeviceLookup lookup = plugin.getDeviceRegistry().findById(gpioId);
        if (lookup.status() != DeviceRegistry.LookupStatus.FOUND
                || !gpioKey.equals(lookup.gateKey())) {
            return;
        }

        PacketManager packetManager = plugin.getPacketManager();
        if (packetManager == null) return;

        while (true) {
            Optional<ComputerPacket> optionalPacket = packetManager.receive(gpioId);
            if (optionalPacket.isEmpty()) return;

            ComputerPacket packet = optionalPacket.get();
            if (packet.getType() != ComputerPacket.PacketType.REQUEST) continue;
            if (!"VALUE".equalsIgnoreCase(packet.getOperation())) continue;

            JsonElement reply = handleCommand(gpioKey, gpioBlock, gpio, packet.getArguments());
            sendReply(packetManager, gpioId, packet, reply);
        }
    }

    private JsonElement handleCommand(String gpioKey, Block gpioBlock, JsonObject gpio, JsonArray arguments) {
        if (arguments.isEmpty() || !arguments.get(0).isJsonPrimitive()
                || !arguments.get(0).getAsJsonPrimitive().isString()) {
            return JsonNull.INSTANCE;
        }

        String[] parts = arguments.get(0).getAsString().trim().split("\\s+");
        boolean dataGpio = "DATA_GPIO".equals(GateRecords.type(gpioKey));
        if (parts.length == 3 && parts[0].equalsIgnoreCase("READ")
                && parts[1].equalsIgnoreCase("INPUT")) {
            BlockFace face = getPinFace(gpioBlock, parts[2]);
            if (face == null) return JsonNull.INSTANCE;

            Block inputBlock = gpioBlock.getRelative(face);
            if (dataGpio) {
                JsonElement value = GateUtils.getDataFrom(inputBlock, plugin);
                return value == null ? JsonNull.INSTANCE : value;
            }
            if (inputBlock.getType() == Material.REDSTONE_WALL_TORCH) {
                inputBlock = inputBlock.getRelative(face);
            }
            return new JsonPrimitive(GateUtils.getPowerAt(inputBlock) > 0);
        }

        if (dataGpio && parts.length == 5 && parts[0].equalsIgnoreCase("SET")
                && parts[1].equalsIgnoreCase("%ARG1%") && parts[2].equalsIgnoreCase("TO")
                && parts[3].equalsIgnoreCase("OUTPUT") && arguments.size() > 1) {
            updateDataPin(gpioKey, gpioBlock, parts[4], arguments.get(1));
            return JsonNull.INSTANCE;
        }

        if (dataGpio && parts.length == 3 && parts[0].equalsIgnoreCase("CLEAR")
                && parts[1].equalsIgnoreCase("OUTPUT")) {
            updateDataPin(gpioKey, gpioBlock, parts[2], null);
            return JsonNull.INSTANCE;
        }

        if (!dataGpio && parts.length == 5 && parts[0].equalsIgnoreCase("SET")
                && (parts[1].equalsIgnoreCase("HIGH") || parts[1].equalsIgnoreCase("LOW"))
                && parts[2].equalsIgnoreCase("TO")
                && parts[3].equalsIgnoreCase("OUTPUT")) {
            BlockFace face = getPinFace(gpioBlock, parts[4]);
            if (face == null) return JsonNull.INSTANCE;

            GateUtils.updateOutput(
                    plugin,
                    gpioKey,
                    gpioBlock.getRelative(face),
                    parts[1].equalsIgnoreCase("HIGH"),
                    face
            );
            return JsonNull.INSTANCE;
        }

        return JsonNull.INSTANCE;
    }

    private void updateDataPin(String gpioKey, Block gpioBlock, String pin, JsonElement value) {
        BlockFace face = getPinFace(gpioBlock, pin);
        if (face == null) return;
        var gates = plugin.getGateDataManager().getGates();
        String cableKey = GateRecords.keyAt(gates, gpioBlock.getRelative(face).getLocation());
        if (!"CABLE_DATA".equals(GateRecords.type(cableKey))) return;
        JsonObject cable = gates.getAsJsonObject(cableKey);
        cable.remove("gpio_origin");
        if (value == null || value.isJsonNull()) {
            cable.remove("out");
            cable.remove("gpio_source");
            cable.addProperty("power", 0);
        } else {
            cable.add("out", value.deepCopy());
            cable.addProperty("gpio_source", gpioKey);
            cable.addProperty("power", 300);
        }
        plugin.saveGates();
    }

    private BlockFace getPinFace(Block gpioBlock, String pin) {
        JsonObject gate = GateRecords.at(plugin.getGateDataManager().getGates(), gpioBlock.getLocation());
        String out = gate != null && gate.has("direction")
                ? gate.get("direction").getAsString().toUpperCase(Locale.ROOT)
                : "NORTH";
        BlockFace front;
        try {
            front = BlockFace.valueOf(out);
        } catch (IllegalArgumentException exception) {
            front = BlockFace.NORTH;
        }

        BlockFace right = GateUtils.rotate90(front);
        return switch (pin.toUpperCase(Locale.ROOT)) {
            case "FRONT" -> front;
            case "RIGHT" -> right;
            case "LEFT" -> right.getOppositeFace();
            default -> null;
        };
    }

    private void sendReply(
            PacketManager packetManager,
            String gpioId,
            ComputerPacket request,
            JsonElement value
    ) {
        if (request.getSender() == null || request.getRequestId() == null) return;
        packetManager.sendReply(gpioId, request.getSender(), request.getRequestId(), value);
    }
}
