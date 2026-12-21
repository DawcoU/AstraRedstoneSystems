package pl.dawcou.astrars.gates.types.computer.parser.parsing;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.ParseError;
import pl.dawcou.astrars.gates.types.computer.parser.Variable;
import pl.dawcou.astrars.gates.types.computer.parser.instructions.SetInstruction;
import java.util.List;
import java.util.Locale;

public class SetParser {
    public void parse(String line, int lineNumber, List<AssemblyInstruction> instructions, List<ParseError> errors) {
        String normalized = line.toUpperCase(Locale.ROOT);
        int separator = normalized.lastIndexOf(" TO ");
        if (separator < 0 || !line.regionMatches(true, 0, "SET ", 0, 4)) {
            errors.add(new ParseError(lineNumber, "Expected: SET <value> TO <R1-R16>."));
            return;
        }
        Variable target = Variable.fromString(line.substring(separator + 4).trim());
        if (target == null) {
            errors.add(new ParseError(lineNumber, "Invalid destination register."));
            return;
        }
        String rawValue = line.substring(4, separator).trim();
        Variable source = Variable.fromString(rawValue);
        if (source != null) {
            instructions.add(new SetInstruction(source, target));
            return;
        }
        try {
            JsonElement value = JsonParser.parseString(rawValue);
            if (!value.isJsonPrimitive()) throw new IllegalArgumentException();
            instructions.add(new SetInstruction(value, target));
        } catch (RuntimeException exception) {
            errors.add(new ParseError(lineNumber, "SET accepts a register, number, boolean or quoted string."));
        }
    }
}
