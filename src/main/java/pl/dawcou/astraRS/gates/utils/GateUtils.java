package pl.dawcou.astraRS.gates.utils;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.data.GateContext;
import pl.dawcou.astraRS.gates.data.GateDirections;
import pl.dawcou.astraRS.gates.data.GateRecords;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class GateUtils {

    private static GateDataManager manager() {
        AstraRS plugin = AstraRS.getInstance();
        return plugin == null ? null : plugin.getGateDataManager();
    }

    private static final Particle DUST_PARTICLE;

    public static final class GateParticleRules {

        // Porty wyłącznie danych pokazują niebieską cząsteczkę.
        public static final Set<String> DATA_BACK = Set.of(
                "COUNTER", "DECIMAL_ACCUMULATOR", "DISPLAY", "STRING_DECODER", "DATA_DETECTOR", "PIN", "ROM", "HDD", "MONITOR", "KEYBOARD", "GPIO", "DATA_GPIO"
        );
        public static final Set<String> DATA_OUT = Set.of(
                "DATA_GPIO", "NUMBER_SENDER", "COUNTER", "MATH", "DECIMAL_ACCUMULATOR",
                "RANDOM_NUMBER", "STRING_SENDER", "ROM", "TRANSISTOR", "DISK", "RAM", "BATTERY", "PIN", "MOTHERBOARD", "HDD"
        );
        public static final Set<String> DATA_LEFT = Set.of(
                "DATA_GPIO", "MATH", "COMPARATOR", "COUNTER", "STRING_COMPARATOR", "PIN", "MOTHERBOARD", "ROM", "HDD", "MONITOR", "KEYBOARD"
        );
        public static final Set<String> DATA_RIGHT = Set.of(
                "DATA_GPIO", "MATH", "COMPARATOR", "STRING_COMPARATOR", "PIN", "MOTHERBOARD", "ROM", "HDD", "MONITOR", "KEYBOARD"
        );

        // Porty obsługujące redstone pokazują zielony/czerwony status.
        public static final Set<String> STATUS_BACK = Set.of(
                "CPU", "NOT", "BUFFER",
                "IMPLY", "NIMPLY", "MUX", "PULSER", "BOOLEAN_SENDER", "RANDOM_BOOLEAN",
                "LATCH", "MEMORY_CELL", "TFF", "CLOCK", "REPEATER", "NUMBER_SENDER",
                "DECODER", "RANDOM_NUMBER", "DATA_LISTENER", "STRING_SENDER",
                "TRANSISTOR", "DISK", "RAM", "BATTERY", "SENDER", "MOTHERBOARD"
        );
        public static final Set<String> OPTIONAL_STATUS_BACK = Set.of(
                "OR", "NOR", "AND", "NAND", "XOR", "XNOR"
        );
        public static final Set<String> STATUS_OUT = Set.of(
                "CPU", "GPIO", "OR", "NOR", "AND", "NAND", "XOR", "XNOR", "NOT", "BUFFER",
                "IMPLY", "NIMPLY", "MUX", "PULSER", "BOOLEAN_SENDER", "RANDOM_BOOLEAN", "LATCH",
                "MEMORY_CELL", "TFF", "CLOCK", "REPEATER", "COMPARATOR", "DECODER",
                "DATA_LISTENER", "STRING_COMPARATOR", "STRING_DECODER", "DATA_DETECTOR",
                "SENDER", "RECEIVER", "SENSOR"
        );
        public static final Set<String> STATUS_LEFT = Set.of(
                "CPU", "GPIO", "OR", "NOR", "AND", "NAND", "XOR", "XNOR", "IMPLY", "NIMPLY", "MUX",
                "LATCH", "MEMORY_CELL", "COUNTER", "DECIMAL_ACCUMULATOR", "TRANSISTOR", "DISK", "RAM"
        );
        public static final Set<String> STATUS_RIGHT = Set.of(
                "CPU", "GPIO", "OR", "NOR", "AND", "NAND", "XOR", "XNOR", "IMPLY", "NIMPLY", "MUX",
                "LATCH", "MEMORY_CELL", "COUNTER", "DECIMAL_ACCUMULATOR", "TRANSISTOR", "DISK", "RAM"
        );

        private GateParticleRules() {}
    }

    static {
        Particle particle;
        try {
            particle = Particle.valueOf("DUST");
        } catch (IllegalArgumentException e) {
            particle = Particle.valueOf("REDSTONE");
        }
        DUST_PARTICLE = particle;
    }

    // ============================================================
    // DELEGACJE NA SKRÓTY (ODŁĄCZONE DO OSOBNYCH KLAS)
    // ============================================================

    // NumberUtils delegaty
    public static Long parseLong(JsonElement el) { return NumberUtils.parseLong(el); }
    public static Long readLongOrNull(JsonObject j, String k) { return NumberUtils.readLongOrNull(j, k); }
    public static long readLong(JsonObject j, String k, long f) { return NumberUtils.readLong(j, k, f); }
    public static Double parseDouble(JsonElement el) { return NumberUtils.parseDouble(el); }
    public static Double readDoubleOrNull(JsonObject j, String k) { return NumberUtils.readDoubleOrNull(j, k); }
    public static double readDouble(JsonObject j, String k, double f) { return NumberUtils.readDouble(j, k, f); }
    public static String readString(JsonObject j, String k, String f) { return NumberUtils.readString(j, k, f); }
    public static void setLongIfChanged(JsonObject j, String k, long v) {
        Long previous = NumberUtils.readLongOrNull(j, k);
        AstraRS plugin = AstraRS.getInstance();
        if ((previous == null || previous.longValue() != v) && plugin != null && plugin.getGateDataManager() != null) {
            plugin.getGateDataManager().setGateField(j, k, v);
        }
    }
    public static void setNullIfChanged(JsonObject j, String k) {
        GateDataManager manager = manager();
        JsonElement previous = manager == null ? null : manager.getElement(j, k);
        AstraRS plugin = AstraRS.getInstance();
        if ((previous == null || !previous.isJsonNull()) && plugin != null && plugin.getGateDataManager() != null) {
            plugin.getGateDataManager().setGateField(j, k, (JsonElement) null);
        }
    }
    public static long positiveDifference(long c, long p) { return NumberUtils.positiveDifference(c, p); }
    public static double randomDouble(double min, double max) { return NumberUtils.randomDouble(min, max); }
    public static int compareDoubles(double l, double r) { return NumberUtils.compareDoubles(l, r); }

    // BooleanUtils delegaty
    public static boolean readBoolean(JsonObject j, String k, boolean f) { return BooleanUtils.readBoolean(j, k, f); }
    public static void setBooleanIfChanged(JsonObject j, String k, boolean v) {
        GateDataManager manager = manager();
        JsonElement previous = manager == null ? null : manager.getElement(j, k);
        AstraRS plugin = AstraRS.getInstance();
        boolean changed = previous == null || !previous.isJsonPrimitive()
                || !previous.getAsJsonPrimitive().isBoolean() || previous.getAsBoolean() != v;
        if (changed && plugin != null && plugin.getGateDataManager() != null) {
            plugin.getGateDataManager().setGateField(j, k, v);
        }
    }

    // DisplayUtils delegaty
    public static String createDisplay(Location loc, String out) { return DisplayUtils.createDisplay(loc, out); }
    public static String validateDisplay(JsonObject g, Location loc) { return DisplayUtils.validateDisplay(g, loc); }
    public static void updateDisplayNumber(String uuid, String val) { DisplayUtils.updateDisplayNumber(uuid, val); }
    public static void removeDisplay(JsonObject gate) { DisplayUtils.removeDisplay(gate); }

    // ------------------------------------------------------------
    // Gate hologram delegates guarded by TextDisplay support check
    // ------------------------------------------------------------
    public static String createGateHologram(AstraRS plugin, Location loc, String name) {
        if (plugin == null || !plugin.isTextDisplaySupported()) return "";
        return DisplayUtils.createGateHologram(loc, name);
    }

    public static String validateGateHologram(AstraRS plugin, JsonObject gate, Location loc, String name) {
        if (plugin == null || !plugin.isTextDisplaySupported()) return "";
        return DisplayUtils.validateGateHologram(gate, loc, name);
    }

    public static void updateGateHologram(AstraRS plugin, String uuid, String name) {
        if (plugin == null || !plugin.isTextDisplaySupported()) return;
        DisplayUtils.updateGateHologram(uuid, name);
    }

    public static void removeGateHologram(JsonObject gate) {
        DisplayUtils.removeGateHologram(gate);
    }

    // ------------------------------------------------------------
    // Syncs gate name hologram for non-DISPLAY gates if supported
    // ------------------------------------------------------------
    public static void syncGateHologram(AstraRS plugin, JsonObject gate, Location gateLoc, String gateName) {
        if (plugin == null || !plugin.isTextDisplaySupported() || gate == null || gateLoc == null) return;

        String type = gateName;
        if ("DISPLAY".equalsIgnoreCase(type)) {
            DisplayUtils.removeGateHologram(gate);
            return;
        }

        String uuid = DisplayUtils.validateGateHologram(gate, gateLoc, gateName);
        DisplayUtils.updateGateHologram(uuid, gateName);
    }

    // ============================================================
    // OGÓLNE NARZĘDZIA SIECI I ŚWIATA REDSTONE
    // ============================================================

    public static int getPowerAt(Block b) {
        if (b == null || b.getType().isAir()) return 0;
        Material type = b.getType();

        if (type == Material.REDSTONE_WIRE) {
            return ((org.bukkit.block.data.type.RedstoneWire) b.getBlockData()).getPower();
        }

        if (type == Material.REDSTONE_BLOCK) return 15;

        if (type == Material.REDSTONE_TORCH || type == Material.REDSTONE_WALL_TORCH) {
            if (b.getBlockData() instanceof org.bukkit.block.data.Lightable torch) {
                return torch.isLit() ? 15 : 0;
            }
        }
        if (b.getBlockData() instanceof org.bukkit.block.data.Powerable powerable) {
            return powerable.isPowered() ? 15 : 0;
        }

        if (b.getBlockData() instanceof org.bukkit.block.data.AnaloguePowerable analogue) {
            return analogue.getPower();
        }

        return 0;
    }

    public static String getStringFrom(Block block, AstraRS plugin) {
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gate = GateRecords.at(manager.getGates(), block.getLocation());
        JsonElement output = manager.getElement(gate, "out");
        if (output == null || output.isJsonNull() || !output.isJsonPrimitive()) return null;
        JsonPrimitive primitive = output.getAsJsonPrimitive();
        return primitive.isString() ? primitive.getAsString() : null;
    }

    public static Long getNumberFrom(Block block, AstraRS plugin) {
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gate = GateRecords.at(manager.getGates(), block.getLocation());
        JsonElement output = manager.getElement(gate, "out");
        if (output == null || output.isJsonNull() || !output.isJsonPrimitive()) return null;
        JsonPrimitive primitive = output.getAsJsonPrimitive();
        if (!primitive.isNumber()) return null;
        try {
            return new BigDecimal(primitive.getAsString()).longValueExact();
        } catch (NumberFormatException | ArithmeticException ignored) {
            return null;
        }
    }

    public static Double getDoubleFrom(Block block, AstraRS plugin) {
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gate = GateRecords.at(manager.getGates(), block.getLocation());
        JsonElement output = manager.getElement(gate, "out");
        if (output == null || output.isJsonNull() || !output.isJsonPrimitive()) return null;
        JsonPrimitive primitive = output.getAsJsonPrimitive();
        if (!primitive.isNumber()) return null;
        try {
            double value = primitive.getAsDouble();
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    public static Boolean getBooleanFrom(Block block, AstraRS plugin) {
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gate = GateRecords.at(manager.getGates(), block.getLocation());
        JsonElement output = manager.getElement(gate, "out");
        if (output == null || output.isJsonNull() || !output.isJsonPrimitive()) return null;
        JsonPrimitive primitive = output.getAsJsonPrimitive();
        return primitive.isBoolean() ? primitive.getAsBoolean() : null;
    }

    public static JsonElement getDataFrom(Block block, AstraRS plugin) {
        if (block == null) return null;
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gate = GateRecords.at(manager.getGates(), block.getLocation());
        JsonElement output = manager.getElement(gate, "out");
        if (output == null || output.isJsonNull()) return null;
        return output.deepCopy();
    }

    public static boolean isDataSignalActive(JsonElement data) {
        if (data == null || data.isJsonNull()) {
            return false;
        }
        if (data.isJsonPrimitive() && data.getAsJsonPrimitive().isBoolean()) {
            return data.getAsBoolean();
        }
        return true;
    }

    public static JsonElement outputOrNull(JsonElement value) {
        return value == null ? JsonNull.INSTANCE : value.deepCopy();
    }

    public static boolean areJsonElementsEqual(JsonElement e1, JsonElement e2) {
        boolean n1 = (e1 == null || e1.isJsonNull());
        boolean n2 = (e2 == null || e2.isJsonNull());
        if (n1 || n2) return n1 && n2;

        if (!e1.isJsonPrimitive() || !e2.isJsonPrimitive()) {
            return e1.equals(e2);
        }

        JsonPrimitive p1 = e1.getAsJsonPrimitive();
        JsonPrimitive p2 = e2.getAsJsonPrimitive();

        if (p1.isBoolean() && p2.isBoolean()) return p1.getAsBoolean() == p2.getAsBoolean();
        if (p1.isString() && p2.isString()) return p1.getAsString().equals(p2.getAsString());

        if (p1.isNumber() && p2.isNumber()) {
            try {
                return new BigDecimal(p1.getAsString()).compareTo(new BigDecimal(p2.getAsString())) == 0;
            } catch (Exception e) {
                return p1.getAsString().equals(p2.getAsString());
            }
        }
        return p1.equals(p2);
    }

    public static boolean setOutputIfChanged(JsonObject gate, JsonElement value) {
        GateDataManager manager = manager();
        JsonElement previous = manager == null ? null : manager.getElement(gate, "out");
        JsonElement output = outputOrNull(value);
        if (Objects.equals(previous, output)) return false;
        if (manager != null) manager.setGateField(gate, "out", output);
        return true;
    }

    public static void syncOutput(AstraRS plugin, JsonObject gate, GateContext ctx, String key, boolean state, boolean outputChanged) {
        if (outputChanged || state != ctx.currentState()) {
            updateOutput(plugin, key, ctx.dirs().frontBlock(), state);
        }
    }

    public static void syncBooleanOutput(AstraRS plugin, JsonObject gate, GateContext ctx, String key, boolean value) {
        GateDataManager manager = plugin.getGateDataManager();
        JsonElement previous = manager.getElement(gate, "out");
        boolean changed = previous == null || !previous.isJsonPrimitive()
                || !previous.getAsJsonPrimitive().isBoolean()
                || previous.getAsBoolean() != value;
        if (changed) manager.setGateField(gate, "out", value);
        syncOutput(plugin, gate, ctx, key, value, changed);
    }

    public static BlockFace rotate90(BlockFace face) {
        return switch (face) {
            case NORTH -> BlockFace.EAST;
            case EAST  -> BlockFace.SOUTH;
            case SOUTH -> BlockFace.WEST;
            case WEST  -> BlockFace.NORTH;
            default -> face;
        };
    }

    public static BlockFace getDirection(Player p) {
        float y = p.getLocation().getYaw();
        if (y < 0) y += 360;
        if (y >= 315 || y < 45) return BlockFace.SOUTH;
        if (y >= 45 && y < 135) return BlockFace.WEST;
        if (y >= 135 && y < 225) return BlockFace.NORTH;
        return BlockFace.EAST;
    }

    public static void spawnGateParticles(GateContext ctx) {
        Block gate = ctx.gateBlock();
        String type = ctx.type();
        GateDirections dirs = ctx.dirs();

        // === BACK ===
        if (GateParticleRules.DATA_BACK.contains(type)) {
            spawnDataParticle(gate, dirs.back());
        } else if (GateParticleRules.STATUS_BACK.contains(type)
                || (ctx.inputs() == 3 && GateParticleRules.OPTIONAL_STATUS_BACK.contains(type))) {
            spawnStatusParticle(gate, dirs.back(), ctx.powerBack());
        }

        // === OUT (FRONT) ===
        if (GateParticleRules.DATA_OUT.contains(type)) {
            spawnDataParticle(gate, dirs.out());
        } else if (GateParticleRules.STATUS_OUT.contains(type)) {
            spawnStatusParticle(gate, dirs.out(), ctx.powerFront());
        }

        // === LEFT ===
        if (GateParticleRules.DATA_LEFT.contains(type)) {
            spawnDataParticle(gate, dirs.left());
        } else if (GateParticleRules.STATUS_LEFT.contains(type)) {
            spawnStatusParticle(gate, dirs.left(), ctx.powerLeft());
        }

        // === RIGHT ===
        if (GateParticleRules.DATA_RIGHT.contains(type)) {
            spawnDataParticle(gate, dirs.right());
        } else if (GateParticleRules.STATUS_RIGHT.contains(type)) {
            spawnStatusParticle(gate, dirs.right(), ctx.powerRight());
        }
    }

    public static void spawnStatusParticle(Block gate, BlockFace face, Boolean active) {
        spawnParticle(gate, face, active ? Color.LIME : Color.RED);
    }

    public static void spawnDataParticle(Block gate, BlockFace face) {
        spawnParticle(gate, face, Color.BLUE);
    }

    private static void spawnParticle(Block gate, BlockFace face, Color color) {
        try {
            Location loc = gate.getLocation().add(0.5, 0.5, 0.5);
            loc.add(face.getDirection().multiply(0.51));

            Particle.DustOptions dust = new Particle.DustOptions(color, 1.4F);
            gate.getWorld().spawnParticle(DUST_PARTICLE, loc, 3, 0, 0, 0, 0, dust);
        } catch (Exception ignored) {}
    }

    public static void removeGate(AstraRS plugin, Location loc) {
        removeGate(plugin, loc, true);
    }

    public static void removeGate(AstraRS plugin, Location loc, boolean modifyBlock) {
        if (plugin == null || loc == null) return;
        GateDataManager manager = plugin.getGateDataManager();
        String locStr = GateRecords.keyAt(manager.getGates(), loc);
        if (locStr == null) return;

        JsonObject gateObj = manager.getGate(locStr);
        String type = GateRecords.type(locStr);
        onGateDataRemoved(plugin, locStr, gateObj);
        String dirName = manager.getString(gateObj, "direction", "NORTH").toUpperCase();

        BlockFace faceOut;
        try {
            faceOut = BlockFace.valueOf(dirName);
        } catch (IllegalArgumentException e) {
            faceOut = BlockFace.NORTH;
        }

        if (!type.equalsIgnoreCase("DATA_CABLE") && !type.equalsIgnoreCase("DATA_GPIO") && loc.getWorld() != null) {
            Block gateBlock = loc.getBlock();
            for (BlockFace face : getOutputFaces(type, faceOut)) {
                Block target = gateBlock.getRelative(face);
                if (target.getType() == Material.REDSTONE_TORCH || target.getType() == Material.REDSTONE_WALL_TORCH) {
                    target.setType(Material.AIR);
                }
            }
        }

        DisplayUtils.removeGateHologram(gateObj);
        DisplayUtils.removeDisplay(gateObj);

        if (modifyBlock && loc.getWorld() != null) {
            loc.getBlock().setType(Material.AIR);
        }

        plugin.getGateDataManager().removeGate(locStr);
    }

    public static void onGateDataRemoved(AstraRS plugin, String key, JsonObject gate) {
        String type = GateRecords.type(key);
        if ("CPU".equals(type)) plugin.removeCpu(key);
        if ("KEYBOARD".equals(type) && gate != null) {
            plugin.getKeyboardGate().removed(key,
                    plugin.getGateDataManager().getString(gate, "id", null));
        }
    }

    public static boolean isGateOutputBlock(AstraRS plugin, Location loc) {
        if (loc == null || loc.getWorld() == null) return false;
        JsonObject gates = plugin.getGateDataManager().getGates();
        if (gates == null) return false;

        for (Map.Entry<String, JsonElement> entry : gates.entrySet()) {
            JsonObject gateObj = plugin.getGateDataManager().getGate(entry.getKey());
            if (gateObj == null) continue;

            Location gateLoc = GateRecords.location(gateObj);
            if (gateLoc == null || !gateLoc.getWorld().equals(loc.getWorld())) continue;

            String outStr = plugin.getGateDataManager()
                    .getString(gateObj, "direction", "NORTH").toUpperCase();
            BlockFace outFace;
            try {
                outFace = BlockFace.valueOf(outStr);
            } catch (IllegalArgumentException e) {
                outFace = BlockFace.NORTH;
            }

            Block gateBlock = gateLoc.getBlock();
            for (BlockFace face : getOutputFaces(GateRecords.type(entry.getKey()), outFace)) {
                Block targetBlock = gateBlock.getRelative(face);
                if (targetBlock.getLocation().equals(loc)) {
                    return !gateBlock.getType().isAir();
                }
            }
        }
        return false;
    }

    public static void updateOutput(AstraRS plugin, String key, Block target, boolean p) {
        updateOutput(plugin, key, target, p, null);
    }

    public static void updateOutput(AstraRS plugin, String key, Block target, boolean p, BlockFace outputFace) {
        if (target == null) return;
        JsonObject gate = plugin.getGateDataManager().getGate(key);
        if (gate == null) return;

        BlockFace outFace = outputFace;
        if (outFace == null) {
            String outStr = plugin.getGateDataManager()
                    .getString(gate, "direction", "NORTH");
            try {
                outFace = BlockFace.valueOf(outStr.toUpperCase(java.util.Locale.ROOT));
            } catch (IllegalArgumentException e) {
                outFace = BlockFace.NORTH;
            }
        }

        boolean currentLit = false;
        if (target.getType() == Material.REDSTONE_WALL_TORCH && target.getBlockData() instanceof org.bukkit.block.data.type.RedstoneWallTorch torch) {
            currentLit = torch.isLit();
        }

        if (target.getType() == Material.REDSTONE_WALL_TORCH) {
            if (currentLit == p) return;
        } else if (!target.getType().isAir()) {
            return;
        }

        String blockDataString = "minecraft:redstone_wall_torch[facing=" + outFace.name().toLowerCase() + ",lit=" + p + "]";
        org.bukkit.block.data.BlockData newData = org.bukkit.Bukkit.createBlockData(blockDataString);
        target.setBlockData(newData, true);
    }

    private static Set<BlockFace> getOutputFaces(String type, BlockFace front) {
        if (!"GPIO".equalsIgnoreCase(type)) return Set.of(front);
        BlockFace right = rotate90(front);
        Set<BlockFace> faces = new java.util.HashSet<>();
        faces.add(front);
        faces.add(right);
        faces.add(right.getOppositeFace());
        return Set.copyOf(faces);
    }
}
