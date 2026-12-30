
package pl.dawcou.astraRS.gates.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import pl.dawcou.astraRS.file.GateDataManager;
import org.bukkit.block.BlockFace;

import java.util.Locale;
import java.util.Set;

public class GateValidator {

    public static final Set<String> MATH_MODES = Set.of(
            "ADD", "SUB", "MUL", "DIV", "POW", "MOD",
            "MIN", "MAX", "SQRT", "ROOT", "AVG", "ABS", "HYPOT");

    private static final Set<String> COMPARATOR_MODES =
            Set.of(">", "<", "==", "!=", ">=", "<=");

    private static final Set<String> STRING_COMPARATOR_MODES =
            Set.of("EQUALS", "EQUALS_IGNORE_CASE", "CONTAINS",
                    "STARTS_WITH", "ENDS_WITH", "EMPTY");

    public boolean isValid(String type, JsonObject gate, GateDataManager manager) {
        if (gate == null) return false;

        try {
            JsonElement location = manager.getElement(gate, "loc");
            if (type == null || type.isEmpty() || location == null || !location.isJsonObject()) return false;

            String outName = manager.getString(gate, "direction", "NORTH").toUpperCase(Locale.ROOT);

            try {
                BlockFace.valueOf(outName);
            } catch (IllegalArgumentException e) {
                return false;
            }

            switch (type) {
                case "COUNTER" -> {
                    int limit = manager.getInt(gate, "score_limit", 15);

                    if (limit < 1 || limit > 1000) return false;
                }

                case "NUMBER_SENDER", "DECODER" -> {
                    if (!hasFiniteNumber(gate, "value", manager)) return false;
                }

                case "MATH" -> {
                    String mode = manager.getString(gate, "mode", "ADD").toUpperCase(Locale.ROOT);

                    if (!MATH_MODES.contains(mode)) return false;
                }

                case "COMPARATOR" -> {
                    String mode = manager.getString(gate, "mode", "==");

                    if (!COMPARATOR_MODES.contains(mode)) return false;
                }

                case "RANDOM_NUMBER" -> {
                    if (!hasFiniteNumber(gate, "min", manager)
                            || !hasFiniteNumber(gate, "max", manager)) {
                        return false;
                    }
                }

                case "STRING_SENDER", "STRING_DECODER" -> {
                    JsonElement value = manager.getElement(gate, "value");
                    if (value == null || value.isJsonNull()) {
                        return false;
                    }
                }

                case "STRING_COMPARATOR" -> {
                    String mode = manager.getString(gate, "mode", "EQUALS").toUpperCase(Locale.ROOT);

                    if (!STRING_COMPARATOR_MODES.contains(mode)) return false;
                }

                case "SENSOR" -> {
                    int radius = manager.getInt(gate, "radius", 0);

                    if (radius < 1 || radius > 15) return false;
                }

                case "REPEATER", "CLOCK" -> {
                    int interval = manager.getInt(gate, "interval", 0);

                    if (interval < 1 || interval > 200) return false;
                }

                case "SENDER", "RECEIVER" -> {
                    String channel = manager.getString(gate, "channel", "default");

                    if (channel.isEmpty()) return false;
                }
            }

            return true;
        } catch (RuntimeException e) {
            // Uszkodzone dane JSON nie mogą przerwać ładowania bramek.
            return false;
        }
    }

    private boolean hasFiniteNumber(JsonObject gate, String key, GateDataManager manager) {
        JsonElement element = manager.getElement(gate, key);

        if (element == null || element.isJsonNull()
                || !element.isJsonPrimitive()) {
            return false;
        }

        JsonPrimitive primitive = element.getAsJsonPrimitive();

        if (!primitive.isNumber()) return false;

        double value = primitive.getAsDouble();
        return Double.isFinite(value);
    }
}
