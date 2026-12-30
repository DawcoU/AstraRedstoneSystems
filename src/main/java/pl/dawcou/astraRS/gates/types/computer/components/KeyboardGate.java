package pl.dawcou.astraRS.gates.types.computer.components;

import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.EquipmentSlot;
import pl.dawcou.astraRS.AstraRS;
import pl.dawcou.astraRS.gates.data.GateRecords;
import pl.dawcou.astraRS.gates.types.computer.astraASM.packet.ComputerPacket;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class KeyboardGate implements Listener {

    private static final double MAX_DISTANCE_SQUARED = 25.0;

    private final AstraRS plugin;

    private final Map<UUID, Session> sessions = new ConcurrentHashMap<>();
    private final Map<String, ArrayDeque<ComputerPacket>> requests = new HashMap<>();

    private record Session(String gateKey, String deviceId, Location center) {}

    public KeyboardGate(AstraRS plugin) {
        this.plugin = plugin;
    }

    public synchronized void run(String gateKey) {
        var manager = plugin.getGateDataManager();
        JsonObject gate = manager.getGate(gateKey);
        if (gate == null || !manager.has(gate, "id")) return;

        collect(manager.getString(gate, "id", ""));
    }

    private void collect(String id) {
        var packets = plugin.getPacketManager();
        var queue = requests.computeIfAbsent(id, ignored -> new ArrayDeque<>());

        while (true) {
            var next = packets.receive(id);
            if (next.isEmpty()) break;

            ComputerPacket packet = next.get();

            if (packet.getType() == ComputerPacket.PacketType.REQUEST && "WAIT".equals(packet.getOperation())
                    && packets.isWaitPending(packet.getRequestId())) queue.addLast(packet);
        }

        queue.removeIf(packet -> !packets.isWaitPending(packet.getRequestId()));

        if (queue.isEmpty()) requests.remove(id);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND || event.getAction() != Action.RIGHT_CLICK_BLOCK
                || event.getClickedBlock() == null) return;

        var block = event.getClickedBlock();

        var manager = plugin.getGateDataManager();
        String key = GateRecords.keyAt(manager.getGates(), block.getLocation());
        if (!"KEYBOARD".equals(GateRecords.type(key))) return;

        event.setCancelled(true);
        JsonObject gate = manager.getGate(key);
        if (gate == null || !manager.has(gate, "id")) return;

        Player player = event.getPlayer();
        UUID uuid = player.getUniqueId();

        Session previous = sessions.remove(uuid);

        if (previous != null) {
            message(player, "keyboard.disconnected");
            if (previous.gateKey().equals(key)) return;
        }

        Location center = block.getLocation().add(0.5, 0.5, 0.5);

        if (!withinRange(player.getLocation(), center)) return;

        sessions.put(uuid, new Session(key, manager.getString(gate, "id", ""), center));
        message(player, "keyboard.connected");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        Session session = sessions.get(player.getUniqueId());

        if (session == null) return;

        event.setCancelled(true);
        String text = event.getMessage();

        plugin.getSchedulerManager().runForEntity(player, () -> {
            if (sessions.get(player.getUniqueId()) != session) return;

            if (!valid(session)) {
                disconnect(player, session, "keyboard.disconnected");
                return;
            }

            if (!withinRange(player.getLocation(), session.center())) {
                disconnect(player, session, "keyboard.out-of-range");
                return;
            }

            deliver(session.deviceId(), text);
        });
    }

    private synchronized void deliver(String id, String text) {
        collect(id);
        var queue = requests.get(id);

        if (queue == null) return;

        var packets = plugin.getPacketManager();
        ComputerPacket request;

        while ((request = queue.pollFirst()) != null) {
            if (!packets.isWaitPending(request.getRequestId())) continue;
            packets.sendReply(id, request.getSender(), request.getRequestId(), new JsonPrimitive(text));
            break;
        }

        if (queue.isEmpty()) requests.remove(id);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        checkRange(event.getPlayer(), event.getTo());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        checkRange(event.getPlayer(), event.getTo());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sessions.remove(event.getPlayer().getUniqueId());
    }

    private void checkRange(Player player, Location destination) {
        Session session = sessions.get(player.getUniqueId());
        if (session == null) return;

        if (!valid(session)) {
            disconnect(player, session, "keyboard.disconnected");
        } else if (!withinRange(destination, session.center())) {
            disconnect(player, session, "keyboard.out-of-range");
        }
    }

    private boolean valid(Session session) {
        var manager = plugin.getGateDataManager();
        JsonObject gate = manager.getGate(session.gateKey());
        if (gate == null) return false;
        Location location = GateRecords.location(gate);

        return "KEYBOARD".equals(GateRecords.type(session.gateKey())) && location != null
                && location.getWorld().equals(session.center().getWorld())
                && location.getBlockX() == session.center().getBlockX()
                && location.getBlockY() == session.center().getBlockY()
                && location.getBlockZ() == session.center().getBlockZ()
                && manager.has(gate, "id")
                && session.deviceId().equals(manager.getString(gate, "id", ""));
    }

    private boolean withinRange(Location player, Location center) {
        return player != null && player.getWorld() != null && player.getWorld().equals(center.getWorld())
                && player.distanceSquared(center) <= MAX_DISTANCE_SQUARED;
    }

    private void disconnect(Player player, Session session, String reason) {
        if (sessions.remove(player.getUniqueId(), session)) message(player, reason);
    }

    private void message(Player player, String key) {
        player.sendMessage(plugin.getLanguageManager().getWithPrefix(player, key));
    }

    public synchronized void removed(String gateKey, String id) {
        for (var entry : sessions.entrySet()) {
            if (!entry.getValue().gateKey().equals(gateKey)) continue;

            Player player = plugin.getServer().getPlayer(entry.getKey());

            if (player == null) sessions.remove(entry.getKey());
            else disconnect(player, entry.getValue(), "keyboard.disconnected");
        }

        if (id == null) return;

        collect(id);
        var queue = requests.remove(id);
        if (queue != null) {
            for (ComputerPacket request : queue) {
                if (plugin.getPacketManager().isWaitPending(request.getRequestId())) {
                    plugin.getPacketManager().sendReply(id, request.getSender(), request.getRequestId(), JsonNull.INSTANCE);
                }
            }
        }
    }
}
