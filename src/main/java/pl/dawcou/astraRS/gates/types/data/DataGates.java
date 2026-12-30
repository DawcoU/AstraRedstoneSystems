package pl.dawcou.astraRS.gates.types.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.data.GateContextFactory;
import pl.dawcou.astraRS.gates.data.GateBooleanState;
import pl.dawcou.astraRS.gates.data.GateRecords;
import pl.dawcou.astraRS.gates.data.GateValidator;
import pl.dawcou.astraRS.gates.utils.GateUtils;

import java.util.Map;
import java.util.Set;

public class DataGates {
    private final AstraRS plugin;
    private final GateValidator validator;

    private static final Set<String> HANDLED_TYPES = Set.of(
            "DATA_CABLE", "DISPLAY", "TRANSISTOR", "DISK",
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
                    case "DATA_CABLE" -> {
                        JsonElement bestValue = null;
                        String bestOrigin = null;
                        long maxPower = 0;
                        long myCurrentPower = manager.getLong(gateObj, "power", 0L);

                        JsonElement currentOut = manager.getElement(gateObj, "out");
                        if (currentOut != null && currentOut.isJsonNull()) currentOut = null;

                        if (manager.has(gateObj, "gpio_source")) {
                            String source = manager.getString(gateObj, "gpio_source", "");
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
                                manager.removeGateField(gateObj, "gpio_source");
                                manager.removeGateField(gateObj, "out");
                                manager.setGateField(gateObj, "power", 0);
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

                            if (!nType.equals("DATA_CABLE")) {
                                JsonElement neighborOut = manager.getElement(neighborObj, "out");
                                if (neighborOut == null || neighborOut.isJsonNull()) continue;
                            }

                            JsonElement incoming = GateUtils.getDataFrom(neighbor, plugin);
                            if (incoming == null || incoming.isJsonNull()) continue;

                            String origin = null;
                            if ("DATA_CABLE".equals(nType)) {
                                if (manager.has(neighborObj, "gpio_source")) {
                                    origin = neighborKey;
                                } else if (manager.has(neighborObj, "gpio_origin")) {
                                    origin = manager.getString(neighborObj, "gpio_origin", null);
                                }
                                if (origin != null) {
                                    JsonObject sourceCable = manager.getGate(origin);
                                    if (origin.equals(key) || sourceCable == null || !manager.has(sourceCable, "gpio_source")) continue;
                                }
                            }

                            long neighborPower;
                            if (!nType.equals("DATA_CABLE")) {
                                String nOutStr = manager.getString(neighborObj, "direction", "NORTH");
                                BlockFace nOut = BlockFace.valueOf(nOutStr.toUpperCase());
                                if (neighbor.getRelative(nOut).getLocation().equals(gate.getLocation())) {
                                    neighborPower = 300;
                                } else {
                                    neighborPower = 0;
                                }
                            } else {
                                neighborPower = manager.getLong(neighborObj, "power", 0L);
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
                        if (bestOrigin == null) manager.removeGateField(gateObj, "gpio_origin");
                        else manager.setGateField(gateObj, "gpio_origin", bestOrigin);

                        if (valueChanged || powerChanged) {
                            if (bestValue == null) {
                                manager.removeGateField(gateObj, "out");
                            } else {
                                manager.setGateField(gateObj, "out", bestValue);
                            }
                            manager.setGateField(gateObj, "power", newPower);

                            if (plugin.isDebugEnabled() && valueChanged) {
                                String newValStr = (bestValue == null) ? "NONE" : bestValue.toString();
                                Bukkit.getConsoleSender().sendMessage(
                                        AstraRS.DEBUG_PREFIX + "§9DATA_CABLE §7at §e" + key +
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

                        JsonElement oldUuid = manager.getElement(gateObj, "displayUUID");
                        String oldUuidStr = oldUuid != null && !oldUuid.isJsonNull()
                                ? oldUuid.getAsString()
                                : "";

                        String uuidStr = oldUuidStr;
                        if (uuidStr.isEmpty()) {
                            uuidStr = GateUtils.validateDisplay(gateObj, gateLoc);
                        }

                        boolean isNewHologram = !uuidStr.isEmpty() && !uuidStr.equals(oldUuidStr);

                        JsonElement lastOut = manager.getElement(gateObj, "out");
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

                            manager.setGateField(gateObj, "out", incoming);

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

                        JsonElement lastOut = manager.getElement(gateObj, "out");

                        if (!GateUtils.areJsonElementsEqual(result, lastOut)) {
                            if (plugin.isDebugEnabled()) {
                                String statusColor = isBlocked ? "§c[BLOCKED]" : "§a[FLOW]";
                                Bukkit.getConsoleSender().sendMessage(
                                        AstraRS.DEBUG_PREFIX + "§6TRANSISTOR §7at §e" + key +
                                                " " + statusColor + " §7Back: " + (incoming == null ? "NONE" : incoming) +
                                                " §7-> Output: " + (result == null ? "NONE" : result)
                                );
                            }
                            manager.setGateField(gateObj, "out", result);
                        }
                    }

                    case "DISK" -> {
                        boolean reset = ctx.powerRight() || ctx.powerLeft();
                        JsonElement currentStored = manager.getElement(gateObj, "value");
                        if (currentStored != null && currentStored.isJsonNull()) currentStored = null;

                        if (reset) {
                            if (currentStored != null) {
                                manager.setGateField(gateObj, "value", null);
                                manager.setGateField(gateObj, "out", null);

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
                                    manager.setGateField(gateObj, "value", currentStored);
                                    if (plugin.isDebugEnabled()) {
                                        Bukkit.getConsoleSender().sendMessage(AstraRS.DEBUG_PREFIX + "§dDISK §e" + key + " §7saved new value: §b" + currentStored);
                                    }
                                }
                            }
                        }

                        JsonElement expectedOut = (currentStored == null) ? JsonNull.INSTANCE : currentStored;
                        JsonElement currentOut = manager.getElement(gateObj, "out");

                        if (!GateUtils.areJsonElementsEqual(expectedOut, currentOut)) {
                            manager.setGateField(gateObj, "out", expectedOut);
                        }
                    }

                    case "RAM" -> {
                        boolean reset = ctx.powerLeft();
                        boolean power = ctx.powerRight();

                        JsonElement currentStored = manager.getElement(gateObj, "value");
                        if (currentStored != null && currentStored.isJsonNull()) currentStored = null;

                        if (reset || !power) {
                            if (currentStored != null) {
                                if (plugin.isDebugEnabled()) {
                                    Bukkit.getConsoleSender().sendMessage(AstraRS.DEBUG_PREFIX + "§dRAM §e" + key + " §cRESET BY side signal!");
                                }
                                currentStored = null;
                                manager.setGateField(gateObj, "value", null);
                            }
                        } else {
                            JsonElement incoming = GateUtils.getDataFrom(ctx.dirs().backBlock(), plugin);
                            if (incoming != null && !incoming.isJsonNull()) {
                                if (!GateUtils.areJsonElementsEqual(incoming, currentStored)) {
                                    currentStored = incoming.deepCopy();
                                    manager.setGateField(gateObj, "value", currentStored);
                                    if (plugin.isDebugEnabled()) {
                                        Bukkit.getConsoleSender().sendMessage(AstraRS.DEBUG_PREFIX + "§dRAM §e" + key + " §7saved new value: §b" + currentStored);
                                    }
                                }
                            }
                        }

                        JsonElement expectedOut = (currentStored == null) ? JsonNull.INSTANCE : currentStored;
                        JsonElement currentOut = manager.getElement(gateObj, "out");

                        if (!GateUtils.areJsonElementsEqual(expectedOut, currentOut)) {
                            manager.setGateField(gateObj, "out", expectedOut);
                        }
                    }

                    case "BATTERY" -> {
                        long charge = manager.getLong(gateObj, "charge", 0L);
                        long lastChargeTick = manager.getLong(gateObj, "last_charge_tick", 0L);
                        long lastDecay = manager.getLong(gateObj, "last_decay", 0L);
                        long currentTime = System.currentTimeMillis();

                        long decaySeconds = manager.getLong(gateObj, "decay_seconds", 60L);
                        long decayInterval = decaySeconds * 1000L;

                        long chargeSeconds = manager.getLong(gateObj, "charge_seconds", 10L);
                        long chargeInterval = chargeSeconds * 1000L;

                        if (lastDecay == 0L) {
                            manager.setGateField(gateObj, "last_decay", currentTime);
                            lastDecay = currentTime;
                        }

                        JsonElement vBack = GateUtils.getDataFrom(ctx.dirs().backBlock(), plugin);
                        boolean isInputPowered = ctx.powerBack() || GateUtils.isDataSignalActive(vBack);

                        if (currentTime - lastDecay >= decayInterval) {
                            if (isInputPowered) {
                                manager.setGateField(gateObj, "last_decay", currentTime);
                            } else if (charge > 0L) {
                                charge = Math.max(0L, charge - 1L);
                                manager.setGateField(gateObj, "charge", charge);
                                manager.setGateField(gateObj, "last_decay", currentTime);
                            } else {
                                manager.setGateField(gateObj, "last_decay", lastDecay + decayInterval);
                            }
                        }

                        if (isInputPowered && (currentTime - lastChargeTick >= chargeInterval)) {
                            if (charge < 100L) {
                                charge = Math.min(100L, charge + 1L);
                                manager.setGateField(gateObj, "charge", charge);
                                manager.setGateField(gateObj, "last_charge_tick", currentTime);
                            }
                        }

                        String chargeString = charge + "%";
                        JsonElement currentOut = manager.getElement(gateObj, "out");
                        if (currentOut == null || !currentOut.isJsonPrimitive() || !currentOut.getAsString().equals(chargeString)) {
                            manager.setGateField(gateObj, "out", chargeString);
                        }
                    }

                    case "DATA_DETECTOR" -> {
                        JsonElement rawData = GateUtils.getDataFrom(ctx.dirs().backBlock(), plugin);
                        boolean hasData = (rawData != null && !rawData.isJsonNull());

                        if (GateBooleanState.set(manager, gateObj, hasData)) {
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
