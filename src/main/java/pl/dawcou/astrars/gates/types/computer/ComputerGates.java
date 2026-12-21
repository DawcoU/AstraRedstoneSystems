package pl.dawcou.astrars.gates.types.computer;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.file.GateDataManager;
import pl.dawcou.astrars.gates.data.GateContextFactory;
import pl.dawcou.astrars.gates.data.GateValidator;
import pl.dawcou.astrars.gates.types.computer.components.CPUGate;
import pl.dawcou.astrars.gates.types.computer.components.GPIOGate;
import pl.dawcou.astrars.gates.types.computer.components.HDDGate;
import pl.dawcou.astrars.gates.types.computer.components.MonitorGate;
import pl.dawcou.astrars.gates.types.computer.components.ROMGate;
import pl.dawcou.astrars.gates.utils.GateUtils;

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

    private static final Set<String> HANDLED_TYPES = Set.of("ROM", "CPU", "MONITOR", "HDD", "GPIO", "DATA_GPIO");

    public ComputerGates(AstraRS plugin, GateValidator validator) {
        this.plugin = plugin;
        this.validator = validator;

        this.romGate = new ROMGate(plugin);
        this.cpuGate = new CPUGate(plugin);
        this.gpioGate = new GPIOGate(plugin);
        this.monitorGate = new MonitorGate(plugin);
        this.hddGate = new HDDGate(plugin);
    }

    public void reloadCpu(String key) {
        cpuGate.requestReload(key);
    }

    // --------------------------------------------------
    // GŁÓWNA PĘTLA
    // --------------------------------------------------

    public void runComputerGates() {
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gatesSection = manager.getGates();
        if (gatesSection == null) return;

        for (Map.Entry<String, JsonElement> entry : gatesSection.entrySet()) {
            GateContextFactory.createAndRun(entry, validator, plugin, ctx -> {
                if (ctx == null) return;

                String type = ctx.type();
                if (!HANDLED_TYPES.contains(type)) return;

                GateUtils.spawnGateParticles(ctx);

                switch (type) {
                    case "CPU" -> cpuGate.run(
                            ctx.key(),
                            ctx.dirs().backBlock(),
                            ctx.dirs().leftBlock(),
                            ctx.dirs().rightBlock(),
                            ctx.dirs().frontBlock(),
                            manager
                    );
                    case "MONITOR" -> monitorGate.run(
                            ctx.key(),
                            ctx.dirs().backBlock(),
                            manager
                    );
                    case "HDD" -> hddGate.run(
                            ctx.key(),
                            manager
                    );
                    case "GPIO", "DATA_GPIO" -> gpioGate.run(
                            ctx.key(),
                            ctx.gateBlock(),
                            manager
                    );
                }
            });
        }
    }
}
