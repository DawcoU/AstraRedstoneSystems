package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.data;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.data.MathInstruction;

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
            errors.add(new ParseError(line, "Invalid math syntax. Expected: <OP> <OPERANDS> TO <REG>."));
            return;
        }

        String opToken = trimmed.substring(0, firstSpace).trim();
        MathInstruction.Operation firstOp = MathInstruction.Operation.fromString(opToken);
        if (firstOp == null) {
            errors.add(new ParseError(line, "Unknown math operation '" + opToken + "'."));
            return;
        }

        String rest = trimmed.substring(firstSpace + 1).trim();
        if (rest.isEmpty()) {
            errors.add(new ParseError(line, "Missing operands for operation '" + firstOp.name() + "'."));
            return;
        }

        List<MathInstruction.Step> steps = new ArrayList<>();

        if (firstOp == MathInstruction.Operation.AVG) {
            List<String> avgOperands = parseOperandList(rest, line, errors);
            if (avgOperands == null) return;
            steps.add(new MathInstruction.Step(firstOp, avgOperands));
            instructions.add(new MathInstruction(steps, destination));
            return;
        }

        List<String> rawSteps = splitChain(rest);
        for (int i = 0; i < rawSteps.size(); i++) {
            String segment = rawSteps.get(i).trim();
            MathInstruction.Operation op;
            String operandsPart;

            if (i == 0) {
                op = firstOp;
                operandsPart = segment;
            } else {
                int spaceIdx = segment.indexOf(' ');
                if (spaceIdx == -1) {
                    errors.add(new ParseError(line, "Missing operand for chained operation '" + segment + "'."));
                    return;
                }
                op = MathInstruction.Operation.fromString(segment.substring(0, spaceIdx).trim());
                if (op == null) {
                    errors.add(new ParseError(line, "Unknown chained math operation '" + segment + "'."));
                    return;
                }
                if (op == MathInstruction.Operation.AVG || op == MathInstruction.Operation.SQRT || op == MathInstruction.Operation.ABS) {
                    errors.add(new ParseError(line, "Operation '" + op.name() + "' cannot be used in a chain."));
                    return;
                }
                operandsPart = segment.substring(spaceIdx + 1).trim();
            }

            List<String> operands = parseOperandList(operandsPart, line, errors);
            if (operands == null) return;

            int expected = (i == 0)
                    ? switch (op) {
                case SQRT, ABS -> 1;
                default -> 2;
            }
                    : 1;

            if (operands.size() != expected) {
                errors.add(new ParseError(
                        line,
                        "Operation '" + op.name() + "' requires " + expected + " operand(s), got " + operands.size() + "."
                ));
                return;
            }

            steps.add(new MathInstruction.Step(op, operands));
        }

        instructions.add(new MathInstruction(steps, destination));
    }

    // --- Dzielenie lancucha na kroki po przecinku przed nazwa operacji ---
    private List<String> splitChain(String expr) {
        String[] parts = expr.split(",");
        List<String> steps = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        for (String part : parts) {
            String token = part.trim();
            String firstWord = token.split("\\s+", 2)[0];
            boolean startsStep = !current.isEmpty() && MathInstruction.Operation.fromString(firstWord) != null;

            if (startsStep) {
                steps.add(current.toString().trim());
                current.setLength(0);
                current.append(token);
            } else {
                if (!current.isEmpty()) current.append(", ");
                current.append(token);
            }
        }
        if (!current.isEmpty()) steps.add(current.toString().trim());
        return steps;
    }

    // --- Walidacja listy operandow (rejestr lub liczba) ---
    private List<String> parseOperandList(String rawOperands, int line, List<ParseError> errors) {
        String[] rawVars = rawOperands.split(",");
        List<String> variables = new ArrayList<>();

        for (String rawVar : rawVars) {
            String varName = rawVar.trim();
            if (varName.isEmpty()) {
                errors.add(new ParseError(line, "Empty operand in math expression."));
                return null;
            }
            if (Variable.fromString(varName) == null) {
                try {
                    if (!Double.isFinite(Double.parseDouble(varName))) throw new NumberFormatException();
                } catch (NumberFormatException exception) {
                    errors.add(new ParseError(
                            line,
                            "Invalid operand '" + varName + "'. Expected a register or number."
                    ));
                    return null;
                }
            }
            variables.add(varName);
        }
        return variables;
    }
}