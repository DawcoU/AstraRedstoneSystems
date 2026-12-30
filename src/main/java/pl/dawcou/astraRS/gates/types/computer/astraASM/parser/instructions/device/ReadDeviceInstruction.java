package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.device;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

public record ReadDeviceInstruction(String device, Variable target) implements AssemblyInstruction {

    // ----- Wykonanie -----

    @Override
    public void execute(ExecutionContext context) {
        var value = context.takeInput(device);
        if (value != null && !value.isJsonNull()) {
            context.getRegisters().set(target, AstraValue.fromJson(value));
        }
    }
}