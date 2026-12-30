package pl.dawcou.astraRS.worldedit.clipboard;

import com.google.gson.JsonObject;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.math.Vector3;
import com.sk89q.worldedit.math.transform.Transform;
import com.sk89q.worldedit.regions.Region;

import org.bukkit.block.BlockFace;

import pl.dawcou.astraRS.worldedit.data.WorldEditGateData.Template;
import pl.dawcou.astraRS.worldedit.data.WorldEditGateData;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

final class WorldEditTransforms {
    private WorldEditTransforms() {}

    // --------------------------------------------------
    // Positions and supported block transforms
    // --------------------------------------------------

    public static BlockVector3 transformPosition(Transform transform, BlockVector3 relative, BlockVector3 target) {
        Vector3 v = transform.apply(relative.toVector3());

        return target.add(v.toBlockPoint());
    }

    record Bounds(BlockVector3 min, BlockVector3 max) {}

    static Bounds bounds(Transform transform, Region region, BlockVector3 origin, BlockVector3 target) {
        BlockVector3 min = region.getMinimumPoint();

        BlockVector3 max = region.getMaximumPoint();

        BlockVector3 low = null;

        BlockVector3 high = null;

        for (int x : new int[]{min.x(), max.x()}) {
            for (int y : new int[]{min.y(), max.y()}) {
                for (int z : new int[]{min.z(), max.z()}) {
                    BlockVector3 point = transformPosition(transform, BlockVector3.at(x, y, z).subtract(origin), target);

                    low = low == null ? point : low.getMinimum(point);

                    high = high == null ? point : high.getMaximum(point);
                }
            }
        }

        return new Bounds(low, high);
    }

    public static void requireBlockTransform(Transform transform) {
        Vector3 zero = transform.apply(Vector3.ZERO);

        Set<String> axes = new HashSet<>();

        for (Vector3 axis : new Vector3[]{Vector3.at(1, 0, 0), Vector3.at(0, 1, 0), Vector3.at(0, 0, 1)}) {
            Vector3 v = transform.apply(axis).subtract(zero);

            int x = (int) Math.round(v.x()), y = (int) Math.round(v.y()), z = (int) Math.round(v.z());

            if (Math.abs(v.x() - x) > 0.000001 || Math.abs(v.y() - y) > 0.000001
                    || Math.abs(v.z() - z) > 0.000001 || Math.abs(x) + Math.abs(y) + Math.abs(z) != 1
                    || !axes.add(Math.abs(x) + "_" + Math.abs(y) + "_" + Math.abs(z))) {
                throw new IllegalArgumentException("Gate rotations must be multiples of 90 degrees.");
            }
        }

        if (zero.length() > 0.000001) {
            throw new IllegalArgumentException("Unsupported clipboard transform.");
        }
    }

    // --------------------------------------------------
    // Gate output directions
    // --------------------------------------------------

    public static Template transformTemplate(Template template, Transform transform) {
        JsonObject data = WorldEditGateData.clean(template.data());

        if (data.has("direction") && !data.get("direction").isJsonNull()) {
            BlockFace face = BlockFace.valueOf(data.get("direction").getAsString().toUpperCase(Locale.ROOT));

            Vector3 v = transform.apply(Vector3.at(face.getModX(), face.getModY(), face.getModZ()))
                    .subtract(transform.apply(Vector3.ZERO));

            int x = (int) Math.round(v.x()), y = (int) Math.round(v.y()), z = (int) Math.round(v.z());

            if (y != 0 || Math.abs(x) + Math.abs(z) != 1) {
                throw new IllegalArgumentException("Gates do not support vertical output directions.");
            }

            String direction = x == 1 ? "EAST" : x == -1 ? "WEST" : z == 1 ? "SOUTH" : "NORTH";

            data.addProperty("direction", direction);
        }

        return new Template(template.type(), data);
    }
}
