package pl.dawcou.astrars.gates.types.computer.parser.instructions;

import com.google.gson.JsonElement;

import org.bukkit.block.Block;

import pl.dawcou.astrars.gates.types.computer.parser.AssemblyInstruction;
import pl.dawcou.astrars.gates.types.computer.parser.ExecutionContext;
import pl.dawcou.astrars.gates.types.computer.parser.InputType;
import pl.dawcou.astrars.gates.types.computer.parser.Variable;
import pl.dawcou.astrars.gates.utils.GateUtils;

public class LoadInstruction implements AssemblyInstruction {

    private final InputType input;
    private final Variable variable;

    public LoadInstruction(InputType input, Variable variable) {
        this.input = input;
        this.variable = variable;
    }

    @Override
    public void execute(ExecutionContext context) {
        Block block = context.getInput(input);

        JsonElement data = GateUtils.getDataFrom(
                block,
                context.getPlugin()
        );

        context.getRegisters().set(variable, data);
    }
}