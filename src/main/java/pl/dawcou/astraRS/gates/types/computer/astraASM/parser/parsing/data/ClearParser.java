package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.data;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.data.ClearInstruction;

import java.util.List;

public class ClearParser {

    public void parse(
            String[] parts,
            int line,
            List<AssemblyInstruction> instructions,
            List<ParseError> errors
    ) {
        if (parts.length != 2) {
            errors.add(new ParseError(
                    line,
                    "Invalid " + parts[0].toUpperCase() + " syntax. Expected: "
                            + parts[0].toUpperCase() + " <R1-R16>."
            ));
            return;
        }

        Variable variable = Variable.fromString(parts[1]);

        if (variable == null) {
            errors.add(new ParseError(
                    line,
                    "Invalid variable '" + parts[1] + "'. Expected R1-R16."
            ));
            return;
        }

        instructions.add(new ClearInstruction(variable));
    }
}
