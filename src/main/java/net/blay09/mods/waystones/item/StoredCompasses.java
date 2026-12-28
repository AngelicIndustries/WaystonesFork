package net.blay09.mods.waystones.item;

import java.util.Map;
import java.util.WeakHashMap;

import net.blay09.mods.waystones.CompassTargets;
import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.compat.LocatorInventory;
import net.blay09.mods.waystones.network.NetworkHandler;
import net.blay09.mods.waystones.network.message.MessageStoredCompasses;
import net.blay09.mods.waystones.network.message.MessageStoredCompasses.Target;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryEnderChest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.darkona.adventurebackpack.util.Wearing;

import cpw.mods.fml.common.Loader;

// The Ender Chest follows its owner across respawns. Keep one listener per chest and no player references.
public final class StoredCompasses {

    private static final Map<InventoryEnderChest, StoredCompasses> WATCHERS = new WeakHashMap<>();
    private static final boolean BACKPACKS = Loader.isModLoaded("adventurebackpack");

    private boolean dirty = true;
    private boolean enabled;
    private int entityId;
    private int revision;
    private MessageStoredCompasses previous;

    public static void changed(EntityPlayerMP player) {
        StoredCompasses watcher = WATCHERS.get(player.getInventoryEnderChest());
        if (watcher != null) watcher.dirty = true;
    }

    static boolean refreshIfChanged(EntityPlayerMP player) {
        InventoryEnderChest chest = player.getInventoryEnderChest();
        StoredCompasses watcher = WATCHERS.computeIfAbsent(chest, inventory -> {
            StoredCompasses state = new StoredCompasses();
            inventory.func_110134_a(ignored -> state.dirty = true);
            return state;
        });
        return watcher.update(player, chest);
    }

    private boolean update(EntityPlayerMP player, InventoryEnderChest chest) {
        boolean active = Waystones.getConfig().enableWaystoneCompasses;
        boolean reset = previous == null || previous.dimension != player.dimension
            || entityId != player.getEntityId()
            || enabled != active;
        if (!reset && !dirty && revision == CompassTargets.revision()) return false;
        dirty = false;
        enabled = active;
        entityId = player.getEntityId();
        revision = CompassTargets.revision();

        MessageStoredCompasses message = new MessageStoredCompasses();
        message.dimension = player.dimension;
        if (active) {
            Scan scan = new Scan(player, message);
            for (ItemStack stack : player.inventory.mainInventory) scan.visit(stack, 0, 0);
            if (BACKPACKS && player.getExtendedProperties("abp.property") != null)
                scan.visit(Wearing.getWearingBackpack(player), 0, 0);
            for (int i = 0; i < chest.getSizeInventory(); i++)
                scan.visit(chest.getStackInSlot(i), LocatorInventory.ENDER_CHEST.mask, 0);
        }
        if (reset || !message.targets.equals(previous.targets)) {
            NetworkHandler.channel.sendTo(message, player);
            previous = message;
        }
        return active;
    }

    private static final class Scan {

        private final EntityPlayerMP player;
        private final MessageStoredCompasses message;
        // Bound both recursion and work for malformed or deeply nested inventories.
        private int remaining = 4096;

        Scan(EntityPlayerMP player, MessageStoredCompasses message) {
            this.player = player;
            this.message = message;
        }

        private void visit(ItemStack stack, int mask, int depth) {
            if (stack == null || !stack.hasTagCompound() || stack.stackSize <= 0) return;
            Item item = stack.getItem();
            if (item == Items.compass) {
                if (mask == 0) return; // Ordinary inventory compasses already reach the client.
                NBTTagCompound binding = WaystoneCompass.binding(stack);
                if (binding == null || binding.getBoolean("Broken")
                    || binding.getInteger("Dimension") != message.dimension) return;
                // Validate a copy. A bag's NBT belongs to its mod, and a replacement must not revive a compass.
                NBTTagCompound target = (NBTTagCompound) binding.copy();
                CompassTargets.get(player.worldObj)
                    .refresh(target);
                if (target.getBoolean("Broken")) return;
                String custom = stack.hasDisplayName() ? stack.getDisplayName() : "";
                String name = target.getString("Name");
                if (name.length() <= 256 && custom.length() <= 256 && message.targets.size() < 512)
                    message.targets.add(new Target(mask, target.getLong("Position"), name, custom));
                return;
            }
            if (depth >= 8 || remaining <= 0) return;
            LocatorInventory type = LocatorInventory.of(item);
            if (type == null) return;
            mask |= type.mask;
            NBTTagCompound tag = stack.getTagCompound();
            if (type == LocatorInventory.EXTRA_UTILITIES) {
                for (int i = 0; i < 54 && remaining > 0; i++) {
                    String key = "items_" + i;
                    if (tag.hasKey(key, 10)) read(tag.getCompoundTag(key), mask, depth);
                }
                return;
            }
            NBTTagList items = type == LocatorInventory.BACKPACK ? tag.getCompoundTag("wearableData")
                .getTagList("inventory", 10) : tag.getTagList("Items", 10);
            for (int i = 0; i < items.tagCount() && remaining > 0; i++) read(items.getCompoundTagAt(i), mask, depth);
        }

        private void read(NBTTagCompound tag, int mask, int depth) {
            remaining--;
            if (!tag.hasKey("tag", 10)) return;
            Item item = Item.getItemById(tag.getShort("id"));
            if (item == null || (item != Items.compass && LocatorInventory.of(item) == null)) return;
            visit(ItemStack.loadItemStackFromNBT(tag), mask, depth + 1);
        }
    }
}
