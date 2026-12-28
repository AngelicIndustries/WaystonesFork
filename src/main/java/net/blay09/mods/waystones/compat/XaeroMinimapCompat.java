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
import xaero.common.minimap.waypoints.WaypointWorldContainer;
import xaero.common.minimap.waypoints.WaypointsManager;
import xaero.common.settings.ModSettings;
import xaero.minimap.XaeroMinimap;

public class XaeroMinimapCompat {

    public static void addOrUpdateWaypoint(String waystoneName, int dimensionId, BlockPos pos) {
        sync(null, waystoneName, dimensionId, pos);
    }

    public static void renameWaypoint(String oldWaystoneName, String newWaystoneName, int dimensionId, BlockPos pos) {
        sync(oldWaystoneName, newWaystoneName, dimensionId, pos);
    }

    private static boolean enabled() {
        return WaystoneConfig.xaeroMinimapWaypoints
            && (Loader.isModLoaded("XaeroMinimap") || Loader.isModLoaded("xaerominimap"));
    }

    private static void sync(String oldName, String name, int dimension, BlockPos pos) {
        if (!enabled()) return;
        try {
            Integration.sync(oldName, name, dimension, pos);
        } catch (IOException | RuntimeException | LinkageError e) {
            if (WaystoneConfig.debugMode || Waystones.DEBUG_MODE) {
                Waystones.LOG.warn("Failed to update Xaero's Minimap waypoint for {}", name, e);
            }
        }
    }

    static void readColors(WaypointColors colors, int dimension) {
        if (!enabled()) return;
        try {
            Integration.readColors(colors, dimension);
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

        private static String containerId(WaypointsManager manager, int dimension) {
            return manager.getAutoRootContainerID() + "/" + manager.getDimensionDirectoryName(dimension);
        }

        private static WaypointWorld targetWorld(WaypointsManager manager, int dimension) {
            String containerId = containerId(manager, dimension);
            if (containerId.equalsIgnoreCase(manager.getCurrentContainerID())) return manager.getCurrentWorld();

            // Renames are broadcast to players in other dimensions. getWorld would create
            // an empty world or migrate a legacy one, even for players without a waypoint.
            WaypointWorldContainer container = manager.getWorldContainerNullable(containerId);
            if (container == null) return null;
            String worldId = manager.getNewAutoWorldID(
                dimension,
                XaeroMinimap.instance.getSupportMods()
                    .worldmap());
            return worldId == null ? null : container.worlds.get(worldId);
        }

        private static boolean isUserWaypoint(Waypoint point) {
            return point.getType() == 0 && !point.isTemporary() && !point.isServerWaypoint();
        }

        static void readColors(WaypointColors colors, int dimension) {
            WaypointsManager manager = manager();
            if (manager == null || !containerId(manager, dimension).equalsIgnoreCase(manager.getCurrentContainerID()))
                return;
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
                if (!isUserWaypoint(point)) continue;
                int index = point.getActualColor();
                if (index < 0 || index >= ModSettings.COLORS.length) continue;
                BlockPos pos = new BlockPos(
                    point.getX(),
                    point.getY() - WaystoneConfig.xaeroMinimapWaypointYOffset,
                    point.getZ());
                colors.accept(pos, point.getName(), ModSettings.COLORS[index]);
            }
        }

        static void sync(String oldName, String name, int dimension, BlockPos pos) throws IOException {
            WaypointsManager manager = manager();
            if (manager == null || XaeroMinimap.instance == null) return;
            WaypointWorld world = targetWorld(manager, dimension);
            if (world == null) return;
            ModSettings settings = XaeroMinimap.instance.getSettings();
            WaypointLinks links = new WaypointLinks(
                world.getContainer()
                    .getDirectory()
                    .toPath());
            String key = world.getId() + "," + WaypointLinks.key(dimension, pos);
            String linked = links.get(key);
            String expectedName = links.get(key + ".name");
            if (expectedName == null) expectedName = oldName == null ? name : oldName;

            // Xaero has no persistent waypoint ID. Match the last synchronized
            // name, Y and set, even if the player missed one or more renames.
            Waypoint point = null;
            WaypointSet set = null;
            for (WaypointSet candidate : world.getSets()
                .values()) {
                for (Waypoint other : candidate.getList()) {
                    if (!isUserWaypoint(other) || !expectedName.equals(other.getName())
                        || other.getX() != pos.getX()
                        || other.getZ() != pos.getZ()) continue;
                    if (linked == null ? other.getY() != getWaypointY(pos) : !linked.equals(link(candidate, other)))
                        continue;
                    if (point != null) return; // Ambiguous. Leave both alone.
                    point = other;
                    set = candidate;
                }
            }

            if (point == null) {
                if (oldName != null) return;
                set = world.getCurrentSet();
                if (set == null) return;
                List<Waypoint> points = set.getList();
                point = new Waypoint(
                    pos.getX(),
                    getWaypointY(pos),
                    pos.getZ(),
                    name,
                    getWaypointSymbol(name),
                    resolveWaypointColor(name));
                points.add(settings.waypointsBottom ? points.size() : 0, point);
            } else if (!name.equals(point.getName()) || point.getY() != getWaypointY(pos)) {
                if (getWaypointSymbol(expectedName).equals(point.getSymbol())) point.setSymbol(getWaypointSymbol(name));
                point.setName(name);
                point.setY(getWaypointY(pos));
            } else {
                links.put(key, link(set, point), name);
                return;
            }
            manager.updateWaypoints();
            settings.saveWaypoints(world);
            links.put(key, link(set, point), name);
        }

        private static String link(WaypointSet set, Waypoint point) {
            return point.getY() + "," + set.getName();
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
