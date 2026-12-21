package pl.dawcou.astrars.gates.types.computer.parser.context;

import org.bukkit.block.Block;

import pl.dawcou.astrars.AstraRS;
import pl.dawcou.astrars.gates.types.computer.parser.InputType;

public class ExecutionEnvironment {

    private final AstraRS plugin;

    private final Block left;
    private final Block right;
    private final Block front;

    public ExecutionEnvironment(
            AstraRS plugin,
            Block left,
            Block right,
            Block front
    ) {
        this.plugin = plugin;
        this.left = left;
        this.right = right;
        this.front = front;
    }

    public AstraRS getPlugin() {
        return plugin;
    }

    public Block getInput(InputType input) {
        return switch (input) {
            case LEFT -> left;
            case RIGHT -> right;
            case FRONT -> front;
        };
    }
}
