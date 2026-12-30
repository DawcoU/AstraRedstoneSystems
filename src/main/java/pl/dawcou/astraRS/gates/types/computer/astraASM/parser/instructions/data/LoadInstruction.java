package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.data;

import com.google.gson.JsonElement;

import org.bukkit.block.Block;

import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.InputType;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import pl.dawcou.astraRS.gates.utils.GateUtils;

public class LoadInstruction implements AssemblyInstruction {

    // ----- Pola -----

    private final InputType input;
    private final Variable variable;

    public LoadInstruction(InputType input, Variable variable) {
        this.input = input;
        this.variable = variable;
    }

    // ----- Wykonanie -----

    @Override
    public void execute(ExecutionContext context) {
        Block block = context.getInput(input);

        JsonElement data = GateUtils.getDataFrom(
                block,
                context.getPlugin()
        );

        context.getRegisters().set(variable, AstraValue.fromJson(data));
    }
}