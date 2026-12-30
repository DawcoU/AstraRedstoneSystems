package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.data;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.data.BooleanInstruction;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BooleanParser {
    public void parse(String line, int lineNumber, List<AssemblyInstruction> instructions, List<ParseError> errors) {
        String normalized = line.toUpperCase(Locale.ROOT);
        int separator = normalized.lastIndexOf(" TO ");
        if (separator < 0) {
            errors.add(new ParseError(lineNumber, "Expected a destination register using TO <R1-R16>."));
            return;
        }

        Variable target = Variable.fromString(line.substring(separator + 4).trim());
        if (target == null) {
            errors.add(new ParseError(lineNumber, "Invalid destination register."));
            return;
        }

        String[] parts = line.substring(0, separator).trim().split("\\s+", 2);
        BooleanInstruction.Operation operation;
        try {
            operation = BooleanInstruction.Operation.valueOf(parts[0].toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            errors.add(new ParseError(lineNumber, "Unknown boolean operation."));
            return;
        }
        if (parts.length != 2) {
            errors.add(new ParseError(lineNumber, "Missing boolean input register(s)."));
            return;
        }

        String[] rawInputs = parts[1].split(",");
        int expected = operation == BooleanInstruction.Operation.NOT ? 1 : 2;
        if (rawInputs.length != expected) {
            errors.add(new ParseError(lineNumber, operation + " requires " + expected + " input register(s)."));
            return;
        }

        List<Variable> inputs = new ArrayList<>();
        for (String rawInput : rawInputs) {
            Variable input = Variable.fromString(rawInput);
            if (input == null) {
                errors.add(new ParseError(lineNumber, "Invalid input register '" + rawInput.trim() + "'."));
                return;
            }
            inputs.add(input);
        }
        instructions.add(new BooleanInstruction(operation, inputs, target));
    }
}
