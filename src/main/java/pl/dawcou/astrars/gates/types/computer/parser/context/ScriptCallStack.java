package pl.dawcou.astrars.gates.types.computer.parser.context;

import pl.dawcou.astrars.gates.types.computer.parser.CallFrame;

import java.util.ArrayDeque;
import java.util.Deque;

public class ScriptCallStack {

    private final Deque<CallFrame> frames = new ArrayDeque<>();

    public void push(CallFrame frame) {
        frames.push(frame);
    }

    public CallFrame peek() {
        return frames.peek();
    }

    public CallFrame pop() {
        return frames.isEmpty() ? null : frames.pop();
    }

    public boolean isEmpty() {
        return frames.isEmpty();
    }

    public int size() {
        return frames.size();
    }

    public void clear() {
        frames.clear();
    }
}
