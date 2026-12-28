package net.blay09.mods.waystones.client.render;

import java.awt.Color;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import net.blay09.mods.waystones.WaystoneConfig;
import net.blay09.mods.waystones.WaystoneConfig.LocatorBarDisplay;
import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.client.LodestoneAssets;
import net.blay09.mods.waystones.compat.WaypointColors;
import net.blay09.mods.waystones.item.WaystoneCompass;
import net.blay09.mods.waystones.mixins.early.minecraft.AccessorActiveRenderInfo;
import net.blay09.mods.waystones.network.message.MessageStoredCompasses;
import net.blay09.mods.waystones.util.BlockPos;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiEnchantment;
import net.minecraft.client.gui.GuiRepair;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.lwjgl.opengl.GL11;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import ganymedes01.etfuturum.spectator.SpectatorMode;

// Locator Lodestones for waystone-bound vanilla compasses. No target chunks are needed.
public class WaystoneLocatorBar extends Gui implements IResourceManagerReloadListener {

    private static final int XP_TICKS = 100;
    private static final double HALF_ANGLE = 60;
    private static final int BAR_WIDTH = 182;
    private static final int MARKER_WIDTH = 9;
    private static final String MARKER_PATH = "locator_lodestones:textures/gui/sprites/hud/locator_bar_dot/lodestone_";
    private static final ResourceLocation[] MARKERS = { new ResourceLocation(MARKER_PATH + "0.png"),
        new ResourceLocation(MARKER_PATH + "1.png"), new ResourceLocation(MARKER_PATH + "2.png") };
    private static final String HUD = "textures/gui/sprites/hud/locator_bar_";
    private static final ResourceLocation BAR = new ResourceLocation(LodestoneAssets.DOMAIN, HUD + "background.png");
    private static final ResourceLocation UP = new ResourceLocation(LodestoneAssets.DOMAIN, HUD + "arrow_up.png");
    private static final ResourceLocation DOWN = new ResourceLocation(LodestoneAssets.DOMAIN, HUD + "arrow_down.png");
    private static final Comparator<Marker> FAR_FIRST = Comparator.comparingDouble((Marker m) -> m.distanceSq)
        .reversed();

    private static final AtomicBoolean DIRTY = new AtomicBoolean(true);
    private static volatile MessageStoredCompasses stored;

    private final List<Marker> markers = new ArrayList<>();
    private boolean ready;
    private EntityPlayer player;
    private int dimension;
    private int level;
    private float progress;
    private int xpTicks;
    private double lastFrame;
    private float locatorOpacity;
    private float jumpOpacity;
    private float jumpPower;
    private boolean wasUsingXpScreen;
    private ItemStack held;
    private boolean spectator;
    private final boolean hasEtFuturum = Loader.isModLoaded("etfuturum");

    public static void invalidate() {
        DIRTY.set(true);
    }

    public static void setStoredCompasses(MessageStoredCompasses message) {
        stored = message;
        invalidate();
    }

    @SubscribeEvent
    public void disconnect(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        setStoredCompasses(null);
    }

