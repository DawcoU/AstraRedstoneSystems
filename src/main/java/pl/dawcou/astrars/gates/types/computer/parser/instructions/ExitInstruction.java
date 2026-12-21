package pl.dawcou.astrars.gates.types.computer.parser.instructions;

import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.ExecutionContext;

public class ExitInstruction implements AssemblyInstruction {
    @Override
    public void execute(ExecutionContext context) {
        context.popFrame();
    }
}
