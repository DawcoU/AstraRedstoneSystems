package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.text;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.device.QuotedArgs;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.text.ReplaceInstruction;

import java.util.List;

public class ReplaceParser {

    public void parse(
            String rawLine,
            int line,
            List<AssemblyInstruction> instructions,
            List<ParseError> errors
    ) {
        String trimmed = rawLine.trim();
        if (!trimmed.regionMatches(true, 0, "REPLACE ", 0, 8)) {
            errors.add(new ParseError(line, "Expected REPLACE \"<regex>\", \"<replacement>\", <source> TO <register>."));
            return;
        }

        QuotedArgs.Result extracted = QuotedArgs.extract(trimmed.substring(8), 2);
        if (extracted == null || extracted.quoted().size() != 2) {
            errors.add(new ParseError(line, "Invalid REPLACE syntax. Expected: REPLACE \"<regex>\", \"<replacement>\", <source> TO <register>."));
            return;
        }

        String remainder = extracted.remainder();
        if (!remainder.startsWith(",")) {
            errors.add(new ParseError(line, "Expected ',' before REPLACE source operand."));
            return;
        }

        // --------------------------------------------------
        // Rozbicie ogona na zrodlo i cel poza cudzyslowami
        // --------------------------------------------------
        String tailRaw = remainder.substring(1).trim();
        int toIndex = indexOfKeywordOutsideQuotes(tailRaw, "TO");
        if (toIndex == -1) {
            errors.add(new ParseError(line, "Expected destination register using TO <register> in REPLACE."));
            return;
        }

        String source = tailRaw.substring(0, toIndex).trim();
        if (source.isEmpty()) {
            errors.add(new ParseError(line, "Missing source operand for REPLACE."));
            return;
        }
        String resolvedSource = unquoteIfLiteral(source);

        Variable destination = Variable.fromString(tailRaw.substring(toIndex + 2).trim());
        if (destination == null) {
            errors.add(new ParseError(line, "Invalid REPLACE destination register."));
            return;
        }

        instructions.add(new ReplaceInstruction(
                extracted.quoted().get(0),
                extracted.quoted().get(1),
                resolvedSource,
                destination
        ));
    }

    private int indexOfKeywordOutsideQuotes(String text, String keyword) {
        boolean inQuotes = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\\' && inQuotes) {
                i++;
                continue;
            }
            if (c == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            if (!inQuotes && text.regionMatches(true, i, keyword, 0, keyword.length())) {
                boolean leftOk = i == 0 || Character.isWhitespace(text.charAt(i - 1));
                int end = i + keyword.length();
                boolean rightOk = end == text.length() || Character.isWhitespace(text.charAt(end));
                if (leftOk && rightOk) {
                    return i;
                }
            }
        }
        return -1;
    }

    private String unquoteIfLiteral(String value) {
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1)
                    .replace("\\\"", "\"")
                    .replace("\\\\", "\\");
        }
        return value;
    }
}