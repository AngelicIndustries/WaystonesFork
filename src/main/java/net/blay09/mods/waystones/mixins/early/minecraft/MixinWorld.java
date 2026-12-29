package net.blay09.mods.waystones.mixins.early.minecraft;

import net.blay09.mods.waystones.compat.Luggage;
import net.blay09.mods.waystones.item.StoredCompasses;
import net.minecraft.entity.Entity;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(World.class)
public abstract class MixinWorld {

    // These hooks also cover chunk loads and unloads without searching the world's entity list.
    @Inject(method = "onEntityAdded", at = @At("RETURN"))
    private void waystones$added(Entity entity, CallbackInfo ci) {
        if (entity instanceof Luggage luggage && !entity.worldObj.isRemote) StoredCompasses.track(luggage, true);
    }

    @Inject(method = "onEntityRemoved", at = @At("RETURN"))
    private void waystones$removed(Entity entity, CallbackInfo ci) {
        if (entity instanceof Luggage luggage && !entity.worldObj.isRemote) StoredCompasses.track(luggage, false);
    }
}
