package pl.dawcou.astrars.gates.types.computer.parser.text;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import pl.dawcou.astrars.gates.types.computer.parser.Variable;
import pl.dawcou.astrars.gates.types.computer.parser.VariableStore;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class PacketPayloadParser {

    private static final Pattern REGISTER_PATTERN =
            Pattern.compile("%(R(?:[1-9]|1[0-6]))%", Pattern.CASE_INSENSITIVE);

    private PacketPayloadParser() {}

    public static JsonObject parse(
            String template,
            VariableStore variables
    ) {
        Matcher matcher = REGISTER_PATTERN.matcher(template);

        JsonArray arguments = new JsonArray();
        StringBuilder command = new StringBuilder();

        int lastEnd = 0;

        while (matcher.find()) {
            command.append(template, lastEnd, matcher.start());

            Variable variable = Variable.fromString(
                    matcher.group(1).toUpperCase(java.util.Locale.ROOT)
            );

            JsonElement value = variables.get(variable);

            if (value == null || value.isJsonNull()) {
                throw new IllegalArgumentException(
                        "Register '" + variable + "' has no value."
                );
            }

            arguments.add(value.deepCopy());

            command.append("%ARG")
                    .append(arguments.size())
                    .append("%");

            lastEnd = matcher.end();
        }

        command.append(template.substring(lastEnd));

        JsonObject payload = new JsonObject();
        payload.addProperty("command", command.toString().trim());
        payload.add("arguments", arguments);

        return payload;
    }
}