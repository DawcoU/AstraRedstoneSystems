package pl.dawcou.astrars.gates.types.computer.parser;

import com.google.gson.JsonElement;

public class VariableStore {

    private final JsonElement[] registers = new JsonElement[Variable.values().length];

    public JsonElement get(Variable variable) {
        if (variable == null) return null;
        return registers[variable.ordinal()];
    }

    public void set(Variable variable, JsonElement value) {
        if (variable == null) return;
        registers[variable.ordinal()] = value;
    }

    public void clear(Variable variable) {
        if (variable == null) return;
        registers[variable.ordinal()] = null;
    }
}