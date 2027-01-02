package ganymedes01.etfuturum.recipes.crafting;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;

import ganymedes01.etfuturum.blocks.itemblocks.ItemBlockBanner;
import ganymedes01.etfuturum.tileentities.TileEntityBanner;

/** A banner with patterns and a plain one of the same color make two with patterns. */
public class RecipeDuplicatePattern implements IRecipe {

    @Override
    public boolean matches(InventoryCrafting grid, World world) {
        return getCraftingResult(grid) != null;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting grid) {
        ItemStack patterned = null;
        ItemStack plain = null;
        for (int i = 0; i < grid.getSizeInventory(); i++) {
            ItemStack stack = grid.getStackInSlot(i);
            if (stack == null) continue;
            if (!(stack.getItem() instanceof ItemBlockBanner)) return null;
            if (TileEntityBanner.getPatterns(stack) > 0) {
                if (patterned != null) return null;
                patterned = stack;
            } else {
                if (plain != null) return null;
                plain = stack;
            }
        }
        if (patterned == null || plain == null
            || TileEntityBanner.getPatterns(patterned) > TileEntityBanner.MAX_PATTERNS
            || TileEntityBanner.getBaseColor(patterned) != TileEntityBanner.getBaseColor(plain)) return null;

        ItemStack result = patterned.copy();
        result.stackSize = 2;
        return result;
    }

    @Override
    public int getRecipeSize() {
        return 2;
    }

    /** Depends on the grid. */
    @Override
    public ItemStack getRecipeOutput() {
        return null;
    }
}
