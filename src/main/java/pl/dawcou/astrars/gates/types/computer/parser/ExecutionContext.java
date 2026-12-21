package pl.dawcou.astrars.gates.types.computer.parser;

import com.google.gson.JsonArray;

import org.bukkit.block.Block;

import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.gates.types.computer.packet.ComputerPacket;
import pl.dawcou.astrars.gates.types.computer.packet.PacketManager;
import pl.dawcou.astrars.gates.types.computer.parser.context.ExecutionEnvironment;
import pl.dawcou.astrars.gates.types.computer.parser.context.ExecutionState;
import pl.dawcou.astrars.gates.types.computer.parser.context.PacketContext;
import pl.dawcou.astrars.gates.types.computer.parser.context.ScriptCallStack;

import java.util.Optional;

public class ExecutionContext {

    private final VariableStore registers;

    private final ExecutionEnvironment environment;
    private final ExecutionState state;
    private final ScriptCallStack callStack;
    private final PacketContext packets;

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
}
