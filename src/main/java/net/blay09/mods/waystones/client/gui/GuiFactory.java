package net.blay09.mods.waystones.client.gui;

import java.util.Set;

import net.blay09.mods.waystones.WaystoneConfig;
import net.blay09.mods.waystones.Waystones;
import net.blay09.mods.waystones.client.ClientProxy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.common.config.ConfigElement;

import com.google.common.collect.Lists;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.client.IModGuiFactory;
import cpw.mods.fml.client.config.GuiConfig;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.ModContainer;

@SuppressWarnings("unused")
public class GuiFactory implements IModGuiFactory {

    @Override
    public void initialize(Minecraft minecraftInstance) {}

    @Override
    public Class<? extends GuiScreen> mainConfigGuiClass() {
        return ConfigGui.class;
    }

    @Override
    public Set<RuntimeOptionCategoryElement> runtimeGuiCategories() {
        return null;
    }

    @Override
    public RuntimeOptionGuiHandler getHandlerFor(RuntimeOptionCategoryElement element) {
        return null;
    }

    // Follow the same factory as the Mods screen, including Carbon's optional Forge override.
    static GuiScreen forWarpStone(GuiScreen parent) {
        try {
            ModContainer mod = Loader.instance()
                .getIndexedModList()
                .get(Waystones.MODID);
            IModGuiFactory factory = mod == null ? null
                : FMLClientHandler.instance()
                    .getGuiFactoryFor(mod);
            if (factory != null && !(factory instanceof GuiFactory)) {
                Class<? extends GuiScreen> type = factory.mainConfigGuiClass();
                if (type != null) return type.getConstructor(GuiScreen.class)
                    .newInstance(parent);
            }
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            Waystones.LOG.warn("Could not open the registered config screen", error);
        }
        return new ConfigGui(parent);
    }

    public static class ConfigGui extends GuiConfig {

        public ConfigGui(GuiScreen parentScreen) {
            super(
                parentScreen,
                Lists.newArrayList(
                    new ConfigElement(
                        WaystoneConfig.getRawConfig()
                            .getCategory(WaystoneConfig.Categories.general)),
                    new ConfigElement(
                        WaystoneConfig.getRawConfig()
                            .getCategory(WaystoneConfig.Categories.lodestone)),
                    new ConfigElement(
                        WaystoneConfig.getRawConfig()
                            .getCategory(WaystoneConfig.Categories.worldgen)),
                    new ConfigElement(
                        WaystoneConfig.getRawConfig()
                            .getCategory(WaystoneConfig.Categories.naming)),
                    new ConfigElement(
                        WaystoneConfig.getRawConfig()
                            .getCategory(WaystoneConfig.Categories.journeyMap)),
                    new ConfigElement(
                        WaystoneConfig.getRawConfig()
                            .getCategory(WaystoneConfig.Categories.xaeroMinimap)),
                    new ConfigElement(
                        WaystoneConfig.getRawConfig()
                            .getCategory(WaystoneConfig.Categories.antiqueAtlas)),
                    new ConfigElement(
                        WaystoneConfig.getRawConfig()
                            .getCategory(WaystoneConfig.Categories.client))),
                Waystones.MODID,
                Waystones.MODID,
                false,
                false,
                I18n.format("gui.waystones:configTitle"));
        }

        @Override
        public void initGui() {
            super.initGui();
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            // You can do things like create animations, draw additional elements, etc. here
            super.drawScreen(mouseX, mouseY, partialTicks);
        }

        @Override
        protected void actionPerformed(GuiButton b) {
            super.actionPerformed(b);
            /* "Done" button */
            if (b.id == 2000) {
                ClientProxy.applyLocalSettings();
                Waystones.configuration.save();
            }
        }
    }
}
