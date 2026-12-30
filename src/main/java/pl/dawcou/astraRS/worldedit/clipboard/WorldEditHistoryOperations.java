package pl.dawcou.astraRS.worldedit.clipboard;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.entity.Player;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.worldedit.data.WorldEditGateData;

import java.util.ArrayList;
import java.util.List;

final class WorldEditHistoryOperations extends WorldEditOperationSupport {
    WorldEditHistoryOperations(AstraRS plugin, WorldEditGateData data) {
        super(plugin, data);
    }

    // --------------------------------------------------
    // Undo and redo
    // --------------------------------------------------

    void execute(org.bukkit.entity.Player player, Player actor, LocalSession session,
                         String[] args, boolean undo, Runnable next) {
        if (args.length > 2) {
            throw new IllegalArgumentException("Only undo/redo for your own session is supported.");
        }

        int count = args.length == 2 ? Math.max(1, Integer.parseInt(args[1])) : 1;

        List<EditSession> completed = new ArrayList<>();

        runEdit(() -> {
            for (int i = 0; i < count; i++) {
                EditSession edit = undo ? session.undo(session.getBlockBag(actor), actor) : session.redo(session.getBlockBag(actor), actor);

                if (edit == null) {
                    break;
                }

                completed.add(edit);

                WorldEdit.getInstance().flushBlockBag(actor, edit);
            }
        }, () -> {
            completed.forEach(edit -> data.restore(edit, undo));

            message(player, undo ? "undone" : "redone", "%count%", String.valueOf(completed.size()));
        }, error -> message(player, "error", "%error%", String.valueOf(error.getMessage())), next);
    }
}
