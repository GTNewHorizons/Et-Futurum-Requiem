package ganymedes01.etfuturum.world.generate.feature;

import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.noise.NoiseSampler;
import com.gtnewhorizon.gtnhlib.noise.NormalizedSampler;
import com.gtnewhorizon.gtnhlib.noise.OctavesSampler;
import com.gtnewhorizon.gtnhlib.noise.ScaledSampler;
import com.gtnewhorizon.gtnhlib.util.StdLCG;

import cpw.mods.fml.common.IWorldGenerator;
import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.blocks.BlockPointedDripstone;
import ganymedes01.etfuturum.configuration.configs.ConfigWorld;

public class WorldGenDripstone implements IWorldGenerator {

    /// We don't want to generate dripstone too close to the surface
    private static final int MAX_HEIGHT = 16;
    private static final double NOISE_THRESHOLD = 0.6;

    private NoiseSampler humidity;
    private long humiditySeed;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider chunkGenerator,
        IChunkProvider chunkProvider) {
        NoiseSampler humidity = getHumidity(world.getSeed());

        int wX = chunkX << 4;
        int wZ = chunkZ << 4;

        BlockPointedDripstone pointed = (BlockPointedDripstone) ModBlocks.POINTED_DRIPSTONE.get();

        for (int rZ = 0; rZ < 16; rZ++) {
            for (int rX = 0; rX < 16; rX++) {
                int x = wX + rX + 8;
                int z = wZ + rZ + 8;

                BiomeGenBase biome = world.getBiomeGenForCoords(x, z);

                boolean validBiome = biome.rootHeight >= 0.5
                    || biome.temperature >= 0.5 && biome.temperature <= 1.5 && biome.rainfall >= 0.5;

                // We only want to generate in mountainy or humid biomes
                if (!validBiome) continue;

                int start = (ConfigWorld.deepslateGenerationMode != -1 ? ConfigWorld.deepslateMaxY : 10)
                    + random.nextInt(8)
                    - 4;

                for (int y = start; y < world.getHeightValue(x, z) - MAX_HEIGHT; y++) {
                    if (world.getBlock(x, y, z) != Blocks.stone) continue;

                    int surroundingAir = 0;

                    for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                        if (world.isAirBlock(x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ)) {
                            surroundingAir |= dir.flag;
                        }
                    }

                    if (surroundingAir == 0) continue;

                    // Sampled last because the noise is far slower than the block checks
                    if (humidity.sample(x, y, z) < NOISE_THRESHOLD) continue;

                    world.setBlock(x, y, z, ModBlocks.DRIPSTONE_BLOCK.get(), 0, 2);

                    if ((surroundingAir & ForgeDirection.UP.flag) != 0) {
                        placeColumn(world, x, y + 1, z, pointed, true, humidity);
                    }

                    if ((surroundingAir & ForgeDirection.DOWN.flag) != 0) {
                        placeColumn(world, x, y - 1, z, pointed, false, humidity);
                    }
                }
            }
        }
    }

    private NoiseSampler getHumidity(long seed) {
        if (humidity == null || humiditySeed != seed) {
            StdLCG rand = new StdLCG();
            rand.setSeed(seed);
            humidity = new ScaledSampler(new NormalizedSampler(new OctavesSampler(rand, 6)), 0.02);
            humiditySeed = seed;
        }

        return humidity;
    }

    /// Places a column of pointed dripstone starting at (x,y,z), stopping at the first block that isn't air.
    private static void placeColumn(World world, int x, int y, int z, BlockPointedDripstone pointed, boolean up,
        NoiseSampler humidity) {
        int maxHeight = (int) ((humidity.sample(x, y, z) - NOISE_THRESHOLD) / 0.05);
        int step = up ? 1 : -1;
        int height = 0;

        while (height < maxHeight && world.isAirBlock(x, y + height * step, z)) {
            world.setBlock(x, y + height * step, z, pointed, pointed.up.getMetaPrimitive(up, 0), 2);
            height++;
        }

        for (int i = 0; i < height; i++) {
            pointed.onNeighborBlockChange(world, x, y + i * step, z, pointed);
        }
    }
}
