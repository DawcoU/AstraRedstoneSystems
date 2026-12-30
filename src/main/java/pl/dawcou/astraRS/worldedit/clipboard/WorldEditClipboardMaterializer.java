package pl.dawcou.astraRS.worldedit.clipboard;

import com.sk89q.worldedit.extent.clipboard.BlockArrayClipboard;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.session.ClipboardHolder;

import pl.dawcou.astraRS.worldedit.data.WorldEditGateData.Template;

import java.util.HashMap;
import java.util.Map;

public final class WorldEditClipboardMaterializer {
    private WorldEditClipboardMaterializer() {}

    // --------------------------------------------------
    // Apply clipboard transforms before writing a schematic
    // --------------------------------------------------

    public record Materialized(Clipboard clipboard, Map<BlockVector3, Template> templates) {}

    public static Materialized materialize(ClipboardHolder holder, Map<BlockVector3, Template> templates) throws Exception {
        Clipboard source = holder.getClipboard();

        if (holder.getTransform().isIdentity()) {
            return new Materialized(source, templates);
        }

        if (!templates.isEmpty()) {
            WorldEditTransforms.requireBlockTransform(holder.getTransform());
        }

        BlockVector3 origin = source.getOrigin();

        WorldEditTransforms.Bounds bounds = WorldEditTransforms.bounds(
                holder.getTransform(), source.getRegion(), origin, origin);

        BlockArrayClipboard result = new BlockArrayClipboard(new CuboidRegion(bounds.min(), bounds.max()));

        result.setOrigin(origin);

        Map<BlockVector3, Template> transformed = new HashMap<>();

        templates.forEach((pos, template) -> transformed.put(
                WorldEditTransforms.transformPosition(holder.getTransform(), pos.subtract(origin), origin),
                WorldEditTransforms.transformTemplate(template, holder.getTransform())));

        Operations.complete(holder.createPaste(result)
                .to(origin)
                .ignoreAirBlocks(false)
                .ignoreStructureVoidBlocks(false)
                .copyEntities(true)
                .copyBiomes(true)
                .build());

        return new Materialized(result, transformed);
    }
}
