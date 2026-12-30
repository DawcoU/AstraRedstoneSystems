package pl.dawcou.astraRS.gates.types.computer.components;

import org.bukkit.Location;
import pl.dawcou.astraRS.gates.data.GateRecords;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.types.computer.astraASM.device.DeviceRegistry;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.*;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.InstructionExecutor;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.VariableStore;

import java.util.*;

public class CPUGate {

    private final AstraRS plugin;

    private final Map<String, String> loadedProgramSignatures = new HashMap<>();

    private final Map<String, List<AssemblyInstruction>> executablePrograms = new HashMap<>();
    private final Map<String, ExecutionContext> executionContexts = new HashMap<>();
    private final Set<String> completedPrograms = new HashSet<>();
    private final Set<String> reloadRequests = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private final Map<String, String> debugStates = new HashMap<>();

    private final AssemblyParser parser = new AssemblyParser();
    private final InstructionExecutor executor = new InstructionExecutor();

    public CPUGate(AstraRS plugin) {
        this.plugin = plugin;
    }

    public void requestReload(String cpuKey) {
        reloadRequests.add(cpuKey);
    }

    public void removed(String cpuKey) {
        clearProgram(cpuKey);
        reloadRequests.remove(cpuKey);
        debugStates.remove(cpuKey);
    }

    // --------------------------------------------------
    // OBSŁUGA CPU
    // --------------------------------------------------

    public void run(
            String cpuKey,
            Block backBlock,
            Block leftBlock,
            Block rightBlock,
            Block frontBlock,
            GateDataManager manager
    ) {
        if (reloadRequests.remove(cpuKey)) {
            clearProgram(cpuKey);
        }
        JsonObject cpuObj = manager.getGate(cpuKey);

        if (cpuObj == null || !manager.has(cpuObj, "id")) {
            debugState(
                    cpuKey,
                    "MISSING_ID",
                    "§bCPU §cdevice ID missing §7at §e" + cpuKey
            );
            clearProgram(cpuKey);
            return;
        }

        String cpuId = manager.getString(cpuObj, "id", "");

        DeviceRegistry.DeviceLookup lookup =
                plugin.getDeviceRegistry().findById(cpuId);

        if (lookup.status() != DeviceRegistry.LookupStatus.FOUND
                || !cpuKey.equals(lookup.gateKey())) {
            debugState(
                    cpuKey,
                    "INVALID_ID",
                    "§bCPU §cdevice ID unavailable §7at §e" + cpuKey
            );
            clearProgram(cpuKey);
            return;
        }

        Location cpuLoc = GateRecords.location(cpuObj);
        if (cpuLoc == null || !cpuLoc.getChunk().isLoaded()) {
            clearProgram(cpuKey);
            return;
        }

        Block cpuBlock = cpuLoc.getBlock();

        String romKey = findRomKeyViaPin(cpuBlock, manager);
        JsonObject romObj = romKey == null ? null : manager.getGate(romKey);

        if (romObj == null || !"ROM".equals(GateRecords.type(romKey))) {
            debugState(
                    cpuKey,
                    "NO_ROM",
                    "§bCPU §cROM not found §7behind CPU at §e" + cpuKey
            );
            clearProgram(cpuKey);
            return;
        }

        List<String> instructions = readProgram(romObj, manager);

        if (instructions == null) {
            debugState(
                    cpuKey,
                    "INVALID_PROGRAM",
                    "§bCPU §cfailed to read ROM program §7at §e" + romKey
            );
            clearProgram(cpuKey);
            return;
        }

        JsonObject program = manager.getElement(romObj, "program").getAsJsonObject();
        String signature = cpuId + "|" + romKey + "|" + program;

        // Nie ładujemy ponownie tego samego programu co tick.
        if (signature.equals(loadedProgramSignatures.get(cpuKey))) {
            executeProgram(cpuKey);
            return;
        }

        if (plugin.isDebugEnabled()) {
            Bukkit.getConsoleSender().sendMessage(
                    AstraRS.DEBUG_PREFIX + "§bCPU §aROM program loaded §7at §e" + romKey +
                            " §7with §e" + instructions.size() + " §7lines"
            );
        }

        loadedProgramSignatures.put(cpuKey, signature);
        executablePrograms.remove(cpuKey);
        discardExecutionContext(cpuKey);
        completedPrograms.remove(cpuKey);

        debugStates.remove(cpuKey);

        // One register store belongs to this CPU's execution context; RUN SCRIPT frames reuse it.
        VariableStore variables = new VariableStore();

        startProgram(
                cpuKey,
                cpuId,
                instructions,
                variables,
                leftBlock,
                rightBlock,
                frontBlock
        );
    }

    private String findRomKeyViaPin(Block cpuBlock, GateDataManager manager) {
        JsonObject gates = manager.getGates();
        if (gates == null || plugin.getComputerGates() == null) return null;

        var powerNetwork = plugin.getComputerGates().getPowerNetwork();
        if (powerNetwork == null) return null;

        for (var entry : gates.entrySet()) {
            String candidateKey = entry.getKey();
            if (!"ROM".equals(GateRecords.type(candidateKey))) continue;

            JsonObject romObj = manager.getGate(candidateKey);
            if (romObj == null) continue;
            Location romLoc = GateRecords.location(romObj);
            if (romLoc == null || !romLoc.getWorld().equals(cpuBlock.getWorld()) || !romLoc.getChunk().isLoaded()) continue;

            if (powerNetwork.areConnectedViaPowerCables(cpuBlock, romLoc.getBlock(), manager)) {
                return candidateKey;
            }
        }

        return null;
    }

