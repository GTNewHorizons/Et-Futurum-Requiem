package ganymedes01.etfuturum.tileentities;

import net.minecraft.item.ItemStack;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.recipes.BlastFurnaceRecipes;

public class TileEntityBlastFurnace extends TileEntityFastFurnace {

    public TileEntityBlastFurnace() {
        super("blast_furnace", ModBlocks.BLAST_FURNACE, ModBlocks.LIT_BLAST_FURNACE);
    }

    @Override
    public ItemStack getCookingResult(ItemStack input) {
        return BlastFurnaceRecipes.smelting()
            .getSmeltingResult(input);
    }

    // GT5U adds the pollution with a mixin that needs this method in this class
    @Override
    public void updateEntity() {
        super.updateEntity();
    }
}
