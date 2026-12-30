package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.call;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.call.CallFunctionInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.device.QuotedArgs;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CallParser {

    public void parse(String line, int lineNumber, List<AssemblyInstruction> instructions, List<ParseError> errors) {
        String trimmed = line.trim();
        if (!trimmed.regionMatches(true, 0, "CALL", 0, 4)
                || trimmed.length() == 4
                || !Character.isWhitespace(trimmed.charAt(4))) {
            errors.add(new ParseError(lineNumber, "Expected: CALL <name>(<args>) [TO <R1-R16>]."));
            return;
        }

        int i = 4;
        int n = trimmed.length();
        while (i < n && Character.isWhitespace(trimmed.charAt(i))) {
            i++;
        }

        int nameStart = i;
        while (i < n && isIdentChar(trimmed.charAt(i))) {
            i++;
        }
        String name = trimmed.substring(nameStart, i);
        if (name.isEmpty()) {
            errors.add(new ParseError(lineNumber, "Expected: CALL <name>(<args>) [TO <R1-R16>]."));
            return;
        }

        while (i < n && Character.isWhitespace(trimmed.charAt(i))) {
            i++;
        }
        if (i >= n || trimmed.charAt(i) != '(') {
            errors.add(new ParseError(lineNumber, "Expected: CALL <name>(<args>) [TO <R1-R16>]."));
            return;
        }

        int argsStart = i + 1;
        int depth = 0;
        boolean inQuotes = false;
        int closeParen = -1;

        for (int j = i; j < n; j++) {
            char c = trimmed.charAt(j);
            if (c == '\\' && j + 1 < n && trimmed.charAt(j + 1) == '"') {
                j++;
                continue;
            }
            if (c == '"') {
                inQuotes = !inQuotes;
                continue;
            }
            if (inQuotes) {
                continue;
            }
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth == 0) {
                    closeParen = j;
                    break;
                }
            }
        }

        if (inQuotes) {
            errors.add(new ParseError(lineNumber, "Unterminated string literal in CALL arguments."));
            return;
        }
        if (closeParen == -1) {
            errors.add(new ParseError(lineNumber, "Unbalanced parentheses in CALL."));
            return;
        }

        String rawArgs = trimmed.substring(argsStart, closeParen).trim();
        String tail = trimmed.substring(closeParen + 1).trim();

        Variable target = null;
        if (!tail.isEmpty()) {
            String[] tailParts = tail.split("\\s+");
            if (tailParts.length != 3 || !tailParts[0].equalsIgnoreCase("TO")) {
                errors.add(new ParseError(lineNumber, "Expected: CALL <name>(<args>) [TO <R1-R16>]."));
                return;
            }
            target = Variable.fromString(tailParts[1].toUpperCase(Locale.ROOT));
            if (target == null) {
                errors.add(new ParseError(lineNumber, "Invalid destination register '" + tailParts[1] + "'."));
                return;
            }
        }

        List<String> args = new ArrayList<>();
        if (!rawArgs.isEmpty()) {
            for (String part : QuotedArgs.splitTopLevel(rawArgs, ',')) {
                String arg = part.trim();
                if (arg.isEmpty()) {
                    errors.add(new ParseError(lineNumber, "Empty argument in CALL."));
                    return;
                }
                args.add(arg);
            }
        }

        instructions.add(new CallFunctionInstruction(name, args, target));
    }

    private static boolean isIdentChar(char c) {
        return (c >= 'A' && c <= 'Z')
                || (c >= 'a' && c <= 'z')
                || (c >= '0' && c <= '9')
                || c == '_';
    }
}