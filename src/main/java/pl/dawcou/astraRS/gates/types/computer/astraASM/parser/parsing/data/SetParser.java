package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.data.SetInstruction;
import java.util.List;
import java.util.Locale;

public class SetParser {

    // ----- Parsowanie -----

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
            if (rawValue.matches("[01]{8}")) {
                byte byteValue = (byte) Integer.parseInt(rawValue, 2);
                instructions.add(new SetInstruction(new AstraValue.BytesValue(new byte[] { byteValue }), target));
                return;
            }

            JsonElement element = JsonParser.parseString(rawValue);
            if (!element.isJsonPrimitive()) throw new IllegalArgumentException();

            instructions.add(new SetInstruction(AstraValue.fromJson(element), target));
        } catch (RuntimeException exception) {
            errors.add(new ParseError(lineNumber, "SET accepts a register, number, boolean or quoted string."));
        }
    }
}