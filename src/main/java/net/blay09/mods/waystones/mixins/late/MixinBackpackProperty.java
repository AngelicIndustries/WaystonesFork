package net.blay09.mods.waystones.mixins.late;

import net.blay09.mods.waystones.item.StoredCompasses;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "com.darkona.adventurebackpack.playerProperties.BackpackProperty", remap = false)
public abstract class MixinBackpackProperty {

    @Shadow
    public abstract EntityPlayer getPlayer();

    @Inject(method = "setWearable", at = @At("RETURN"), require = 0)
    private void waystones$changed(CallbackInfo ci) {
        if (getPlayer() instanceof EntityPlayerMP player) StoredCompasses.changed(player);
    }
}
