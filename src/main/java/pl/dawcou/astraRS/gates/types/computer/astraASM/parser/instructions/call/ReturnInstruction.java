package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.call;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.InstructionExecutor;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.CallFrame;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

public class ReturnInstruction implements AssemblyInstruction {

    private final Variable registerSource;
    private final String localParamName;
    private final AstraValue literalValue;

    public ReturnInstruction(Variable registerSource, String localParamName, AstraValue literalValue) {
        this.registerSource = registerSource;
        this.localParamName = localParamName;
        this.literalValue = literalValue;
    }

    @Override
    public void execute(ExecutionContext context) {
        CallFrame frame = context.peekFrame();
        if (frame == null || !frame.isFunctionFrame()) {
            context.setExecutionError("RETURN can only be used inside a FUNC block.");
            return;
        }

        AstraValue value;
        if (localParamName != null) {
            value = frame.getLocal(localParamName);
        } else if (registerSource != null) {
            value = context.getRegisters().get(registerSource);
        } else {
            value = literalValue;
        }

        frame.setReturnedValue(value);
        CallFrame popped = context.popFrame();
        InstructionExecutor.applyFunctionReturn(context, popped);
    }
}