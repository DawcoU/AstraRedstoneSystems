package pl.dawcou.astraRS.gates.types.computer.astraASM.function;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class FunctionRegistry {

    private final Map<String, Map<String, FunctionDefinition>> byScript = new HashMap<>();

    public void registerScript(String scriptName, List<FunctionDefinition> functions) {
        String key = normalizeScript(scriptName);
        Map<String, FunctionDefinition> scriptMap = new HashMap<>();
        for (FunctionDefinition fn : functions) {
            scriptMap.put(fn.normalizedName(), fn);
        }
        byScript.put(key, scriptMap);
    }

    public ResolveResult resolve(String callerScript, String functionName) {
        String target = functionName.toLowerCase(Locale.ROOT);
        String callerKey = normalizeScript(callerScript);

        Map<String, FunctionDefinition> localMap = byScript.get(callerKey);
        FunctionDefinition localMatch = localMap == null ? null : localMap.get(target);
        if (localMatch != null) {
            return ResolveResult.ok(localMatch);
        }

        List<FunctionDefinition> publicMatches = new ArrayList<>();
        for (Map.Entry<String, Map<String, FunctionDefinition>> entry : byScript.entrySet()) {
            if (entry.getKey().equals(callerKey)) {
                continue;
            }
            FunctionDefinition found = entry.getValue().get(target);
            if (found != null && found.visibility() == FunctionDefinition.Visibility.PUBLIC) {
                publicMatches.add(found);
            }
        }

        if (publicMatches.size() > 1) {
            return ResolveResult.error(
                    "Ambiguous function '" + functionName + "': duplicate PUBLIC definitions across scripts."
            );
        }

        if (publicMatches.size() == 1) {
            return ResolveResult.ok(publicMatches.get(0));
        }

        return ResolveResult.error("Unknown function '" + functionName + "'.");
    }

    private static String normalizeScript(String scriptName) {
        return scriptName == null ? "__MAIN__" : scriptName.toLowerCase(Locale.ROOT);
    }

    public record ResolveResult(FunctionDefinition definition, String error) {
        public static ResolveResult ok(FunctionDefinition def) {
            return new ResolveResult(def, null);
        }

        public static ResolveResult error(String error) {
            return new ResolveResult(null, error);
        }

        public boolean isOk() {
            return error == null && definition != null;
        }
    }
}