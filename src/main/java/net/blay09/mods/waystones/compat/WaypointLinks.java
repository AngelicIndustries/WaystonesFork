package net.blay09.mods.waystones.compat;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

import net.blay09.mods.waystones.util.BlockPos;

// Remember the original waypoint across offline renames and Y offset changes.
// Only activation and rename events touch the index, never the HUD.
final class WaypointLinks {

    private final Path index;
    private final Properties links = new Properties();

    WaypointLinks(Path directory) throws IOException {
        index = directory.resolve("waystones.properties");
        if (Files.exists(index)) {
            try (InputStream input = Files.newInputStream(index)) {
                links.load(input);
            }
        }
    }

    static String key(int dimension, BlockPos pos) {
        return dimension + "," + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    String get(String key) {
        return links.getProperty(key);
    }

    void put(String key, String value) throws IOException {
        put(key, value, null);
    }

    void put(String key, String value, String name) throws IOException {
        boolean changed = !value.equals(links.setProperty(key, value));
        if (name != null && !name.equals(links.setProperty(key + ".name", name))) changed = true;
        if (!changed) return;
        Path temp = Files.createTempFile(index.getParent(), "waystones-", ".tmp");
        try {
            try (OutputStream output = Files.newOutputStream(temp)) {
                links.store(output, "Waystone locations and linked minimap waypoints");
            }
            Files.move(temp, index, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
