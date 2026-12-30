package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.data;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

public class SetInstruction implements AssemblyInstruction {

    // ----- Pola -----

    private final AstraValue value;
    private final Variable source;
    private final Variable target;

    public SetInstruction(AstraValue value, Variable target) {
        this.value = value;
        this.source = null;
        this.target = target;
    }

    public SetInstruction(Variable source, Variable target) {
        this.value = null;
        this.source = source;
        this.target = target;
    }

    // ----- Wykonanie -----

    @Override
    public void execute(ExecutionContext context) {
        AstraValue result = source == null ? value : context.getRegisters().get(source);
        context.getRegisters().set(target, result);
    }
}