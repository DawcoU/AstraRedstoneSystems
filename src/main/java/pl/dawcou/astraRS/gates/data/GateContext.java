package pl.dawcou.astraRS.gates.data;

import com.google.gson.JsonObject;
import org.bukkit.Location;
import org.bukkit.block.Block;

public record GateContext(
        String key,
        JsonObject json,
        Location location,
        Block gateBlock,
        String type,
        boolean currentState,
        int inputs,
        GateDirections dirs,
        boolean powerBack,
        boolean powerFront,
        boolean powerRight,
        boolean powerLeft
) {}