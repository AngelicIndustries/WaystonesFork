package net.blay09.mods.waystones.mixins.late;

import net.blay09.mods.waystones.compat.Luggage;
import net.blay09.mods.waystones.item.StoredCompasses;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.inventory.IInventory;
import net.minecraft.world.WorldServer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import openmods.inventory.GenericInventory;

@Pseudo
@Mixin(targets = "openblocks.common.entity.EntityLuggage", remap = false)
public abstract class MixinEntityLuggage implements Luggage {

    @Shadow
    public abstract GenericInventory getInventory();

    @Override
    public IInventory waystones$inventory() {
        return getInventory();
    }

    // Lightning replaces the inventory. Attach a callback to each new one.
    @Inject(method = "createInventory", at = @At("RETURN"), require = 0)
    private void waystones$watch(CallbackInfoReturnable<GenericInventory> cir) {
        EntityTameable luggage = (EntityTameable) (Object) this;
        // The inventory icon is rendered with a dummy entity whose world is null.
        if (luggage.worldObj instanceof WorldServer) cir.getReturnValue()
            .addCallback((inventory, slot) -> StoredCompasses.changed(luggage));
    }
}
