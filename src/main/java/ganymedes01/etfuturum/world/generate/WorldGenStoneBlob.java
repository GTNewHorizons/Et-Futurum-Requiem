package ganymedes01.etfuturum.world.generate;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.configuration.configs.ConfigWorld;

/** Granite, diorite or andesite, which leave the deepslate alone if deepslate replaces them. */
public class WorldGenStoneBlob extends WorldGenFilteredVein {

    public WorldGenStoneBlob(int meta, int size) {
        super(ModBlocks.STONE.get(), meta, size, Blocks.stone);
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        return !isProtected(world.getBlock(x, y, z)) && super.generate(world, random, x, y, z);
    }

    @Override
    public boolean canReplace(World world, int x, int y, int z, Block block, Block target) {
        return !isProtected(block) && block.isReplaceableOreGen(world, x, y, z, target);
    }

    private static boolean isProtected(Block block) {
        return ConfigWorld.deepslateReplacesStones && block == ModBlocks.DEEPSLATE.get();
    }
}
