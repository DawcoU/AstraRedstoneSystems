package pl.dawcou.astraRS.gates.types.computer.astraASM.script;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.gates.types.computer.astraASM.function.FunctionDefinition;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyInstruction;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.AssemblyParser;
import pl.dawcou.astraRS.gates.types.computer.astraASM.parser.ParseError;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Reads and parses external AstraASM scripts from the plugin's scripts folder. */
public class ScriptLoader {

    private final Path scriptsFolder;

    public ScriptLoader(AstraRS plugin) {
        this.scriptsFolder = plugin.getDataFolder().toPath()
                .resolve("scripts")
                .toAbsolutePath()
                .normalize();
    }

    public LoadResult load(String scriptName) {
        Path scriptFile = scriptsFolder.resolve(scriptName + ".ars").normalize();

        if (!scriptFile.startsWith(scriptsFolder) || !Files.isRegularFile(scriptFile)) {
            return LoadResult.failure("External script not found: " + scriptName + ".ars");
        }

        List<String> lines;
        try {
            lines = Files.readAllLines(scriptFile, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            return LoadResult.failure(
                    "Failed to read script '" + scriptName + ".ars': " + exception.getMessage()
            );
        }

        AssemblyParser.ParseResult parseResult = new AssemblyParser().parse(lines, scriptName);
        if (!parseResult.isValid()) {
            ParseError error = parseResult.errors().get(0);
            return LoadResult.failure(
                    "Parse error in script '" + scriptName + ".ars' at line "
                            + error.line() + ": " + error.message()
            );
        }

        return LoadResult.success(parseResult.instructions(), parseResult.functions());
    }

    public record LoadResult(
            List<AssemblyInstruction> instructions,
            List<FunctionDefinition> functions,
            String error
    ) {
        public boolean isSuccessful() {
            return error == null;
        }

        private static LoadResult success(
                List<AssemblyInstruction> instructions,
                List<FunctionDefinition> functions
        ) {
            return new LoadResult(List.copyOf(instructions), List.copyOf(functions), null);
        }

        private static LoadResult failure(String error) {
            return new LoadResult(List.of(), List.of(), error);
        }
    }
}