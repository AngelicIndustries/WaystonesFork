package net.blay09.mods.waystones.compat;

import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.item.WaystoneCompass;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import baubles.api.expanded.BaubleExpandedSlots;
import baubles.common.BaublesConfig;

public final class CompassBaubles {

    public static final String[] TYPES = { BaubleExpandedSlots.charmType, BaubleExpandedSlots.amuletType };

    private CompassBaubles() {}

    public static boolean wearable(ItemStack stack) {
        NBTTagCompound binding = WaystoneCompass.binding(stack);
        return binding != null && !binding.getBoolean("Broken") && Waystones.getConfig().enableCompassBaubles;
    }

    public static boolean fits(ItemStack stack, String slot) {
        if (!wearable(stack)) return false;
        for (String type : TYPES) {
            if (BaublesConfig.canTypeFitSlot(type, slot)) return true;
        }
        return false;
    }
}
