package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.data;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

import java.math.BigDecimal;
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

    public record Step(Operation operation, List<String> operands) {
        public Step {
            operands = List.copyOf(operands);
        }
    }

    private final List<Step> steps;
    private final Variable destination;

    public MathInstruction(List<Step> steps, Variable destination) {
        this.steps = List.copyOf(steps);
        this.destination = destination;
    }

    @Override
    public void execute(ExecutionContext context) {
        if (steps.isEmpty()) {
            context.setExecutionError("Math instruction has no steps.");
            return;
        }

        double result;
        try {
            Step first = steps.get(0);
            if (first.operation() == Operation.AVG) {
                if (steps.size() > 1) {
                    context.setExecutionError("AVG cannot be chained with other operations.");
                    return;
                }
                double[] avgValues = resolveOperands(first.operands(), context);
                result = computeAverage(avgValues);
            } else {
                double acc = computeStep(first.operation(), resolveOperands(first.operands(), context));
                for (int i = 1; i < steps.size(); i++) {
                    Step next = steps.get(i);
                    double[] nextValues = resolveOperands(next.operands(), context);
                    acc = applyChained(next.operation(), acc, nextValues);
                }
                result = acc;
            }
        } catch (ArithmeticException | IllegalArgumentException exception) {
            context.setExecutionError("Math operation failed: " + exception.getMessage());
            return;
        }

        if (!Double.isFinite(result)) {
            context.setExecutionError("Math operation produced a non-finite result.");
            return;
        }

        context.getRegisters().set(destination, new AstraValue.NumberValue(BigDecimal.valueOf(result)));
    }

    // --- Rozwiązywanie operandów (rejestry i literały) ---
    private double[] resolveOperands(List<String> operands, ExecutionContext context) {
        if (operands.isEmpty()) {
            throw new IllegalArgumentException("Missing operands.");
        }
        double[] values = new double[operands.size()];
        for (int i = 0; i < operands.size(); i++) {
            String raw = operands.get(i);
            Variable register = Variable.fromString(raw);
            Double parsed = register == null
                    ? parseLiteral(raw)
                    : extractNumber(context.getRegisters().get(register));
            if (parsed == null) {
                throw new IllegalArgumentException("Missing or non-numeric value for '" + raw + "'.");
            }
            values[i] = parsed;
        }
        return values;
    }

    private Double extractNumber(AstraValue value) {
        if (value == null || value.isNull()) {
            return null;
        }
        return value.asNumericDoubleOrNull();
    }

    private Double parseLiteral(String literal) {
        try {
            double value = Double.parseDouble(literal);
            return Double.isFinite(value) ? value : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    // --- Obliczenia pierwszego kroku ---
    private double computeStep(Operation op, double[] args) {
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
            case ABS -> {
                requireCount(args, 1);
                yield Math.abs(args[0]);
            }
            case HYPOT -> {
                requireCount(args, 2);
                yield Math.hypot(args[0], args[1]);
            }
            case AVG -> throw new IllegalArgumentException("AVG must be executed standalone.");
        };
    }

    // --- Kolejne kroki łańcucha na akumulatorze ---
    private double applyChained(Operation op, double acc, double[] args) {
        requireCount(args, 1);
        double operand = args[0];
        return switch (op) {
            case ADD -> acc + operand;
            case SUB -> acc - operand;
            case MUL -> acc * operand;
            case DIV -> {
                if (operand == 0.0) throw new ArithmeticException("Division by zero");
                yield acc / operand;
            }
            case POW -> Math.pow(acc, operand);
            case MOD -> {
                if (operand == 0.0) throw new ArithmeticException("Modulo by zero");
                yield acc % operand;
            }
            case MIN -> Math.min(acc, operand);
            case MAX -> Math.max(acc, operand);
            case ROOT -> {
                if (operand == 0.0) throw new ArithmeticException("Zero root degree");
                yield Math.pow(acc, 1.0 / operand);
            }
            case HYPOT -> Math.hypot(acc, operand);
            case SQRT, ABS, AVG -> throw new IllegalArgumentException("Operation " + op + " cannot be chained.");
        };
    }

    private double computeAverage(double[] args) {
        if (args.length == 0) throw new IllegalArgumentException("Empty AVG");
        double sum = 0.0;
        for (double v : args) {
            sum += v;
        }
        return sum / args.length;
    }

    private void requireCount(double[] args, int expected) {
        if (args.length != expected) {
            throw new IllegalArgumentException("Expected " + expected + " operands, got " + args.length);
        }
    }
}