    @Override
    public void onResourceManagerReload(IResourceManager resources) {
        ready = false;
        for (ResourceLocation sprite : new ResourceLocation[] { BAR, UP, DOWN }) {
            try (InputStream ignored = resources.getResource(sprite)
                .getInputStream()) {
                // Keep the normal XP bar if AssetDirector couldn't load the HUD.
            } catch (IOException e) {
                return;
            }
        }
        ready = true;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer current = mc.thePlayer;
        if (!ready || current == null
            || !WaystoneConfig.enableWaystoneLocatorBar
            || !Waystones.getConfig().enableWaystoneCompasses) {
            player = null;
            held = null;
            markers.clear();
            return;
        }
        if (mc.isGamePaused()) return;
        boolean usingXpScreen = isXpScreen(mc);
        if (player != current || dimension != current.dimension) {
            player = current;
            dimension = player.dimension;
            xpTicks = 0;
            invalidate();
            lastFrame = player.ticksExisted;
            locatorOpacity = 0;
            jumpOpacity = 0;
        } else if (usingXpScreen || wasUsingXpScreen) {
            // Spending levels in a GUI must not keep the XP bar up after closing it.
            xpTicks = 0;
        } else if (level != player.experienceLevel || progress != player.experience) {
            xpTicks = XP_TICKS;
        } else if (xpTicks > 0) {
            xpTicks--;
        }
        wasUsingXpScreen = usingXpScreen;
        level = player.experienceLevel;
        progress = player.experience;

        spectator = !WaystoneConfig.locatorBarShowInSpectator && hasEtFuturum && SpectatorMode.isSpectator(player);
        if (DIRTY.getAndSet(false) || held != player.getHeldItem()) {
            held = player.getHeldItem();
            refreshMarkers();
        }
        EntityLivingBase camera = mc.renderViewEntity;
        if (camera == null) return;
        for (Marker marker : markers) {
            marker.distanceSq = camera.getDistanceSq(
                marker.pos.getX() + 0.5,
                marker.pos.getY() + 0.5 + camera.yOffset,
                marker.pos.getZ() + 0.5);
        }
        // A nearby waypoint covers a distant one at the same bearing.
        if (markers.size() > 1) markers.sort(FAR_FIRST);
    }

    private void refreshMarkers() {
        Map<BlockPos, Marker> targets = new LinkedHashMap<>();
        // Backhand's offhand is also a slot in mainInventory.
        for (ItemStack stack : player.inventory.mainInventory) {
            NBTTagCompound target = WaystoneCompass.binding(stack);
            if (target == null || target.getBoolean("Broken") || target.getInteger("Dimension") != dimension) continue;
            add(
                targets,
                target.getLong("Position"),
                target.getString("Name"),
                stack.hasDisplayName() ? stack.getDisplayName() : "",
                stack == held);
        }
        MessageStoredCompasses snapshot = stored;
        if (snapshot != null && snapshot.dimension == dimension) {
            for (MessageStoredCompasses.Target target : snapshot.targets) {
                if ((target.inventories & ~WaystoneConfig.locatorInventories) == 0)
                    add(targets, target.position, target.name, target.customName, false);
            }
        }
        markers.clear();
        if (targets.isEmpty()) return;

        WaypointColors lookup = new WaypointColors();
        for (Marker marker : targets.values()) {
            if (marker.color == -1) lookup.request(marker.pos, marker.waystoneName);
        }
        Map<BlockPos, Integer> colors = lookup.resolve(dimension);
        for (Marker marker : targets.values()) {
            if (marker.color == -1) {
                Integer waypoint = colors.get(marker.pos);
                marker.color = waypoint != null ? waypoint : Marker.defaultColor(marker.pos, dimension);
            }
            markers.add(marker);
        }
    }

