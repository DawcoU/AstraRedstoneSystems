package pl.dawcou.astraRS.gates.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.utils.GateUtils;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.function.Consumer;

public class GateContextFactory {

    private static final Set<String> DATA_INPUT_TYPES = Stream.of(
                    GateUtils.GateParticleRules.DATA_BACK,
                    GateUtils.GateParticleRules.DATA_LEFT,
                    GateUtils.GateParticleRules.DATA_RIGHT
            )
            .flatMap(Set::stream)
            .collect(Collectors.toUnmodifiableSet());

    private static GateContext create(Map.Entry<String, JsonElement> entry, GateValidator validator, AstraRS plugin) {
        String key = entry.getKey();
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gateObj = manager.getGate(key);
        if (gateObj == null) return null;
        String type = GateRecords.type(key);
        if (!validator.isValid(type, gateObj, manager)) return null;

        Location loc = GateRecords.location(gateObj);
        if (loc == null) return null;

        Block gate = loc.getBlock();

        // Parsowanie kierunków
        String outStr = manager.getString(gateObj, "direction", "NORTH").toUpperCase(java.util.Locale.ROOT);
        BlockFace front = BlockFace.valueOf(outStr);
        BlockFace back = front.getOppositeFace();
        BlockFace right = GateUtils.rotate90(front);
        BlockFace left = right.getOppositeFace();

        // Bloki sąsiadujące
        Block frontBlock = gate.getRelative(front);
        Block backBlock = gate.getRelative(back);
        Block rightBlock = gate.getRelative(right);
        Block leftBlock = gate.getRelative(left);

        GateDirections dirs = new GateDirections(
                front, back, right, left,
                frontBlock, backBlock, rightBlock, leftBlock
        );

        // Sygnały wejściowe
        boolean powerFront = hasPower(frontBlock, type, plugin);
        boolean powerBack = hasPower(backBlock, type, plugin);
        boolean powerRight = hasPower(rightBlock, type, plugin);
        boolean powerLeft = hasPower(leftBlock, type, plugin);

        boolean currentState = GateBooleanState.read(manager, gateObj);
        int inputs = manager.getInt(gateObj, "inputs", 2);

        return new GateContext(
                key, gateObj, loc, gate, type, currentState, inputs,
                dirs,
                powerBack,
                powerFront,
                powerRight,
                powerLeft
        );
    }

    public static void createAndRun(Map.Entry<String, JsonElement> entry, GateValidator validator, AstraRS plugin, Consumer<GateContext> action) {
        JsonObject gateObj = plugin.getGateDataManager().getGate(entry.getKey());
        if (gateObj == null) return;
        Location loc = GateRecords.location(gateObj);
        if (loc == null) return;

        // Przenosimy wykonanie na wątek regionu zanim dotkniemy świata w create()
        plugin.getSchedulerManager().executeAt(loc, () -> {
            GateContext ctx = create(entry, validator, plugin);
            if (ctx != null) {
                JsonObject currentGate = plugin.getGateDataManager().getGate(ctx.key());
                if (!"DISPLAY".equals(ctx.type()) && currentGate != null) {
                    GateUtils.validateGateHologram(
                            plugin,
                            currentGate,
                            ctx.gateBlock().getLocation(),
                            ctx.type()
                    );
                }
                action.accept(ctx);
            }
        });
    }

    private static boolean getInputState(Block block, AstraRS plugin) {
        Boolean dataState = GateUtils.getBooleanFrom(block, plugin);
        return dataState != null
                ? dataState
                : GateUtils.getPowerAt(block) > 0;
    }

    private static boolean hasPower(Block block, String type, AstraRS plugin) {
        if ("GPIO".equals(type)) {
            return GateUtils.getPowerAt(block) > 0;
        }

        if (DATA_INPUT_TYPES.contains(type)) {
            return GateUtils.getDataFrom(block, plugin) != null
                    || getInputState(block, plugin);
        }
        return getInputState(block, plugin);
    }
}
