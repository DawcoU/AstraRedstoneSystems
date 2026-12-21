package pl.dawcou.astrars.gates.types.computer.parser;

import java.util.List;

public class InstructionExecutor {
    private static final int MAX_INSTRUCTIONS_PER_TICK = 1000;

    // --------------------------------------------------
    // Stack-based execution loop
    // --------------------------------------------------

    public boolean execute(
            List<AssemblyInstruction> instructions,
            ExecutionContext context
    ) {
        context.setWaitingForReply(false);

        if (!context.hasFrames()) {
            context.pushFrame(new CallFrame(instructions));
        }

        int executedThisTick = 0;
        while (context.hasFrames()) {
            if (executedThisTick >= MAX_INSTRUCTIONS_PER_TICK) return false;
            CallFrame frame = context.peekFrame();
            List<AssemblyInstruction> frameInstructions = frame.getInstructions();

            if (frame.getPc() >= frameInstructions.size()) {
                context.popFrame();
                continue;
            }

            AssemblyInstruction instruction = frameInstructions.get(frame.getPc());
            int depthBefore = context.getScriptCallDepth();
            int pcBefore = frame.getPc();

            instruction.execute(context);
            executedThisTick++;

            if (context.hasExecutionError()) {
                return true;
            }

            if (context.isWaitingForReply()) {
                return false;
            }

            int depthAfter = context.getScriptCallDepth();
            if (frame.getPc() == pcBefore && depthAfter == depthBefore) {
                frame.incrementPc();
            } else if (frame.getPc() == pcBefore && depthAfter > depthBefore) {
                // Advance the caller before executing the newly pushed script frame.
                frame.incrementPc();
            }
        }

        return true;
    }
}
