package pl.dawcou.astrars.gates.types.computer.parser.parsing;

import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.ParseError;
import pl.dawcou.astrars.gates.types.computer.parser.Variable;
import pl.dawcou.astrars.gates.types.computer.parser.instructions.MathInstruction;

import java.util.ArrayList;
import java.util.List;

public class MathParser {

    public void parse(
            String rawLine,
            int line,
            List<AssemblyInstruction> instructions,
            List<ParseError> errors
    ) {
        String[] destinationParts = rawLine.trim().split("(?i)\\s+TO\\s+", 2);
        if (destinationParts.length != 2) {
            errors.add(new ParseError(line, "Expected a destination register using TO <R1-R16>."));
            return;
        }
        Variable destination = Variable.fromString(destinationParts[1].trim());
        if (destination == null) {
            errors.add(new ParseError(line, "Invalid destination register."));
            return;
        }
        String trimmed = destinationParts[0].trim();
        int firstSpace = trimmed.indexOf(' ');
        if (firstSpace == -1) {
            errors.add(new ParseError(
                    line,
                    "Invalid math syntax. Expected: <OP> <VAR1, VAR2>."
            ));
            return;
        }

        String opToken = trimmed.substring(0, firstSpace).trim();
        MathInstruction.Operation operation = MathInstruction.Operation.fromString(opToken);
        if (operation == null) {
            errors.add(new ParseError(
                    line,
                    "Unknown math operation '" + opToken + "'."
            ));
            return;
        }

        String argsPart = trimmed.substring(firstSpace + 1).trim();
        if (argsPart.isEmpty()) {
            errors.add(new ParseError(
                    line,
                    "Missing operands for operation '" + operation.name() + "'."
            ));
            return;
        }

        String[] rawVars = argsPart.split(",");
        List<String> variables = new ArrayList<>();

        for (String rawVar : rawVars) {
            String varName = rawVar.trim();
            if (varName.isEmpty()) {
                errors.add(new ParseError(
                        line,
                        "Empty variable name in math operands."
                ));
                return;
            }
            if (Variable.fromString(varName) == null) {
                try {
                    if (!Double.isFinite(Double.parseDouble(varName))) throw new NumberFormatException();
                } catch (NumberFormatException exception) {
                    errors.add(new ParseError(
                            line,
                            "Invalid operand '" + varName + "'. Expected a register or number."
                    ));
                    return;
                }
            }
            variables.add(varName);
        }

        int expectedOperands = switch (operation) {
            case SQRT, ABS -> 1;
            case AVG -> -1;
            default -> 2;
        };

        if (expectedOperands != -1 && variables.size() != expectedOperands) {
            errors.add(new ParseError(
                    line,
                    "Operation '" + operation.name() + "' requires " + expectedOperands
                            + " variable(s), got " + variables.size() + "."
            ));
            return;
        }

        instructions.add(new MathInstruction(operation, variables, destination));
    }
}
