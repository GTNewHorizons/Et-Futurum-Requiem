package ganymedes01.etfuturum.world.generate.structure;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.block.BlockWall;
import net.minecraft.init.Blocks;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.core.utils.structurenbt.BlockStateContainer;

/** Makes the stone and the obsidian of a ruined portal look old. */
final class RuinedPortalAgeing {

    // Metadata of stone bricks
    private static final int MOSSY = 1;
    private static final int CRACKED = 2;

    private RuinedPortalAgeing() {}

    /** Mossiness is the chance that a block which ages gets mossy. */
    static BlockStateContainer age(BlockStateContainer state, float mossiness, Random rand) {
        Block block = state.getBlock();
        int meta = state.getMeta();
        if (block == Blocks.stone || block == Blocks.stonebrick && meta != MOSSY && meta != CRACKED) {
            return rand.nextBoolean() ? state : ageFullBlock(rand.nextFloat() < mossiness, rand);
        }
        if (block == Blocks.stone_brick_stairs) {
            return rand.nextBoolean() ? state : ageStairs(meta, rand.nextFloat() < mossiness, rand);
        }
        if (block instanceof BlockSlab) {
            return rand.nextFloat() < mossiness ? mossySlab(block.isOpaqueCube(), meta & 8) : state;
        }
        if (block instanceof BlockWall) {
            // Meta 1 is the mossy one, for brick and for cobblestone walls
            return rand.nextFloat() < mossiness ? new BlockStateContainer(block, 1) : state;
        }
        if (block == Blocks.obsidian && ModBlocks.CRYING_OBSIDIAN.isEnabled() && rand.nextInt(100) < 15) {
            return new BlockStateContainer(ModBlocks.CRYING_OBSIDIAN.get());
        }
        return state;
    }

    private static BlockStateContainer ageFullBlock(boolean mossy, Random rand) {
        if (rand.nextBoolean()) {
            return new BlockStateContainer(Blocks.stonebrick, mossy ? MOSSY : CRACKED);
        }
        int anyDirection = rand.nextInt(8);
        return mossy ? mossyStairs(anyDirection) : new BlockStateContainer(Blocks.stone_brick_stairs, anyDirection);
    }

    private static BlockStateContainer ageStairs(int meta, boolean mossy, Random rand) {
        if (mossy) {
            return rand.nextBoolean() ? mossyStairs(meta) : mossySlab(false, 0);
        }
        if (rand.nextBoolean()) {
            return new BlockStateContainer(Blocks.stone_slab, 5);
        }
        return new BlockStateContainer(
            ModBlocks.STONE_SLAB.isEnabled() ? ModBlocks.STONE_SLAB.get() : Blocks.stone_slab);
    }

    private static BlockStateContainer mossyStairs(int meta) {
        boolean hasMossyOnes = ModBlocks.MOSSY_STONE_BRICK_STAIRS.isEnabled();
        return new BlockStateContainer(
            hasMossyOnes ? ModBlocks.MOSSY_STONE_BRICK_STAIRS.get() : Blocks.stone_brick_stairs,
            meta);
    }

    /** Half is 0 for a bottom slab and 8 for a top slab. */
    private static BlockStateContainer mossySlab(boolean isDouble, int half) {
        if (isDouble) {
            return ModBlocks.DOUBLE_STONE_SLAB.isEnabled()
                ? new BlockStateContainer(ModBlocks.DOUBLE_STONE_SLAB.get(), 2)
                : new BlockStateContainer(Blocks.double_stone_slab, 5);
        }
        return ModBlocks.STONE_SLAB.isEnabled() ? new BlockStateContainer(ModBlocks.STONE_SLAB.get(), 2 + half)
            : new BlockStateContainer(Blocks.stone_slab, 5 + half);
    }
}
