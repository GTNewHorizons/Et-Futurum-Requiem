package ganymedes01.etfuturum.world.generate;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenMinable;
import net.minecraftforge.common.util.ForgeDirection;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.configuration.configs.ConfigWorld;

/** A few touching blocks of ancient debris, never more than the size. */
public class WorldGenAncientDebris extends WorldGenMinable {

    private final float chance;

    public WorldGenAncientDebris(int size, float chance) {
        super(ModBlocks.ANCIENT_DEBRIS.get(), size, Blocks.netherrack);
        this.chance = chance;
    }

    @Override
    public boolean generate(World world, Random rand, int x, int y, int z) {
        // Same offset as vanilla veins, keeps it away from chunks that don't exist yet
        x += 8;
        z += 8;
        if (rand.nextFloat() >= chance || !canReplace(world, x, y, z)) return false;

        Block debris = ModBlocks.ANCIENT_DEBRIS.get();
        world.setBlock(x, y, z, debris, 0, 2);
        int placed = 1;
        for (int tries = 0; placed < numberOfBlocks && tries < numberOfBlocks * 8; tries++) {
            ForgeDirection dir = ForgeDirection.VALID_DIRECTIONS[rand.nextInt(6)];
            int nextX = x + dir.offsetX, nextY = y + dir.offsetY, nextZ = z + dir.offsetZ;
            if (canReplace(world, nextX, nextY, nextZ)) {
                world.setBlock(nextX, nextY, nextZ, debris, 0, 2);
                placed++;
            } else if (world.getBlock(nextX, nextY, nextZ) != debris) {
                continue;
            }
            x = nextX;
            y = nextY;
            z = nextZ;
        }
        return true;
    }

    private static boolean canReplace(World world, int x, int y, int z) {
        if (!world.getBlock(x, y, z)
            .isReplaceableOreGen(world, x, y, z, Blocks.netherrack)) return false;
        if (ConfigWorld.enableAirDebris) return true;

        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (world.isAirBlock(x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ)) return false;
        }
        return true;
    }
}
