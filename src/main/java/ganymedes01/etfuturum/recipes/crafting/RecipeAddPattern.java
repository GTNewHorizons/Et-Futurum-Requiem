package ganymedes01.etfuturum.recipes.crafting;

import java.util.List;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import ganymedes01.etfuturum.blocks.itemblocks.ItemBlockBanner;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.lib.EnumColor;
import ganymedes01.etfuturum.tileentities.TileEntityBanner;
import ganymedes01.etfuturum.tileentities.TileEntityBanner.EnumBannerPattern;

/** A banner and either dyes in the shape of a pattern, or the item of a pattern and at most one dye. */
public class RecipeAddPattern implements IRecipe {

    @Override
    public boolean matches(InventoryCrafting grid, World world) {
        return getCraftingResult(grid) != null;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting grid) {
        ItemStack banner = findOnlyBanner(grid);
        if (banner == null || TileEntityBanner.getPatterns(banner) >= TileEntityBanner.MAX_PATTERNS) return null;

        for (EnumBannerPattern pattern : EnumBannerPattern.values()) {
            if (!pattern.hasValidCrafting()) continue;
            EnumColor color = pattern.hasCraftingStack() ? matchItem(grid, banner, pattern.getCraftingStack())
                : matchShape(grid, banner, pattern.getCraftingLayers());
            if (color != null) return addPattern(banner, pattern, color);
        }
        return null;
    }

    private static ItemStack findOnlyBanner(InventoryCrafting grid) {
        ItemStack banner = null;
        for (int i = 0; i < grid.getSizeInventory(); i++) {
            ItemStack stack = grid.getStackInSlot(i);
            if (stack == null || !(stack.getItem() instanceof ItemBlockBanner)) continue;
            if (banner != null) return null;
            banner = stack;
        }
        return banner;
    }

    /** The color of the new pattern, or null if the grid does not match. */
    private static EnumColor matchItem(InventoryCrafting grid, ItemStack banner, ItemStack item) {
        boolean hasItem = false;
        EnumColor color = null;
        for (int i = 0; i < grid.getSizeInventory(); i++) {
            ItemStack stack = grid.getStackInSlot(i);
            if (stack == null || stack == banner) continue;
            if (!hasItem && OreDictionary.itemMatches(item, stack, false)) {
                hasItem = true;
                continue;
            }
            if (color != null) return null;
            color = getDyeColor(stack);
            if (color == null) return null;
        }
        if (!hasItem) return null;
        return color == null ? EnumColor.BLACK : color;
    }

    /** The color of the new pattern, or null if the grid does not match. */
    private static EnumColor matchShape(InventoryCrafting grid, ItemStack banner, String[] layers) {
        if (grid.getSizeInventory() != 9) return null;
        EnumColor color = null;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = grid.getStackInSlot(i);
            if (layers[i / 3].charAt(i % 3) == ' ') {
                if (stack != null && stack != banner) return null;
                continue;
            }
            EnumColor dye = stack == null ? null : getDyeColor(stack);
            if (dye == null || color != null && dye != color) return null;
            color = dye;
        }
        return color;
    }

    private static EnumColor getDyeColor(ItemStack stack) {
        List<String> names = Utils.getOreNames(stack);
        for (EnumColor color : EnumColor.VALUES) if (names.contains(color.getOreName())) return color;
        return null;
    }

    private static ItemStack addPattern(ItemStack banner, EnumBannerPattern pattern, EnumColor color) {
        NBTTagCompound layer = new NBTTagCompound();
        layer.setString("Pattern", pattern.getPatternID());
        layer.setInteger("Color", color.getDamage());
        NBTTagList patterns = (NBTTagList) TileEntityBanner.getPatternList(banner)
            .copy();
        patterns.appendTag(layer);
        return ItemBlockBanner.withPatterns(banner, patterns);
    }

    @Override
    public int getRecipeSize() {
        return 9;
    }

    /** Depends on the grid. */
    @Override
    public ItemStack getRecipeOutput() {
        return null;
    }
}
