package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.call;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.CallFrame;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.function.FunctionDefinition;
import pl.dawcou.astraRS.gates.types.computer.astraASM.function.FunctionRegistry;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CallFunctionInstruction implements AssemblyInstruction {

    private static final int MAX_CALL_DEPTH = 10;

    private final String functionName;
    private final List<String> rawArgs;
    private final Variable returnTarget;

    public CallFunctionInstruction(String functionName, List<String> rawArgs, Variable returnTarget) {
        this.functionName = functionName;
        this.rawArgs = rawArgs;
        this.returnTarget = returnTarget;
    }

    @Override
    public void execute(ExecutionContext context) {
        if (context.getScriptCallDepth() >= MAX_CALL_DEPTH) {
            context.setExecutionError("Max call depth exceeded (" + MAX_CALL_DEPTH + ").");
            return;
        }

        CallFrame caller = context.peekFrame();
        String callerScript = caller == null ? "__MAIN__" : caller.getScriptName();

        FunctionRegistry.ResolveResult resolved = context.getFunctionRegistry().resolve(callerScript, functionName);
        if (!resolved.isOk()) {
            context.setExecutionError(resolved.error());
            return;
        }

        FunctionDefinition fn = resolved.definition();
        if (rawArgs.size() != fn.parameters().size()) {
            context.setExecutionError("Function '" + fn.name() + "' expects " + fn.parameters().size() + " arguments.");
            return;
        }

        if (fn.hasReturn() && returnTarget == null) {
            context.setExecutionError("Function '" + fn.name() + "' returns a value; target register (TO R#) is required.");
            return;
        }

        Map<String, AstraValue> locals = new HashMap<>();
        for (int i = 0; i < fn.parameters().size(); i++) {
            AstraValue val = evaluateArg(rawArgs.get(i), context, caller);
            if (val == null || val.isNull()) {
                context.setExecutionError("Argument " + (i + 1) + " for '" + fn.name() + "' is empty.");
                return;
            }
            locals.put(fn.parameters().get(i), val);
        }

        CallFrame fnFrame = new CallFrame(fn.body(), fn.ownerScript(), locals, returnTarget, true);
        context.pushFrame(fnFrame);
    }

    private static AstraValue evaluateArg(String raw, ExecutionContext context, CallFrame caller) {
        if (caller != null) {
            AstraValue local = caller.getLocalIgnoreCase(raw);
            if (local != null) {
                return local;
            }
        }
        Variable reg = Variable.fromString(raw);
        if (reg != null) {
            return context.getRegisters().get(reg);
        }
        if (raw.matches("[01]{8}")) {
            return new AstraValue.BytesValue(new byte[] { (byte) Integer.parseInt(raw, 2) });
        }
        if (raw.length() >= 2 && raw.startsWith("\"") && raw.endsWith("\"")) {
            return new AstraValue.TextValue(raw.substring(1, raw.length() - 1));
        }
        try {
            JsonElement element = JsonParser.parseString(raw);
            if (element.isJsonPrimitive()) {
                return AstraValue.fromJson(element);
            }
        } catch (RuntimeException ignored) {}
        return new AstraValue.TextValue(raw);
    }
}