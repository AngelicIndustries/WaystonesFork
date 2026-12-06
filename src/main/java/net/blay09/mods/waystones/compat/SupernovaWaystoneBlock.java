package net.blay09.mods.waystones.compat;

import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.block.BlockWaystone;
import net.blay09.mods.waystones.block.TileWaystone;
import net.minecraft.world.IBlockAccess;

import com.mitchej123.supernova.api.PackedColorLight;
import com.mitchej123.supernova.api.PositionalColoredLightSource;

// Waystone with Supernova colored light, only created when Supernova is installed (Waystones.hasSupernova).
// The color of the variant's glow at the waystone's current light level: the lava texture's average color for
// Nether, Supernova's own end portal color for End.
public class SupernovaWaystoneBlock extends BlockWaystone implements PositionalColoredLightSource {

    private SupernovaWaystoneBlock(int defaultVariant, String registryName) {
        super(defaultVariant, registryName);
    }

    public static BlockWaystone create(int defaultVariant, String registryName) {
        return new SupernovaWaystoneBlock(defaultVariant, registryName);
    }

    @Override
    public int getColoredLightEmission(IBlockAccess world, int meta, int x, int y, int z) {
        return getColoredLight(getLightValue(world, x, y, z));
    }

    @Override
    public int getColoredLightEmission(int meta) {
        return getColoredLight((int) (Waystones.getConfig().waystoneLightLevel * 15f));
    }

    private int getColoredLight(int level) {
        int color;
        switch (getDefaultVariant()) {
            case TileWaystone.VARIANT_NETHER:
                color = PackedColorLight.pack(15, 6, 1);
                break;
            case TileWaystone.VARIANT_END:
                color = PackedColorLight.pack(7, 15, 11);
                break;
            default:
                color = PackedColorLight.pack(15, 15, 15);
        }
        return PackedColorLight.pack(
            Math.round(PackedColorLight.red(color) * level / 15f),
            Math.round(PackedColorLight.green(color) * level / 15f),
            Math.round(PackedColorLight.blue(color) * level / 15f));
    }
}
