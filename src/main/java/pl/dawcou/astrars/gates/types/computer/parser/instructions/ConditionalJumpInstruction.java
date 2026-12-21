package pl.dawcou.astrars.gates.types.computer.parser.instructions;

import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.Condition;
import pl.dawcou.astrars.gates.types.computer.parser.ExecutionContext;
import java.util.Objects;

public class ConditionalJumpInstruction implements AssemblyInstruction {
    private final Condition condition;
    private int falseTarget = -1;

    public ConditionalJumpInstruction(Condition condition) {
        this.condition = Objects.requireNonNull(condition, "IF condition");
    }
    public void setFalseTarget(int target) { falseTarget = target; }

    @Override
    public void execute(ExecutionContext context) {
        var frame = Objects.requireNonNull(context.peekFrame(), "Conditional jump executed without an active call frame");
        if (!condition.evaluate(context)) frame.setPc(falseTarget);
    }
}
