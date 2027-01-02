package ganymedes01.etfuturum.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.compat.ExternalContent;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.lib.RenderIDs;

public class BlockChorusPlant extends BaseChorus {

    public BlockChorusPlant() {
        super("chorus_plant");
    }

    /**
     * Is this ground a chorus plant grows on?
     */
    public static boolean canPlaceOn(Block block) {
        return block == Blocks.end_stone || block == ExternalContent.Blocks.ENDERLICIOUS_END_ROCK.get()
            || block == ExternalContent.Blocks.HEE_END_STONE.get();
    }

    private boolean holds(Block block) {
        return block == this || canPlaceOn(block);
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        boolean held = holds(world.getBlock(x, y - 1, z));
        boolean enclosed = !world.isAirBlock(x, y + 1, z) && !world.isAirBlock(x, y - 1, z);
        for (ForgeDirection side : Utils.HORIZONTAL_FORGE_DIRECTIONS) {
            if (world.getBlock(x + side.offsetX, y, z + side.offsetZ) == this) {
                if (enclosed) {
                    return false;
                }
                held |= holds(world.getBlock(x + side.offsetX, y - 1, z + side.offsetZ));
            }
        }
        return held;
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) {
        if (!canBlockStay(world, x, y, z)) {
            world.func_147480_a(x, y, z, true);
        }
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) {
        return ModItems.CHORUS_FRUIT.get();
    }

    @Override
    public int quantityDropped(Random rand) {
        return rand.nextInt(2);
    }

    private boolean connectsTo(Block block) {
        return holds(block) || block == ModBlocks.CHORUS_FLOWER.get();
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        float min = 0.1875F;
        float max = 0.8125F;
        setBlockBounds(
            connectsTo(world.getBlock(x - 1, y, z)) ? 0 : min,
            connectsTo(world.getBlock(x, y - 1, z)) ? 0 : min,
            connectsTo(world.getBlock(x, y, z - 1)) ? 0 : min,
            connectsTo(world.getBlock(x + 1, y, z)) ? 1 : max,
            connectsTo(world.getBlock(x, y + 1, z)) ? 1 : max,
            connectsTo(world.getBlock(x, y, z + 1)) ? 1 : max);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getSelectedBoundingBoxFromPool(world, x, y, z);
    }

    @Override
    public int getRenderType() {
        return RenderIDs.CHORUS_PLANT;
    }
}
