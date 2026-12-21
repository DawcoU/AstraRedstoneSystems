package pl.dawcou.astrars.gates.types.computer.parser.parsing;

import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.InputType;
import pl.dawcou.astrars.gates.types.computer.parser.ParseError;
import pl.dawcou.astrars.gates.types.computer.parser.Variable;
import pl.dawcou.astrars.gates.types.computer.parser.instructions.LoadInstruction;

import java.util.List;

public class LoadParser {

    public void parse(
            String[] parts,
            int line,
            List<AssemblyInstruction> instructions,
            List<ParseError> errors
    ) {
        if (parts.length != 4) {
            errors.add(new ParseError(
                    line,
                    "Invalid LOAD syntax. Expected: LOAD <LEFT|RIGHT|FRONT> TO <R1-R16>."
            ));
            return;
        }

        InputType input = InputType.fromString(parts[1]);

        if (input == null) {
            errors.add(new ParseError(
                    line,
                    "Invalid input '" + parts[1] + "'. Expected LEFT, RIGHT or FRONT."
            ));
            return;
        }

        if (!parts[2].equalsIgnoreCase("TO")) {
            errors.add(new ParseError(
                    line,
                    "Expected 'TO' after the input."
            ));
            return;
        }

        Variable variable = Variable.fromString(parts[3]);

        if (variable == null) {
            errors.add(new ParseError(
                    line,
                    "Invalid variable '" + parts[3] + "'. Expected R1-R16"
            ));
            return;
        }

        instructions.add(new LoadInstruction(input, variable));
    }
}