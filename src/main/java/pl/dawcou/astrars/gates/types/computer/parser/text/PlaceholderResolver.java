package pl.dawcou.astrars.gates.types.computer.parser.text;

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

        if (value.isJsonPrimitive()) {
            return formatPrimitive(value.getAsJsonPrimitive());
        }

        return value.toString();
    }

    private static String formatPrimitive(JsonPrimitive primitive) {
        if (primitive.isNumber()) {
            double number = primitive.getAsDouble();

            if (!Double.isNaN(number)
                    && !Double.isInfinite(number)
                    && number == Math.rint(number)) {
                return Long.toString((long) number);
            }
        }

        return primitive.getAsString();
    }

}
