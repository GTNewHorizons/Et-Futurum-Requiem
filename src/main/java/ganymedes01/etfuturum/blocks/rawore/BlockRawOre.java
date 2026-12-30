package ganymedes01.etfuturum.blocks.rawore;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.blocks.BaseSubtypesBlock;
import ganymedes01.etfuturum.core.utils.DummyWorld;
import ganymedes01.etfuturum.core.utils.IInitAction;
import ganymedes01.etfuturum.core.utils.Utils;

public class BlockRawOre extends BaseSubtypesBlock implements IInitAction {

    public BlockRawOre() {
        super(Material.rock, "raw_copper_block", "raw_iron_block", "raw_gold_block");
        setNames("raw_ore_block");
        setToolClass("pickaxe", 1, 0);
        setToolClass("pickaxe", 1, 1);
        setToolClass("pickaxe", 2, 2);
        setHardness(5);
        setResistance(10F);
    }

    @Override
    public void onLoadAction() {
        if (!ModItems.COPPER_INGOT.isEnabled() && !OreDictionary.getOres("blockCopper")
            .isEmpty()) {
            // If EFR copper ore isn't enabled, find another mod copper to pull stats from. Fallback to EFR copper stats
            // if nothing is available.
            ItemStack stack = Utils.getFirstBlockFromTag("blockCopper", null);
            DummyWorld world = DummyWorld.GLOBAL_DUMMY_WORLD;
            try {
                Block block = Block.getBlockFromItem(stack.getItem());
                // See BlockGeneralModdedDeepslateOre for a comment on why we do this cursed stuff
                world.setBlock(0, 0, 0, block, stack.getItemDamage(), 0);
                setHarvestLevel("pickaxe", block.getHarvestLevel(stack.getItemDamage()), 0);

                blockHardness = block.getBlockHardness(world, 0, 0, 0);
                blockResistance = block.getExplosionResistance(null, world, 0, 0, 0, 0, 0, 0) * 5; // Because the game
                                                                                                   // divides it by 5
                                                                                                   // for some reason
            } catch (Exception ignored) {
                setHarvestLevel("pickaxe", 1, 0);
                blockHardness = 5;
                blockResistance = 30; // a fifth of this counts
            }
            world.clearBlocksCache();
        }
    }
}
