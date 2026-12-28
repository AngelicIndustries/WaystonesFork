package net.blay09.mods.waystones.mixins.late;

import net.blay09.mods.waystones.client.render.WaystoneLocatorBar;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "journeymap.client.waypoint.WaypointStore", remap = false)
public abstract class MixinWaypointStore {

    @Inject(method = { "add", "save", "remove", "reset", "load", "bulkSave" }, at = @At("RETURN"), require = 0)
    private void waystones$changed(CallbackInfo ci) {
        WaystoneLocatorBar.invalidate();
    }
}
