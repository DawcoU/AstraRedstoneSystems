package pl.dawcou.astraRS.gates.types.space;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.LivingEntity;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.data.GateContextFactory;
import pl.dawcou.astraRS.gates.data.GateValidator;
import pl.dawcou.astraRS.gates.utils.GateUtils;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class SpaceGates {

    private final AstraRS plugin;
    private final GateValidator validator;
    private long lastCleanup = 0;

    private static final Set<String> HANDLED_TYPES = Set.of(
            "SENDER", "RECEIVER", "SENSOR"
    );

    // Oznaczenie sygnału fizycznego redstone
    private static final String REDSTONE_MARKER = "__astrars_redstone_signal__";

    // ============================================================
    // KONSTRUKTOR
    // ============================================================

    public SpaceGates(AstraRS plugin, GateValidator validator) {
        this.plugin = plugin;
        this.validator = validator;
    }

    // ============================================================
    // ROZPOZNAWANIE SYGNAŁU REDSTONE (Wyczyszczone ze starego _REDSTONE_)
    // ============================================================

    private boolean isRedstoneSignal(JsonElement payload) {
        if (payload == null || payload.isJsonNull()) {
            return false;
        }

        // Sprawdzamy wyłącznie nowoczesny, obiektowy znacznik redstone.
        if (payload.isJsonObject()) {
            JsonObject object = payload.getAsJsonObject();
            return object.has(REDSTONE_MARKER)
                    && object.get(REDSTONE_MARKER).isJsonPrimitive()
                    && object.get(REDSTONE_MARKER).getAsJsonPrimitive().isBoolean()
                    && object.get(REDSTONE_MARKER).getAsBoolean();
        }

        return false;
    }

    private JsonObject createRedstoneSignal() {
        JsonObject marker = new JsonObject();
        marker.addProperty(REDSTONE_MARKER, true);
        return marker;
    }

    // --------------------------------------------------
    // GŁÓWNA PĘTLA
    // --------------------------------------------------

    public void runSpaceGates() {
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gatesSection = manager.getGates();
        if (gatesSection == null) return;

        long currentTime = System.currentTimeMillis();
        boolean shouldClean = (currentTime - lastCleanup > 300000);
        Set<String> usedChannels = shouldClean ? new HashSet<>() : null;

        var ref = new Object() {
            JsonObject channelsSection = manager.getJsonObject("channels");
            JsonObject activeChannelsSection = manager.getJsonObject("active_channels");
        };


        // --------------------------------------------------------
        // PRZETWARZANIE WSZYSTKICH BRAMEK
        // --------------------------------------------------------

        for (Map.Entry<String, JsonElement> entry : gatesSection.entrySet()) {
            GateContextFactory.createAndRun(entry, validator, plugin, ctx -> {
                if (ctx == null) return;

                if (!HANDLED_TYPES.contains(ctx.type())) return;
                GateUtils.spawnGateParticles(ctx);

                JsonObject gateObj = ctx.json();
                String key = ctx.key();
                String type = ctx.type();

                if (shouldClean && manager.has(gateObj, "channel")) {
                    for (String split : manager.getString(gateObj, "channel", "").split(",")) {
                        usedChannels.add(split.trim());
                    }
                }

                // ====================================================
                // SENDER — WYSYŁANIE DANYCH
                // ====================================================

                switch (type) {
                    case "SENDER" -> {
                        String rawChannels = manager.getString(gateObj, "channel", "default");

                        String[] splitChannels = rawChannels.split(",");

                        JsonElement incomingData = GateUtils.getDataFrom(
                                ctx.dirs().backBlock(), plugin
                        );

                        int traditionalPower = GateUtils.getPowerAt(
                                ctx.dirs().backBlock()
                        );

                        JsonElement signalToBroadcast = incomingData;

                        if (signalToBroadcast == null && traditionalPower > 0) {
                            signalToBroadcast = createRedstoneSignal();
                        }

                        boolean outputChanged = GateUtils.setOutputIfChanged(
                                gateObj, signalToBroadcast
                        );

                        if (outputChanged) {

                            if (ref.channelsSection == null) {
                                ref.channelsSection = new JsonObject();
                                manager.set("channels", ref.channelsSection);
                            }

                            if (ref.activeChannelsSection == null) {
                                ref.activeChannelsSection = new JsonObject();
                                manager.set("active_channels", ref.activeChannelsSection);
                            }

                            for (String chan : splitChannels) {
                                String trimmed = chan.trim();

                                if (signalToBroadcast != null) {
                                    manager.setExplicit(signalToBroadcast, "channels", trimmed);
                                } else {
                                    manager.removeExplicit("channels", trimmed);
                                }

                                manager.setExplicit(signalToBroadcast != null, "active_channels", trimmed);
                            }
                        }

                    }


                    // =================================================
                    // RECEIVER — ODBIERANIE DANYCH
                    // =================================================

                    case "RECEIVER" -> {
                        String channel = manager.getString(gateObj, "channel", "default").trim();

                        JsonElement payload = null;

                        boolean channelActive = manager.getBooleanExplicit(
                                false, "active_channels", channel
                        );

                        if (channelActive) {
                            payload = manager.getElementExplicit("channels", channel);
                        }

                        boolean shouldOutput = false;
                        JsonElement dataToPass = JsonNull.INSTANCE;

                        if (payload != null && !payload.isJsonNull()) {
                            if (isRedstoneSignal(payload)) {
                                shouldOutput = true;
                            } else {
                                dataToPass = payload.deepCopy();

                                if (payload.isJsonPrimitive()
                                        && payload.getAsJsonPrimitive().isBoolean()) {
                                    shouldOutput = payload.getAsBoolean();
                                } else {
                                    shouldOutput = true;
                                }
                            }
                        }

                        GateUtils.setOutputIfChanged(gateObj, dataToPass);

                        GateUtils.updateOutput(
                                plugin, key,
                                ctx.dirs().frontBlock(),
                                shouldOutput
                        );

                    }


                    // =================================================
                    // SENSOR — WYKRYWANIE ENCJI
                    // =================================================

                    case "SENSOR" -> {
                        double radius = manager.getDouble(gateObj, "radius", 5.0);

                        double radiusSq = radius * radius;

                        var center = ctx.gateBlock()
                                .getLocation()
                                .add(0.5, 0.5, 0.5);

                        int count = ctx.gateBlock().getWorld().getNearbyEntities(
                                center, radius, radius, radius,
                                entity -> entity instanceof LivingEntity
                                        && !(entity instanceof ArmorStand)
                                        && entity.getLocation().distanceSquared(center) <= radiusSq
                        ).size();

                        boolean isActive = count > 0;
                        GateUtils.syncBooleanOutput(plugin, gateObj, ctx, key, isActive);
                    }
                }
            });
        }

        // --------------------------------------------------------
        // OKRESOWE CZYSZCZENIE NIEUŻYWANYCH KANAŁÓW
        // --------------------------------------------------------

        if (shouldClean) {
            cleanDeadChannels(
                    manager,
                    manager.getJsonObject("channels"),
                    manager.getJsonObject("active_channels"),
                    usedChannels
            );
            lastCleanup = currentTime;
        }
    }


    // ============================================================
    // CZYSZCZENIE NIEUŻYWANYCH KANAŁÓW
    // ============================================================

    private void cleanDeadChannels(
            GateDataManager manager,
            JsonObject channels,
            JsonObject activeChannels,
            Set<String> usedChannels
    ) {
        if (channels != null) {
            new HashSet<>(channels.keySet()).forEach(chan -> {
                if (!usedChannels.contains(chan)) {
                    manager.removeExplicit("channels", chan);
                }
            });
        }

        if (activeChannels != null) {
            new HashSet<>(activeChannels.keySet()).forEach(chan -> {
                if (!usedChannels.contains(chan)) {
                    manager.removeExplicit("active_channels", chan);
                }
            });
        }
    }
}
