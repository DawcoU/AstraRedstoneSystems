package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.text;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.text.GroupInstruction;

import java.util.List;

public class GroupParser {

    public void parse(
            String rawLine,
            int line,
            List<AssemblyInstruction> instructions,
            List<ParseError> errors
    ) {
        String[] parts = rawLine.trim().split("(?i)\\s+TO\\s+", 2);
        if (parts.length != 2) {
            errors.add(new ParseError(line, "Expected GROUP <index> TO <register>."));
            return;
        }

        String[] left = parts[0].trim().split("\\s+");
        if (left.length != 2 || !left[0].equalsIgnoreCase("GROUP")) {
            errors.add(new ParseError(line, "Invalid GROUP syntax. Expected: GROUP <index> TO <register>."));
            return;
        }

        int index;
        try {
            index = Integer.parseInt(left[1]);
        } catch (NumberFormatException ex) {
            errors.add(new ParseError(line, "Invalid GROUP index '" + left[1] + "'."));
            return;
        }

        Variable destination = Variable.fromString(parts[1].trim());
        if (destination == null) {
            errors.add(new ParseError(line, "Invalid GROUP destination register."));
            return;
        }

        instructions.add(new GroupInstruction(index, destination));
    }
}