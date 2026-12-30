package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.call;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.call.RunScriptInstruction;

import java.util.List;

public class RunParser {

    public void parse(
            String[] parts,
            int line,
            List<AssemblyInstruction> instructions,
            List<ParseError> errors
    ) {
        if (parts.length != 3
                || !parts[0].equalsIgnoreCase("RUN")
                || !parts[1].equalsIgnoreCase("SCRIPT")) {
            errors.add(new ParseError(
                    line,
                    "Invalid RUN syntax. Expected: RUN SCRIPT <NAME>."
            ));
            return;
        }

        String scriptName = parts[2].trim();

        if (!scriptName.matches("[A-Za-z0-9_-]+")) {
            errors.add(new ParseError(
                    line,
                    "Invalid script name '" + scriptName + "'. Only letters, digits, '_' and '-' are allowed."
            ));
            return;
        }

        instructions.add(new RunScriptInstruction(scriptName));
    }
}