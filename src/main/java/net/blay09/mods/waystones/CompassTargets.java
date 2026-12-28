package net.blay09.mods.waystones;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.blay09.mods.waystones.block.TileWaystone;
import net.blay09.mods.waystones.util.WaystoneEntry;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraftforge.common.util.Constants;

// Only waystones with bound compasses. A lookup must never load the target chunk.
public class CompassTargets extends WorldSavedData {

    // Stored compasses are validated again when a target changes, without opening their containers.
    private static int revision;

    public static int revision() {
        return revision;
    }

    private static final String DATA_NAME = "waystones_compasses";

    // WaystoneEntry compares dimension and position, independent of the name.
    private final Map<WaystoneEntry, NBTTagCompound> targets = new HashMap<>();

    public CompassTargets(String name) {
        super(name);
    }

    public static CompassTargets get(World world) {
        CompassTargets data = (CompassTargets) world.mapStorage.loadData(CompassTargets.class, DATA_NAME);
        if (data == null) {
            data = new CompassTargets(DATA_NAME);
            world.mapStorage.setData(DATA_NAME, data);
        }
        return data;
    }

    public NBTTagCompound bind(TileWaystone tile) {
        WaystoneEntry entry = new WaystoneEntry(tile);
        NBTTagCompound target = targets.get(entry);
        if (target == null) {
            target = entry.writeToNBT();
            // A replacement at the same position must not revive an old compass.
            target.setLong(
                "Id",
                UUID.randomUUID()
                    .getMostSignificantBits());
            targets.put(entry, target);
            markDirty();
        }
        return (NBTTagCompound) target.copy();
    }

    public void rename(TileWaystone tile, String name) {
        NBTTagCompound target = targets.get(new WaystoneEntry(tile));
        if (target != null) {
            target.setString("Name", name);
            revision++;
            markDirty();
        }
    }

    public void remove(TileWaystone tile) {
        if (targets.remove(new WaystoneEntry(tile)) != null) {
            revision++;
            markDirty();
        }
    }

    public boolean refresh(NBTTagCompound binding) {
        NBTTagCompound target = targets.get(WaystoneEntry.read(binding));
        if (target == null || target.getLong("Id") != binding.getLong("Id")) {
            binding.setBoolean("Broken", true);
            return true;
        }
        String name = target.getString("Name");
        if (name.equals(binding.getString("Name"))) return false;
        binding.setString("Name", name);
        return true;
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        targets.clear();
        NBTTagList list = nbt.getTagList("Targets", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound target = list.getCompoundTagAt(i);
            targets.put(WaystoneEntry.read(target), target);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        NBTTagList list = new NBTTagList();
        for (NBTTagCompound target : targets.values()) list.appendTag(target);
        nbt.setTag("Targets", list);
    }
}
