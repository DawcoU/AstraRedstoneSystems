package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.device;

import com.google.gson.JsonArray;
import pl.dawcou.astraRS.gates.data.GateRecords;
import pl.dawcou.astraRS.gates.types.computer.astraASM.device.DeviceRegistry;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.PacketManager;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;

public record WaitDeviceInstruction(String device) implements AssemblyInstruction {
    @Override
    public void execute(ExecutionContext context) {
        var lookup = context.getPlugin().getDeviceRegistry().findById(device);
        boolean available = lookup.status() == DeviceRegistry.LookupStatus.FOUND
                && "KEYBOARD".equals(GateRecords.type(lookup.gateKey()));
        String pending = context.getPendingRequestId();
        if (!available) {
            context.cancelPendingWait();
            context.storeInput(device, null);
            return;
        }
        if (pending == null) {
            context.storeInput(device, null);
            var result = context.sendPacket(device, "WAIT", new JsonArray());
            if (result.status() != PacketManager.SendStatus.SENT) return;
            context.setPendingRequestId(result.requestId());
            context.setWaitingForReply(true);
            return;
        }
        var reply = context.receiveReply();
        if (reply.isEmpty()) {
            context.setWaitingForReply(true);
            return;
        }
        context.storeInput(device, reply.get().getResult());
        context.setPendingRequestId(null);
    }
}
