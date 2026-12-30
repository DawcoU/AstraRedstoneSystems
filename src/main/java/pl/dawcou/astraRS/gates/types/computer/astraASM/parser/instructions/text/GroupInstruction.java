package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.text;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

import java.util.List;

public class GroupInstruction implements AssemblyInstruction {

    // ----- Pola -----

    private final int groupIndex;
    private final Variable destination;

    public GroupInstruction(int groupIndex, Variable destination) {
        this.groupIndex = groupIndex;
        this.destination = destination;
    }

    // ----- Wykonanie -----

    @Override
    public void execute(ExecutionContext context) {
        List<String> groups = context.getLastRegexGroups();
        if (groups == null || groups.isEmpty()) {
            context.setExecutionError("No active REGEX match available for GROUP.");
            return;
        }
        if (groupIndex < 0 || groupIndex >= groups.size()) {
            context.setExecutionError("GROUP index " + groupIndex + " out of bounds (available: 0.." + (groups.size() - 1) + ").");
            return;
        }

        context.getRegisters().set(destination, new AstraValue.TextValue(groups.get(groupIndex)));
    }
}