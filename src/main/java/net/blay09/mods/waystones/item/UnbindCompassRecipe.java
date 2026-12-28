package net.blay09.mods.waystones.item;

import net.blay09.mods.waystones.Waystones;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.oredict.RecipeSorter;

import cpw.mods.fml.common.registry.GameRegistry;

public final class UnbindCompassRecipe implements IRecipe {

    private final Item cloth;

    private UnbindCompassRecipe(Item cloth) {
        this.cloth = cloth;
    }

    public static void register() {
        Item cloth = GameRegistry.findItem("Botania", "spellCloth");
        if (cloth == null) return;
        RecipeSorter.register(
            "waystones:unbind_compass",
            UnbindCompassRecipe.class,
            RecipeSorter.Category.SHAPELESS,
            "after:minecraft:shapeless");
        GameRegistry.addRecipe(new UnbindCompassRecipe(cloth));
    }

    private ItemStack findCompass(InventoryCrafting grid) {
        if (!Waystones.getConfig().enableSpellbindingCloth) return null;
        ItemStack compass = null;
        boolean hasCloth = false;
        for (int i = 0; i < grid.getSizeInventory(); i++) {
            ItemStack stack = grid.getStackInSlot(i);
            if (stack == null) continue;
            if (!hasCloth && stack.getItem() == cloth) {
                hasCloth = true;
            } else if (compass == null && WaystoneCompass.binding(stack) != null && !stack.isItemEnchanted()) {
                // Leave real enchantments to Botania's disenchanting recipe first.
                compass = stack;
            } else return null;
        }
        return hasCloth ? compass : null;
    }

    @Override
    public boolean matches(InventoryCrafting grid, World world) {
        return findCompass(grid) != null;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting grid) {
        ItemStack compass = findCompass(grid);
        if (compass == null) return null;
        ItemStack result = compass.copy();
        result.stackSize = 1;
        result.getTagCompound()
            .removeTag(WaystoneCompass.TAG);
        if (result.getTagCompound()
            .hasNoTags()) result.setTagCompound(null);
        return result;
    }

    @Override
    public int getRecipeSize() {
        return 2;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return null;
    }
}