    private static void add(Map<BlockPos, Marker> targets, long position, String name, String custom, boolean held) {
        BlockPos pos = BlockPos.fromLong(position);
        Marker marker = new Marker(pos, custom, name, held);
        Marker previous = targets.get(pos);
        if (previous == null || marker.priority > previous.priority) targets.put(pos, marker);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onOverlay(RenderGameOverlayEvent.Pre event) {
        // Forge emits JUMPBAR instead of EXPERIENCE while riding a horse.
        boolean riding = event.type == RenderGameOverlayEvent.ElementType.JUMPBAR;
        if ((!riding && event.type != RenderGameOverlayEvent.ElementType.EXPERIENCE) || !ready
            || player == null
            || spectator) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer != player || player.dimension != dimension
            || mc.renderViewEntity == null
            || mc.gameSettings.hideGUI
            || !WaystoneConfig.enableWaystoneLocatorBar
            || !Waystones.getConfig().enableWaystoneCompasses) return;

        boolean tab = mc.gameSettings.keyBindPlayerList.getIsKeyPressed();
        LocatorBarDisplay mode = WaystoneConfig.locatorBarDisplay;
        boolean survival = mc.playerController.gameIsSurvivalOrAdventure();
        boolean xp = survival && (xpTicks > 0 || isXpScreen(mc));
        boolean show = !markers.isEmpty() && switch (mode) {
            case DEFAULT -> !xp;
            case TAB_FORCES -> tab || !xp;
            case TAB_ONLY -> tab;
        };
        double now = player.ticksExisted + (double) event.partialTicks;
        double elapsed = Math.max(0, now - lastFrame);
        lastFrame = now;
        if (riding && markers.isEmpty()) {
            locatorOpacity = jumpOpacity = 0;
            return;
        }
        locatorOpacity = fade(
            locatorOpacity,
            show,
            elapsed,
            WaystoneConfig.locatorBarFadeInTicks,
            WaystoneConfig.locatorBarFadeOutTicks);

        // 1.7.10 retains the charge through the cooldown. Keep the last fill while the meter fades.
        float charge = riding ? mc.thePlayer.getHorseJumpPower() : 0;
        if (charge > 0) jumpPower = charge;
        boolean jump = charge > 0 && !(mode == LocatorBarDisplay.TAB_FORCES && tab);
        jumpOpacity = riding
            ? fade(
                jumpOpacity,
                jump,
                elapsed,
                WaystoneConfig.horseJumpBarFadeInTicks,
                WaystoneConfig.horseJumpBarFadeOutTicks)
            : 0;
        // Leave the fully visible jump meter and unmounted XP bar to Forge.
        if (jumpOpacity == 1 || (!riding && locatorOpacity == 0)) return;

        event.setCanceled(true);
        int width = event.resolution.getScaledWidth();
        int top = event.resolution.getScaledHeight() - 29;
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        float base = 1 - jumpOpacity;
        if (survival && locatorOpacity < 1)
            drawMeter(mc, width / 2, top, 64, player.experience, base * (1 - locatorOpacity));
        if (locatorOpacity > 0) drawMarkers(
            mc,
            width,
            top,
            event.partialTicks,
            tab && WaystoneConfig.locatorBarShowNames,
            base * locatorOpacity);
        if (jumpOpacity > 0) drawMeter(mc, width / 2, top, 84, jumpPower, jumpOpacity);
        if (survival && player.experienceLevel > 0 && base * 255 >= 4) drawLevel(
            mc.fontRenderer,
            width / 2,
            top - 6 - Math.round(5 * locatorOpacity),
            player.experienceLevel,
            base);
        mc.getTextureManager()
            .bindTexture(icons);
        GL11.glColor4f(1, 1, 1, 1);
        GL11.glEnable(GL11.GL_BLEND);
    }

    private static boolean isXpScreen(Minecraft mc) {
        return mc.currentScreen instanceof GuiRepair || mc.currentScreen instanceof GuiEnchantment;
    }

    private static float fade(float opacity, boolean visible, double elapsed, int inTicks, int outTicks) {
        int ticks = visible ? inTicks : outTicks;
        if (ticks == 0) return visible ? 1 : 0;
        float step = (float) (elapsed / ticks);
        return visible ? Math.min(1, opacity + step) : Math.max(0, opacity - step);
    }

    private void drawMeter(Minecraft mc, int center, int top, int v, float progress, float alpha) {
        mc.getTextureManager()
            .bindTexture(icons);
        GL11.glColor4f(1, 1, 1, alpha);
        int left = center - BAR_WIDTH / 2;
        drawTexturedModalRect(left, top, 0, v, BAR_WIDTH, 5);
        int filled = (int) (progress * (BAR_WIDTH + 1));
        if (filled > 0) drawTexturedModalRect(left, top, 0, v + 5, filled, 5);
    }

    private static void drawLevel(FontRenderer font, int center, int y, int level, float opacity) {
        int alpha = (int) (255 * opacity) << 24;
        String text = Integer.toString(level);
        int x = center - font.getStringWidth(text) / 2;
        font.drawString(text, x - 1, y, alpha);
        font.drawString(text, x + 1, y, alpha);
        font.drawString(text, x, y - 1, alpha);
        font.drawString(text, x, y + 1, alpha);
        font.drawString(text, x, y, alpha | 0x80FF20);
    }

