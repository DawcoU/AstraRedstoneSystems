package pl.dawcou.astrars.gates.types.computer.packet;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;

import pl.dawcou.astrars.gates.types.computer.device.DeviceRegistry;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

public class PacketManager {

    private final DeviceRegistry deviceRegistry;

    private final ConcurrentHashMap<String, ConcurrentLinkedQueue<ComputerPacket>> queues =
            new ConcurrentHashMap<>();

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

        String requestId = UUID.randomUUID().toString();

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

    public void clearAll() {
        queues.clear();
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
}
