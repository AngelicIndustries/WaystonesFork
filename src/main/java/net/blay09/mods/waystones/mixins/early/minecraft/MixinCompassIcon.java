package net.blay09.mods.waystones.mixins.early.minecraft;

import net.blay09.mods.waystones.client.render.WaystoneCompassRenderer;
import net.blay09.mods.waystones.item.WaystoneCompass;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class MixinCompassIcon {

    @Inject(method = "getIconIndex", at = @At("HEAD"), cancellable = true)
    private void waystones$inventoryIcon(ItemStack stack, CallbackInfoReturnable<IIcon> cir) {
        IIcon icon = WaystoneCompassRenderer.icon(stack);
        if (icon != null) cir.setReturnValue(icon);
    }

    @Inject(
        method = "getIcon(Lnet/minecraft/item/ItemStack;I)Lnet/minecraft/util/IIcon;",
        at = @At("HEAD"),
        cancellable = true,
        remap = false)
    private void waystones$heldIcon(ItemStack stack, int pass, CallbackInfoReturnable<IIcon> cir) {
        IIcon icon = WaystoneCompassRenderer.icon(stack);
        if (icon != null) cir.setReturnValue(icon);
    }

    @Inject(method = "hasEffect(Lnet/minecraft/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void waystones$glint(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (WaystoneCompass.binding(stack) != null) cir.setReturnValue(true);
    }
}
