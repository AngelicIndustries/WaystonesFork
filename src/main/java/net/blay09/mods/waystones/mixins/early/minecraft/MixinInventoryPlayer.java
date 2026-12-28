package net.blay09.mods.waystones.mixins.early.minecraft;

import net.blay09.mods.waystones.client.render.WaystoneLocatorBar;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryPlayer.class)
public abstract class MixinInventoryPlayer {

    @Shadow
    public EntityPlayer player;

    @Inject(method = { "markDirty", "setInventorySlotContents", "dropAllItems" }, at = @At("RETURN"))
    private void waystones$changed(CallbackInfo ci) {
        if (player == Minecraft.getMinecraft().thePlayer) WaystoneLocatorBar.invalidate();
    }

    @Inject(method = { "decrStackSize", "getStackInSlotOnClosing" }, at = @At("RETURN"))
    private void waystones$removed(CallbackInfoReturnable<ItemStack> cir) {
        if (cir.getReturnValue() != null && player == Minecraft.getMinecraft().thePlayer)
            WaystoneLocatorBar.invalidate();
    }
}
