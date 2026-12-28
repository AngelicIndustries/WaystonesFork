package net.blay09.mods.waystones.compat;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.Properties;

import net.blay09.mods.waystones.WaystoneConfig;
import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.util.BlockPos;

import cpw.mods.fml.common.Loader;
import journeymap.client.data.WaypointsData;
import journeymap.client.io.FileHandler;
import journeymap.client.model.Waypoint;
import journeymap.client.waypoint.WaypointStore;

public class JourneyMapCompat {

    private static final int DEFAULT_WAYPOINT_COLOR = 0x7FDBFF;

    public static void addOrUpdateWaypoint(String waystoneName, int dimensionId, BlockPos pos) {
        sync(null, waystoneName, dimensionId, pos);
    }

    public static void renameWaypoint(String oldWaystoneName, String newWaystoneName, int dimensionId, BlockPos pos) {
        sync(oldWaystoneName, newWaystoneName, dimensionId, pos);
    }

    private static void sync(String oldName, String name, int dimension, BlockPos pos) {
        if (!WaystoneConfig.journeyMapWaypoints || !Loader.isModLoaded("journeymap")) return;
        try {
            Integration.sync(oldName, name, dimension, pos);
        } catch (IOException | RuntimeException | LinkageError e) {
            if (WaystoneConfig.debugMode || Waystones.DEBUG_MODE) {
                Waystones.LOG.warn("Failed to update JourneyMap waypoint for {}", name, e);
            }
        }
    }

    static void readColors(WaypointColors colors, int dimension) {
        if (!WaystoneConfig.journeyMapWaypoints || !Loader.isModLoaded("journeymap")) return;
        try {
            Integration.readColors(colors, dimension);
        } catch (RuntimeException | LinkageError e) {
            if (WaystoneConfig.debugMode || Waystones.DEBUG_MODE) {
                Waystones.LOG.warn("Failed to read JourneyMap waypoint colors", e);
            }
        }
    }

    // Keep JourneyMap types out of the class loaded by the packet handlers.
    private static class Integration {

        static void readColors(WaypointColors colors, int dimension) {
            if (!WaypointsData.isManagerEnabled()) return;
            WaypointStore store = WaypointStore.instance();
            if (store == null || !store.hasLoaded()) return;
            for (Waypoint point : store.getAll()) {
                if (point.getType() != Waypoint.Type.Normal || !point.getDimensions()
                    .contains(dimension)) continue;
                BlockPos pos = new BlockPos(
                    point.getX(),
                    point.getY() - WaystoneConfig.journeyMapWaypointYOffset,
                    point.getZ());
                // getColor changed return type between JourneyMap releases.
                colors.accept(pos, point.getName(), point.getR() << 16 | point.getG() << 8 | point.getB());
            }
        }

        static void sync(String oldName, String name, int dimension, BlockPos pos) throws IOException {
            if (!WaypointsData.isManagerEnabled()) return;
            WaypointStore store = WaypointStore.instance();
            if (store == null || !store.hasLoaded()) return;

            // Remember the exact ID across Y offset changes. A different waypoint above
            // or below this block may have the same name, even in the same dimension.
            Path index = FileHandler.getWaypointDir()
                .toPath()
                .resolveSibling("waystones.properties");
            Properties links = new Properties();
            if (Files.exists(index)) {
                try (InputStream input = Files.newInputStream(index)) {
                    links.load(input);
                }
            }
            String key = dimension + "," + pos.getX() + "," + pos.getY() + "," + pos.getZ();
            String linkedId = links.getProperty(key);
            Collection<Waypoint> all = store.getAll();
            Waypoint original = find(all, oldName == null ? name : oldName, dimension, pos, linkedId);
            Waypoint edited;
            if (original == null) {
                // A rename is broadcast to everyone, including players without a waypoint.
                if (oldName != null) return;
                edited = new Waypoint(
                    name,
                    pos.getX(),
                    getWaypointY(pos),
                    pos.getZ(),
                    new Color(resolveWaypointColor(name)),
                    Waypoint.Type.Normal,
                    dimension);
            } else {
                edited = new Waypoint(original);
                edited.setIcon(original.getIcon());
                edited.setName(name);
                edited.setLocation(pos.getX(), getWaypointY(pos), pos.getZ(), dimension);
            }

            if (original == null || !edited.getId()
                .equals(original.getId())) {
                // IDs omit the dimension and filenames replace some characters with underscores.
                String fileName = edited.getFileName();
                for (Waypoint other : all) {
                    if (other != original && other.getFileName()
                        .equalsIgnoreCase(fileName)) return;
                }
                replace(store, original, edited);
                if (edited.isDirty()) return;
            }
            if (!edited.getId()
                .equals(linkedId)) {
                links.setProperty(key, edited.getId());
                writeLinks(index, links);
            }
        }