    public void resetForMotherboard(String cpuKey) {
        clearProgram(cpuKey);
        reloadRequests.remove(cpuKey);
        debugStates.remove(cpuKey);
    }

    private void clearProgram(String cpuKey) {
        loadedProgramSignatures.remove(cpuKey);

        executablePrograms.remove(cpuKey);
        discardExecutionContext(cpuKey);
        completedPrograms.remove(cpuKey);
    }

    private void discardExecutionContext(String cpuKey) {
        ExecutionContext context = executionContexts.remove(cpuKey);
        if (context != null) context.cancelPendingWait();
    }

    // --------------------------------------------------
    // ROZPOCZĘCIE PROGRAMU
    // --------------------------------------------------

    private void startProgram(
            String cpuKey,
            String cpuId,
            List<String> instructions,
            VariableStore variables,
            Block leftBlock,
            Block rightBlock,
            Block frontBlock
    ) {
        if (plugin.isDebugEnabled()) {
            Bukkit.getConsoleSender().sendMessage(
                    AstraRS.DEBUG_PREFIX + "§bCPU §7parsing AstraASM program at §e" + cpuKey
            );
        }
        AssemblyParser.ParseResult result = parser.parse(instructions);

        if (!result.isValid()) {
            for (ParseError error : result.errors()) {
                if (plugin.isDebugEnabled()) {
                    Bukkit.getConsoleSender().sendMessage(
                            AstraRS.DEBUG_PREFIX + "§bCPU §cparser error §7at line §e" + error.line() +
                                    " §8| §c" + error.message()
                    );
                }

                plugin.getLogger().warning(
                        "AstraASM error at line " + error.line() + ": "
                                + error.message()
                );
            }

            return;
        }

        if (plugin.isDebugEnabled()) {
            Bukkit.getConsoleSender().sendMessage(
                    AstraRS.DEBUG_PREFIX + "§bCPU §aAstraASM parsing successful §7at §e" + cpuKey +
                            " §8| §7instructions: §e" + result.instructions().size()
            );
        }

        ExecutionContext context = new ExecutionContext(
                plugin,
                variables,
                leftBlock,
                rightBlock,
                frontBlock,
                cpuId,
                plugin.getPacketManager()
        );

        if (plugin.isDebugEnabled()) {
            Bukkit.getConsoleSender().sendMessage(
                    AstraRS.DEBUG_PREFIX + "§bCPU §aexecuting AstraASM program §7at §e" + cpuKey
            );
        }

        executablePrograms.put(cpuKey, result.instructions());
        executionContexts.put(cpuKey, context);
        completedPrograms.remove(cpuKey);
        context.getFunctionRegistry().registerScript("__MAIN__", result.functions());

        executeProgram(cpuKey);
    }

    // --------------------------------------------------
    // ODCZYT PROGRAMU
    // --------------------------------------------------

    private List<String> readProgram(JsonObject romObj, GateDataManager manager) {
        JsonElement programElement = manager.getElement(romObj, "program");
        if (programElement == null || !programElement.isJsonObject()) {
            return null;
        }

        JsonObject program = programElement.getAsJsonObject();

        JsonElement codeElement = manager.getElement(program, "code");
        if (codeElement == null || !codeElement.isJsonArray()) {
            return null;
        }

        JsonArray code = codeElement.getAsJsonArray();
        List<String> instructions = new ArrayList<>();

        for (JsonElement line : code) {
            if (!line.isJsonPrimitive() || !line.getAsJsonPrimitive().isString()) {
                return null;
            }

            instructions.add(line.getAsString());
        }

        return instructions;
    }

    private void executeProgram(String cpuKey) {
        if (completedPrograms.contains(cpuKey)) return;

        List<AssemblyInstruction> instructions = executablePrograms.get(cpuKey);
        ExecutionContext context = executionContexts.get(cpuKey);

        if (instructions == null || context == null) return;

        boolean completed = executor.execute(instructions, context);

        if (!completed) return;

        completedPrograms.add(cpuKey);

        if (context.hasExecutionError()) {
            plugin.getLogger().warning(
                    "AstraASM execution error at " + cpuKey + ": "
                            + context.getExecutionError()
            );
            return;
        }

        if (plugin.isDebugEnabled()) {
            Bukkit.getConsoleSender().sendMessage(
                    AstraRS.DEBUG_PREFIX + "§bCPU §aAstraASM execution completed §7at §e" + cpuKey +
                            " §8| §7instructions: §e" + instructions.size()
            );
        }
    }

    private void debugState(String cpuKey, String state, String message) {
        if (!plugin.isDebugEnabled()) return;
        if (state.equals(debugStates.get(cpuKey))) return;

        debugStates.put(cpuKey, state);

        Bukkit.getConsoleSender().sendMessage(
                AstraRS.DEBUG_PREFIX + message
        );
    }
}
