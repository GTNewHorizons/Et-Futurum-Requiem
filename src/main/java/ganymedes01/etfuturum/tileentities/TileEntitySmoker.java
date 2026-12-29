package ganymedes01.etfuturum.tileentities;

import net.minecraft.item.ItemStack;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.recipes.SmokerRecipes;

public class TileEntitySmoker extends TileEntityFastFurnace {

    public TileEntitySmoker() {
        super("smoker", ModBlocks.SMOKER, ModBlocks.LIT_SMOKER);
    }

    @Override
    public ItemStack getCookingResult(ItemStack input) {
        return SmokerRecipes.smelting()
            .getSmeltingResult(input);
    }

    // GT5U adds the pollution with a mixin that needs this method in this class
    @Override
    public void updateEntity() {
        super.updateEntity();
    }
}
