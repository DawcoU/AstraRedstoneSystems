package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.data;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

public class ClearInstruction implements AssemblyInstruction {

    private final Variable variable;

    public ClearInstruction(Variable variable) {
        this.variable = variable;
    }

    @Override
    public void execute(ExecutionContext context) {
        context.getRegisters().clear(variable);
    }
}