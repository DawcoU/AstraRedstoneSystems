package pl.dawcou.astrars.gates.types.computer.parser;

import pl.dawcou.astrars.gates.types.computer.parser.parsing.*;
import pl.dawcou.astrars.gates.types.computer.parser.instructions.*;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

public class AssemblyParser {

    private final LoadParser loadParser = new LoadParser();
    private final ClearParser clearParser = new ClearParser();
    private final MathParser mathParser = new MathParser();
    private final RunParser runParser = new RunParser();
    private final SetParser setParser = new SetParser();
    private final BooleanParser booleanParser = new BooleanParser();
    private final DeviceCommandParser deviceCommandParser = new DeviceCommandParser();

    public record ParseResult(
            List<AssemblyInstruction> instructions,
            List<ParseError> errors
    ) {
        public boolean isValid() {
            return errors.isEmpty();
        }
    }

    public ParseResult parse(List<String> code) {
        List<AssemblyInstruction> instructions = new ArrayList<>();
        List<ParseError> errors = new ArrayList<>();
        Deque<BlockFrame> blocks = new ArrayDeque<>();

        for (int i = 0; i < code.size(); i++) {
            String rawLine = code.get(i);
            String line = stripComment(rawLine).trim();

            if (line.isEmpty()) {
                continue;
            }

            String[] parts = line.split("\\s+");
            int lineNumber = i + 1;
            String command = parts[0].replaceFirst(":$", "").toUpperCase(Locale.ROOT);

            if (command.equals("IF")) {
                try {
                    String expression = blockExpression(line, "IF");
                    ConditionalJumpInstruction instruction = new ConditionalJumpInstruction(Condition.parse(expression));
                    instructions.add(instruction);
                    blocks.push(new BlockFrame(BlockType.IF, instructions.size() - 1, lineNumber, instruction));
                } catch (IllegalArgumentException exception) {
                    errors.add(new ParseError(lineNumber, exception.getMessage()));
                }
                continue;
            }
            if (command.equals("WHILE")) {
                try {
                    LoopStartInstruction instruction = new LoopStartInstruction(Condition.parse(blockExpression(line, "WHILE")));
                    instructions.add(instruction);
                    blocks.push(new BlockFrame(BlockType.WHILE, instructions.size() - 1, lineNumber, instruction));
                } catch (IllegalArgumentException exception) {
                    errors.add(new ParseError(lineNumber, exception.getMessage()));
                }
                continue;
            }
            if (command.equals("LOOP")) {
                try {
                    String expression = blockExpression(line, "LOOP");
                    int count = Integer.parseInt(expression);
                    if (count < 0) throw new IllegalArgumentException("LOOP count must be zero or greater.");
                    LoopStartInstruction instruction = new LoopStartInstruction(count);
                    instructions.add(instruction);
                    blocks.push(new BlockFrame(BlockType.LOOP, instructions.size() - 1, lineNumber, instruction));
                } catch (IllegalArgumentException exception) {
                    errors.add(new ParseError(lineNumber, "Invalid LOOP count or syntax."));
                }
                continue;
            }
            if (command.equals("ELSE")) {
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
                    instructions.add(endJump);
                    frame.endJumps.add(endJump);
                    frame.branchJump.setFalseTarget(instructions.size());
                    if (elseIf) {
                        ConditionalJumpInstruction nextBranch = new ConditionalJumpInstruction(elseIfCondition);
                        instructions.add(nextBranch);
                        frame.branchJump = nextBranch;
                    } else {
                        frame.hasElse = true;
                    }
                } catch (IllegalArgumentException exception) {
                    errors.add(new ParseError(lineNumber, exception.getMessage()));
                }
                continue;
            }
            if (command.equals("END")) {
                if (!line.equalsIgnoreCase("END")) {
                    errors.add(new ParseError(lineNumber, "Expected END."));
                } else if (blocks.isEmpty()) {
                    errors.add(new ParseError(lineNumber, "END has no matching IF or loop."));
                } else {
                    BlockFrame frame = blocks.pop();
                    if (frame.type == BlockType.IF) {
                        if (!frame.hasElse) frame.branchJump.setFalseTarget(instructions.size());
                        for (JumpInstruction jump : frame.endJumps) jump.setTarget(instructions.size());
                    } else {
                        JumpInstruction back = new JumpInstruction(frame.start);
                        instructions.add(back);
                        int exitTarget = instructions.size();
                        frame.loopStart.setExitTarget(exitTarget);
                        for (JumpInstruction jump : frame.breakJumps) jump.setTarget(exitTarget);
                    }
                }
                continue;
            }
            if (command.equals("BREAK") || command.equals("NEXT")) {
                BlockFrame loop = findLoop(blocks);
                if (parts.length != 1 || loop == null) {
                    errors.add(new ParseError(lineNumber, command + " must be used inside a loop."));
                } else if (command.equals("NEXT")) {
                    instructions.add(new JumpInstruction(loop.start));
                } else {
                    JumpInstruction jump = new JumpInstruction(-1, loop.start);
                    instructions.add(jump);
                    loop.breakJumps.add(jump);
                }
                continue;
            }
            if (command.equals("EXIT")) {
                if (parts.length != 1) errors.add(new ParseError(lineNumber, "EXIT takes no arguments."));
                else instructions.add(new ExitInstruction());
                continue;
            }

            switch (command) {
                case "LOAD" -> loadParser.parse(parts, lineNumber, instructions, errors);
                case "CLEAR" -> {
                    if (deviceCommandParser.isGpioClearCommand(line)) {
                        deviceCommandParser.parse(line, lineNumber, instructions, errors);
                    } else {
                        clearParser.parse(parts, lineNumber, instructions, errors);
                    }
                }
                case "RUN" -> runParser.parse(parts, lineNumber, instructions, errors);
                case "SET" -> {
                    if (deviceCommandParser.isGpioOutputCommand(line)) {
                        deviceCommandParser.parse(line, lineNumber, instructions, errors);
                    } else {
                        setParser.parse(line, lineNumber, instructions, errors);
                    }
                }
                case "AND", "OR", "XOR", "NAND", "NOR", "XNOR", "NOT" -> booleanParser.parse(line, lineNumber, instructions, errors);
                case "READ", "WRITE", "PRINT", "DELETE" -> deviceCommandParser.parse(line, lineNumber, instructions, errors);
                case "ADD", "SUB", "MUL", "DIV", "POW", "MOD", "MIN", "MAX", "SQRT", "ROOT", "AVG", "ABS", "HYPOT"
                        -> mathParser.parse(line, lineNumber, instructions, errors);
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

        return new ParseResult(instructions, errors);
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
