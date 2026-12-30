package ganymedes01.etfuturum.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.util.ForgeDirection;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.client.sound.ModSounds;

public class BlockMoss extends BaseBlock implements IGrowable {

    public BlockMoss() {
        super(Material.grass);
        setHardness(0.1F);
        setResistance(0.1F);
        setNames("moss_block");
        setHarvestLevel("hoe", 0);
        setBlockSound(ModSounds.soundMoss);
        setCreativeTab(EtFuturum.creativeTabBlocks);
    }

    /**
     * MCP name: {@code canFertilize}
     */
    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isClient) {
        return world.isAirBlock(x, y + 1, z);
    }

    /**
     * MCP name: {@code shouldFertilize}
     */
    @Override
    public boolean func_149852_a(World world, Random rand, int x, int y, int z) {
        return true;
    }

    /**
     * MCP name: {@code fertilize}
     */
    @Override
    public void func_149853_b(World world, Random rand, int xCoord, int yCoord, int zCoord) {
        int sizeX = 2 + rand.nextInt(2);
        int sizeZ = 2 + rand.nextInt(2);
        for (int x = xCoord - sizeX; x <= xCoord + sizeX; x++) {
            for (int z = zCoord - sizeZ; z <= zCoord + sizeZ; z++) {
                boolean edgeX = Math.abs(x - xCoord) == sizeX;
                boolean edgeZ = Math.abs(z - zCoord) == sizeZ;
                boolean corner = edgeX && edgeZ;
                if (corner || (edgeX || edgeZ) && rand.nextFloat() >= 0.75F) continue;

                int y = findSurface(world, x, yCoord, z);
                if (y >= 0 && canBecomeMoss(world, x, y, z)) {
                    world.setBlock(x, y, z, this);
                    if (rand.nextFloat() < 0.6F) placePlant(world, rand, x, y + 1, z);
                }
            }
        }
    }

    /** Height of the nearest block with a solid top and air above it, or -1. */
    private static int findSurface(World world, int x, int y, int z) {
        for (int distance = 0; distance <= 5; distance++) {
            if (isSurface(world, x, y - distance, z)) return y - distance;
            if (isSurface(world, x, y + distance, z)) return y + distance;
        }
        return -1;
    }

    private static boolean isSurface(World world, int x, int y, int z) {
        return world.isAirBlock(x, y + 1, z) && world.isSideSolid(x, y, z, ForgeDirection.UP);
    }

    private boolean canBecomeMoss(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return block == Blocks.grass || block == Blocks.dirt
            || block == Blocks.mycelium
            || block == ModBlocks.COARSE_DIRT.get()
            || block == ModBlocks.MUD.get()
            || block == this
            || block.isReplaceableOreGen(world, x, y, z, Blocks.stone);
    }

    private static void placePlant(World world, Random rand, int x, int y, int z) {
        int roll = rand.nextInt(96);
        if (roll < 50) {
            placeIfItStays(world, x, y, z, Blocks.tallgrass, 1);
        } else if (roll < 75) {
            placeIfItStays(world, x, y, z, ModBlocks.MOSS_CARPET.get(), 0);
        } else if (roll < 82) {
            placeIfItStays(world, x, y, z, ModBlocks.AZALEA.get(), 0);
        } else if (roll < 86) {
            placeIfItStays(world, x, y, z, ModBlocks.AZALEA.get(), 1);
        } else if (world.isAirBlock(x, y + 1, z) && Blocks.double_plant.canBlockStay(world, x, y, z)) {
            // Places both halves of tall grass
            Blocks.double_plant.func_149889_c(world, x, y, z, 2, 3);
        }
    }

    private static void placeIfItStays(World world, int x, int y, int z, Block plant, int meta) {
        if (plant.canBlockStay(world, x, y, z)) world.setBlock(x, y, z, plant, meta, 3);
    }

    @Override
    public boolean canSustainPlant(IBlockAccess world, int x, int y, int z, ForgeDirection direction,
        IPlantable plant) {
        return Blocks.dirt.canSustainPlant(world, x, y, z, direction, plant);
    }
}
