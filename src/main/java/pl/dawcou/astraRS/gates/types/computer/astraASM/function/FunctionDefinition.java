package pl.dawcou.astraRS.gates.types.computer.astraASM.function;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;

import java.util.List;
import java.util.Locale;

public record FunctionDefinition(
        String name,
        Visibility visibility,
        String ownerScript,
        List<String> parameters,
        List<AssemblyInstruction> body,
        boolean hasReturn
) {
    public enum Visibility {
        PUBLIC,
        PRIVATE
    }

    public String normalizedName() {
        return name.toLowerCase(Locale.ROOT);
    }
}