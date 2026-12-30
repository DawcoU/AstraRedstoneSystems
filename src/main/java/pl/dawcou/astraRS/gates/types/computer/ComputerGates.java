package pl.dawcou.astraRS.gates.types.computer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.bukkit.block.Block;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.data.GateContextFactory;
import pl.dawcou.astraRS.gates.data.GateValidator;
import pl.dawcou.astraRS.gates.types.computer.components.CPUGate;
import pl.dawcou.astraRS.gates.types.computer.components.GPIOGate;
import pl.dawcou.astraRS.gates.types.computer.components.HDDGate;
import pl.dawcou.astraRS.gates.types.computer.components.KeyboardGate;
import pl.dawcou.astraRS.gates.types.computer.components.MonitorGate;
import pl.dawcou.astraRS.gates.types.computer.components.ROMGate;
import pl.dawcou.astraRS.gates.utils.GateUtils;

import java.util.Map;
import java.util.Set;

public class ComputerGates {

    private final AstraRS plugin;
    private final GateValidator validator;

    private final ROMGate romGate;
    private final CPUGate cpuGate;
    private final GPIOGate gpioGate;
    private final MonitorGate monitorGate;
    private final HDDGate hddGate;
    private final KeyboardGate keyboardGate;

    private final PowerNetwork powerNetwork;
    private final ComputerPowerController powerController;

    private static final Set<String> HANDLED_TYPES = Set.of(
            "ROM", "CPU", "MONITOR", "HDD", "GPIO", "DATA_GPIO", "KEYBOARD",
            "PSU", "POWER_CABLE", "MOTHERBOARD", "PIN"
    );

    public ComputerGates(AstraRS plugin, GateValidator validator) {
        this.plugin = plugin;
        this.validator = validator;

        this.romGate = new ROMGate(plugin);
        this.cpuGate = new CPUGate(plugin);
        this.gpioGate = new GPIOGate(plugin);
        this.monitorGate = new MonitorGate(plugin);
        this.hddGate = new HDDGate(plugin);
        this.keyboardGate = new KeyboardGate(plugin);

        this.powerNetwork = new PowerNetwork(plugin);
        this.powerController = new ComputerPowerController(
                plugin,
                powerNetwork,
                cpuGate,
                monitorGate
        );
    }

    public PowerNetwork getPowerNetwork() { return powerNetwork; }

    public KeyboardGate getKeyboardGate() { return keyboardGate; }

    public void reloadCpu(String key) {
        cpuGate.requestReload(key);
    }

    public void removeCpu(String key) {
        cpuGate.removed(key);
    }

    // --------------------------------------------------
    // GŁÓWNA PĘTLA
    // --------------------------------------------------

    public void runComputerGates() {
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gatesSection = manager.getGates();
        if (gatesSection == null) return;

        powerController.run(manager);
        powerNetwork.run(manager);

        for (Map.Entry<String, JsonElement> entry : gatesSection.entrySet()) {
            GateContextFactory.createAndRun(entry, validator, plugin, ctx -> {
                if (ctx == null) return;

                String type = ctx.type();
                if (!HANDLED_TYPES.contains(type)) return;

                GateUtils.spawnGateParticles(ctx);

                switch (type) {
                    case "PSU", "POWER_CABLE", "MOTHERBOARD", "PIN" -> {}
                    case "CPU" -> {
                        Block romBlock = powerNetwork.findConnectedRomBlock(ctx.gateBlock(), ctx.dirs().backBlock(), manager);
                        if (!powerNetwork.isCpuReadyToBoot(ctx.key(), ctx.gateBlock(), romBlock, manager)) {
                            cpuGate.requestReload(ctx.key());
                            return;
                        }
                        cpuGate.run(
                                ctx.key(),
                                ctx.dirs().backBlock(),
                                ctx.dirs().leftBlock(),
                                ctx.dirs().rightBlock(),
                                ctx.dirs().frontBlock(),
                                manager
                        );
                    }
                    case "MONITOR" -> {
                        if (!powerNetwork.hasAdjacentPin(ctx.gateBlock(), manager)
                                || !powerNetwork.hasPinPoweredComponent(ctx.key(), ctx.gateBlock(), manager)) {
                            return;
                        }
                        monitorGate.run(
                                ctx.key(),
                                ctx.dirs().backBlock(),
                                manager
                        );
                    }
                    case "HDD" -> {
                        if (!powerNetwork.hasAdjacentPin(ctx.gateBlock(), manager)
                                || !powerNetwork.hasPinPoweredComponent(ctx.key(), ctx.gateBlock(), manager)) {
                            return;
                        }
                        hddGate.run(
                                ctx.key(),
                                manager
                        );
                    }
                    case "KEYBOARD" -> {
                        if (!powerNetwork.hasAdjacentPin(ctx.gateBlock(), manager)
                                || !powerNetwork.hasPinPoweredComponent(ctx.key(), ctx.gateBlock(), manager)) {
                            return;
                        }
                        keyboardGate.run(ctx.key());
                    }
                    case "GPIO", "DATA_GPIO" -> {
                        if (!powerNetwork.hasAdjacentPin(ctx.gateBlock(), manager)
                                || !powerNetwork.hasPinPoweredComponent(ctx.key(), ctx.gateBlock(), manager)) {
                            return;
                        }
                        gpioGate.run(
                                ctx.key(),
                                ctx.gateBlock(),
                                manager
                        );
                    }
                }
            });
        }
    }
}
