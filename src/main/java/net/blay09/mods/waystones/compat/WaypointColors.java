package net.blay09.mods.waystones.compat;

import java.util.HashMap;
import java.util.Map;

import net.blay09.mods.waystones.util.BlockPos;

// One lookup per locator refresh, limited to targets without a compass color.
public final class WaypointColors {

    private final Map<BlockPos, String> pending = new HashMap<>();
    private final Map<BlockPos, Integer> colors = new HashMap<>();

    public void request(BlockPos pos, String name) {
        pending.put(pos, name);
    }

    public Map<BlockPos, Integer> resolve(int dimension) {
        if (!pending.isEmpty()) JourneyMapCompat.readColors(this, dimension);
        if (!pending.isEmpty()) XaeroMinimapCompat.readColors(this, dimension);
        return colors;
    }

    void accept(BlockPos pos, String name, int rgb) {
        if (pending.remove(pos, name)) colors.put(pos, rgb & 0xFFFFFF);
    }
}
