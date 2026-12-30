package pl.dawcou.astraRS.gates.types.computer.astraASM.runtime;

import com.google.gson.JsonArray;

import org.bukkit.block.Block;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.ComputerPacket;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.PacketManager;
import pl.dawcou.astraRS.gates.types.computer.astraASM.function.FunctionRegistry;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.InputType;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.VariableStore;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.context.ExecutionEnvironment;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.context.ExecutionState;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.context.PacketContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.context.ScriptCallStack;

import java.util.Optional;
import java.util.HashMap;
import java.util.Map;
import com.google.gson.JsonElement;
import pl.dawcou.astraRS.system.SchedulerManager;

public class ExecutionContext {

    private final VariableStore registers;

    private final ExecutionEnvironment environment;
    private final ExecutionState state;
    private final ScriptCallStack callStack;
    private final PacketContext packets;
    private final Map<String, JsonElement> receivedInputs = new HashMap<>();

    private final FunctionRegistry functionRegistry;

    public ExecutionContext(
            AstraRS plugin,
            VariableStore registers,
            Block left,
            Block right,
            Block front,
            String deviceId,
            PacketManager packetManager
    ) {
        this.registers = registers;

        this.environment = new ExecutionEnvironment(
                plugin,
                left,
                right,
                front
        );

        this.state = new ExecutionState();
        this.callStack = new ScriptCallStack();

        this.functionRegistry = new FunctionRegistry();

        this.packets = new PacketContext(
                deviceId,
                packetManager
        );
    }

    // --------------------------------------------------
    // ENVIRONMENT
    // --------------------------------------------------

    public AstraRS getPlugin() {
        return environment.getPlugin();
    }

    public Block getInput(InputType input) {
        return environment.getInput(input);
    }

    // --------------------------------------------------
    // VARIABLES
    // --------------------------------------------------

    public VariableStore getRegisters() {
        return registers;
    }

    // --------------------------------------------------
    // REGEX
    // --------------------------------------------------

    public java.util.List<String> getLastRegexGroups() {
        return state.getLastRegexGroups();
    }

    public void setLastRegexGroups(java.util.List<String> groups) {
        state.setLastRegexGroups(groups);
    }

    // --------------------------------------------------
    // CALL STACK
    // --------------------------------------------------

    public void pushFrame(CallFrame frame) {
        callStack.push(frame);
    }

    public CallFrame peekFrame() {
        return callStack.peek();
    }

    public CallFrame popFrame() {
        return callStack.pop();
    }

    public boolean hasFrames() {
        return !callStack.isEmpty();
    }

    public int getScriptCallDepth() {
        return callStack.size();
    }

    public FunctionRegistry getFunctionRegistry() { return functionRegistry; }

    // --------------------------------------------------
    // PACKETS
    // --------------------------------------------------

    public String getPendingRequestId() {
        return packets.getPendingRequestId();
    }

    public PacketManager.SendResult sendPacket(
            String recipient,
            String operation,
            JsonArray arguments
    ) {
        return packets.sendPacket(recipient, operation, arguments);
    }

    public Optional<ComputerPacket> receiveReply() {
        return packets.receiveReply();
    }

    public void setPendingRequestId(String requestId) {
        packets.setPendingRequestId(requestId);
    }

    public void cancelPendingWait() {
        packets.cancelPendingWait();
        state.cancelPendingDelayTask();
    }

    public void storeInput(String device, JsonElement value) {
        if (value == null || value.isJsonNull()) receivedInputs.remove(device);
        else receivedInputs.put(device, value.deepCopy());
    }

    public JsonElement takeInput(String device) {
        return receivedInputs.remove(device);
    }

    // --------------------------------------------------
    // EXECUTION STATE
    // --------------------------------------------------

    public boolean isWaitingForReply() {
        return state.isWaitingForReply();
    }

    public void setWaitingForReply(boolean waiting) {
        state.setWaitingForReply(waiting);
    }

    public String getExecutionError() {
        return state.getExecutionError();
    }

    public boolean hasExecutionError() {
        return state.hasExecutionError();
    }

    public void setExecutionError(String error) {
        state.setExecutionError(error);
    }

    // --------------------------------------------------
    // SCHEDULER
    // --------------------------------------------------

    public void setPendingDelayTask(SchedulerManager.Task task) {
        state.setPendingDelayTask(task);
    }

    public void clearPendingDelayTask() {
        state.clearPendingDelayTask();
    }
}
