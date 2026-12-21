package pl.dawcou.astrars.gates.types.computer.parser.instructions;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import pl.dawcou.astrars.gates.types.computer.packet.ComputerPacket;
import pl.dawcou.astrars.gates.types.computer.packet.PacketManager;
import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.ExecutionContext;
import pl.dawcou.astrars.gates.types.computer.parser.Variable;
import pl.dawcou.astrars.gates.types.computer.parser.text.PacketPayloadParser;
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
            if (replyTarget != null) {
                context.getRegisters().set(replyTarget, value == null ? JsonNull.INSTANCE : value);
            }
            context.setPendingRequestId(null);
            return;
        }

        if (source != null) {
            JsonElement value = context.getRegisters().get(source);
            if (value == null || value.isJsonNull()) {
                context.setExecutionError("Register '" + source + "' has no value to write.");
                return;
            }
        }

        try {
            JsonObject payload = PacketPayloadParser.parse(command, context.getRegisters());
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
