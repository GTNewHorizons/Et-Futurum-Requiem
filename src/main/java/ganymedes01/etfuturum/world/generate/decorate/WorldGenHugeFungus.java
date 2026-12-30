package ganymedes01.etfuturum.world.generate.decorate;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;

import ganymedes01.etfuturum.ModBlocks;

/**
 * The tree that grows from a crimson or warped fungus: a stem with a hat of wart blocks and shroomlights around it.
 */
public class WorldGenHugeFungus extends WorldGenerator {

    private final boolean crimson;

    public WorldGenHugeFungus(boolean crimson) {
        this.crimson = crimson;
    }

    @Override
    public boolean generate(World world, Random rand, int x, int y, int z) {
        int height = 4 + rand.nextInt(10);
        if (rand.nextInt(12) == 0) {
            height *= 2;
        }

        world.setBlockToAir(x, y, z);
        for (int i = 0; i < height; i++) {
            placeStem(world, x, y + i, z);
        }

        // Layers count from the top one down. The lowest goes first, the strips and vines need what is below them
        int lowest = Math.min(5 + rand.nextInt(height / 3 + 1), height);
        for (int layer = lowest; layer >= 0; layer--) {
            int layerY = y + height - layer;
            if (layerY >= world.getHeight()) {
                break;
            }
            int radius = rand.nextInt(3) < layer ? 2 : 1;
            if (lowest > 8 && layer > lowest - 4) {
                radius = 3;
            }
            placeLayer(world, rand, x, layerY, z, radius, layer == 0, layer > lowest - 3);
        }
        return true;
    }

    private void placeStem(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        if (block.getMaterial() == Material.plants) {
            world.func_147480_a(x, y, z, true);
        } else if (!block.isReplaceable(world, x, y, z)) {
            return;
        }
        world.setBlock(x, y, z, crimson ? ModBlocks.CRIMSON_STEM.get() : ModBlocks.WARPED_STEM.get());
    }

    private void placeLayer(World world, Random rand, int x, int y, int z, int radius, boolean top, boolean hanging) {
        for (int offsetX = -radius; offsetX <= radius; offsetX++) {
            for (int offsetZ = -radius; offsetZ <= radius; offsetZ++) {
                int blockX = x + offsetX;
                int blockZ = z + offsetZ;
                boolean edgeX = Math.abs(offsetX) == radius;
                boolean edgeZ = Math.abs(offsetZ) == radius;
                if (!world.getBlock(blockX, y, blockZ)
                    .isReplaceable(world, blockX, y, blockZ)) {
                    continue;
                }

                if (hanging) {
                    if (edgeX || edgeZ) {
                        placeStrip(world, rand, blockX, y, blockZ);
                    }
                } else if (edgeX && edgeZ) {
                    placeHat(world, rand, blockX, y, blockZ, 0.01F, 0.7F, 0.083F);
                } else if (edgeX || edgeZ || top) {
                    placeHat(world, rand, blockX, y, blockZ, 0.0005F, 0.98F, 0.07F);
                } else {
                    placeHat(world, rand, blockX, y, blockZ, 0.1F, 0.2F, 0.1F);
                }
            }
        }
    }

    private void placeStrip(World world, Random rand, int x, int y, int z) {
        if (world.getBlock(x, y - 1, z) == ModBlocks.NETHER_WART.get()) {
            placeWart(world, x, y, z);
        } else if (rand.nextFloat() < 0.15F) {
            placeWart(world, x, y, z);
            if (rand.nextInt(11) == 0) {
                hangVines(world, rand, x, y - 1, z);
            }
        }
    }

    private void placeHat(World world, Random rand, int x, int y, int z, float lightChance, float wartChance,
        float vineChance) {
        if (rand.nextFloat() < lightChance) {
            world.setBlock(x, y, z, ModBlocks.SHROOMLIGHT.get());
        } else if (rand.nextFloat() < wartChance) {
            placeWart(world, x, y, z);
            if (rand.nextFloat() < vineChance) {
                hangVines(world, rand, x, y - 1, z);
            }
        }
    }

    private void placeWart(World world, int x, int y, int z) {
        world.setBlock(x, y, z, ModBlocks.NETHER_WART.get(), crimson ? 0 : 1, 3);
    }

    private void hangVines(World world, Random rand, int x, int y, int z) {
        if (!crimson) {
            return;
        }
        int length = 1 + rand.nextInt(5);
        if (rand.nextInt(7) == 0) {
            length *= 2;
        }
        int lowestY = y - length;
        for (; y >= lowestY && world.isAirBlock(x, y, z); y--) {
            // Meta 1 stops the lowest vine from growing
            boolean last = y == lowestY || !world.isAirBlock(x, y - 1, z);
            world.setBlock(x, y, z, ModBlocks.WEEPING_VINES.get(), last ? 1 : 0, 3);
        }
    }
}
