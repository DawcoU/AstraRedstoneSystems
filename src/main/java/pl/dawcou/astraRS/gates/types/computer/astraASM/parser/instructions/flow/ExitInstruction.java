package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.flow;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.CallFrame;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.InstructionExecutor;

public class ExitInstruction implements AssemblyInstruction {
    @Override
    public void execute(ExecutionContext context) {
        CallFrame popped = context.popFrame();
        InstructionExecutor.applyFunctionReturn(context, popped);
    }
}
