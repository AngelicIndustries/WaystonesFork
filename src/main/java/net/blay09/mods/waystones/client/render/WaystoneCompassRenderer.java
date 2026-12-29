package net.blay09.mods.waystones.client.render;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.WeakHashMap;

import javax.imageio.ImageIO;

import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.compat.CompassBaubles;
import net.blay09.mods.waystones.item.WaystoneCompass;
import net.blay09.mods.waystones.util.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.entity.item.EntityItemFrame;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderItemInFrameEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

import baubles.api.expanded.BaubleItemHelper;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

public class WaystoneCompassRenderer {

    private static final double TURN = 2 * Math.PI;
    private static final ResourceLocation COMPASS = new ResourceLocation("textures/items/compass.png");
    private static final Map<ItemStack, Needle> needles = new WeakHashMap<>();
    private static IIcon[] frames = new IIcon[0];

    @SubscribeEvent
    public void stitch(TextureStitchEvent.Pre event) {
        if (event.map.getTextureType() != 1) return;
        frames = new IIcon[0];
        IResourceManager resources = Minecraft.getMinecraft()
            .getResourceManager();
        try (InputStream stream = resources.getResource(COMPASS)
            .getInputStream()) {
            BufferedImage strip = ImageIO.read(stream);
            if (strip == null || strip.getHeight() % strip.getWidth() != 0 || strip.getWidth() == strip.getHeight()) {
                Waystones.LOG.warn("Expected a vertical compass animation strip in {}", COMPASS);
                return;
            }

            int size = strip.getWidth();
            IIcon[] icons = new IIcon[strip.getHeight() / size];
            for (int i = 0; i < icons.length; i++) {
                Frame frame = new Frame(i, strip.getSubimage(0, i * size, size, size));
                if (!event.map.setTextureEntry(frame.getIconName(), frame)) return;
                icons[i] = frame;
            }
            frames = icons;
            Waystones.debug("Loaded " + icons.length + " compass frames at " + size + "x" + size);
        } catch (IOException e) {
            Waystones.LOG.warn("Could not read compass animation", e);
        }
    }

    // The shared vanilla sprite keeps animating for ordinary compasses.
    private static class Frame extends TextureAtlasSprite {

        Frame(int index, BufferedImage image) {
            super(Waystones.MODID + ":compass_" + index);
            BufferedImage[] levels = new BufferedImage[1 + Integer.numberOfTrailingZeros(image.getWidth())];
            levels[0] = image;
            loadSprite(levels, null, false);
        }

        @Override
        public boolean hasCustomLoader(IResourceManager manager, ResourceLocation location) {
            return true;
        }

        @Override
        public boolean load(IResourceManager manager, ResourceLocation location) {
            // Already loaded from the strip. Forge stitches custom sprites that return false.
            return false;
        }

        @Override
        public void updateAnimation() {
            // RenderItemFrame tries to animate the compass after drawing it.
        }
    }

    @SubscribeEvent
    public void onFrame(RenderItemInFrameEvent event) {
        if (WaystoneCompass.binding(event.item) != null) event.item.setItemFrame(event.entityItemFrame);
    }

    @SubscribeEvent
    public void onTooltip(ItemTooltipEvent event) {
        NBTTagCompound tag = WaystoneCompass.binding(event.itemStack);
        if (tag == null) return;
        event.toolTip.add(
            EnumChatFormatting.GRAY
                + I18n.format("tooltip.waystones:boundTo", EnumChatFormatting.DARK_AQUA + tag.getString("Name")));
        if (tag.getBoolean("Broken")) event.toolTip.add(I18n.format("waystones:waystoneBroken"));
        else if (Loader.isModLoaded("Baubles|Expanded") && CompassBaubles.wearable(event.itemStack))
            BaubleItemHelper.addSlotInformation(event.toolTip, CompassBaubles.TYPES);
    }

    public static IIcon icon(ItemStack stack) {
        NBTTagCompound tag = WaystoneCompass.binding(stack);
        if (tag == null || frames.length == 0) return null;
        EntityPlayer viewer = Minecraft.getMinecraft().thePlayer;
        if (viewer == null) return null;

        EntityItemFrame frame = stack.getItemFrame();
        long tick = viewer.worldObj.getTotalWorldTime();
        boolean lost = tag.getBoolean("Broken") || viewer.dimension != tag.getInteger("Dimension");
        double angle;
        if (lost) {
            angle = (tick % 20) * TURN / 20;
        } else {
            BlockPos target = BlockPos.fromLong(tag.getLong("Position"));
            double x = frame == null ? viewer.posX : frame.posX;
            double z = frame == null ? viewer.posZ : frame.posZ;
            double yaw = frame == null ? viewer.rotationYaw : 180 + frame.hangingDirection * 90;
            angle = Math.atan2(target.getZ() + 0.5 - z, target.getX() + 0.5 - x) - Math.toRadians(yaw % 360 - 90);
            if (frame == null) {
                angle = needles.computeIfAbsent(stack, key -> new Needle())
                    .update(angle, tick);
            }
        }
        int index = (int) Math.floor((angle / TURN % 1 + 1) * frames.length);
        return frames[index % frames.length];
    }

    // Vanilla compass inertia, advanced only once per tick even when rendered in multiple places.
    private static class Needle {

        private long lastTick = Long.MIN_VALUE;
        private double angle;
        private double velocity;

        double update(double target, long tick) {
            if (tick != lastTick) {
                if (tick != lastTick + 1) {
                    angle = target;
                    velocity = 0;
                } else {
                    double delta = Math.IEEEremainder(target - angle, TURN);
                    velocity = (velocity + Math.max(-1, Math.min(1, delta)) * 0.1) * 0.8;
                    angle += velocity;
                }
                lastTick = tick;
            }
            return angle;
        }
    }
}
