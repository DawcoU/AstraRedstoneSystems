package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.device;

import java.util.ArrayList;
import java.util.List;

public final class QuotedArgs {

    public record Result(List<String> quoted, String remainder) {}

    private QuotedArgs() {}

    public static Result extract(String input, int count) {
        List<String> values = new ArrayList<>(count);
        int i = 0;
        int n = input.length();

        for (int arg = 0; arg < count; arg++) {
            while (i < n && Character.isWhitespace(input.charAt(i))) {
                i++;
            }
            if (i >= n || input.charAt(i) != '"') {
                return null;
            }
            i++;

            StringBuilder sb = new StringBuilder();
            boolean closed = false;
            while (i < n) {
                char c = input.charAt(i);
                if (c == '\\' && i + 1 < n && input.charAt(i + 1) == '"') {
                    sb.append('"');
                    i += 2;
                    continue;
                }
                if (c == '"') {
                    closed = true;
                    i++;
                    break;
                }
                sb.append(c);
                i++;
            }
            if (!closed) {
                return null;
            }
            values.add(sb.toString());

            while (i < n && Character.isWhitespace(input.charAt(i))) {
                i++;
            }
            if (arg < count - 1) {
                if (i >= n || input.charAt(i) != ',') {
                    return null;
                }
                i++;
            }
        }

        return new Result(values, input.substring(i).trim());
    }

    public static List<String> splitTopLevel(String input, char delimiter) {
        List<String> parts = new ArrayList<>();
        if (input == null || input.isEmpty()) {
            return parts;
        }

        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '\\' && i + 1 < input.length() && input.charAt(i + 1) == '"') {
                current.append(c).append('"');
                i++;
                continue;
            }
            if (c == '"') {
                inQuotes = !inQuotes;
                current.append(c);
                continue;
            }
            if (c == delimiter && !inQuotes) {
                parts.add(current.toString());
                current.setLength(0);
                continue;
            }
            current.append(c);
        }

        parts.add(current.toString());
        return parts;
    }
}