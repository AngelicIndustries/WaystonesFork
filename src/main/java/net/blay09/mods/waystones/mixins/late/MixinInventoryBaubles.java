package net.blay09.mods.waystones.mixins.late;

import java.lang.ref.WeakReference;

import net.blay09.mods.waystones.compat.CompassBaubles;
import net.blay09.mods.waystones.item.StoredCompasses;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import baubles.api.expanded.BaubleExpandedSlots;
import cpw.mods.fml.common.Loader;

@Pseudo
@Mixin(targets = "baubles.common.container.InventoryBaubles", remap = false)
public abstract class MixinInventoryBaubles {

    @Shadow
    public WeakReference<EntityPlayer> player;

    @Inject(method = { "isItemValidForSlot", "func_94041_b" }, at = @At("HEAD"), cancellable = true, require = 0)
    private void waystones$acceptCompass(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (Loader.isModLoaded("Baubles|Expanded") && CompassBaubles.fits(stack, BaubleExpandedSlots.getSlotType(slot)))
            cir.setReturnValue(true);
    }

    @Inject(method = "syncSlotToClients", at = @At("RETURN"), require = 0)
    private void waystones$changed(CallbackInfo ci) {
        if (player.get() instanceof EntityPlayerMP owner) StoredCompasses.changed(owner);
    }
}
