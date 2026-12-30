package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.text;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PlaceholderResolver {

    private static final Pattern ARGUMENT_PATTERN =
            Pattern.compile("%ARG([1-9][0-9]*)%", Pattern.CASE_INSENSITIVE);

    private PlaceholderResolver() {}

    public static String resolveArguments(
            String input,
            JsonArray arguments
    ) {
        Matcher matcher = ARGUMENT_PATTERN.matcher(input);
        StringBuilder result = new StringBuilder();

        while (matcher.find()) {
            int index;

            try {
                index = Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException ex) {
                continue;
            }

            // arguments[0] contains the command.
            if (index >= arguments.size()) {
                continue;
            }

            JsonElement value = arguments.get(index);

            String replacement = value == null || value.isJsonNull()
                    ? ""
                    : formatValue(value);

            matcher.appendReplacement(
                    result,
                    Matcher.quoteReplacement(replacement)
            );
        }

        matcher.appendTail(result);

        return result.toString();
    }

    public static String formatValue(JsonElement value) {
        if (value == null || value.isJsonNull()) {
            return "";
        }

        if (value.isJsonObject()) {
            com.google.gson.JsonObject obj = value.getAsJsonObject();
            if (obj.size() == 1 && obj.has("__bytes__") && obj.get("__bytes__").isJsonPrimitive()) {
                try {
                    byte[] decoded = java.util.Base64.getDecoder().decode(obj.get("__bytes__").getAsString());
                    return java.util.Arrays.toString(decoded);
                } catch (IllegalArgumentException ignored) {}
            }
        }

        return value.toString();
    }
}
