package pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.context;

import com.google.gson.JsonArray;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.ComputerPacket;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.PacketManager;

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

    public void cancelPendingWait() {
        packetManager.cancelWait(pendingRequestId);
        pendingRequestId = null;
    }
}
