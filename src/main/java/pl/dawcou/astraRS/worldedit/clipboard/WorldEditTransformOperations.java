package pl.dawcou.astraRS.worldedit.clipboard;

import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.math.Vector3;
import com.sk89q.worldedit.math.transform.AffineTransform;
import com.sk89q.worldedit.session.ClipboardHolder;

import org.bukkit.block.BlockFace;

import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.worldedit.data.WorldEditGateData;

import java.util.Locale;

final class WorldEditTransformOperations extends WorldEditOperationSupport {
    WorldEditTransformOperations(AstraRS plugin, WorldEditGateData data) {
        super(plugin, data);
    }

    // --------------------------------------------------
    // Rotate and flip the clipboard
    // --------------------------------------------------

    void execute(org.bukkit.entity.Player player, LocalSession session, String[] args) throws Exception {
        ClipboardHolder holder = session.getClipboard();

        AffineTransform transform = new AffineTransform();

        if (args[0].equalsIgnoreCase("rotate")) {
            if (args.length < 2 || args.length > 4) {
                throw new IllegalArgumentException("Usage: //rotate <Y> [X] [Z]");
            }

            double[] angles = new double[3];

            for (int i = 1; i < args.length; i++) {
                angles[i - 1] = Double.parseDouble(args[i]);

                if (!Double.isFinite(angles[i - 1])) {
                    throw new IllegalArgumentException("Invalid rotation angle.");
                }
            }

            if (!data.templates(holder.getClipboard()).isEmpty()
                    && (angles[0] % 90 != 0 || angles[1] % 90 != 0 || angles[2] % 90 != 0)) {
                throw new IllegalArgumentException("Gate rotations must be multiples of 90 degrees.");
            }

            transform = transform.rotateY(-angles[0]).rotateX(-angles[1]).rotateZ(-angles[2]);
        } else {
            if (args.length > 2) {
                throw new IllegalArgumentException("Usage: //flip [direction]");
            }

            String direction = args.length == 2 ? args[1].toLowerCase(Locale.ROOT) : "me";

            BlockFace face = switch (direction) {
                case "n", "north" -> BlockFace.NORTH;

                case "s", "south" -> BlockFace.SOUTH;

                case "e", "east" -> BlockFace.EAST;

                case "w", "west" -> BlockFace.WEST;

                case "u", "up" -> BlockFace.UP;

                case "d", "down" -> BlockFace.DOWN;

                case "me" -> {
                    var v = player.getLocation().getDirection();

                    double x = Math.abs(v.getX()), y = Math.abs(v.getY()), z = Math.abs(v.getZ());

                    yield y > x && y > z ? (v.getY() > 0 ? BlockFace.UP : BlockFace.DOWN)
                            : x > z ? (v.getX() > 0 ? BlockFace.EAST : BlockFace.WEST)
                            : (v.getZ() > 0 ? BlockFace.SOUTH : BlockFace.NORTH);
                }

                default -> throw new IllegalArgumentException("Invalid direction.");
            };

            transform = transform.scale(Vector3.at(1 - 2 * Math.abs(face.getModX()),
                    1 - 2 * Math.abs(face.getModY()), 1 - 2 * Math.abs(face.getModZ())));
        }

        holder.setTransform(holder.getTransform().combine(transform));

        message(player, "transformed");
    }
}
