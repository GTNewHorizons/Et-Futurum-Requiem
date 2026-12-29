package ganymedes01.etfuturum.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockFurnace;
import net.minecraft.world.World;

public abstract class BaseFurnace extends BlockFurnace {

    protected BaseFurnace(boolean cooking) {
        super(cooking);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        // The new block is already there. Switching between lit and unlit keeps the contents.
        if (world.getBlock(x, y, z)
            .getClass() != getClass()) {
            super.breakBlock(world, x, y, z, block, meta);
        }
    }
}
