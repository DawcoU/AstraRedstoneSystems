package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.device;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.ComputerPacket;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.PacketManager;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.text.PacketPayloadParser;
import java.util.Optional;

public class DeviceCommandInstruction implements AssemblyInstruction {
    private final String command;
    private final String recipient;
    private final Variable source;
    private final Variable replyTarget;
    private final boolean awaitReply;
    private final JsonElement literal;

    public DeviceCommandInstruction(String command, String recipient, Variable source, Variable replyTarget, boolean awaitReply) {
        this(command, recipient, source, replyTarget, awaitReply, null);
    }

    public DeviceCommandInstruction(String command, String recipient, Variable source, Variable replyTarget, boolean awaitReply, JsonElement literal) {
        this.command = command;
        this.recipient = recipient;
        this.source = source;
        this.replyTarget = replyTarget;
        this.awaitReply = awaitReply;
        this.literal = literal == null ? null : literal.deepCopy();
    }

    @Override
    public void execute(ExecutionContext context) {
        if (awaitReply && context.getPendingRequestId() != null) {
            Optional<ComputerPacket> reply = context.receiveReply();
            if (reply.isEmpty()) {
                context.setWaitingForReply(true);
                return;
            }

            JsonElement value = reply.get().getResult();
            if (replyTarget != null && value != null && !value.isJsonNull()) {
                context.getRegisters().set(replyTarget, AstraValue.fromJson(value));
            }

            context.setPendingRequestId(null);
            return;
        }

        if (source != null) {
            AstraValue value = context.getRegisters().get(source);
            if (value == null || value.isNull()) {
                context.setExecutionError("Register '" + source + "' has no value to write.");
                return;
            }
        }

        try {
            JsonObject payload = PacketPayloadParser.parse(command, context.getRegisters(), context.peekFrame());
            JsonArray arguments = new JsonArray();
            arguments.add(payload.get("command"));
            if (literal != null) arguments.add(literal.deepCopy());
            for (JsonElement argument : payload.getAsJsonArray("arguments")) arguments.add(argument);
            PacketManager.SendResult result = context.sendPacket(recipient, "VALUE", arguments);
            if (result.status() != PacketManager.SendStatus.SENT) {
                context.setExecutionError("Device '" + recipient + "' is unavailable.");
                return;
            }
            if (awaitReply) {
                context.setPendingRequestId(result.requestId());
                context.setWaitingForReply(true);
            }
        } catch (IllegalArgumentException exception) {
            context.setExecutionError(exception.getMessage());
        }
    }
}
