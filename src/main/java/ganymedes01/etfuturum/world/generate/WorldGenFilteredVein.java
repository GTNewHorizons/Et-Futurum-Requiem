package ganymedes01.etfuturum.world.generate;

import net.minecraft.block.Block;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenMinable;

/** A vanilla ore vein that decides for each block whether it is replaced, see MixinWorldGenMinable. */
public abstract class WorldGenFilteredVein extends WorldGenMinable {

    protected WorldGenFilteredVein(Block block, int meta, int size, Block target) {
        super(block, meta, size, target);
    }

    public abstract boolean canReplace(World world, int x, int y, int z, Block block, Block target);
}
