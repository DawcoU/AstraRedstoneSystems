package pl.dawcou.astraRS.gates.types.computer.astraASM.parser;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Condition {
    private static final Pattern BOOLEAN = Pattern.compile("(?i)^(R(?:[1-9]|1[0-6]))\\s+IS\\s+(TRUE|FALSE)$");
    private static final Pattern WORD_OPERATOR = Pattern.compile("(?i)^(.+?)\\s+(EQUALS\\s+IGNORE\\s+CASE|EQUALS_IGNORE_CASE|EQUALS_IGNORECASE|EQUALS|CONTAINS_IGNORE_CASE|CONTAINS|STARTS_WITH_IGNORE_CASE|STARTS_WITH|ENDS_WITH_IGNORE_CASE|ENDS_WITH)\\s+(.+)$");
    private static final Pattern SYMBOL_OPERATOR = Pattern.compile("^(.+?)\\s*(==|!=|>=|<=|>|<)\\s*(.+)$");

    private final Variable booleanRegister;
    private final boolean expectedBoolean;
    private final Operand left;
    private final Operand right;
    private final String operator;
    private final String logicalOperator;
    private final Condition logicalLeft;
    private final Condition logicalRight;
    private final boolean negated;
    private boolean warnedAboutTypes;

    private Condition(Variable booleanRegister, boolean expectedBoolean, Operand left, Operand right, String operator) {
        this.booleanRegister = booleanRegister;
        this.expectedBoolean = expectedBoolean;
        this.left = left;
        this.right = right;
        this.operator = operator;
        this.logicalOperator = null;
        this.logicalLeft = null;
        this.logicalRight = null;
        this.negated = false;
    }

    private Condition(String logicalOperator, Condition left, Condition right, boolean negated) {
        this.booleanRegister = null;
        this.expectedBoolean = false;
        this.left = null;
        this.right = null;
        this.operator = null;
        this.logicalOperator = logicalOperator;
        this.logicalLeft = left;
        this.logicalRight = right;
        this.negated = negated;
    }

    public static Condition parse(String source) {
        return parseExpression(source.trim());
    }

    private static Condition parseExpression(String source) {
        String expression = stripOuterParentheses(source.trim());
        for (String operator : new String[]{"OR", "XOR", "AND"}) {
            int split = findLogicalOperator(expression, operator);
            if (split >= 0) {
                Condition left = parseExpression(expression.substring(0, split));
                Condition right = parseExpression(expression.substring(split + operator.length()));
                return new Condition(operator, left, right, false);
            }
        }
        if (expression.regionMatches(true, 0, "NOT ", 0, 4)) {
            return new Condition(null, parseExpression(expression.substring(4)), null, true);
        }

        return parseComparison(expression);
    }

    private static Condition parseComparison(String source) {
        Matcher matcher = BOOLEAN.matcher(source.trim());
        if (matcher.matches()) {
            return new Condition(Variable.fromString(matcher.group(1)), Boolean.parseBoolean(matcher.group(2)), null, null, null);
        }
        matcher = WORD_OPERATOR.matcher(source.trim());
        if (!matcher.matches()) matcher = SYMBOL_OPERATOR.matcher(source.trim());
        if (!matcher.matches()) throw new IllegalArgumentException("Invalid condition syntax.");
        return new Condition(null, false, Operand.parse(matcher.group(1)), Operand.parse(matcher.group(3)), normalizeOperator(matcher.group(2)));
    }

    public boolean evaluate(ExecutionContext context) {
        if (negated) {
            Condition operand = Objects.requireNonNull(logicalLeft, "Negated condition operand");
            return !operand.evaluate(context);
        }

        if (logicalOperator != null) {
            Condition first = Objects.requireNonNull(logicalLeft, "Left logical condition");
            Condition second = Objects.requireNonNull(logicalRight, "Right logical condition");
            String operation = Objects.requireNonNull(logicalOperator, "Logical operator");
            return switch (operation) {
                case "AND" -> first.evaluate(context) && second.evaluate(context);
                case "OR" -> first.evaluate(context) || second.evaluate(context);
                case "XOR" -> first.evaluate(context) ^ second.evaluate(context);
                default -> false;
            };
        }

        if (booleanRegister != null) {
            AstraValue value = context.getRegisters().get(booleanRegister);
            Boolean bool = value == null ? null : value.asBooleanOrNull();
            if (bool != null) {
                return bool == expectedBoolean;
            }
            warnTypeMismatch(context, "boolean or byte");
            return false;
        }

        Operand leftOperand = Objects.requireNonNull(left, "Left comparison operand");
        Operand rightOperand = Objects.requireNonNull(right, "Right comparison operand");
        String comparisonOperator = Objects.requireNonNull(operator, "Comparison operator");
        AstraValue a = leftOperand.resolve(context);
        AstraValue b = rightOperand.resolve(context);

        if (a == null || b == null || a.isNull() || b.isNull()) {
            warnTypeMismatch(context, "primitive");
            return false;
        }

        if (a instanceof AstraValue.NumberValue && b instanceof AstraValue.NumberValue) {
            int comparison = ((AstraValue.NumberValue) a).value().compareTo(((AstraValue.NumberValue) b).value());
            return switch (comparisonOperator) {
                case "==", "EQUALS" -> comparison == 0;
                case "!=", "NOT_EQUALS" -> comparison != 0;
                case ">" -> comparison > 0;
                case "<" -> comparison < 0;
                case ">=" -> comparison >= 0;
                case "<=" -> comparison <= 0;
                default -> false;
            };
        }

        if (a instanceof AstraValue.TextValue && b instanceof AstraValue.TextValue) {
            String first = ((AstraValue.TextValue) a).value();
            String second = ((AstraValue.TextValue) b).value();
            return switch (comparisonOperator) {
                case "==", "EQUALS" -> first.equals(second);
                case "!=", "NOT_EQUALS" -> !first.equals(second);
                case "EQUALS_IGNORE_CASE" -> first.equalsIgnoreCase(second);
                case "CONTAINS" -> first.contains(second);
                case "CONTAINS_IGNORE_CASE" -> first.toLowerCase(Locale.ROOT).contains(second.toLowerCase(Locale.ROOT));
                case "STARTS_WITH" -> first.startsWith(second);
                case "STARTS_WITH_IGNORE_CASE" -> first.toLowerCase(Locale.ROOT).startsWith(second.toLowerCase(Locale.ROOT));
                case "ENDS_WITH" -> first.endsWith(second);
                case "ENDS_WITH_IGNORE_CASE" -> first.toLowerCase(Locale.ROOT).endsWith(second.toLowerCase(Locale.ROOT));
                default -> false;
            };
        }

        if (a instanceof AstraValue.BoolValue && b instanceof AstraValue.BoolValue) {
            boolean first = ((AstraValue.BoolValue) a).value();
            boolean second = ((AstraValue.BoolValue) b).value();
            return switch (comparisonOperator) {
                case "==", "EQUALS" -> first == second;
                case "!=", "NOT_EQUALS" -> first != second;
                default -> false;
            };
        }

        if (a instanceof AstraValue.BytesValue && b instanceof AstraValue.BytesValue) {
            byte[] first = ((AstraValue.BytesValue) a).data();
            byte[] second = ((AstraValue.BytesValue) b).data();
            boolean equal = java.util.Arrays.equals(first, second);
            return switch (comparisonOperator) {
                case "==", "EQUALS" -> equal;
                case "!=", "NOT_EQUALS" -> !equal;
                default -> false;
            };
        }

        Double leftNum = a.asNumericDoubleOrNull();
        Double rightNum = b.asNumericDoubleOrNull();
        if (leftNum != null && rightNum != null && (a instanceof AstraValue.BytesValue || b instanceof AstraValue.BytesValue)) {
            int comparison = Double.compare(leftNum, rightNum);
            return switch (comparisonOperator) {
                case "==", "EQUALS" -> comparison == 0;
                case "!=", "NOT_EQUALS" -> comparison != 0;
                case ">" -> comparison > 0;
                case "<" -> comparison < 0;
                case ">=" -> comparison >= 0;
                case "<=" -> comparison <= 0;
                default -> false;
            };
        }

        warnTypeMismatch(context, "matching types");
        return false;
    }

    private void warnTypeMismatch(ExecutionContext context, String expected) {
        if (warnedAboutTypes) return;
        warnedAboutTypes = true;
        context.getPlugin().getLogger().warning("AstraASM condition has incompatible value types; expected " + expected + ". The condition evaluates to false.");
    }

    private static String normalizeOperator(String operator) {
        String normalized = operator.trim().toUpperCase(Locale.ROOT).replaceAll("\\s+", "_");
        return switch (normalized) {
            case "EQUALS_IGNORE_CASE", "EQUALS_IGNORECASE" -> "EQUALS_IGNORE_CASE";
            case "EQUALS" -> "EQUALS";
            case "!=" -> "NOT_EQUALS";
            default -> normalized;
        };
    }

    private static int findLogicalOperator(String expression, String operator) {
        boolean quoted = false;
        int depth = 0;
        for (int i = 0; i <= expression.length() - operator.length(); i++) {
            char current = expression.charAt(i);
            if (current == '"' && (i == 0 || expression.charAt(i - 1) != '\\')) quoted = !quoted;
            if (quoted) continue;
            if (current == '(') { depth++; continue; }
            if (current == ')') { depth--; continue; }
            if (depth != 0 || !expression.regionMatches(true, i, operator, 0, operator.length())) continue;
            boolean leftBoundary = i == 0 || Character.isWhitespace(expression.charAt(i - 1));
            int after = i + operator.length();
            boolean rightBoundary = after == expression.length() || Character.isWhitespace(expression.charAt(after));
            if (leftBoundary && rightBoundary) return i;
        }
        return -1;
    }

    private static String stripOuterParentheses(String expression) {
        while (expression.startsWith("(") && expression.endsWith(")")) {
            int depth = 0;
            boolean quoted = false;
            boolean enclosesWholeExpression = true;
            for (int i = 0; i < expression.length(); i++) {
                char current = expression.charAt(i);
                if (current == '"' && (i == 0 || expression.charAt(i - 1) != '\\')) quoted = !quoted;
                if (quoted) continue;
                if (current == '(') depth++;
                if (current == ')') depth--;
                if (depth == 0 && i < expression.length() - 1) {
                    enclosesWholeExpression = false;
                    break;
                }
            }
            if (!enclosesWholeExpression) break;
            expression = expression.substring(1, expression.length() - 1).trim();
        }
        return expression;
    }

    private record Operand(Variable register, AstraValue literal) {
        private static Operand parse(String text) {
            String value = text.trim();
            Variable variable = Variable.fromString(value);
            if (variable != null) return new Operand(variable, null);
            try {
                JsonElement literal = JsonParser.parseString(value);
                if (!literal.isJsonPrimitive()) throw new IllegalArgumentException();
                return new Operand(null, AstraValue.fromJson(literal));
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException("Invalid condition value '" + value + "'.");
            }
        }

        private AstraValue resolve(ExecutionContext context) {
            return register == null ? literal : context.getRegisters().get(register);
        }
    }
}