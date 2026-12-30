package pl.dawcou.astraRS.gates.types.time;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.data.GateContextFactory;
import pl.dawcou.astraRS.gates.data.GateValidator;
import pl.dawcou.astraRS.gates.utils.GateUtils;
import pl.dawcou.astraRS.system.SchedulerManager;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class TimeGates {

    private final AstraRS plugin;
    private final GateValidator validator;

    private final Map<String, SchedulerManager.Task> repeaterTasks = new ConcurrentHashMap<>();

    private static final Set<String> HANDLED_TYPES = Set.of(
            "CLOCK", "REPEATER", "PULSER"
    );

    public TimeGates(AstraRS plugin, GateValidator validator) {
        this.plugin = plugin;
        this.validator = validator;
    }

    // --------------------------------------------------
    // GŁÓWNA PĘTLA
    // --------------------------------------------------

    public void runTimeGates() {
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gatesSection = manager.getGates();
        if (gatesSection == null) return;

        for (Map.Entry<String, JsonElement> entry : gatesSection.entrySet()) {
            GateContextFactory.createAndRun(entry, validator, plugin, ctx -> {
                if (ctx == null) return;

                if (!HANDLED_TYPES.contains(ctx.type())) return;
                GateUtils.spawnGateParticles(ctx);

                JsonObject gateObj = ctx.json();
                String key = ctx.key();
                String type = ctx.type();

                // Odczyt wejść
                boolean enabled = ctx.powerBack();

                // ----------------------------------------------------
                // LOGIKA BRAMEK CZASOWYCH
                // ----------------------------------------------------

                switch (type) {
                    case "REPEATER" -> {
                        boolean lastIn = manager.getBoolean(gateObj, "last_in", false);

                        if (enabled != lastIn) {
                            manager.setGateField(gateObj, "last_in", enabled);

                            if (repeaterTasks.containsKey(key)) {
                                repeaterTasks.get(key).cancel();
                            }

                            int delay = manager.getInt(gateObj, "interval", 20);

                            final boolean finalPower = enabled;

                            SchedulerManager.Task task =
                                    plugin.getSchedulerManager().runSyncLater(() -> {
                                        GateUtils.syncBooleanOutput(
                                                plugin,
                                                gateObj,
                                                ctx,
                                                key,
                                                finalPower
                                        );
                                        repeaterTasks.remove(key);
                                    }, delay);

                            repeaterTasks.put(key, task);
                        }
                    }

                    case "PULSER" -> {
                        boolean lastIn = manager.getBoolean(gateObj, "lastInput", false);

                        boolean result = enabled && !lastIn;

                        manager.setGateField(gateObj, "lastInput", enabled);

                        GateUtils.syncBooleanOutput(
                                plugin,
                                gateObj,
                                ctx,
                                key,
                                result
                        );
                    }

                    case "CLOCK" -> {
                        int interval = manager.getInt(gateObj, "interval", 20);

                        // Zegar działa tylko wtedy, gdy z tyłu jest dostarczany sygnał (powerBack)

                        if (!enabled) {
                            if (ctx.currentState()) {
                                GateUtils.syncBooleanOutput(
                                        plugin,
                                        gateObj,
                                        ctx,
                                        key,
                                        false
                                );
                            }
                            manager.setGateField(gateObj, "next_tick", 0);
                        } else {
                            int nt = manager.getInt(gateObj, "next_tick", 0) + 1;

                            if (nt >= interval) {
                                boolean newState = !ctx.currentState();
                                GateUtils.syncBooleanOutput(
                                        plugin,
                                        gateObj,
                                        ctx,
                                        key,
                                        newState
                                );
                                nt = 0;
                            }

                            manager.setGateField(gateObj, "next_tick", nt);
                        }
                    }
                }
            });
        }
    }
}
