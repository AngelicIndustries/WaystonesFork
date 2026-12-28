package net.blay09.mods.waystones.compat;

import java.io.IOException;
import java.util.List;

import net.blay09.mods.waystones.WaystoneConfig;
import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.util.BlockPos;

import cpw.mods.fml.common.Loader;
import xaero.common.XaeroMinimapSession;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.common.minimap.waypoints.WaypointSet;
import xaero.common.minimap.waypoints.WaypointWorld;
import xaero.common.minimap.waypoints.WaypointsManager;
import xaero.common.settings.ModSettings;
import xaero.minimap.XaeroMinimap;

public class XaeroMinimapCompat {

    public static void addOrUpdateWaypoint(String waystoneName, int dimensionId, BlockPos pos) {
        sync(null, waystoneName, pos);
    }

    public static void renameWaypoint(String oldWaystoneName, String newWaystoneName, int dimensionId, BlockPos pos) {
        sync(oldWaystoneName, newWaystoneName, pos);
    }

    private static boolean enabled() {
        return WaystoneConfig.xaeroMinimapWaypoints
            && (Loader.isModLoaded("XaeroMinimap") || Loader.isModLoaded("xaerominimap"));
    }

    private static void sync(String oldName, String name, BlockPos pos) {
        if (!enabled()) return;
        try {
            Integration.sync(oldName, name, pos);
        } catch (IOException | RuntimeException | LinkageError e) {
            if (WaystoneConfig.debugMode || Waystones.DEBUG_MODE) {
                Waystones.LOG.warn("Failed to update Xaero's Minimap waypoint for {}", name, e);
            }
        }
    }

    static void readColors(WaypointColors colors) {
        if (!enabled()) return;
        try {
            Integration.readColors(colors);
        } catch (RuntimeException | LinkageError e) {
            if (WaystoneConfig.debugMode || Waystones.DEBUG_MODE) {
                Waystones.LOG.warn("Failed to read Xaero's Minimap waypoint colors", e);
            }
        }
    }

    // Keep the optional API behind the loader check, including during HUD refreshes.
    private static class Integration {

        private static WaypointsManager manager() {
            XaeroMinimapSession session = XaeroMinimapSession.getCurrentSession();
            return session == null ? null : session.getWaypointsManager();
        }

        static void readColors(WaypointColors colors) {
            WaypointsManager manager = manager();
            if (manager == null) return;
            WaypointWorld world = manager.getCurrentWorld();
            if (world == null) return;
            WaypointSet current = world.getCurrentSet();
            if (current != null) readSet(colors, current);
            for (WaypointSet set : world.getSets()
                .values()) {
                if (set != current) readSet(colors, set);
            }
        }

        private static void readSet(WaypointColors colors, WaypointSet set) {
            for (Waypoint point : set.getList()) {
                int index = point.getActualColor();
                if (index < 0 || index >= ModSettings.COLORS.length) continue;
                BlockPos pos = new BlockPos(
                    point.getX(),
                    point.getY() - WaystoneConfig.xaeroMinimapWaypointYOffset,
                    point.getZ());
                colors.accept(pos, point.getName(), ModSettings.COLORS[index]);
            }
        }

        static void sync(String oldName, String name, BlockPos pos) throws IOException {
            WaypointsManager manager = manager();
            if (manager == null || XaeroMinimap.instance == null) return;
            WaypointWorld world = manager.getCurrentWorld();
            if (world == null) return;
            ModSettings settings = XaeroMinimap.instance.getSettings();
            Waypoint point = find(world, oldName == null ? name : oldName);
            if (point == null) {
                if (oldName != null || world.getSets()
                    .isEmpty()) return;
                WaypointSet set = world.getCurrentSet();
                if (set == null) set = world.getSets()
                    .values()
                    .iterator()
                    .next();
                List<Waypoint> points = set.getList();
                point = new Waypoint(
                    pos.getX(),
                    getWaypointY(pos),
                    pos.getZ(),
                    name,
                    getWaypointSymbol(name),
                    resolveWaypointColor(name));
                points.add(settings.waypointsBottom ? points.size() : 0, point);
            } else {
                point.setX(pos.getX());
                point.setY(getWaypointY(pos));
                point.setZ(pos.getZ());
                point.setName(name);
                point.setSymbol(getWaypointSymbol(name));
                point.setDisabled(false);
            }
            manager.updateWaypoints();
            settings.saveWaypoints(world);
        }

        private static Waypoint find(WaypointWorld world, String name) {
            for (WaypointSet set : world.getSets()
                .values()) {
                for (Waypoint point : set.getList()) {
                    if (name.equals(point.getName())) return point;
                }
            }
            return null;
        }
    }

    private static int resolveWaypointColor(String waystoneName) {
        if (WaystoneConfig.xaeroMinimapWaypointRandomColor) {
            return (waystoneName.hashCode() & Integer.MAX_VALUE) % 16;
        }

        return WaystoneConfig.xaeroMinimapWaypointColor % 16;
    }

    private static int getWaypointY(BlockPos pos) {
        return pos.getY() + WaystoneConfig.xaeroMinimapWaypointYOffset;
    }

    private static String getWaypointSymbol(String waystoneName) {
        for (int i = 0; i < waystoneName.length(); i++) {
            char c = waystoneName.charAt(i);
            if (!Character.isWhitespace(c)) {
                return String.valueOf(Character.toUpperCase(c));
            }
        }

        return "W";
    }
}
