package net.blay09.mods.waystones.mixins.early.minecraft;

import java.nio.FloatBuffer;

import net.minecraft.client.renderer.ActiveRenderInfo;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ActiveRenderInfo.class)
public interface AccessorActiveRenderInfo {

    @Accessor("projection")
    static FloatBuffer waystones$getProjection() {
        throw new AssertionError();
    }
}
