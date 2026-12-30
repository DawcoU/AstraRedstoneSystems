package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.data;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import java.util.List;

public class BooleanInstruction implements AssemblyInstruction {
    public enum Operation { AND, OR, XOR, NAND, NOR, XNOR, NOT }

    // ----- Pola -----

    private final Operation operation;
    private final List<Variable> inputs;
    private final Variable target;

    public BooleanInstruction(Operation operation, List<Variable> inputs, Variable target) {
        this.operation = operation;
        this.inputs = List.copyOf(inputs);
        this.target = target;
    }

    // ----- Wykonanie -----

    @Override
    public void execute(ExecutionContext context) {
        boolean[] values = new boolean[inputs.size()];
        for (int i = 0; i < inputs.size(); i++) {
            AstraValue value = context.getRegisters().get(inputs.get(i));
            Boolean bool = value == null ? null : value.asBooleanOrNull();
            if (bool == null) {
                context.setExecutionError("AstraASM " + operation + " expects boolean or byte values in its input registers.");
                return;
            }
            values[i] = bool;
        }

        boolean result = switch (operation) {
            case AND -> values[0] && values[1];
            case OR -> values[0] || values[1];
            case XOR -> values[0] ^ values[1];
            case NAND -> !(values[0] && values[1]);
            case NOR -> !(values[0] || values[1]);
            case XNOR -> values[0] == values[1];
            case NOT -> !values[0];
        };
        context.getRegisters().set(target, new AstraValue.BoolValue(result));
    }
}