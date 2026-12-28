package net.blay09.mods.waystones.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import net.blay09.mods.waystones.WaystoneConfig;
import net.blay09.mods.waystones.Waystones;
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

public final class EtFuturumCompassSound {

    private static final String LOCK = "item.lodestone_compass.lock";
    private static final ResourceLocation BIND = new ResourceLocation(WaystoneCompass.BIND_SOUND);
    private final ResourceLocation lockSound;

    private EtFuturumCompassSound(String namespace) {
        lockSound = new ResourceLocation(namespace, LOCK);
    }

    public static void register() {
        try {
            // MCAssetVer changes between EFR releases. Avoid inlining the compile-time value.
            Field version = Class.forName("ganymedes01.etfuturum.lib.Reference")
                .getField("MCAssetVer");
            if (!Modifier.isStatic(version.getModifiers()) || !(version.get(null) instanceof String namespace)
                || !namespace.startsWith("minecraft_")
                || namespace.length() == "minecraft_".length()) return;
            ADConfig assets = new ADConfig();
            assets.addSoundEvent(namespace.substring("minecraft_".length()), LOCK, "player");
            AssetDirectorAPI.register(assets);
            MinecraftForge.EVENT_BUS.register(new EtFuturumCompassSound(namespace));
        } catch (ReflectiveOperationException | LinkageError e) {
            Waystones.LOG.warn("Et Futurum compass sound unavailable, using the XP orb sound", e);
        }
    }

    @SubscribeEvent
    public void onSound(PlaySoundEvent17 event) {
        ISound sound = event.sound;
        if (!WaystoneConfig.useEtFuturumCompassSound || event.result != sound
            || !BIND.equals(sound.getPositionedSoundLocation())) return;

        SoundEventAccessorComposite lock = Minecraft.getMinecraft()
            .getSoundHandler()
            .getSound(lockSound);
        if (lock == null || lock.func_148721_a() == 0) return;
        event.result = new PositionedSoundRecord(
            lockSound,
            sound.getVolume(),
            sound.getPitch(),
            sound.getXPosF(),
            sound.getYPosF(),
            sound.getZPosF());
    }
}
