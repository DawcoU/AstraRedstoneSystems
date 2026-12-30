package pl.dawcou.astraRS.gates.types.computer.components;

import pl.dawcou.astraRS.gates.data.GateRecords;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.types.computer.astraASM.device.DeviceRegistry;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.ComputerPacket;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.PacketManager;
import pl.dawcou.astraRS.gates.utils.GateUtils;

import java.util.Locale;
import java.util.Optional;

public class GPIOGate {

    private final AstraRS plugin;

    public GPIOGate(AstraRS plugin) {
        this.plugin = plugin;
    }

    public void run(String gpioKey, Block gpioBlock, GateDataManager manager) {
        JsonObject gpio = manager.getGate(gpioKey);
        JsonElement idElement = manager.getElement(gpio, "id");
        if (gpio == null || idElement == null || idElement.isJsonNull()) return;
        if ("DATA_GPIO".equals(GateRecords.type(gpioKey)) && manager.has(gpio, "out")) {
            manager.removeGateField(gpio, "out");
        }

        String gpioId = manager.getString(gpio, "id", "");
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
        GateDataManager manager = plugin.getGateDataManager();
        String cableKey = GateRecords.keyAt(manager.getGates(), gpioBlock.getRelative(face).getLocation());
        if (!"DATA_CABLE".equals(GateRecords.type(cableKey))) return;
        JsonObject cable = manager.getGate(cableKey);
        manager.removeGateField(cable, "gpio_origin");
        if (value == null || value.isJsonNull()) {
            manager.removeGateField(cable, "out");
            manager.removeGateField(cable, "gpio_source");
            manager.setGateField(cable, "power", 0);
        } else {
            manager.setGateField(cable, "out", value);
            manager.setGateField(cable, "gpio_source", gpioKey);
            manager.setGateField(cable, "power", 300);
        }
    }

    private BlockFace getPinFace(Block gpioBlock, String pin) {
        JsonObject gate = GateRecords.at(plugin.getGateDataManager().getGates(), gpioBlock.getLocation());
        String out = plugin.getGateDataManager()
                .getString(gate, "direction", "NORTH").toUpperCase(Locale.ROOT);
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
