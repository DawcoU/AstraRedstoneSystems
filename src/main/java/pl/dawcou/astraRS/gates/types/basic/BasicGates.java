package pl.dawcou.astraRS.gates.types.basic;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.file.GateDataManager;
import pl.dawcou.astraRS.gates.data.GateContextFactory;
import pl.dawcou.astraRS.gates.data.GateValidator;
import pl.dawcou.astraRS.gates.utils.GateUtils;

import java.util.Map;
import java.util.Set;

public class BasicGates {

    private final AstraRS plugin;
    private final GateValidator validator;

    private static final Set<String> HANDLED_TYPES = Set.of(
            "OR", "NOR", "AND", "NAND", "XOR", "XNOR",
            "NOT", "BUFFER", "IMPLY", "NIMPLY", "MUX"
    );

    public BasicGates(AstraRS plugin, GateValidator validator) {
        this.plugin = plugin;
        this.validator = validator;
    }

    // ============================================================
    // GŁÓWNA PĘTLA BRAMEK LOGICZNYCH
    // ============================================================

    public void runBasicGates() {
        GateDataManager manager = plugin.getGateDataManager();
        JsonObject gatesSection = manager.getGates();

        if (gatesSection == null) return;

        for (Map.Entry<String, JsonElement> entry : gatesSection.entrySet()) {
            GateContextFactory.createAndRun(entry, validator, plugin, ctx -> {
                if (ctx == null) return;

                // Jeśli typ bramki nie pasuje do naszej listy — wypad z pętli
                if (!HANDLED_TYPES.contains(ctx.type())) return;
                GateUtils.spawnGateParticles(ctx);

                // ----------------------------------------------------
                // ODCZYT WEJŚĆ
                // ----------------------------------------------------

                boolean pBack = ctx.powerBack();
                boolean pLeft = ctx.powerLeft();
                boolean pRight = ctx.powerRight();

                // ----------------------------------------------------
                // LOGIKA BRAMEK
                // ----------------------------------------------------

                boolean newState = switch (ctx.type()) {
                    case "NOT" -> !pBack;

                    case "OR" -> (ctx.inputs() == 3)
                            ? (pRight || pLeft || pBack)
                            : (pRight || pLeft);

                    case "NOR" -> (ctx.inputs() == 3)
                            ? !(pRight || pLeft || pBack)
                            : !(pRight || pLeft);

                    case "AND" -> (ctx.inputs() == 3)
                            ? (pRight && pLeft && pBack)
                            : (pRight && pLeft);

                    case "NAND" -> (ctx.inputs() == 3)
                            ? !(pRight && pLeft && pBack)
                            : !(pRight && pLeft);

                    case "XOR" -> (ctx.inputs() == 3)
                            ? (pRight ^ pLeft ^ pBack)
                            : (pRight ^ pLeft);

                    case "XNOR" -> (ctx.inputs() == 3)
                            ? (pRight ^ pLeft) == pBack
                            : (pRight == pLeft);

                    case "IMPLY" -> !pBack || (pRight || pLeft);

                    case "NIMPLY" -> pBack && !(pRight || pLeft);

                    case "BUFFER" -> pBack;

                    case "MUX" -> pBack ? pRight : pLeft;

                    default -> ctx.currentState();
                };


                // ----------------------------------------------------
                // AKTUALIZACJA WYJŚCIA
                // ----------------------------------------------------

                JsonElement lastOut = manager.getElement(ctx.json(), "out");
                boolean outputChanged = lastOut == null
                        || !lastOut.isJsonPrimitive()
                        || !lastOut.getAsJsonPrimitive().isBoolean()
                        || lastOut.getAsBoolean() != newState;

                // Zapisujemy wynik logiczny w polu out.
                if (outputChanged) {
                    manager.setGateField(ctx.json(), "out", newState);
                }

                GateUtils.syncOutput(
                        plugin,
                        ctx.json(),
                        ctx,
                        ctx.key(),
                        newState,
                        outputChanged
                );

            });
        }
    }
}
