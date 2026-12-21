package pl.dawcou.astrars.gates.types.computer.parser.instructions;

import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.ExecutionContext;
import pl.dawcou.astrars.gates.types.computer.parser.Variable;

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