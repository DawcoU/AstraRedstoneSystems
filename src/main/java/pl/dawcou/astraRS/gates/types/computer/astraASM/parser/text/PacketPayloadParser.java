package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.text;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.VariableStore;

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
        return parse(template, variables, null);
    }

    public static JsonObject parse(
            String template,
            VariableStore variables,
            pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.CallFrame frame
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

            AstraValue value = variables.get(variable);

            if (value == null || value.isNull()) {
                throw new IllegalArgumentException(
                        "Register '" + variable + "' has no value."
                );
            }

            arguments.add(AstraValue.toJson(value));

            command.append("%ARG")
                    .append(arguments.size())
                    .append("%");

            lastEnd = matcher.end();
        }

        String tail = template.substring(lastEnd);

        if (frame != null) {
            java.util.regex.Matcher localMatcher =
                    java.util.regex.Pattern.compile("%([A-Za-z0-9_]+)%").matcher(tail);
            StringBuilder resolvedTail = new StringBuilder();
            int localLastEnd = 0;

            while (localMatcher.find()) {
                String token = localMatcher.group(1);
                if (Variable.fromString(token) != null) {
                    continue;
                }
                AstraValue localVal = frame.getLocalIgnoreCase(token);
                if (localVal == null || localVal.isNull()) {
                    continue;
                }
                resolvedTail.append(tail, localLastEnd, localMatcher.start());
                arguments.add(AstraValue.toJson(localVal));
                resolvedTail.append("%ARG").append(arguments.size()).append("%");
                localLastEnd = localMatcher.end();
            }
            resolvedTail.append(tail.substring(localLastEnd));
            command.append(resolvedTail);
        } else {
            command.append(tail);
        }

        JsonObject payload = new JsonObject();
        payload.addProperty("command", command.toString().trim());
        payload.add("arguments", arguments);

        return payload;
    }
}