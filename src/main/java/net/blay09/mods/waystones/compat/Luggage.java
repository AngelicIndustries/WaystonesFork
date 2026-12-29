package net.blay09.mods.waystones.compat;

import net.minecraft.inventory.IInventory;

// Implemented by OpenBlocks Luggage. Keep optional mod types out of the world hooks.
public interface Luggage {

    IInventory waystones$inventory();
}
