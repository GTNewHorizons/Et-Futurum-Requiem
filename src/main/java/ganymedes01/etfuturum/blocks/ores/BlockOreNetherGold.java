package ganymedes01.etfuturum.blocks.ores;

import java.util.Random;

import net.minecraft.block.BlockOre;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.core.utils.Utils;

public class BlockOreNetherGold extends BlockOre {

    public BlockOreNetherGold() {
        super();
        setStepSound(soundTypeStone);
        setCreativeTab(EtFuturum.creativeTabBlocks);
        setHardness(3.0F);
        setResistance(5.0F);
        setBlockTextureName("nether_gold_ore");
        setBlockName(Utils.getUnlocalisedName("nether_gold_ore"));
    }

    private final Random rand = new Random();

    @Override
    public int getExpDrop(IBlockAccess worldIn, int meta, int fortune) {
        return MathHelper.getRandomIntegerInRange(rand, 0, 1);
    }

    @Override
    public int quantityDropped(Random random) {
        return 2 + random.nextInt(5);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return Items.gold_nugget;
    }

}
