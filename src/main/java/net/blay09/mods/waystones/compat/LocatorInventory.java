package net.blay09.mods.waystones.compat;

import net.minecraft.item.Item;
import net.minecraftforge.common.config.Configuration;

// The mask records every inventory on the path to a compass, including nested bags.
public enum LocatorInventory {

    BUNDLE("dmodBundles", "D-Mod bundles", "makamys.dmod.item.ItemBundle"),
    EXTRA_UTILITIES("extraUtilitiesBags", "Extra Utilities Golden Bags of Holding",
        "com.rwtema.extrautils.item.ItemGoldenBag"),
    UTILITIES_IN_EXCESS("utilitiesInExcessBags", "Utilities in Excess Golden Bags of Holding",
        "com.fouristhenumber.utilitiesinexcess.common.items.ItemGoldenBag"),
    BACKPACK("adventureBackpacks", "carried and worn Adventure Backpacks",
        "com.darkona.adventurebackpack.item.ItemAdventureBackpack"),
    SHULKER("shulkerBoxes", "Et Futurum Requiem shulker boxes",
        "ganymedes01.etfuturum.blocks.itemblocks.ItemBlockShulkerBox"),
    ENDER_CHEST("enderChest", "your Ender Chest", ""),
    LUGGAGE("openBlocksLuggage", "carried and deployed OpenBlocks Luggage", "openblocks.common.item.ItemLuggage"),
    OK_BACKPACK("okBackpacks", "carried and worn OK Backpacks",
        "ruiseki.okbackpack.common.block.BlockBackpack$ItemBackpack"),
    BAUBLES("baubles", "Baubles Expanded slots", "");

    public final int mask = 1 << ordinal();
    private final String key;
    private final String description;
    private final String itemClass;

    LocatorInventory(String key, String description, String itemClass) {
        this.key = key;
        this.description = description;
        this.itemClass = itemClass;
    }

    public static int load(Configuration config, String category) {
        int enabled = 0;
        for (LocatorInventory inventory : values()) {
            if (config.getBoolean(
                inventory.key,
                category,
                inventory != ENDER_CHEST,
                "Client setting. Show markers for compasses in " + inventory.description + "."))
                enabled |= inventory.mask;
        }
        return enabled;
    }

    private static final LocatorInventory[] TYPES = values();

    public static LocatorInventory of(Item item) {
        String name = item.getClass()
            .getName();
        for (LocatorInventory type : TYPES) {
            if (type.itemClass.equals(name)) return type;
        }
        return null;
    }
}
