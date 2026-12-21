package pl.dawcou.astrars.gates.types.computer.parser;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

public class CallFrame {

    private final List<AssemblyInstruction> instructions;
    private int pc;
    private final Map<Integer, Integer> loopCounters = new HashMap<>();

    public CallFrame(List<AssemblyInstruction> instructions) {
        this.instructions = instructions;
        this.pc = 0;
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
