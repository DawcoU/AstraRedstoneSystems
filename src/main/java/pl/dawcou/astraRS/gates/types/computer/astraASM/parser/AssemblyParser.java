package pl.dawcou.astraRS.gates.types.computer.astraASM.parser;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.function.FunctionDefinition;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.call.ReturnInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.flow.ConditionalJumpInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.flow.ExitInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.flow.JumpInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.instructions.flow.LoopStartInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.call.CallParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.call.RunParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.data.*;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.device.DeviceCommandParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.flow.WaitParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.text.GroupParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.text.RegexParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.parsing.text.ReplaceParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.AstraValue;
import pl.dawcou.astraRS.gates.types.computer.astraASM.value.Variable;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class AssemblyParser {

    private static final Pattern FUNC_HEADER = Pattern.compile(
            "(?i)^FUNC\\s+(PUBLIC|PRIVATE)\\s+([A-Za-z0-9_]+)\\s*\\((.*)\\)\\s*:$"
    );

    private final LoadParser loadParser = new LoadParser();
    private final ClearParser clearParser = new ClearParser();
    private final MathParser mathParser = new MathParser();
    private final RunParser runParser = new RunParser();
    private final SetParser setParser = new SetParser();
    private final BooleanParser booleanParser = new BooleanParser();
    private final DeviceCommandParser deviceCommandParser = new DeviceCommandParser();
    private final CallParser callParser = new CallParser();
    private final RegexParser regexParser = new RegexParser();
    private final GroupParser groupParser = new GroupParser();
    private final ReplaceParser replaceParser = new ReplaceParser();
    private final WaitParser waitParser = new WaitParser();

    public record ParseResult(
            List<AssemblyInstruction> instructions,
            List<FunctionDefinition> functions,
            List<ParseError> errors
    ) {
        public ParseResult(List<AssemblyInstruction> instructions, List<ParseError> errors) {
            this(instructions, List.of(), errors);
        }

        public boolean isValid() {
            return errors.isEmpty();
        }
    }

    public ParseResult parse(List<String> code) {
        return parse(code, "__MAIN__");
    }

    public ParseResult parse(List<String> code, String scriptName) {
        List<AssemblyInstruction> instructions = new ArrayList<>();
        List<FunctionDefinition> functions = new ArrayList<>();
        Set<String> seenFunctionNames = new HashSet<>();
        List<ParseError> errors = new ArrayList<>();
        Deque<BlockFrame> blocks = new ArrayDeque<>();

        FunctionBuilder activeFunction = null;

        for (int i = 0; i < code.size(); i++) {
            String rawLine = code.get(i);
            String line = stripComment(rawLine).trim();

            if (line.isEmpty()) {
                continue;
            }

            String[] parts = line.split("\\s+");
            int lineNumber = i + 1;
            String command = parts[0].replaceFirst(":$", "").toUpperCase(Locale.ROOT);

            List<AssemblyInstruction> targetInstructions =
                    activeFunction != null ? activeFunction.body : instructions;

            switch (command) {
                case "FUNC" -> {
                    if (activeFunction != null || !blocks.isEmpty()) {
                        errors.add(new ParseError(lineNumber, "FUNC can only be declared at the top level."));
                        continue;
                    }
                    Matcher matcher = FUNC_HEADER.matcher(line);
                    if (!matcher.matches()) {
                        errors.add(new ParseError(lineNumber, "Expected: FUNC PUBLIC|PRIVATE <name>(<params>):"));
                        continue;
                    }

                    FunctionDefinition.Visibility visibility =
                            FunctionDefinition.Visibility.valueOf(matcher.group(1).toUpperCase(Locale.ROOT));
                    String fnName = matcher.group(2);
                    String normalizedName = fnName.toLowerCase(Locale.ROOT);

                    if (!seenFunctionNames.add(normalizedName)) {
                        errors.add(new ParseError(lineNumber, "Duplicate function name '" + fnName + "' in script."));
                        continue;
                    }

                    List<String> params = new ArrayList<>();
                    String rawParams = matcher.group(3).trim();
                    if (!rawParams.isEmpty()) {
                        for (String rawParam : rawParams.split(",", -1)) {
                            String param = rawParam.trim();
                            if (!param.matches("[A-Za-z0-9_]+")) {
                                errors.add(new ParseError(lineNumber, "Invalid parameter name '" + param + "'. No spaces allowed."));
                                params = null;
                                break;
                            }
                            if (Variable.fromString(param) != null) {
                                errors.add(new ParseError(lineNumber, "Parameter name cannot shadow register '" + param + "'."));
                                params = null;
                                break;
                            }
                            if (params.contains(param)) {
                                errors.add(new ParseError(lineNumber, "Duplicate parameter name '" + param + "'."));
                                params = null;
                                break;
                            }
                            params.add(param);
                        }
                        if (params == null) {
                            continue;
                        }
                    }

                    activeFunction = new FunctionBuilder(fnName, visibility, scriptName, params, lineNumber);
                    continue;
                }
                case "IF" -> {
                    try {
                        String expression = blockExpression(line, "IF");
                        ConditionalJumpInstruction instruction = new ConditionalJumpInstruction(Condition.parse(expression));
                        targetInstructions.add(instruction);
                        blocks.push(new BlockFrame(BlockType.IF, targetInstructions.size() - 1, lineNumber, instruction));
                    } catch (IllegalArgumentException exception) {
                        errors.add(new ParseError(lineNumber, exception.getMessage()));
                    }
                    continue;
                }
                case "WHILE" -> {
                    try {
                        LoopStartInstruction instruction = new LoopStartInstruction(Condition.parse(blockExpression(line, "WHILE")));
                        targetInstructions.add(instruction);
                        blocks.push(new BlockFrame(BlockType.WHILE, targetInstructions.size() - 1, lineNumber, instruction));
                    } catch (IllegalArgumentException exception) {
                        errors.add(new ParseError(lineNumber, exception.getMessage()));
                    }
                    continue;
                }
                case "LOOP" -> {
                    try {
                        String expression = blockExpression(line, "LOOP");
                        int count = Integer.parseInt(expression);
                        if (count < 0) throw new IllegalArgumentException("LOOP count must be zero or greater.");
                        LoopStartInstruction instruction = new LoopStartInstruction(count);
                        targetInstructions.add(instruction);
                        blocks.push(new BlockFrame(BlockType.LOOP, targetInstructions.size() - 1, lineNumber, instruction));
                    } catch (IllegalArgumentException exception) {
                        errors.add(new ParseError(lineNumber, "Invalid LOOP count or syntax."));
                    }
                    continue;
                }
                case "ELSE" -> {
                    if (blocks.isEmpty() || blocks.peek().type != BlockType.IF || blocks.peek().hasElse) {
                        errors.add(new ParseError(lineNumber, "ELSE IF / ELSE must appear inside an IF block and before its final ELSE."));
                        continue;
                    }

                    BlockFrame frame = blocks.peek();
                    String branchLine = line.replaceFirst("\\s*:$", "").trim();
                    boolean elseIf = branchLine.matches("(?i)^ELSE\\s+IF\\s+.+$");
                    boolean plainElse = branchLine.equalsIgnoreCase("ELSE");
                    try {
                        Condition elseIfCondition = null;
                        if (elseIf) {
                            String expression = branchLine.substring("ELSE IF".length()).trim();
                            if (expression.isEmpty()) throw new IllegalArgumentException("Missing ELSE IF condition.");
                            elseIfCondition = Condition.parse(expression);
                        } else if (!plainElse) {
                            errors.add(new ParseError(lineNumber, "Expected ELSE IF <condition> or ELSE (with an optional colon)."));
                            continue;
                        }
                        JumpInstruction endJump = new JumpInstruction();
                        targetInstructions.add(endJump);
                        frame.endJumps.add(endJump);
                        frame.branchJump.setFalseTarget(targetInstructions.size());
                        if (elseIf) {
                            ConditionalJumpInstruction nextBranch = new ConditionalJumpInstruction(elseIfCondition);
                            targetInstructions.add(nextBranch);
                            frame.branchJump = nextBranch;
                        } else {
                            frame.hasElse = true;
                        }
                    } catch (IllegalArgumentException exception) {
                        errors.add(new ParseError(lineNumber, exception.getMessage()));
                    }
                    continue;
                }
                case "END" -> {
                    if (!line.equalsIgnoreCase("END")) {
                        errors.add(new ParseError(lineNumber, "Expected END."));
                    } else if (blocks.isEmpty()) {
                        if (activeFunction != null) {
                            functions.add(activeFunction.build());
                            activeFunction = null;
                        } else {
                            errors.add(new ParseError(lineNumber, "END has no matching block."));
                        }
                    } else {
                        BlockFrame frame = blocks.pop();
                        if (frame.type == BlockType.IF) {
                            if (!frame.hasElse) frame.branchJump.setFalseTarget(targetInstructions.size());
                            for (JumpInstruction jump : frame.endJumps) jump.setTarget(targetInstructions.size());
                        } else {
                            JumpInstruction back = new JumpInstruction(frame.start);
                            targetInstructions.add(back);
                            int exitTarget = targetInstructions.size();
                            Objects.requireNonNull(frame.loopStart).setExitTarget(exitTarget);
                            for (JumpInstruction jump : frame.breakJumps) jump.setTarget(exitTarget);
                        }
                    }
                    continue;
                }
                case "BREAK", "NEXT" -> {
                    BlockFrame loop = findLoop(blocks);
                    if (parts.length != 1 || loop == null) {
                        errors.add(new ParseError(lineNumber, command + " must be used inside a loop."));
                    } else if (command.equals("NEXT")) {
                        targetInstructions.add(new JumpInstruction(loop.start));
                    } else {
                        JumpInstruction jump = new JumpInstruction(-1, loop.start);
                        targetInstructions.add(jump);
                        loop.breakJumps.add(jump);
                    }
                    continue;
                }
                case "EXIT" -> {
                    if (parts.length != 1) errors.add(new ParseError(lineNumber, "EXIT takes no arguments."));
                    else targetInstructions.add(new ExitInstruction());
                    continue;
                }
                case "RETURN" -> {
                    if (activeFunction == null) {
                        errors.add(new ParseError(lineNumber, "RETURN can only be used inside a FUNC block."));
                        continue;
                    }
                    parseReturn(line, lineNumber, activeFunction, targetInstructions, errors);
                    continue;
                }
            }

            switch (command) {
                case "LOAD" -> loadParser.parse(parts, lineNumber, targetInstructions, errors);

                case "CLEAR" -> {
                    if (deviceCommandParser.isGpioClearCommand(line)) {
                        deviceCommandParser.parse(line, lineNumber, targetInstructions, errors);
                    } else {
                        clearParser.parse(parts, lineNumber, targetInstructions, errors);
                    }
                }

                case "RUN" -> runParser.parse(parts, lineNumber, targetInstructions, errors);

                case "CALL" -> callParser.parse(line, lineNumber, targetInstructions, errors);

                case "SET" -> {
                    if (deviceCommandParser.isGpioOutputCommand(line)) {
                        deviceCommandParser.parse(line, lineNumber, targetInstructions, errors);
                    } else {
                        setParser.parse(line, lineNumber, targetInstructions, errors);
                    }
                }

                case "AND", "OR", "XOR", "NAND", "NOR", "XNOR", "NOT" -> booleanParser.parse(line, lineNumber, targetInstructions, errors);

                case "READ", "WRITE", "PRINT", "DELETE", "SHUTDOWN", "RESTART" ->
                        deviceCommandParser.parse(line, lineNumber, targetInstructions, errors);

                case "WAIT" -> {
                    if (line.matches("(?i)^WAIT\\s+[0-9]+\\s+.*$")) {
                        waitParser.parse(line, lineNumber, targetInstructions, errors);
                    } else {
                        deviceCommandParser.parse(line, lineNumber, targetInstructions, errors);
                    }
                }

                case "ADD", "SUB", "MUL", "DIV", "POW", "MOD", "MIN", "MAX", "SQRT", "ROOT", "AVG", "ABS", "HYPOT"
                        -> mathParser.parse(line, lineNumber, targetInstructions, errors);

                case "REGEX" -> regexParser.parse(line, lineNumber, targetInstructions, errors);

                case "GROUP" -> groupParser.parse(line, lineNumber, targetInstructions, errors);

                case "REPLACE" -> replaceParser.parse(line, lineNumber, targetInstructions, errors);

                default -> errors.add(new ParseError(
                        lineNumber,
                        "Unknown instruction '" + parts[0] + "'."
                ));
            }
        }

        while (!blocks.isEmpty()) {
            BlockFrame frame = blocks.removeLast();
            errors.add(new ParseError(frame.line, "Missing END for " + frame.type.name() + " block."));
        }

        if (activeFunction != null) {
            errors.add(new ParseError(activeFunction.line, "Missing END for FUNC block '" + activeFunction.name + "'."));
        }

        return new ParseResult(instructions, functions, errors);
    }

    private static void parseReturn(
            String line,
            int lineNumber,
            FunctionBuilder activeFunction,
            List<AssemblyInstruction> targetInstructions,
            List<ParseError> errors
    ) {
        String expr = line.substring("RETURN".length()).trim();
        if (expr.isEmpty()) {
            targetInstructions.add(new ReturnInstruction(null, null, null));
            return;
        }
        activeFunction.hasReturn = true;

        for (String param : activeFunction.parameters) {
            if (param.equalsIgnoreCase(expr)) {
                targetInstructions.add(new ReturnInstruction(null, param, null));
                return;
            }
        }

        Variable reg = Variable.fromString(expr);
        if (reg != null) {
            targetInstructions.add(new ReturnInstruction(reg, null, null));
            return;
        }

        if (expr.matches("[01]{8}")) {
            AstraValue bytesVal = new AstraValue.BytesValue(new byte[] { (byte) Integer.parseInt(expr, 2) });
            targetInstructions.add(new ReturnInstruction(null, null, bytesVal));
            return;
        }

        try {
            JsonElement element = JsonParser.parseString(expr);
            if (!element.isJsonPrimitive()) {
                throw new IllegalArgumentException();
            }
            targetInstructions.add(new ReturnInstruction(null, null, AstraValue.fromJson(element)));
        } catch (RuntimeException ex) {
            errors.add(new ParseError(lineNumber, "Invalid RETURN value '" + expr + "'."));
        }
    }

    private static String blockExpression(String line, String keyword) {
        String expression = line.substring(keyword.length()).trim();
        if (!expression.endsWith(":")) throw new IllegalArgumentException("Expected " + keyword + " <condition/count>:");
        expression = expression.substring(0, expression.length() - 1).trim();
        if (expression.isEmpty()) throw new IllegalArgumentException("Missing " + keyword + " condition/count.");
        return expression;
    }

    private static String stripComment(String line) {
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char current = line.charAt(i);
            if (current == '"' && !isEscaped(line, i)) quoted = !quoted;
            else if (current == '#' && !quoted) return line.substring(0, i);
        }
        return line;
    }

    private static boolean isEscaped(String text, int index) {
        int backslashes = 0;
        for (int i = index - 1; i >= 0 && text.charAt(i) == '\\'; i--) backslashes++;
        return backslashes % 2 != 0;
    }

    private static BlockFrame findLoop(Deque<BlockFrame> blocks) {
        for (BlockFrame frame : blocks) {
            if (frame.type == BlockType.WHILE || frame.type == BlockType.LOOP) return frame;
        }
        return null;
    }

    private enum BlockType { IF, WHILE, LOOP }

    private static final class FunctionBuilder {
        private final String name;
        private final FunctionDefinition.Visibility visibility;
        private final String ownerScript;
        private final List<String> parameters;
        private final int line;
        private final List<AssemblyInstruction> body = new ArrayList<>();
        private boolean hasReturn;

        private FunctionBuilder(
                String name,
                FunctionDefinition.Visibility visibility,
                String ownerScript,
                List<String> parameters,
                int line
        ) {
            this.name = name;
            this.visibility = visibility;
            this.ownerScript = ownerScript;
            this.parameters = parameters;
            this.line = line;
        }

        private FunctionDefinition build() {
            return new FunctionDefinition(name, visibility, ownerScript, parameters, List.copyOf(body), hasReturn);
        }
    }

    private static final class BlockFrame {
        private final BlockType type;
        private final int start;
        private final int line;
        private ConditionalJumpInstruction branchJump;
        private final LoopStartInstruction loopStart;
        private final List<JumpInstruction> breakJumps = new ArrayList<>();
        private final List<JumpInstruction> endJumps = new ArrayList<>();
        private boolean hasElse;

        private BlockFrame(BlockType type, int start, int line, ConditionalJumpInstruction ifJump) {
            this.type = type; this.start = start; this.line = line; this.branchJump = ifJump; this.loopStart = null;
        }

        private BlockFrame(BlockType type, int start, int line, LoopStartInstruction loopStart) {
            this.type = type; this.start = start; this.line = line; this.branchJump = null; this.loopStart = loopStart;
        }
    }
}