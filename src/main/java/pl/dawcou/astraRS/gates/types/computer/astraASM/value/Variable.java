package pl.dawcou.astraRS.gates.types.computer.astraASM.value;

import java.util.Locale;

public enum Variable {
    R1, R2, R3, R4,
    R5, R6, R7, R8,
    R9, R10, R11, R12,
    R13, R14, R15, R16;

    public static Variable fromString(String value) {
        if (value == null) return null;

        try {
            return Variable.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}