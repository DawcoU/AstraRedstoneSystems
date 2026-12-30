package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.text;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class RegexInstruction implements AssemblyInstruction {

    private static final int MAX_CACHE_SIZE = 256;
    private static final Map<String, Pattern> PATTERN_CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Pattern> eldest) {
            return size() > MAX_CACHE_SIZE;
        }
    };

    private final String patternSource;
    private final String sourceOperand;

    public RegexInstruction(String patternSource, String sourceOperand) {
        this.patternSource = patternSource;
        this.sourceOperand = sourceOperand;
    }

    @Override
    public void execute(ExecutionContext context) {
        String input = resolveString(sourceOperand, context);
        if (input == null) {
            context.setExecutionError("REGEX source '" + sourceOperand + "' is missing or null.");
            return;
        }

        Pattern pattern;
        try {
            pattern = getCompiledPattern(patternSource);
        } catch (PatternSyntaxException ex) {
            context.setExecutionError("Invalid REGEX pattern: " + ex.getDescription());
            return;
        }

        Matcher matcher = pattern.matcher(input);
        if (!matcher.find()) {
            context.setLastRegexGroups(List.of());
            context.setExecutionError("REGEX did not match input.");
            return;
        }

        List<String> groups = new ArrayList<>(matcher.groupCount() + 1);
        for (int i = 0; i <= matcher.groupCount(); i++) {
            String value = matcher.group(i);
            groups.add(value == null ? "" : value);
        }
        context.setLastRegexGroups(groups);
    }

    private Pattern getCompiledPattern(String regex) {
        synchronized (PATTERN_CACHE) {
            Pattern cached = PATTERN_CACHE.get(regex);
            if (cached != null) {
                return cached;
            }
            Pattern compiled = Pattern.compile(regex);
            PATTERN_CACHE.put(regex, compiled);
            return compiled;
        }
    }

    private String resolveString(String operand, ExecutionContext context) {
        Variable register = Variable.fromString(operand);
        if (register == null) {
            return operand;
        }
        AstraValue value = context.getRegisters().get(register);
        if (value == null || value.isNull()) {
            return null;
        }
        return value.asDisplayString();
    }
}