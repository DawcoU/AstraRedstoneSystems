package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.text;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ReplaceInstruction implements AssemblyInstruction {

    private static final int MAX_CACHE_SIZE = 256;
    private static final Map<String, Pattern> PATTERN_CACHE = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Pattern> eldest) {
            return size() > MAX_CACHE_SIZE;
        }
    };

    private final String patternSource;
    private final String replacement;
    private final String sourceOperand;
    private final Variable destination;
    private final boolean literal;

    public ReplaceInstruction(
            String patternSource,
            String replacement,
            String sourceOperand,
            Variable destination
    ) {
        this(patternSource, replacement, sourceOperand, destination, false);
    }

    public ReplaceInstruction(
            String patternSource,
            String replacement,
            String sourceOperand,
            Variable destination,
            boolean literal
    ) {
        this.patternSource = patternSource;
        this.replacement = replacement;
        this.sourceOperand = sourceOperand;
        this.destination = destination;
        this.literal = literal;
    }

    @Override
    public void execute(ExecutionContext context) {
        String input = resolveString(sourceOperand, context);
        if (input == null) {
            context.setExecutionError("REPLACE source '" + sourceOperand + "' is missing or null.");
            return;
        }

        String replaced;
        if (literal) {
            replaced = input.replace(patternSource, replacement);
        } else {
            try {
                Pattern pattern = getCompiledPattern(patternSource);
                Matcher matcher = pattern.matcher(input);
                replaced = matcher.replaceAll(replacement);
            } catch (IndexOutOfBoundsException | IllegalArgumentException ex) {
                replaced = input.replace(patternSource, replacement);
            }
        }

        context.getRegisters().set(destination, new AstraValue.TextValue(replaced));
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