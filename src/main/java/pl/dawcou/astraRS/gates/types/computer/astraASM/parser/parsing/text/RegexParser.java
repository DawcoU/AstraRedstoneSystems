package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.text;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.device.QuotedArgs;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.text.RegexInstruction;

import java.util.List;

public class RegexParser {

    public void parse(
            String rawLine,
            int line,
            List<AssemblyInstruction> instructions,
            List<ParseError> errors
    ) {
        String trimmed = rawLine.trim();
        if (!trimmed.regionMatches(true, 0, "REGEX ", 0, 6)) {
            errors.add(new ParseError(line, "Expected REGEX \"<pattern>\", <source>."));
            return;
        }

        QuotedArgs.Result extracted = QuotedArgs.extract(trimmed.substring(6), 1);
        if (extracted == null || extracted.quoted().size() != 1) {
            errors.add(new ParseError(line, "Invalid REGEX syntax. Expected: REGEX \"<pattern>\", <source>."));
            return;
        }

        String remainder = extracted.remainder();
        if (!remainder.startsWith(",")) {
            errors.add(new ParseError(line, "Expected ',' before REGEX source operand."));
            return;
        }

        String source = remainder.substring(1).trim();
        if (source.isEmpty()) {
            errors.add(new ParseError(line, "Missing source operand for REGEX."));
            return;
        }
        if (Variable.fromString(source) == null && !(source.startsWith("\"") && source.endsWith("\"") && source.length() >= 2)) {
            errors.add(new ParseError(line, "Invalid REGEX source '" + source + "'. Expected a register or quoted text."));
            return;
        }

        String resolvedSource = (source.startsWith("\"") && source.endsWith("\""))
                ? source.substring(1, source.length() - 1)
                : source;

        instructions.add(new RegexInstruction(extracted.quoted().get(0), resolvedSource));
    }
}