package net.blay09.mods.waystones.mixins.early.minecraft;

import net.blay09.mods.waystones.item.StoredCompasses;
import net.minecraft.entity.player.EntityPlayerMP;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityPlayerMP.class)
public abstract class MixinEntityPlayerMP {

    // Use vanilla's existing slot comparison, including NBT changes inside a carried bag.
    @Inject(method = { "sendSlotContents", "sendContainerAndContentsToPlayer", "closeContainer" }, at = @At("RETURN"))
    private void waystones$inventoryChanged(CallbackInfo ci) {
        StoredCompasses.changed((EntityPlayerMP) (Object) this);
    }
}
