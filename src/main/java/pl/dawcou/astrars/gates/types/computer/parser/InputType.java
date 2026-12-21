package pl.dawcou.astrars.gates.types.computer.parser;

import java.util.Locale;

public enum InputType {
    LEFT, RIGHT, FRONT;

    public static InputType fromString(String value) {
        if (value == null) return null;
        try {
            return InputType.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
