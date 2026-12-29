package net.blay09.mods.waystones.mixins.late;

import net.blay09.mods.waystones.compat.CompassBaubles;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "baubles.common.container.SlotBauble", remap = false)
public abstract class MixinSlotBauble {

    @Shadow
    public abstract String getSlotType();

    // Vanilla registers the compass as a plain Item. Keep the exception local to Baubles.
    @Inject(method = { "isItemValid", "func_75214_a" }, at = @At("HEAD"), cancellable = true, require = 0)
    private void waystones$acceptCompass(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (CompassBaubles.fits(stack, getSlotType())) cir.setReturnValue(true);
    }
}
