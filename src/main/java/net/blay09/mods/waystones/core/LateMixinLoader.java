package net.blay09.mods.waystones.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.gtnewhorizon.gtnhmixins.ILateMixinLoader;
import com.gtnewhorizon.gtnhmixins.LateMixin;

import cpw.mods.fml.relauncher.FMLLaunchHandler;

@LateMixin
public class LateMixinLoader implements ILateMixinLoader {

    @Override
    public String getMixinConfig() {
        return "mixins.waystones.late.json";
    }

    @Override
    public List<String> getMixins(Set<String> loadedMods) {
        List<String> mixins = new ArrayList<>();
        if (loadedMods.contains("adventurebackpack")) mixins.add("MixinBackpackProperty");
        if (loadedMods.contains("OpenBlocks")) mixins.add("MixinEntityLuggage");
        boolean expanded = loadedMods.contains("Baubles|Expanded");
        boolean backpacks = loadedMods.contains("okbackpack") && (expanded || loadedMods.contains("Baubles"));
        if (expanded || backpacks) mixins.add("MixinInventoryBaubles");
        if (backpacks) mixins.add("MixinBackpackWrapper");
        if (expanded) {
            mixins.add("MixinSlotBauble");
            mixins.add("MixinContainerPlayerExpanded");
        }
        if (FMLLaunchHandler.side()
            .isClient()) {
            if (loadedMods.contains("journeymap")) mixins.add("MixinWaypointStore");
            if (loadedMods.contains("XaeroMinimap") || loadedMods.contains("xaerominimap")) {
                mixins.add("MixinModSettings");
                mixins.add("MixinWaypointWorld");
                mixins.add("MixinWaypointsManager");
            }
        }
        return mixins;
    }
}
