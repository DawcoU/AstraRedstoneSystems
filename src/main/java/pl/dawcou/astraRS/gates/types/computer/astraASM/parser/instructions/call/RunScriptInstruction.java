package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.call;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.CallFrame;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.script.ScriptLoader;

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

        context.getFunctionRegistry().registerScript(scriptName, result.functions());
        context.pushFrame(new CallFrame(result.instructions(), scriptName));
    }
}
