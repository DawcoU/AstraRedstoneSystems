package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.flow;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.flow.WaitInstruction;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class WaitParser {

    private static final Pattern PATTERN = Pattern.compile(
            "(?i)^WAIT\\s+([0-9]+)\\s+(TICK|TICKS|SECOND|SECONDS|MINUTE|MINUTES|HOUR|HOURS)$"
    );

    public void parse(
            String line,
            int lineNumber,
            List<AssemblyInstruction> instructions,
            List<ParseError> errors
    ) {
        Matcher matcher = PATTERN.matcher(line.trim());

        if (!matcher.matches()) {
            errors.add(new ParseError(
                    lineNumber,
                    "Invalid WAIT syntax. Expected WAIT <amount> <ticks|seconds|minutes|hours>."
            ));
            return;
        }

        try {
            long amount = Long.parseLong(matcher.group(1));

            if (amount <= 0) {
                throw new IllegalArgumentException();
            }

            String unit = matcher.group(2).toUpperCase(Locale.ROOT);

            long multiplier = switch (unit) {
                case "TICK", "TICKS" -> 1L;
                case "SECOND", "SECONDS" -> 20L;
                case "MINUTE", "MINUTES" -> 1200L;
                case "HOUR", "HOURS" -> 72000L;
                default -> throw new IllegalArgumentException();
            };

            long ticks = Math.multiplyExact(amount, multiplier);

            instructions.add(new WaitInstruction(ticks));

        } catch (ArithmeticException | IllegalArgumentException exception) {
            errors.add(new ParseError(
                    lineNumber,
                    "Invalid WAIT duration. The duration must be positive and within the supported range."
            ));
        }
    }
}