package net.blay09.mods.waystones.mixins.late;

import net.blay09.mods.waystones.compat.CompassBaubles;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import baubles.common.container.SlotBauble;

@Pseudo
@Mixin(targets = "baubles.common.container.ContainerPlayerExpanded", remap = false)
public abstract class MixinContainerPlayerExpanded extends Container {

    // Baubles normally considers only IBauble items for shift-click. Move one compass per click.
    @Inject(method = { "transferStackInSlot", "func_82846_b" }, at = @At("HEAD"), cancellable = true, require = 0)
    private void waystones$equipCompass(EntityPlayer player, int index, CallbackInfoReturnable<ItemStack> cir) {
        Slot source = getSlot(index);
        if (source.inventory != player.inventory || !CompassBaubles.wearable(source.getStack())
            || !source.canTakeStack(player)) return;
        for (Object slot : inventorySlots) {
            if (slot instanceof SlotBauble target && !target.getHasStack() && target.isItemValid(source.getStack())) {
                ItemStack compass = source.decrStackSize(1);
                target.putStack(compass);
                source.onPickupFromSlot(player, compass);
                // A non-null result with more compasses in the source makes vanilla repeat the transfer.
                cir.setReturnValue(source.getHasStack() ? null : compass.copy());
                return;
            }
        }
    }
}
