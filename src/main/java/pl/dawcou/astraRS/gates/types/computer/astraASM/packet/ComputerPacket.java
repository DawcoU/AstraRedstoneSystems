package pl.dawcou.astraRS.gates.types.computer.astraASM.packet;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;

public final class ComputerPacket {

    private final PacketType type;
    private final String requestId;
    private final String sender;
    private final String recipient;
    private final String operation;
    private final JsonArray arguments;
    private final JsonElement result;

    private ComputerPacket(
            PacketType type,
            String requestId,
            String sender,
            String recipient,
            String operation,
            JsonArray arguments,
            JsonElement result
    ) {
        this.type = type;
        this.requestId = requestId;
        this.sender = sender;
        this.recipient = recipient;
        this.operation = operation;
        this.arguments = arguments.deepCopy();
        this.result = result.deepCopy();
    }

    public static ComputerPacket request(
            String requestId,
            String sender,
            String recipient,
            String operation,
            JsonArray arguments
    ) {
        return new ComputerPacket(
                PacketType.REQUEST,
                requestId,
                sender,
                recipient,
                operation,
                arguments,
                JsonNull.INSTANCE
        );
    }

    public static ComputerPacket reply(
            String requestId,
            String sender,
            String recipient,
            JsonElement result
    ) {
        return new ComputerPacket(
                PacketType.REPLY,
                requestId,
                sender,
                recipient,
                null,
                new JsonArray(),
                result == null ? JsonNull.INSTANCE : result
        );
    }

    public PacketType getType() {
        return type;
    }

    public String getRequestId() {
        return requestId;
    }

    public String getSender() {
        return sender;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getOperation() {
        return operation;
    }

    public JsonArray getArguments() {
        return arguments.deepCopy();
    }

    public JsonElement getResult() {
        return result.deepCopy();
    }

    public enum PacketType {
        REQUEST,
        REPLY
    }
}