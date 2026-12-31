package ganymedes01.etfuturum.world.generate.feature;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityMobSpawner;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenerator;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;
import com.gtnewhorizon.gtnhlib.noise.PerlinSampler;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.api.mappings.RegistryMapping;

/** A hollow ball made of three layers of blocks, usually with a crack in one side. */
public class WorldGenGeode extends WorldGenerator {

    // Radius of the air, inner, middle and outer layer
    private static final double[] SMALL_RADII = { 3.7, 4.8, 5.7, 6.5 };
    private static final double[] LARGE_RADII = { 5.1, 6.8, 8, 9.1 };

    // North, west, north-west and south-east, all slightly downwards
    private static final double[][] CRACK_DIRECTIONS = { { 0, -0.15, -1 }, { -1, -0.15, 0 }, { -0.71, -0.15, -0.71 },
        { 0.71, -0.15, 0.71 } };

    // The noise makes the radius up to this much larger or smaller, 0.5 is 50%
    private static final double NOISE_STRENGTH = 0.5;
    private static final double NOISE_SCALE = 0.1;

    private final PerlinSampler noise = new PerlinSampler();

    private final RegistryMapping<Block> outerBlock;
    private final RegistryMapping<Block> middleBlock;
    private final Block innerBlock;
    private final Block innerBuddingBlock;
    private final Block bud1;
    private final Block bud2;

    public WorldGenGeode(RegistryMapping<Block> outerBlock, RegistryMapping<Block> middleBlock) {
        this(
            outerBlock,
            middleBlock,
            ModBlocks.AMETHYST_BLOCK.get(),
            ModBlocks.BUDDING_AMETHYST.get(),
            ModBlocks.AMETHYST_CLUSTER_1.get(),
            ModBlocks.AMETHYST_CLUSTER_2.get());
    }

    public WorldGenGeode(RegistryMapping<Block> outerBlock, RegistryMapping<Block> middleBlock, Block innerBlock,
        Block innerBuddingBlock, Block bud1, Block bud2) {
        this.outerBlock = outerBlock;
        this.middleBlock = middleBlock;
        this.innerBlock = innerBlock;
        this.innerBuddingBlock = innerBuddingBlock;
        this.bud1 = bud1;
        this.bud2 = bud2;
    }

    @Override
    public boolean generate(World world, Random rand, int x, int y, int z) {
        // The middle of the ball is the average of 3 or 4 points, of which only one may be outside rock
        int points = 3 + rand.nextInt(2);
        int invalidPoints = 0;
        double middleX = 0;
        double middleY = 0;
        double middleZ = 0;
        for (int i = 0; i < points; i++) {
            int pointX = 4 + rand.nextInt(3);
            int pointY = 4 + rand.nextInt(3);
            int pointZ = 4 + rand.nextInt(3);
            if (isInvalidCorner(world, x + pointX, y + pointY, z + pointZ) && ++invalidPoints > 1) {
                return false;
            }
            middleX += (double) pointX / points;
            middleY += (double) pointY / points;
            middleZ += (double) pointZ / points;
        }
        double[] radii = points == 3 ? SMALL_RADII : LARGE_RADII;
        double[] crack = rand.nextInt(100) < 95 ? CRACK_DIRECTIONS[rand.nextInt(CRACK_DIRECTIONS.length)] : null;

        // Each geode uses a random part of the noise, clear of the seams it has at 0 and 256
        double noiseX = 10 + 50 * rand.nextDouble();
        double noiseY = 10 + 50 * rand.nextDouble();
        double noiseZ = 10 + 50 * rand.nextDouble();

        List<BlockPos> buddingBlocks = new ArrayList<>();
        // Bumps outside this range are cut off. The air inside never gets that far
        for (int offsetX = -8; offsetX <= 16; offsetX++) {
            for (int offsetZ = -8; offsetZ <= 16; offsetZ++) {
                for (int offsetY = -8; offsetY <= 16; offsetY++) {
                    double fromMiddleX = offsetX - middleX;
                    double fromMiddleY = offsetY - middleY;
                    double fromMiddleZ = offsetZ - middleZ;
                    double bend = noise.sample(
                        noiseX + offsetX * NOISE_SCALE,
                        noiseY + offsetY * NOISE_SCALE,
                        noiseZ + offsetZ * NOISE_SCALE);
                    double distance = length(fromMiddleX, fromMiddleY, fromMiddleZ) / (1 + NOISE_STRENGTH * bend);
                    if (distance > radii[3]) {
                        continue;
                    }
                    int blockX = x + offsetX;
                    int blockY = y + offsetY;
                    int blockZ = z + offsetZ;
                    if (distance <= radii[0]
                        || crack != null && isInCrack(crack, fromMiddleX, fromMiddleY, fromMiddleZ)) {
                        replaceBlock(world, blockX, blockY, blockZ, Blocks.air, 0);
                    } else if (distance <= radii[1]) {
                        if (rand.nextFloat() >= 0.083F) {
                            replaceBlock(world, blockX, blockY, blockZ, innerBlock, 0);
                        } else if (replaceBlock(world, blockX, blockY, blockZ, innerBuddingBlock, 0)) {
                            buddingBlocks.add(new BlockPos(blockX, blockY, blockZ));
                        }
                    } else {
                        RegistryMapping<Block> shell = distance <= radii[2] ? middleBlock : outerBlock;
                        replaceBlock(world, blockX, blockY, blockZ, shell.getObject(), shell.getMeta());
                    }
                }
            }
        }

        for (BlockPos pos : buddingBlocks) {
            if (rand.nextFloat() < 0.35F) {
                placeBud(world, rand, pos);
            }
        }
        return true;
    }

    /** True if the block is not solid, opaque rock */
    protected boolean isInvalidCorner(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return block.getMaterial() != Material.rock || !block.isOpaqueCube();
    }

    /** The crack is a cone from the middle outwards, about 39 degrees to each side and 45 degrees up and down */
    private static boolean isInCrack(double[] direction, double x, double y, double z) {
        return x * direction[0] + y * direction[1] + z * direction[2] > 0.78 * length(x, 0.8 * y, z);
    }

    private static double length(double x, double y, double z) {
        return Math.sqrt(x * x + y * y + z * z);
    }

    /** Leaves unbreakable blocks, containers and mob spawners alone. Returns whether the block was placed */
    private static boolean replaceBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity tile = world.getTileEntity(x, y, z);
        if (tile instanceof IInventory || tile instanceof TileEntityMobSpawner) return false;
        // Air also updates its neighbours, so that water next to the crack starts to flow
        int flags = block == Blocks.air ? 3 : 2;
        return world.getBlock(x, y, z)
            .getBlockHardness(world, x, y, z) >= 0 && world.setBlock(x, y, z, block, meta, flags);
    }

    private void placeBud(World world, Random rand, BlockPos buddingBlock) {
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            BlockPos pos = buddingBlock.offset(side);
            if (world.isAirBlock(pos.x, pos.y, pos.z)) {
                Block bud = rand.nextBoolean() ? bud1 : bud2;
                int size = rand.nextBoolean() ? 6 : 0;
                world.setBlock(pos.x, pos.y, pos.z, bud, side.ordinal() + size, 2);
                return;
            }
        }
    }
}
