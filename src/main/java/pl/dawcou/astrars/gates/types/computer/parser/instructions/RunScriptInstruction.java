package pl.dawcou.astrars.gates.types.computer.parser.instructions;

import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.CallFrame;
import pl.dawcou.astrars.gates.types.computer.parser.ExecutionContext;
import pl.dawcou.astrars.gates.types.computer.parser.ScriptLoader;

public class RunScriptInstruction implements AssemblyInstruction {

    private static final int MAX_CALL_DEPTH = 10;

    private final String scriptName;
    private ScriptLoader scriptLoader;

    public RunScriptInstruction(String scriptName) {
        this.scriptName = scriptName;
    }

    @Override
    public void execute(ExecutionContext context) {
        if (context.getScriptCallDepth() >= MAX_CALL_DEPTH) {
            context.setExecutionError("Max script call depth exceeded (" + MAX_CALL_DEPTH + ").");
            return;
        }

        if (scriptLoader == null) {
            scriptLoader = new ScriptLoader(context.getPlugin());
        }

        ScriptLoader.LoadResult result = scriptLoader.load(scriptName);
        if (!result.isSuccessful()) {
            context.setExecutionError(result.error());
            return;
        }

        context.pushFrame(new CallFrame(result.instructions()));
    }
}
