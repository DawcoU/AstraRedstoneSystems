package pl.dawcou.astrars.gates.types.computer.parser.instructions;

import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.CallFrame;
import pl.dawcou.astrars.gates.types.computer.parser.Condition;
import pl.dawcou.astrars.gates.types.computer.parser.ExecutionContext;
import java.util.Objects;

public class LoopStartInstruction implements AssemblyInstruction {
    private final boolean whileLoop;
    private final int count;
    private final Condition condition;
    private int exitTarget = -1;

    public LoopStartInstruction(Condition condition) {
        this.whileLoop = true;
        this.condition = Objects.requireNonNull(condition, "WHILE loop condition");
        this.count = 0;
    }

    public LoopStartInstruction(int count) {
        this.whileLoop = false;
        this.count = count;
        this.condition = null;
    }

    public void setExitTarget(int target) { exitTarget = target; }

    @Override
    public void execute(ExecutionContext context) {
        CallFrame frame = Objects.requireNonNull(context.peekFrame(), "Loop instruction executed without an active call frame");
        if (whileLoop) {
            Condition whileCondition = Objects.requireNonNull(condition, "WHILE loop condition");
            if (!whileCondition.evaluate(context)) frame.setPc(exitTarget);
            return;
        }
        int pc = frame.getPc();
        int remaining = frame.getLoopCounter(pc, count);
        if (remaining <= 0) {
            frame.clearLoopCounter(pc);
            frame.setPc(exitTarget);
        } else {
            frame.setLoopCounter(pc, remaining - 1);
        }
    }
}
