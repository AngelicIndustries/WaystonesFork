package net.blay09.mods.waystones.client;

import net.blay09.mods.waystones.item.WaystoneCompass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.ISound;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundEventAccessorComposite;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.sound.PlaySoundEvent17;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import makamys.mclib.ext.assetdirector.ADConfig;
import makamys.mclib.ext.assetdirector.AssetDirectorAPI;

public final class LodestoneAssets {

    private static final String VERSION = "1.21.10";
    public static final String DOMAIN = "minecraft_" + VERSION;
    private static final String LOCK = "item.lodestone_compass.lock";
    private static final ResourceLocation BIND = new ResourceLocation(WaystoneCompass.BIND_SOUND);
    private static final ResourceLocation LOCK_SOUND = new ResourceLocation(DOMAIN, LOCK);

    private LodestoneAssets() {}

    public static void register() {
        ADConfig assets = new ADConfig();
        assets.addJar(VERSION);
        assets.addSoundEvent(VERSION, LOCK, "player");
        AssetDirectorAPI.register(assets);
        MinecraftForge.EVENT_BUS.register(new LodestoneAssets());
    }

    @SubscribeEvent
    public void onSound(PlaySoundEvent17 event) {
        ISound sound = event.sound;
        if (event.result != sound || !BIND.equals(sound.getPositionedSoundLocation())) return;

        SoundEventAccessorComposite lock = Minecraft.getMinecraft()
            .getSoundHandler()
            .getSound(LOCK_SOUND);
        if (lock == null || lock.func_148721_a() == 0) return;
        event.result = new PositionedSoundRecord(
            LOCK_SOUND,
            sound.getVolume(),
            sound.getPitch(),
            sound.getXPosF(),
            sound.getYPosF(),
            sound.getZPosF());
    }
}
