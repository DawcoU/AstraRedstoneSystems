package pl.dawcou.astraRS.gates.types.computer.astraASM.packet;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import pl.dawcou.astraRS.gates.types.computer.astraASM.device.DeviceRegistry;

import java.util.Optional;
import java.util.UUID;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class PacketManager {

    private final DeviceRegistry deviceRegistry;

    private final ConcurrentHashMap<String, ConcurrentLinkedQueue<ComputerPacket>> queues =
            new ConcurrentHashMap<>();
    private final Set<String> pendingWaits = ConcurrentHashMap.newKeySet();

    public PacketManager(DeviceRegistry deviceRegistry) {
        this.deviceRegistry = deviceRegistry;
    }

    public SendResult sendRequest(
            String sender,
            String recipient,
            String operation,
            JsonArray arguments
    ) {
        DeviceRegistry.DeviceLookup lookup = deviceRegistry.findById(recipient);

        if (lookup.status() == DeviceRegistry.LookupStatus.NOT_FOUND) {
            return new SendResult(SendStatus.RECIPIENT_NOT_FOUND, null);
        }

        if (lookup.status() == DeviceRegistry.LookupStatus.CONFLICT) {
            return new SendResult(SendStatus.RECIPIENT_CONFLICT, null);
        }

        if (lookup.gate() != null && deviceRegistry.hasPowerField(lookup.gateKey())
                && deviceRegistry.getPower(lookup.gateKey()) <= 0L
                && !"KEYBOARD".equals(pl.dawcou.astraRS.gates.data.GateRecords.type(lookup.gateKey()))) {
            return new SendResult(SendStatus.RECIPIENT_NOT_FOUND, null);
        }

        String requestId = UUID.randomUUID().toString();
        if ("WAIT".equals(operation)) pendingWaits.add(requestId);

        ComputerPacket packet = ComputerPacket.request(
                requestId,
                sender,
                recipient,
                operation,
                arguments
        );

        enqueue(recipient, packet);

        return new SendResult(SendStatus.SENT, requestId);
    }

    public SendResult sendReply(
            String sender,
            String recipient,
            String requestId,
            JsonElement result
    ) {
        DeviceRegistry.DeviceLookup lookup = deviceRegistry.findById(recipient);

        if (lookup.status() == DeviceRegistry.LookupStatus.NOT_FOUND) {
            return new SendResult(SendStatus.RECIPIENT_NOT_FOUND, null);
        }

        if (lookup.status() == DeviceRegistry.LookupStatus.CONFLICT) {
            return new SendResult(SendStatus.RECIPIENT_CONFLICT, null);
        }

        ComputerPacket packet = ComputerPacket.reply(
                requestId,
                sender,
                recipient,
                result
        );

        enqueue(recipient, packet);

        return new SendResult(SendStatus.SENT, requestId);
    }

    public Optional<ComputerPacket> receiveReply(String deviceId, String requestId) {
        ConcurrentLinkedQueue<ComputerPacket> queue = queues.get(deviceId);

        if (queue == null) return Optional.empty();

        for (ComputerPacket packet : queue) {
            if (packet.getType() != ComputerPacket.PacketType.REPLY) continue;
            if (!requestId.equals(packet.getRequestId())) continue;

            if (queue.remove(packet)) {
                pendingWaits.remove(requestId);
                return Optional.of(packet);
            }
        }

        return Optional.empty();
    }

    public Optional<ComputerPacket> receive(String deviceId) {
        ConcurrentLinkedQueue<ComputerPacket> queue = queues.get(deviceId);

        if (queue == null) {
            return Optional.empty();
        }

        return Optional.ofNullable(queue.poll());
    }

    public void clear(String deviceId) {
        queues.remove(deviceId);
    }

    public boolean isWaitPending(String requestId) {
        return requestId != null && pendingWaits.contains(requestId);
    }

    public void cancelWait(String requestId) {
        if (requestId == null) return;
        pendingWaits.remove(requestId);
        for (var queue : queues.values()) {
            queue.removeIf(packet -> requestId.equals(packet.getRequestId()));
        }
    }

    public void clearAll() {
        queues.clear();
        pendingWaits.clear();
    }

    private void enqueue(String recipient, ComputerPacket packet) {
        queues.computeIfAbsent(
                recipient,
                key -> new ConcurrentLinkedQueue<>()
        ).add(packet);
    }

    public enum SendStatus {
        SENT,
        RECIPIENT_NOT_FOUND,
        RECIPIENT_CONFLICT
    }

    public record SendResult(
            SendStatus status,
            String requestId
    ) {}

    public void clearDeviceTraffic(String deviceId) {
        if (deviceId == null || deviceId.isBlank()) return;

        ConcurrentLinkedQueue<ComputerPacket> removedQueue = queues.remove(deviceId);

        if (removedQueue != null) {
            for (ComputerPacket packet : removedQueue) {
                if (packet.getRequestId() != null) {
                    pendingWaits.remove(packet.getRequestId());
                }
            }
        }

        for (ConcurrentLinkedQueue<ComputerPacket> queue : queues.values()) {
            for (ComputerPacket packet : queue) {
                if (!deviceId.equalsIgnoreCase(packet.getSender())
                        && !deviceId.equalsIgnoreCase(packet.getRecipient())) {
                    continue;
                }

                if (packet.getRequestId() != null) {
                    pendingWaits.remove(packet.getRequestId());
                }

                queue.remove(packet);
            }
        }
    }
}
