package pl.dawcou.astraRS.gates.types.computer.astraASM.value;

public class VariableStore {

    // ----- Rejestry -----

    private final AstraValue[] registers = new AstraValue[Variable.values().length];

    public AstraValue get(Variable variable) {
        if (variable == null) return null;
        return registers[variable.ordinal()];
    }

    public void set(Variable variable, AstraValue value) {
        if (variable == null) return;
        registers[variable.ordinal()] = value;
    }

    public void clear(Variable variable) {
        if (variable == null) return;
        registers[variable.ordinal()] = null;
    }
}