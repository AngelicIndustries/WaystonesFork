package net.blay09.mods.waystones.mixins.late;

import net.blay09.mods.waystones.item.StoredCompasses;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "ruiseki.okbackpack.common.block.BackpackWrapper", remap = false)
public abstract class MixinBackpackWrapper {

    @Shadow
    public ItemStack backpack;

    // An auto-pickup can change the contents without changing the equipped Baubles slot.
    @Inject(method = "writeToItem()V", at = @At("RETURN"), require = 0)
    private void waystones$saved(CallbackInfo ci) {
        if (backpack != null) StoredCompasses.backpackSaved(backpack);
    }
}
