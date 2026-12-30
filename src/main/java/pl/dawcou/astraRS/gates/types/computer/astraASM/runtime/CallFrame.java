package pl.dawcou.astraRS.gates.types.computer.astraASM.runtime;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class CallFrame {

    private final List<AssemblyInstruction> instructions;
    private int pc;
    private final Map<Integer, Integer> loopCounters = new HashMap<>();

    private final String scriptName;
    private final Map<String, AstraValue> locals;
    private final Variable returnTarget;
    private final boolean functionFrame;
    private boolean returnedValue;
    private AstraValue returnValue;

    public CallFrame(List<AssemblyInstruction> instructions) {
        this(instructions, "__MAIN__", Map.of(), null, false);
    }

    public CallFrame(List<AssemblyInstruction> instructions, String scriptName) {
        this(instructions, scriptName, Map.of(), null, false);
    }

    public CallFrame(
            List<AssemblyInstruction> instructions,
            String scriptName,
            Map<String, AstraValue> locals,
            Variable returnTarget,
            boolean functionFrame
    ) {
        this.instructions = instructions;
        this.scriptName = scriptName;
        this.locals = new HashMap<>(locals);
        this.returnTarget = returnTarget;
        this.functionFrame = functionFrame;
        this.pc = 0;
    }

    public String getScriptName() { return scriptName; }
    public boolean isFunctionFrame() { return functionFrame; }
    public Variable getReturnTarget() { return returnTarget; }
    public boolean hasLocal(String name) { return locals.containsKey(name); }
    public AstraValue getLocal(String name) { return locals.get(name); }
    public boolean hasReturnedValue() { return returnedValue; }
    public AstraValue getReturnValue() { return returnValue; }
    public AstraValue getLocalIgnoreCase(String name) {
        if (name == null) return null;
        AstraValue direct = locals.get(name);
        if (direct != null) return direct;
        for (Map.Entry<String, AstraValue> entry : locals.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(name)) {
                return entry.getValue();
            }
        }
        return null;
    }

    public void setReturnedValue(AstraValue value) {
        this.returnedValue = true;
        this.returnValue = value;
    }

    public List<AssemblyInstruction> getInstructions() {
        return instructions;
    }

    public int getPc() {
        return pc;
    }

    public void setPc(int pc) {
        this.pc = pc;
    }

    public void incrementPc() {
        this.pc++;
    }

    public int getLoopCounter(int instruction, int initialValue) {
        return loopCounters.computeIfAbsent(instruction, ignored -> initialValue);
    }

    public void setLoopCounter(int instruction, int value) {
        loopCounters.put(instruction, value);
    }

    public void clearLoopCounter(int instruction) {
        loopCounters.remove(instruction);
    }
}
