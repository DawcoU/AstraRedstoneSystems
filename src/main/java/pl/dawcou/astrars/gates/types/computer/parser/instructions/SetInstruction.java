package pl.dawcou.astrars.gates.types.computer.parser.instructions;

import com.google.gson.JsonElement;
import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.ExecutionContext;
import pl.dawcou.astrars.gates.types.computer.parser.Variable;

public class SetInstruction implements AssemblyInstruction {
    private final JsonElement value;
    private final Variable source;
    private final Variable target;

    public SetInstruction(JsonElement value, Variable target) {
        this.value = value.deepCopy();
        this.source = null;
        this.target = target;
    }

    public SetInstruction(Variable source, Variable target) {
        this.value = null;
        this.source = source;
        this.target = target;
    }

    @Override
    public void execute(ExecutionContext context) {
        JsonElement result = source == null ? value.deepCopy() : context.getRegisters().get(source);
        context.getRegisters().set(target, result == null ? null : result.deepCopy());
    }
}
