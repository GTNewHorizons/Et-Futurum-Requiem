package ganymedes01.etfuturum.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.core.utils.Utils;

/**
 * What the chorus plant and its flower have in common.
 */
public abstract class BaseChorus extends Block {

    public BaseChorus(String name) {
        super(Material.plants);
        setHardness(0.4F);
        setStepSound(soundTypeWood);
        setBlockName(Utils.getUnlocalisedName(name));
        setBlockTextureName(name);
        setCreativeTab(EtFuturum.creativeTabBlocks);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        return super.canPlaceBlockAt(world, x, y, z) && canBlockStay(world, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (!canBlockStay(world, x, y, z)) {
            world.scheduleBlockUpdate(x, y, z, this, 1);
        }
    }

    @Override
    public boolean canEntityDestroy(IBlockAccess world, int x, int y, int z, Entity entity) {
        return !(entity instanceof EntityDragon) && super.canEntityDestroy(world, x, y, z, entity);
    }

    /**
     * Despite the name, true means that mobs may walk through.
     */
    @Override
    public boolean getBlocksMovement(IBlockAccess world, int x, int y, int z) {
        return false;
    }

    @Override
    public MapColor getMapColor(int meta) {
        return MapColor.purpleColor;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }
}