    // The vanilla nine-slice background has two 5px caps and a repeating 2px center.
    private void drawBar(Minecraft mc, int center, int top, float opacity) {
        mc.getTextureManager()
            .bindTexture(BAR);
        GL11.glColor4f(1, 1, 1, opacity);
        int left = center - BAR_WIDTH / 2;
        Tessellator tess = Tessellator.instance;
        tess.startDrawingQuads();
        segment(tess, left, top, 0, 5);
        for (int x = 5; x < BAR_WIDTH - 5; x += 2) segment(tess, left + x, top, 5, 2);
        segment(tess, left + BAR_WIDTH - 5, top, 7, 5);
        tess.draw();
    }

    private static void segment(Tessellator tess, int x, int y, int u, int width) {
        double start = u / 12.0;
        double end = (u + width) / 12.0;
        tess.addVertexWithUV(x, y + 5, 0, start, 1);
        tess.addVertexWithUV(x + width, y + 5, 0, end, 1);
        tess.addVertexWithUV(x + width, y, 0, end, 0);
        tess.addVertexWithUV(x, y, 0, start, 0);
    }

    private void drawMarkers(Minecraft mc, int width, int top, float partial, boolean names, float opacity) {
        EntityLivingBase camera = mc.renderViewEntity;
        double x = camera.prevPosX + (camera.posX - camera.prevPosX) * partial;
        double y = camera.prevPosY + (camera.posY - camera.prevPosY) * partial - camera.yOffset + 1.62;
        double z = camera.prevPosZ + (camera.posZ - camera.prevPosZ) * partial;
        double yaw = camera.prevRotationYaw + (camera.rotationYaw - camera.prevRotationYaw) * partial;
        double pitch = camera.prevRotationPitch + (camera.rotationPitch - camera.prevRotationPitch) * partial;
        if (mc.gameSettings.thirdPersonView == 2) {
            yaw += 180;
            pitch = -pitch;
        }

        if (mc.gameSettings.thirdPersonView != 0) {
            x += ActiveRenderInfo.objectX;
            y += ActiveRenderInfo.objectY;
            z += ActiveRenderInfo.objectZ;
        }

        drawBar(mc, width / 2, top, opacity);
        double sinPitch = Math.sin(Math.toRadians(pitch));
        double cosPitch = Math.cos(Math.toRadians(pitch));
        double projection = AccessorActiveRenderInfo.waystones$getProjection()
            .get(5);
        Marker closest = null;
        double best = HALF_ANGLE + 1;
        int labelX = 0;
        for (Marker marker : markers) {
            double dx = marker.pos.getX() + 0.5 - x;
            double dy = marker.pos.getY() + 0.5 - y;
            double dz = marker.pos.getZ() + 0.5 - z;
            double relative = MathHelper.wrapAngleTo180_double(Math.toDegrees(Math.atan2(-dx, dz)) - yaw);
            double offset = relative * (BAR_WIDTH - MARKER_WIDTH) / (2 * HALF_ANGLE);
            // Locator Lodestones gives Tab labels one extra degree and truncates their offset.
            if (names && Math.abs(relative) < best) {
                closest = marker;
                best = Math.abs(relative);
                labelX = width / 2 + (int) offset + 1;
            }
            // Vanilla clips the left endpoint, includes the right and floors negative offsets.
            if (relative <= -HALF_ANGLE || relative > HALF_ANGLE) continue;
            int center = width / 2 + MathHelper.floor_double(offset);
            marker.draw(mc, center, top + 2, opacity);

            // Test the projected vertical bounds, including the reduced depth near the edges.
            double forward = Math.sqrt(dx * dx + dz * dz) * Math.cos(Math.toRadians(relative));
            double depth = forward * cosPitch - dy * sinPitch;
            double height = (dy * cosPitch + forward * sinPitch) * projection;
            if (Math.abs(height) > Math.abs(depth)) drawArrow(mc, center, top, height > 0, opacity);
            else if (depth < 0 && height != 0) drawArrow(mc, center, top, height < 0, opacity);
        }
        GL11.glColor4f(1, 1, 1, 1);
        // FontRenderer treats alpha values below 4 as fully opaque.
        if (closest != null && opacity * 255 >= 4) {
            FontRenderer font = mc.fontRenderer;
            String text = closest.name;
            int size = font.getStringWidth(text);
            int left = labelX - size / 2;
            int yText = top - 10;
            drawRect(left - 2, yText - 2, left + size + 2, yText + 11, (int) (127 * opacity) << 24);
            GL11.glEnable(GL11.GL_BLEND);
            font.drawStringWithShadow(text, left, yText, ((int) (255 * opacity) << 24) | 0xFFFFFF);
        }
    }

