package pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.device;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.device.DeviceCommandInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.device.ReadDeviceInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.device.WaitDeviceInstruction;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DeviceCommandParser {
    private static final Pattern GPIO_READ = Pattern.compile("(?i)^READ\\s+INPUT\\s+(FRONT|LEFT|RIGHT)\\s+TO\\s+(R(?:[1-9]|1[0-6]))\\s+IN\\s+((?:GPIO|DATA_GPIO)_[1-9][0-9]*)$");
    private static final Pattern DATA_GPIO_OUTPUT = Pattern.compile("(?i)^SET\\s+(.+)\\s+TO\\s+OUTPUT\\s+(FRONT|LEFT|RIGHT)\\s+IN\\s+(DATA_GPIO_[1-9][0-9]*)$");
    private static final Pattern DATA_GPIO_CLEAR = Pattern.compile("(?i)^(?:DELETE|CLEAR)\\s+OUTPUT\\s+(FRONT|LEFT|RIGHT)\\s+IN\\s+(DATA_GPIO_[1-9][0-9]*)$");
    private static final Pattern GPIO_OUTPUT = Pattern.compile("(?i)^SET\\s+(HIGH|LOW)\\s+TO\\s+OUTPUT\\s+(FRONT|LEFT|RIGHT)\\s+IN\\s+(GPIO_[1-9][0-9]*)$");
    private static final Pattern READ = Pattern.compile("(?i)^READ\\s+SECTOR\\s+([1-9][0-9]*)\\s+TO\\s+(R(?:[1-9]|1[0-6]))\\s+IN\\s+(HDD_[1-9][0-9]*)$");
    private static final Pattern WRITE = Pattern.compile("(?i)^WRITE\\s+(.+)\\s+TO\\s+SECTOR\\s+([1-9][0-9]*)\\s+IN\\s+(HDD_[1-9][0-9]*)$");
    private static final Pattern DELETE = Pattern.compile("(?i)^DELETE\\s+SECTOR\\s+([1-9][0-9]*)\\s+IN\\s+(HDD_[1-9][0-9]*)$");
    private static final Pattern PRINT = Pattern.compile("(?i)^PRINT\\s+(.+)\\s+IN\\s+(MONITOR_[1-9][0-9]*)$");
    private static final Pattern WAIT_DEVICE = Pattern.compile("(?i)^WAIT\\s+TO\\s+([A-Z][A-Z_]*_[1-9][0-9]*)$");
    private static final Pattern READ_DEVICE = Pattern.compile("(?i)^READ\\s+([A-Z][A-Z_]*_[1-9][0-9]*)\\s+TO\\s+(R(?:[1-9]|1[0-6]))$");
    private static final Pattern MOTHERBOARD_COMMAND =
            Pattern.compile("(?i)^(SHUTDOWN|RESTART)\\s+IN\\s+(MOTHERBOARD_[1-9][0-9]*)$");

    public boolean isGpioOutputCommand(String line) {
        return line.trim().matches("(?is)^SET\\s+.+\\s+TO\\s+OUTPUT(?:\\s+(?:FRONT|LEFT|RIGHT))?\\s+IN\\s+(?:DATA_GPIO|GPIO)_[1-9][0-9]*$");
    }

    public boolean isGpioClearCommand(String line) {
        return line.trim().matches("(?i)^(?:CLEAR|DELETE)\\s+OUTPUT\\b.*");
    }

    public void parse(String line, int lineNumber, List<AssemblyInstruction> instructions, List<ParseError> errors) {
        Matcher matcher = MOTHERBOARD_COMMAND.matcher(line);
        if (matcher.matches()) {
            instructions.add(new DeviceCommandInstruction(
                    matcher.group(1).toUpperCase(Locale.ROOT),
                    matcher.group(2).toUpperCase(Locale.ROOT),
                    null,
                    null,
                    false
            ));
            return;
        }

        matcher = WAIT_DEVICE.matcher(line);
        if (matcher.matches()) {
            instructions.add(new WaitDeviceInstruction(matcher.group(1).toUpperCase(Locale.ROOT)));
            return;
        }

        matcher = READ_DEVICE.matcher(line);
        if (matcher.matches()) {
            instructions.add(new ReadDeviceInstruction(matcher.group(1).toUpperCase(Locale.ROOT), Variable.fromString(matcher.group(2))));
            return;
        }

        matcher = GPIO_READ.matcher(line);
        if (matcher.matches()) {
            instructions.add(new DeviceCommandInstruction(
                    "READ INPUT " + matcher.group(1).toUpperCase(Locale.ROOT),
                    matcher.group(3).toUpperCase(Locale.ROOT),
                    null,
                    Variable.fromString(matcher.group(2)),
                    true
            ));
            return;
        }

        matcher = DATA_GPIO_OUTPUT.matcher(line);
        if (matcher.matches()) {
            addValueCommand(matcher.group(1), "SET %", " TO OUTPUT " + matcher.group(2).toUpperCase(Locale.ROOT), matcher.group(3), lineNumber, instructions, errors);
            return;
        }

        matcher = DATA_GPIO_CLEAR.matcher(line);
        if (matcher.matches()) {
            instructions.add(new DeviceCommandInstruction("CLEAR OUTPUT " + matcher.group(1).toUpperCase(Locale.ROOT),
                    matcher.group(2).toUpperCase(Locale.ROOT), null, null, true));
            return;
        }

        matcher = GPIO_OUTPUT.matcher(line);
        if (matcher.matches()) {
            instructions.add(new DeviceCommandInstruction(
                    "SET " + matcher.group(1).toUpperCase(Locale.ROOT)
                            + " TO OUTPUT " + matcher.group(2).toUpperCase(Locale.ROOT),
                    matcher.group(3).toUpperCase(Locale.ROOT),
                    null,
                    null,
                    true
            ));
            return;
        }

        matcher = READ.matcher(line);
        if (matcher.matches()) {
            instructions.add(new DeviceCommandInstruction("READ " + matcher.group(1), matcher.group(3).toUpperCase(Locale.ROOT), null, Variable.fromString(matcher.group(2)), true));
            return;
        }

        matcher = WRITE.matcher(line);
        if (matcher.matches()) {
            addValueCommand(matcher.group(1), "WRITE %", " IN " + matcher.group(2), matcher.group(3), lineNumber, instructions, errors);
            return;
        }

        matcher = DELETE.matcher(line);
        if (matcher.matches()) {
            instructions.add(new DeviceCommandInstruction("DELETE " + matcher.group(1), matcher.group(2).toUpperCase(Locale.ROOT), null, null, true));
            return;
        }

        matcher = PRINT.matcher(line);
        if (matcher.matches()) {
            String value = matcher.group(1).trim();
            String id = matcher.group(2).toUpperCase(Locale.ROOT);
            if (value.startsWith("\"") && value.endsWith("\"")) {
                instructions.add(new DeviceCommandInstruction("PRINT " + value, id, null, null, false));
            } else if (Variable.fromString(value) != null) {
                Variable source = Variable.fromString(value);
                instructions.add(new DeviceCommandInstruction("PRINT %" + source + "%", id, source, null, false));
            } else {
                try {
                    instructions.add(new DeviceCommandInstruction("PRINT %ARG1%", id, null, null, false, parseLiteral(value)));
                } catch (RuntimeException exception) {
                    errors.add(new ParseError(lineNumber, "Expected a register, number, boolean or quoted string."));
                }
            }
            return;
        }

        errors.add(new ParseError(lineNumber, "Invalid device command. Expected READ/WRITE/DELETE SECTOR ... IN HDD_<ID>, PRINT \"text\" IN MONITOR_<ID>, or GPIO READ INPUT / SET HIGH|LOW TO OUTPUT syntax."));
    }

    private void addValueCommand(String value, String prefix, String suffix, String recipient, int line,
                                 List<AssemblyInstruction> instructions, List<ParseError> errors) {
        Variable source = Variable.fromString(value);
        String id = recipient.toUpperCase(Locale.ROOT);
        if (source != null) {
            instructions.add(new DeviceCommandInstruction(prefix + source + "%" + suffix, id, source, null, true));
            return;
        }
        String raw = value.trim();
        try {
            JsonElement literal = parseLiteral(raw);
            String command = prefix.substring(0, prefix.length() - 1) + "%ARG1%" + suffix;
            instructions.add(new DeviceCommandInstruction(command, id, null, null, true, literal));
        } catch (RuntimeException exception) {
            errors.add(new ParseError(line, "Expected a register, number, boolean or quoted string."));
        }
    }

    private JsonElement parseLiteral(String raw) {
        if (!raw.matches("(?s)\"(?:\\\\.|[^\"\\\\])*\"|(?i:true|false)|-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?")) {
            throw new IllegalArgumentException();
        }
        return JsonParser.parseString(raw);
    }
}
