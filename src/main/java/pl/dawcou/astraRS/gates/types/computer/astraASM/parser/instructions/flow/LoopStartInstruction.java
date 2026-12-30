package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.flow;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.CallFrame;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.Condition;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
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
