package pl.dawcou.astraRS.gates.types.computer.astraASM.parser;

import pl.dawcou.astraRS.gates.types.computer.astraASM.runtime.ExecutionContext;

public interface AssemblyInstruction {

    void execute(ExecutionContext context);
}