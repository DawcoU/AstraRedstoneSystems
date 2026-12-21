package pl.dawcou.astrars.gates.types.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.file.GateDataManager;
import pl.dawcou.astrars.gates.data.GateContextFactory;
import pl.dawcou.astrars.gates.data.GateBooleanState;
import pl.dawcou.astrars.gates.data.GateRecords;
import pl.dawcou.astrars.gates.data.GateValidator;
import pl.dawcou.astrars.gates.utils.GateUtils;

import java.util.Map;
import java.util.Set;

public class DataGates {
    private final AstraRS plugin;
    private final GateValidator validator;

    private static final Set<String> HANDLED_TYPES = Set.of(
            "CABLE_DATA", "DISPLAY", "TRANSISTOR", "DISK",
            "RAM", "BATTERY", "DATA_DETECTOR"
    );

    public DataGates(AstraRS plugin, GateValidator validator) {
        this.plugin = plugin;
        this.validator = validator;
    }

    // --------------------------------------------------
    // GŁÓWNA PĘTLA
    // --------------------------------------------------

    public void runDataGates() {
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gatesSection = manager.getGates();
        if (gatesSection == null) return;

        for (Map.Entry<String, JsonElement> entry : gatesSection.entrySet()) {
            GateContextFactory.createAndRun(entry, validator, plugin, ctx -> {
                if (ctx == null) return;

                if (!HANDLED_TYPES.contains(ctx.type())) return;
                GateUtils.spawnGateParticles(ctx);

                JsonObject gateObj = ctx.json();
                Block gate = ctx.gateBlock();
                String key = ctx.key();
                String type = ctx.type();

                switch (type) {
                    case "CABLE_DATA" -> {
                        JsonElement bestValue = null;
                        String bestOrigin = null;
                        long maxPower = 0;
                        long myCurrentPower = gateObj.has("power") ? gateObj.get("power").getAsLong() : 0L;

                        JsonElement currentOut = gateObj.has("out") ? gateObj.get("out") : null;
                        if (currentOut != null && currentOut.isJsonNull()) currentOut = null;

                        if (gateObj.has("gpio_source")) {
                            String source = gateObj.get("gpio_source").getAsString();
                            boolean adjacent = false;
                            if ("DATA_GPIO".equals(GateRecords.type(source))) {
                                for (BlockFace face : BlockFace.values()) {
                                    if (face.isCartesian() && source.equals(GateRecords.keyAt(
                                            gatesSection, gate.getRelative(face).getLocation()))) {
                                        adjacent = true;
                                        break;
                                    }
                                }
                            }
                            if (adjacent && currentOut != null) {
                                bestValue = currentOut.deepCopy();
                                maxPower = 301;
                            } else {
                                gateObj.remove("gpio_source");
                                gateObj.remove("out");
                                gateObj.addProperty("power", 0);
                                currentOut = null;
                                myCurrentPower = 0;
                            }
                        }

                        for (BlockFace face : BlockFace.values()) {
                            if (!face.isCartesian()) continue;
                            Block neighbor = gate.getRelative(face);
                            String neighborKey = GateRecords.keyAt(gatesSection, neighbor.getLocation());
                            JsonObject neighborObj = neighborKey == null ? null : manager.getGate(neighborKey);

                            if (neighborObj == null) continue;

                            String nType = GateRecords.type(neighborKey);
                            if ("DATA_GPIO".equals(nType)) continue;

                            if (!nType.equals("CABLE_DATA")) {
                                JsonElement neighborOut = neighborObj.has("out") ? neighborObj.get("out") : null;
                                if (neighborOut == null || neighborOut.isJsonNull()) continue;
                            }

                            JsonElement incoming = GateUtils.getDataFrom(neighbor, plugin);
                            if (incoming == null || incoming.isJsonNull()) continue;

                            String origin = null;
                            if ("CABLE_DATA".equals(nType)) {
                                if (neighborObj.has("gpio_source")) {
                                    origin = neighborKey;
                                } else if (neighborObj.has("gpio_origin")) {
                                    origin = neighborObj.get("gpio_origin").getAsString();
                                }
                                if (origin != null) {
                                    JsonObject sourceCable = manager.getGate(origin);
                                    if (origin.equals(key) || sourceCable == null || !sourceCable.has("gpio_source")) continue;
                                }
                            }

                            long neighborPower;
                            if (!nType.equals("CABLE_DATA")) {
                                String nOutStr = neighborObj.has("direction") ? neighborObj.get("direction").getAsString() : "NORTH";
                                BlockFace nOut = BlockFace.valueOf(nOutStr.toUpperCase());
                                if (neighbor.getRelative(nOut).getLocation().equals(gate.getLocation())) {
                                    neighborPower = 300;
                                } else {
                                    neighborPower = 0;
                                }
                            } else {
                                neighborPower = neighborObj.has("power") ? neighborObj.get("power").getAsLong() : 0L;
                            }

                            if (neighborPower > maxPower) {
                                maxPower = neighborPower;
                                bestValue = incoming.deepCopy();
                                bestOrigin = origin;
                            }
                        }

                        long newPower = Math.max(0, maxPower - 1);

                        boolean valueChanged = (currentOut == null && bestValue != null) ||
                                (currentOut != null && !GateUtils.areJsonElementsEqual(currentOut, bestValue));
                        boolean powerChanged = (newPower != myCurrentPower);
                        if (bestOrigin == null) gateObj.remove("gpio_origin");
                        else gateObj.addProperty("gpio_origin", bestOrigin);

                        if (valueChanged || powerChanged) {
                            if (bestValue == null) {
                                gateObj.remove("out");
                            } else {
                                gateObj.add("out", bestValue.deepCopy());
                            }
                            gateObj.addProperty("power", newPower);

                            if (plugin.isDebugEnabled() && valueChanged) {
                                String newValStr = (bestValue == null) ? "NONE" : bestValue.toString();
                                Bukkit.getConsoleSender().sendMessage(
                                        AstraRS.DEBUG_PREFIX + "§9CABLE_DATA §7at §e" + key +
                                                " §7changed signal: §b" + newValStr + " §7(Power: §3" + newPower + "§7)"
                                );
                            }
                        }

                        if (bestValue != null && newPower > 0) {
                            Location pLoc = gate.getLocation().clone().add(0.5, 1.1, 0.5);
                            gate.getWorld().spawnParticle(Particle.REDSTONE, pLoc, 2, 0, 0, 0, 0, new Particle.DustOptions(Color.AQUA, 1.0F));
                        }
                    }

                    case "DISPLAY" -> {
                        if (!plugin.isTextDisplaySupported()) return;

                        Location gateLoc = gate.getLocation();
                        if (!gateLoc.getChunk().isLoaded()) return;

                        JsonElement incoming = GateUtils.getDataFrom(ctx.dirs().backBlock(), plugin);
                        String rawData = (incoming == null || incoming.isJsonNull()) ? "" : incoming.getAsString();

                        String oldUuidStr = gateObj.has("displayUUID") && !gateObj.get("displayUUID").isJsonNull()
                                ? gateObj.get("displayUUID").getAsString()
                                : "";

                        String uuidStr = oldUuidStr;
                        if (uuidStr.isEmpty()) {
                            uuidStr = GateUtils.validateDisplay(gateObj, gateLoc);
                        }

                        boolean isNewHologram = !uuidStr.isEmpty() && !uuidStr.equals(oldUuidStr);

                        JsonElement lastOut = gateObj.has("out") ? gateObj.get("out") : null;
                        boolean dataChanged = !GateUtils.areJsonElementsEqual(incoming, lastOut);

                        if (dataChanged || isNewHologram) {
                            if (uuidStr.isEmpty()) return;

                            String formattedData;
                            if (incoming == null || incoming.isJsonNull()) {
                                formattedData = "";
                            } else {
                                formattedData = rawData.isEmpty() ? "" : "§f" + rawData;
                            }

                            GateUtils.updateDisplayNumber(uuidStr, formattedData);

                            gateObj.add("out", incoming == null ? JsonNull.INSTANCE : incoming.deepCopy());

                            if (plugin.isDebugEnabled() && isNewHologram) {
                                Bukkit.getConsoleSender().sendMessage(
                                        AstraRS.DEBUG_PREFIX + "§fDISPLAY §7at §e" + key +
                                                " §7created hologram and set text to: " + formattedData
                                );
                            }
                        }
                    }

                    case "TRANSISTOR" -> {
                        JsonElement incoming = GateUtils.getDataFrom(ctx.dirs().backBlock(), plugin);
                        boolean isBlocked = ctx.powerLeft() || ctx.powerRight();

                        JsonElement result = (isBlocked || incoming == null || incoming.isJsonNull()) ? null : incoming.deepCopy();

                        JsonElement lastOut = gateObj.has("out") ? gateObj.get("out") : null;

                        if (!GateUtils.areJsonElementsEqual(result, lastOut)) {
                            if (plugin.isDebugEnabled()) {
                                String statusColor = isBlocked ? "§c[BLOCKED]" : "§a[FLOW]";
                                Bukkit.getConsoleSender().sendMessage(
                                        AstraRS.DEBUG_PREFIX + "§6TRANSISTOR §7at §e" + key +
                                                " " + statusColor + " §7Back: " + (incoming == null ? "NONE" : incoming) +
                                                " §7-> Output: " + (result == null ? "NONE" : result)
                                );
                            }
                            gateObj.add("out", result == null ? JsonNull.INSTANCE : result.deepCopy());
                        }
                    }

                    case "DISK" -> {
                        boolean reset = ctx.powerRight() || ctx.powerLeft();
                        JsonElement currentStored = gateObj.has("value") ? gateObj.get("value") : null;
                        if (currentStored != null && currentStored.isJsonNull()) currentStored = null;

                        if (reset) {
                            if (currentStored != null) {
                                gateObj.add("value", JsonNull.INSTANCE);
                                gateObj.add("out", JsonNull.INSTANCE);

                                if (plugin.isDebugEnabled()) {
                                    Bukkit.getConsoleSender().sendMessage(AstraRS.DEBUG_PREFIX + "§dDISK §e" + key + " §cRESET BY side signal!");
                                }
                                currentStored = null;
                            }
                        } else {
                            JsonElement incoming = GateUtils.getDataFrom(ctx.dirs().backBlock(), plugin);
                            if (incoming != null && !incoming.isJsonNull()) {
                                if (!GateUtils.areJsonElementsEqual(incoming, currentStored)) {
                                    currentStored = incoming.deepCopy();
                                    gateObj.add("value", currentStored.deepCopy());
                                    if (plugin.isDebugEnabled()) {
                                        Bukkit.getConsoleSender().sendMessage(AstraRS.DEBUG_PREFIX + "§dDISK §e" + key + " §7saved new value: §b" + currentStored);
                                    }
                                }
                            }
                        }

                        JsonElement expectedOut = (currentStored == null) ? JsonNull.INSTANCE : currentStored;
                        JsonElement currentOut = gateObj.has("out") ? gateObj.get("out") : null;

                        if (!GateUtils.areJsonElementsEqual(expectedOut, currentOut)) {
                            gateObj.add("out", expectedOut.deepCopy());
                        }
                    }

                    case "RAM" -> {
                        boolean reset = ctx.powerLeft();
                        boolean power = ctx.powerRight();

                        JsonElement currentStored = gateObj.has("value") ? gateObj.get("value") : null;
                        if (currentStored != null && currentStored.isJsonNull()) currentStored = null;

                        if (reset || !power) {
                            if (currentStored != null) {
                                if (plugin.isDebugEnabled()) {
                                    Bukkit.getConsoleSender().sendMessage(AstraRS.DEBUG_PREFIX + "§dRAM §e" + key + " §cRESET BY side signal!");
                                }
                                currentStored = null;
                                gateObj.add("value", JsonNull.INSTANCE);
                            }
                        } else {
                            JsonElement incoming = GateUtils.getDataFrom(ctx.dirs().backBlock(), plugin);
                            if (incoming != null && !incoming.isJsonNull()) {
                                if (!GateUtils.areJsonElementsEqual(incoming, currentStored)) {
                                    currentStored = incoming.deepCopy();
                                    gateObj.add("value", currentStored.deepCopy());
                                    if (plugin.isDebugEnabled()) {
                                        Bukkit.getConsoleSender().sendMessage(AstraRS.DEBUG_PREFIX + "§dRAM §e" + key + " §7saved new value: §b" + currentStored);
                                    }
                                }
                            }
                        }

                        JsonElement expectedOut = (currentStored == null) ? JsonNull.INSTANCE : currentStored;
                        JsonElement currentOut = gateObj.has("out") ? gateObj.get("out") : null;

                        if (!GateUtils.areJsonElementsEqual(expectedOut, currentOut)) {
                            gateObj.add("out", expectedOut.deepCopy());
                        }
                    }

                    case "BATTERY" -> {
                        long charge = gateObj.has("charge") ? gateObj.get("charge").getAsLong() : 0L;
                        long lastChargeTick = gateObj.has("last_charge_tick") ? gateObj.get("last_charge_tick").getAsLong() : 0L;
                        long lastDecay = gateObj.has("last_decay") ? gateObj.get("last_decay").getAsLong() : 0L;
                        long currentTime = System.currentTimeMillis();

                        long decaySeconds = gateObj.has("decay_seconds") ? gateObj.get("decay_seconds").getAsLong() : 60L;
                        long decayInterval = decaySeconds * 1000L;

                        long chargeSeconds = gateObj.has("charge_seconds") ? gateObj.get("charge_seconds").getAsLong() : 10L;
                        long chargeInterval = chargeSeconds * 1000L;

                        if (lastDecay == 0L) {
                            gateObj.addProperty("last_decay", currentTime);
                            lastDecay = currentTime;
                        }

                        JsonElement vBack = GateUtils.getDataFrom(ctx.dirs().backBlock(), plugin);
                        boolean isInputPowered = ctx.powerBack() || GateUtils.isDataSignalActive(vBack);

                        if (currentTime - lastDecay >= decayInterval) {
                            if (isInputPowered) {
                                gateObj.addProperty("last_decay", currentTime);
                            } else if (charge > 0L) {
                                charge = Math.max(0L, charge - 1L);
                                gateObj.addProperty("charge", charge);
                                gateObj.addProperty("last_decay", currentTime);
                            } else {
                                gateObj.addProperty("last_decay", lastDecay + decayInterval);
                            }
                        }

                        if (isInputPowered && (currentTime - lastChargeTick >= chargeInterval)) {
                            if (charge < 100L) {
                                charge = Math.min(100L, charge + 1L);
                                gateObj.addProperty("charge", charge);
                                gateObj.addProperty("last_charge_tick", currentTime);
                            }
                        }

                        String chargeString = charge + "%";
                        JsonElement currentOut = gateObj.has("out") ? gateObj.get("out") : null;
                        if (currentOut == null || !currentOut.isJsonPrimitive() || !currentOut.getAsString().equals(chargeString)) {
                            gateObj.addProperty("out", chargeString);
                        }
                    }

                    case "DATA_DETECTOR" -> {
                        JsonElement rawData = GateUtils.getDataFrom(ctx.dirs().backBlock(), plugin);
                        boolean hasData = (rawData != null && !rawData.isJsonNull());

                        if (GateBooleanState.set(gateObj, hasData)) {
                            if (plugin.isDebugEnabled()) {
                                Bukkit.getConsoleSender().sendMessage(
                                        AstraRS.DEBUG_PREFIX + "§bDATA_DETECTOR §7at §e" + key + " §7-> Detected: " + (hasData ? "§aYES" : "§cNO")
                                );
                            }

                            GateUtils.updateOutput(plugin, key, ctx.dirs().frontBlock(), hasData);
                        }
                    }
                }
            });
        }
    }
}