        private static Waypoint find(Collection<Waypoint> all, String name, int dimension, BlockPos pos,
            String linkedId) {
            Waypoint exact = null;
            for (Waypoint point : all) {
                if (!name.equals(point.getName()) || point.getType() != Waypoint.Type.Normal
                    || point.isReadOnly()
                    || !point.getDimensions()
                        .contains(dimension))
                    continue;
                boolean linked = point.getId()
                    .equals(linkedId);
                if (!linked && point.getY() != getWaypointY(pos)) continue;

                // getX/getZ use the viewing player's dimension. Generate the expected ID
                // in the actual target dimension, including Nether scaling for remote renames.
                Waypoint probe = new Waypoint(point);
                probe.setLocation(pos.getX(), point.getY(), pos.getZ(), dimension);
                if (!probe.getId()
                    .equals(point.getId())) continue;
                if (linked) return point;
                exact = point; // Waypoints created before the index must match all coordinates.
            }
            return exact;
        }

        private static void writeLinks(Path index, Properties links) throws IOException {
            Path temp = Files.createTempFile(index.getParent(), "waystones-", ".tmp");
            try {
                try (OutputStream output = Files.newOutputStream(temp)) {
                    links.store(output, "Waystone dimension,x,y,z to JourneyMap waypoint ID");
                }
                Files.move(temp, index, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        }

        private static void replace(WaypointStore store, Waypoint original, Waypoint edited) {
            // Removing an old ID that shares the new filename would delete the new file.
            boolean sameFile = original != null && original.getFileName()
                .equalsIgnoreCase(edited.getFileName());
            if (sameFile) store.remove(original);
            edited.setDirty(true);
            try {
                store.save(edited);
            } finally {
                // JourneyMap clears dirty only after a successful write.
                if (edited.isDirty()) {
                    store.remove(edited);
                    if (sameFile) store.save(original);
                } else if (original != null && !sameFile) {
                    store.remove(original);
                }
            }
        }
    }

    private static int resolveWaypointColor(String waystoneName) {
        if (WaystoneConfig.journeyMapWaypointRandomColor) {
            int hash = waystoneName.hashCode();
            float hue = (hash & 0x7FFFFFFF) / (float) Integer.MAX_VALUE;
            return Color.HSBtoRGB(hue, 0.75f, 1f) & 0xFFFFFF;
        }

        return parseWaypointColor();
    }

    private static int parseWaypointColor() {
        String colorString = WaystoneConfig.journeyMapWaypointColor;
        if (colorString == null) {
            return DEFAULT_WAYPOINT_COLOR;
        }

        colorString = colorString.trim();
        if (colorString.startsWith("#")) {
            colorString = colorString.substring(1);
        }

        try {
            return Integer.parseInt(colorString, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            return DEFAULT_WAYPOINT_COLOR;
        }
    }

    private static int getWaypointY(BlockPos pos) {
        return pos.getY() + WaystoneConfig.journeyMapWaypointYOffset;
    }
}
