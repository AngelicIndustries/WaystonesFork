package net.blay09.mods.waystones.item;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import net.blay09.mods.waystones.CompassTargets;
import net.blay09.mods.waystones.WaystoneConfig;
import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.block.TileWaystone;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

public class WaystoneCompass {

    public static final String BIND_SOUND = Waystones.MODID + ":compass.bind";
    static final String TAG = "WaystonesTarget";

    private final Set<Entity> displays = Collections.newSetFromMap(new WeakHashMap<>());

    public static NBTTagCompound binding(ItemStack stack) {
        if (stack == null || stack.getItem() != Items.compass
            || !stack.hasTagCompound()
            || !stack.getTagCompound()
                .hasKey(TAG, Constants.NBT.TAG_COMPOUND)
            || !Waystones.getConfig().enableWaystoneCompasses) return null;
        return stack.getTagCompound()
            .getCompoundTag(TAG);
    }

    public static boolean tryBind(EntityPlayer player, TileWaystone tile) {
        ItemStack held = player.getHeldItem();
        WaystoneConfig config = Waystones.getConfig();
        if (!config.enableWaystoneCompasses || held == null
            || held.getItem() != Items.compass
            || (config.creativeModeOnly && !player.capabilities.isCreativeMode)) return false;
        World world = tile.getWorldObj();
        if (world.isRemote) return true;

        NBTTagCompound target = CompassTargets.get(world)
            .bind(tile);
        if (target.equals(binding(held))) return true;

        ItemStack compass = held.stackSize == 1 ? held : held.splitStack(1);
        compass.setTagInfo(TAG, target);
        if (compass != held) {
            // Both insertion and pickup silently discard overflow in creative.
            if (player.capabilities.isCreativeMode && !canInsert(player, compass)) {
                held.stackSize++;
                return true;
            }
            if (!player.inventory.addItemStackToInventory(compass)) player.entityDropItem(compass, 0.5f);
        }
        player.inventory.markDirty();
        world.playSoundEffect(tile.xCoord + 0.5, tile.yCoord + 0.5, tile.zCoord + 0.5, BIND_SOUND, 1f, 1f);
        return true;
    }

    private static boolean canInsert(EntityPlayer player, ItemStack compass) {
        for (ItemStack stack : player.inventory.mainInventory) {
            if (stack == null) return true;
            if (stack.isItemEqual(compass) && stack.isStackable()
                && stack.stackSize < Math.min(stack.getMaxStackSize(), player.inventory.getInventoryStackLimit())
                && ItemStack.areItemStackTagsEqual(stack, compass)) return true;
        }
        return false;
    }

    private static boolean refresh(World world, ItemStack stack) {
        NBTTagCompound tag = binding(stack);
        return tag != null && !tag.getBoolean("Broken")
            && CompassTargets.get(world)
                .refresh(tag);
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (!event.side.isServer() || event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof EntityPlayerMP player) || player.playerNetServerHandler == null
            || !StoredCompasses.refreshIfChanged(player)) return;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (refresh(player.worldObj, stack)) player.inventory.markDirty();
        }
        if (player.openContainer != null && player.openContainer != player.inventoryContainer) {
            for (Object obj : player.openContainer.inventorySlots) {
                Slot slot = (Slot) obj;
                if (slot.inventory == null || slot.inventory == player.inventory) continue;
                ItemStack stack = slot.getStack();
                // Leave ghost items in modded filter slots alone.
                if (binding(stack) != null && slot.canTakeStack(player) && refresh(player.worldObj, stack))
                    slot.onSlotChanged();
            }
        }
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinWorldEvent event) {
        if (event.world.isRemote) return;
        if (event.entity instanceof EntityItemFrame
            || (event.entity instanceof EntityItem item && binding(item.getEntityItem()) != null)) {
            displays.add(event.entity);
        }
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || displays.isEmpty() || !Waystones.getConfig().enableWaystoneCompasses)
            return;
        for (Entity entity : displays) {
            if (entity.isDead || entity.ticksExisted % 20 != 0) continue;
            if (entity instanceof EntityItemFrame frame) {
                ItemStack stack = frame.getDisplayedItem();
                if (refresh(frame.worldObj, stack)) frame.setDisplayedItem(stack);
            } else if (entity instanceof EntityItem item) {
                ItemStack stack = item.getEntityItem();
                if (refresh(item.worldObj, stack)) item.setEntityItemStack(stack);
            }
        }
    }
}
