package ganymedes01.etfuturum.world.generate;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.api.DeepslateOreRegistry;
import ganymedes01.etfuturum.api.mappings.RegistryMapping;
import ganymedes01.etfuturum.configuration.configs.ConfigWorld;

/** Deepslate or tuff, which also turns the ores inside into their deepslate version. */
public class WorldGenDeepslateLayerBlob extends WorldGenFilteredVein {

    public WorldGenDeepslateLayerBlob(int size, boolean tuff) {
        super(tuff ? ModBlocks.TUFF.get() : ModBlocks.DEEPSLATE.get(), 0, size, Blocks.stone);
    }

    @Override
    public boolean canReplace(World world, int x, int y, int z, Block block, Block target) {
        if (block.getMaterial() == Material.air || block == ModBlocks.TUFF.get()
            || !ConfigWorld.deepslateReplacesStones && block == ModBlocks.STONE.get()) {
            return false;
        }
        if (block.isReplaceableOreGen(world, x, y, z, target)) return true;

        RegistryMapping<Block> ore = DeepslateOreRegistry.getOre(block, world.getBlockMetadata(x, y, z));
        if (ore != null) world.setBlock(x, y, z, ore.getObject(), ore.getMeta(), 2);
        return false;
    }
}
