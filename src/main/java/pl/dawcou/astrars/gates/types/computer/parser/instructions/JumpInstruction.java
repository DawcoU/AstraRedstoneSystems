package pl.dawcou.astrars.gates.types.computer.parser.instructions;

import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.ExecutionContext;
import java.util.Objects;

public class JumpInstruction implements AssemblyInstruction {
    private int target;
    private final int loopToClear;

    public JumpInstruction() { this(-1, -1); }
    public JumpInstruction(int target) { this(target, -1); }
    public JumpInstruction(int target, int loopToClear) { this.target = target; this.loopToClear = loopToClear; }
    public void setTarget(int target) { this.target = target; }

    @Override
    public void execute(ExecutionContext context) {
        var frame = Objects.requireNonNull(context.peekFrame(), "Jump executed without an active call frame");
        if (loopToClear >= 0) frame.clearLoopCounter(loopToClear);
        frame.setPc(target);
    }
}
