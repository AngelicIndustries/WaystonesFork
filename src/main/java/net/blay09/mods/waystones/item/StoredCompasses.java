package net.blay09.mods.waystones.item;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.blay09.mods.waystones.CompassTargets;
import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.compat.LocatorInventory;
import net.blay09.mods.waystones.compat.Luggage;
import net.blay09.mods.waystones.network.NetworkHandler;
import net.blay09.mods.waystones.network.message.MessageStoredCompasses;
import net.blay09.mods.waystones.network.message.MessageStoredCompasses.Target;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryEnderChest;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.darkona.adventurebackpack.util.Wearing;

import baubles.api.BaublesApi;
import cpw.mods.fml.common.Loader;

// The Ender Chest follows its owner across respawns. Keep one listener per chest and no player references.
public final class StoredCompasses {

    private static final Map<InventoryEnderChest, StoredCompasses> WATCHERS = new WeakHashMap<>();
    private static final boolean BACKPACKS = Loader.isModLoaded("adventurebackpack");
    private static final boolean OK_BACKPACKS = Loader.isModLoaded("okbackpack");
    private static final boolean EXPANDED = Loader.isModLoaded("Baubles|Expanded");
    private static final boolean BAUBLES = EXPANDED || (OK_BACKPACKS && Loader.isModLoaded("Baubles"));
    private static final Set<Luggage> LOADED = Collections.newSetFromMap(new WeakHashMap<>());

    // Baubles slots bypass vanilla slot comparisons. Backpack wrappers can save on either side.
    private static final Map<ItemStack, StoredCompasses> WORN = Collections.synchronizedMap(new WeakHashMap<>());

    private boolean dirty = true;
    private boolean enabled;
    private int entityId;
    private int revision;
    private MessageStoredCompasses previous;

    public static void changed(EntityPlayerMP player) {
        StoredCompasses watcher = WATCHERS.get(player.getInventoryEnderChest());
        if (watcher != null) watcher.dirty = true;
    }

    public static void backpackSaved(ItemStack backpack) {
        StoredCompasses watcher = WORN.get(backpack);
        if (watcher != null) watcher.dirty = true;
    }

    public static void track(Luggage luggage, boolean added) {
        if (added) LOADED.add(luggage);
        else LOADED.remove(luggage);
        changed((EntityTameable) luggage);
    }

    public static void changed(EntityTameable luggage) {
        if (luggage.getOwner() instanceof EntityPlayerMP owner) changed(owner);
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
            if (OK_BACKPACKS) {
                for (ItemStack stack : player.inventory.armorInventory) scan.wornBackpack(stack);
            }
            IInventory baubles = BAUBLES ? BaublesApi.getBaubles(player) : null;
            if (baubles != null) {
                for (int i = 0; i < baubles.getSizeInventory(); i++) {
                    ItemStack stack = baubles.getStackInSlot(i);
                    if (stack == null) continue;
                    if (stack.getItem() == Items.compass && EXPANDED && Waystones.getConfig().enableCompassBaubles)
                        scan.visit(stack, LocatorInventory.BAUBLES.mask, 0);
                    else if (OK_BACKPACKS && scan.wornBackpack(stack)) WORN.put(stack, this);
                }
            }
            scan.inventory(chest, LocatorInventory.ENDER_CHEST.mask);
            for (Luggage luggage : LOADED) {
                EntityTameable entity = (EntityTameable) luggage;
                if (!entity.isDead && entity.worldObj == player.worldObj && entity.getOwner() == player)
                    scan.inventory(luggage.waystones$inventory(), LocatorInventory.LUGGAGE.mask);
            }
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

        private void inventory(IInventory inventory, int mask) {
            for (int i = 0; i < inventory.getSizeInventory() && remaining > 0; i++) {
                remaining--;
                visit(inventory.getStackInSlot(i), mask, 0);
            }
        }

        private boolean wornBackpack(ItemStack stack) {
            if (stack == null || LocatorInventory.of(stack.getItem()) != LocatorInventory.OK_BACKPACK) return false;
            visit(stack, 0, 0);
            return true;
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
            if (type == LocatorInventory.OK_BACKPACK) {
                // Remembered slot templates can survive after the last compass is removed.
                tag = tag.getCompoundTag("BackpackNBT")
                    .getCompoundTag("BackpackInv");
            }
            NBTTagList items = type == LocatorInventory.BACKPACK ? tag.getCompoundTag("wearableData")
                .getTagList("inventory", 10) : tag.getTagList("Items", 10);
            for (int i = 0; i < items.tagCount() && remaining > 0; i++) read(items.getCompoundTagAt(i), mask, depth);
        }

        private void read(NBTTagCompound tag, int mask, int depth) {
            remaining--;
            if (!tag.hasKey("tag", 10)) return;
            // OpenMods stores registry names instead of numeric item IDs.
            Item item = tag.hasKey("id", 8) ? (Item) Item.itemRegistry.getObject(tag.getString("id"))
                : Item.getItemById(tag.getShort("id"));
            if (item == null || (item != Items.compass && LocatorInventory.of(item) == null)) return;
            ItemStack stack = new ItemStack(item, tag.getInteger("Count"), tag.getShort("Damage"));
            stack.setTagCompound(tag.getCompoundTag("tag"));
            visit(stack, mask, depth + 1);
        }
    }
}
