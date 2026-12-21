package pl.dawcou.astrars.gates.types.computer.parser.context;

import com.google.gson.JsonArray;
import pl.dawcou.astrars.gates.types.computer.packet.ComputerPacket;
import pl.dawcou.astrars.gates.types.computer.packet.PacketManager;

import java.util.Optional;

public class PacketContext {

    private final String deviceId;
    private final PacketManager packetManager;
    private String pendingRequestId;

    public PacketContext(
            String deviceId,
            PacketManager packetManager
    ) {
        this.deviceId = deviceId;
        this.packetManager = packetManager;
    }

    public String getPendingRequestId() {
        return pendingRequestId;
    }

    public PacketManager.SendResult sendPacket(
            String recipient,
            String operation,
            JsonArray arguments
    ) {
        return packetManager.sendRequest(
                deviceId,
                recipient,
                operation,
                arguments
        );
    }

    public Optional<ComputerPacket> receiveReply() {
        if (pendingRequestId == null) {
            return Optional.empty();
        }

        return packetManager.receiveReply(deviceId, pendingRequestId);
    }

    public void setPendingRequestId(String requestId) {
        this.pendingRequestId = requestId;
    }

    public void clearPendingRequestId() {
        this.pendingRequestId = null;
    }
}