    private void drawArrow(Minecraft mc, int center, int top, boolean above, float opacity) {
        mc.getTextureManager()
            .bindTexture(above ? UP : DOWN);
        GL11.glColor4f(1, 1, 1, opacity);
        // Vanilla's arrow animation holds the first frame for ten ticks and the second for four.
        int v = mc.ingameGUI.getUpdateCounter() % 14 < 10 ? 0 : 5;
        Gui.func_146110_a(center - 3, top + (above ? -6 : 6), 0, v, 7, 5, 7, 10);
    }

    private static class Marker {

        private static final Pattern RGB = Pattern.compile("#[0-9a-fA-F]{6}");
        private static final Pattern LEGACY = Pattern.compile("[&\\u00a7][0-9a-fA-F]");
        private static final Pattern CODE = Pattern.compile(" ?[({<\\[]?(?:" + RGB + "|" + LEGACY + ")[)}>\\]]?");
        private static final int[] COLORS = { 0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00,
            0xAAAAAA, 0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF };

        private final BlockPos pos;
        private final String name;
        private final String waystoneName;
        private final int priority;
        private int color;
        private double distanceSq;

        Marker(BlockPos pos, String custom, String waystoneName, boolean held) {
            this.waystoneName = waystoneName;
            this.pos = pos;
            String label = CODE.matcher(custom)
                .replaceAll("")
                .trim();
            name = label.isEmpty() ? waystoneName : label;
            color = compassColor(custom);
            // A color code beats an uncolored duplicate. Prefer the held stack on ties.
            priority = (color >= 0 ? 2 : 0) + (held ? 1 : 0);
        }

        private static int compassColor(String custom) {
            if (WaystoneConfig.locatorBarCustomColors) {
                Matcher rgb = RGB.matcher(custom);
                if (rgb.find()) return Integer.parseInt(
                    rgb.group()
                        .substring(1),
                    16);
                Matcher legacy = LEGACY.matcher(custom);
                if (legacy.find()) return COLORS[Character.digit(
                    legacy.group()
                        .charAt(1),
                    16)];
            }
            return -1;
        }

        private static int defaultColor(BlockPos pos, int dimension) {
            if (WaystoneConfig.locatorBarColor >= 0) return WaystoneConfig.locatorBarColor;
            // Locator Lodestones uses "lodestone_" + GlobalPos as the vanilla waypoint identifier.
            String world = switch (dimension) {
                case 0 -> "minecraft:overworld";
                case -1 -> "minecraft:the_nether";
                case 1 -> "minecraft:the_end";
                default -> "forge:dimension_" + dimension;
            };
            String id = "lodestone_ResourceKey[minecraft:dimension / " + world
                + "] BlockPos{x="
                + pos.getX()
                + ", y="
                + pos.getY()
                + ", z="
                + pos.getZ()
                + "}";
            int rgb = id.hashCode();
            float[] hsv = Color.RGBtoHSB(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, null);
            return Color.HSBtoRGB(hsv[0], hsv[1], 0.9f) & 0xFFFFFF;
        }

        void draw(Minecraft mc, int x, int y, float opacity) {
            // A three-sprite waypoint style selects the middle sprite throughout the near-to-far interval.
            int index = distanceSq < 128 * 128 ? 0 : distanceSq < 332 * 332 ? 1 : 2;
            mc.getTextureManager()
                .bindTexture(MARKERS[index]);
            GL11.glColor4ub((byte) (color >> 16), (byte) (color >> 8), (byte) color, (byte) (255 * opacity));
            int half = MARKER_WIDTH / 2;
            Gui.func_146110_a(x - half, y - half, 0, 0, MARKER_WIDTH, MARKER_WIDTH, MARKER_WIDTH, MARKER_WIDTH);
        }
    }
}
