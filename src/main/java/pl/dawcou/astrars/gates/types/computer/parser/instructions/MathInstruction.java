package pl.dawcou.astrars.gates.types.computer.parser.instructions;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.ExecutionContext;
import pl.dawcou.astrars.gates.types.computer.parser.Variable;

import java.util.List;
import java.util.Locale;

public class MathInstruction implements AssemblyInstruction {

    public enum Operation {
        ADD, SUB, MUL, DIV, POW, MOD, MIN, MAX, SQRT, ROOT, AVG, ABS, HYPOT;

        public static Operation fromString(String value) {
            if (value == null) return null;
            try {
                return Operation.valueOf(value.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                return null;
            }
        }
    }

    private final Operation operation;
    private final List<String> operands;
    private final Variable destination;

    public MathInstruction(Operation operation, List<String> operands, Variable destination) {
        this.operation = operation;
        this.operands = List.copyOf(operands);
        this.destination = destination;
    }

    @Override
    public void execute(ExecutionContext context) {
        if (operands.isEmpty()) {
            context.setExecutionError("Math operation " + operation + " has no operands.");
            return;
        }

        double[] values = new double[operands.size()];
        for (int i = 0; i < operands.size(); i++) {
            Variable register = Variable.fromString(operands.get(i));
            Double parsed = register == null
                    ? parseLiteral(operands.get(i))
                    : extractNumber(context.getRegisters().get(register));
            if (parsed == null) {
                context.setExecutionError("Math operation " + operation + " received a missing or non-numeric value for '" + operands.get(i) + "'.");
                return;
            }
            values[i] = parsed;
        }

        double result;
        try {
            result = compute(operation, values);
        } catch (ArithmeticException | IllegalArgumentException exception) {
            context.setExecutionError("Math operation " + operation + " failed: " + exception.getMessage());
            return;
        }
        if (!Double.isFinite(result)) {
            context.setExecutionError("Math operation " + operation + " produced a non-finite result.");
            return;
        }

        context.getRegisters().set(destination, new JsonPrimitive(result));
    }

    private Double extractNumber(JsonElement element) {
        if (element == null || element.isJsonNull() || !element.isJsonPrimitive()) {
            return null;
        }
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        if (!primitive.isNumber()) {
            return null;
        }
        double value = primitive.getAsDouble();
        return Double.isFinite(value) ? value : null;
    }

    private Double parseLiteral(String literal) {
        try {
            double value = Double.parseDouble(literal);
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private double compute(Operation op, double[] args) {
        return switch (op) {
            case ADD -> {
                requireCount(args, 2);
                yield args[0] + args[1];
            }
            case SUB -> {
                requireCount(args, 2);
                yield args[0] - args[1];
            }
            case MUL -> {
                requireCount(args, 2);
                yield args[0] * args[1];
            }
            case DIV -> {
                requireCount(args, 2);
                if (args[1] == 0.0) throw new ArithmeticException("Division by zero");
                yield args[0] / args[1];
            }
            case POW -> {
                requireCount(args, 2);
                yield Math.pow(args[0], args[1]);
            }
            case MOD -> {
                requireCount(args, 2);
                if (args[1] == 0.0) throw new ArithmeticException("Modulo by zero");
                yield args[0] % args[1];
            }
            case MIN -> {
                requireCount(args, 2);
                yield Math.min(args[0], args[1]);
            }
            case MAX -> {
                requireCount(args, 2);
                yield Math.max(args[0], args[1]);
            }
            case SQRT -> {
                requireCount(args, 1);
                if (args[0] < 0.0) throw new IllegalArgumentException("Negative SQRT");
                yield Math.sqrt(args[0]);
            }
            case ROOT -> {
                requireCount(args, 2);
                if (args[1] == 0.0) throw new ArithmeticException("Zero root degree");
                yield Math.pow(args[0], 1.0 / args[1]);
            }
            case AVG -> {
                if (args.length == 0) throw new IllegalArgumentException("Empty AVG");
                double sum = 0.0;
                for (double v : args) {
                    sum += v;
                }
                yield sum / args.length;
            }
            case ABS -> {
                requireCount(args, 1);
                yield Math.abs(args[0]);
            }
            case HYPOT -> {
                requireCount(args, 2);
                yield Math.hypot(args[0], args[1]);
            }
        };
    }

    private void requireCount(double[] args, int expected) {
        if (args.length != expected) {
            throw new IllegalArgumentException("Expected " + expected + " operands, got " + args.length);
        }
    }
}
