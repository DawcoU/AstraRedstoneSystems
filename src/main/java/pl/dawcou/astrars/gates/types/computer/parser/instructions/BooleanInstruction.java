package pl.dawcou.astrars.gates.types.computer.parser.instructions;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.ExecutionContext;
import pl.dawcou.astrars.gates.types.computer.parser.Variable;
import java.util.List;

public class BooleanInstruction implements AssemblyInstruction {
    public enum Operation { AND, OR, XOR, NAND, NOR, XNOR, NOT }

    private final Operation operation;
    private final List<Variable> inputs;
    private final Variable target;

    public BooleanInstruction(Operation operation, List<Variable> inputs, Variable target) {
        this.operation = operation;
        this.inputs = List.copyOf(inputs);
        this.target = target;
    }

    @Override
    public void execute(ExecutionContext context) {
        boolean[] values = new boolean[inputs.size()];
        for (int i = 0; i < inputs.size(); i++) {
            JsonElement value = context.getRegisters().get(inputs.get(i));
            if (value == null || !value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
                context.setExecutionError("AstraASM " + operation + " expects boolean values in its input registers.");
                return;
            }
            values[i] = value.getAsBoolean();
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
        context.getRegisters().set(target, new JsonPrimitive(result));
    }
}
