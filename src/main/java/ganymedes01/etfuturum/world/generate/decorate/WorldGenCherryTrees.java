package ganymedes01.etfuturum.world.generate.decorate;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.world.World;
import net.minecraft.world.gen.feature.WorldGenAbstractTree;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.ModBlocks;

/** A short trunk with one or two crooked branches, a round crown at the end of each and sometimes one on the trunk. */
public class WorldGenCherryTrees extends WorldGenAbstractTree {

    private static final ForgeDirection[] SIDES = { ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.WEST,
        ForgeDirection.EAST };
    private static final int LEAVES_META = 1;
    /** From the last log of a branch, counted along the axes. */
    private static final int MAX_LEAF_DISTANCE = 6;

    public WorldGenCherryTrees(boolean notify) {
        super(notify);
    }

    @Override
    public boolean generate(World world, Random random, int x, int y, int z) {
        int height = 7 + random.nextInt(2);
        if (!hasRoom(world, x, y, z, height)) return false;

        turnToDirt(world, x, y - 1, z);

        int crowns = 1 + random.nextInt(3);
        int top = y + height - 1;
        int firstBranch = top - 3 - (crowns == 1 ? random.nextInt(2) : 0);
        int trunkTop = crowns == 3 ? top : firstBranch;
        for (int logY = y; logY <= trunkTop; logY++) {
            placeLog(world, x, logY, z, 0);
        }

        // All logs first, since leaves do not replace them
        List<BlockPos> crownLogs = new ArrayList<>();
        ForgeDirection side = SIDES[random.nextInt(SIDES.length)];
        crownLogs.add(growBranch(world, random, x, firstBranch, z, side, top, trunkTop));
        if (crowns > 1) crownLogs.add(growBranch(world, random, x, top - 4, z, side.getOpposite(), top, trunkTop));
        if (crowns == 3) crownLogs.add(new BlockPos(x, top, z));
        for (BlockPos log : crownLogs) {
            growCrown(world, random, log);
        }
        return true;
    }

    private static boolean hasRoom(World world, int x, int y, int z, int height) {
        if (y + height + 2 >= world.getHeight() || !isFree(world, x, y, z)) return false;
        for (int freeY = y + 1; freeY <= y + height + 1; freeY++) {
            for (int freeX = x - 2; freeX <= x + 2; freeX++) {
                for (int freeZ = z - 2; freeZ <= z + 2; freeZ++) {
                    if (!isFree(world, freeX, freeY, freeZ)) return false;
                }
            }
        }
        return true;
    }

    private void turnToDirt(World world, int x, int y, int z) {
        Block ground = world.getBlock(x, y, z);
        boolean podzol = ground == Blocks.dirt && world.getBlockMetadata(x, y, z) == 2;
        if (podzol || ground == Blocks.grass || ground == Blocks.mycelium) {
            setBlockAndNotifyAdequately(world, x, y, z, Blocks.dirt, 0);
        }
    }

    /** Starts at the trunk log it is given and returns its last log. */
    private BlockPos growBranch(World world, Random random, int x, int y, int z, ForgeDirection side, int top,
        int trunkTop) {
        // Keeps away from a trunk that goes on above
        int firstStepsOut = trunkTop > y ? 2 : 1;
        int stepsOut = firstStepsOut + 1 + random.nextInt(3);
        int stepsUp = top - random.nextInt(2) - y;
        int sidewaysLog = side.offsetX != 0 ? 4 : 8;

        for (int step = 0; stepsOut + stepsUp > 0; step++) {
            if (step < firstStepsOut || random.nextInt(stepsOut + stepsUp) < stepsOut) {
                stepsOut--;
                x += side.offsetX;
                z += side.offsetZ;
                placeLog(world, x, y, z, sidewaysLog);
            } else {
                stepsUp--;
                y++;
                placeLog(world, x, y, z, 0);
            }
        }
        return new BlockPos(x, y, z);
    }

    private void growCrown(World world, Random random, BlockPos log) {
        growLeafRow(world, random, log, 3, 1);
        growLeafRow(world, random, log, 2, 2);
        growLeafRow(world, random, log, 1, 3);
        growLeafRow(world, random, log, 0, 3);
        growLeafRow(world, random, log, -1, 2);
    }

    private void growLeafRow(World world, Random random, BlockPos log, int rowY, int radius) {
        for (int offX = -radius; offX <= radius; offX++) {
            for (int offZ = -radius; offZ <= radius; offZ++) {
                if (!isHole(random, rowY, radius, Math.abs(offX), Math.abs(offZ))) {
                    placeLeaves(world, log.x + offX, log.y + rowY, log.z + offZ);
                }
                boolean edge = Math.abs(offX) == radius || Math.abs(offZ) == radius;
                if (edge && rowY <= 0 && hangLeaf(world, random, log, offX, rowY, offZ, 6)) {
                    hangLeaf(world, random, log, offX, rowY - 1, offZ, 3);
                }
            }
        }
    }

    private static boolean isHole(Random random, int rowY, int radius, int distX, int distZ) {
        boolean edge = distX == radius || distZ == radius;
        boolean corner = distX == radius && distZ == radius;
        if (radius < 3) return corner && random.nextInt(4) == 0;

        boolean nextToCorner = distX + distZ == 2 * radius - 1;
        return corner || nextToCorner && random.nextInt(4) == 0 || rowY == 0 && edge && random.nextInt(4) == 0;
    }

    /** Hangs a leaf below the one given, if that one is there. Returns whether it tried. */
    private boolean hangLeaf(World world, Random random, BlockPos log, int offX, int offY, int offZ, int rarity) {
        int x = log.x + offX;
        int y = log.y + offY;
        int z = log.z + offZ;
        boolean tooFar = Math.abs(offX) + Math.abs(offY - 1) + Math.abs(offZ) > MAX_LEAF_DISTANCE;
        if (tooFar || world.getBlock(x, y, z) != ModBlocks.LEAVES.get() || random.nextInt(rarity) != 0) return false;
        placeLeaves(world, x, y - 1, z);
        return true;
    }

    private void placeLog(World world, int x, int y, int z, int meta) {
        boolean leaves = world.getBlock(x, y, z)
            .isLeaves(world, x, y, z) && !hasTileEntity(world, x, y, z);
        if (leaves || isEmpty(world, x, y, z)) {
            setBlockAndNotifyAdequately(world, x, y, z, ModBlocks.CHERRY_LOG.get(), meta);
        }
    }

    private void placeLeaves(World world, int x, int y, int z) {
        if (isEmpty(world, x, y, z)) {
            setBlockAndNotifyAdequately(world, x, y, z, ModBlocks.LEAVES.get(), LEAVES_META);
        }
    }

    private static boolean isFree(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return isEmpty(world, x, y, z) || block.isLeaves(world, x, y, z) || block.isWood(world, x, y, z);
    }

    /** Air, tall grass, thin snow and the like. */
    private static boolean isEmpty(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return (block.isAir(world, x, y, z) || block.isReplaceable(world, x, y, z)) && !hasTileEntity(world, x, y, z);
    }

    private static boolean hasTileEntity(World world, int x, int y, int z) {
        return world.getBlock(x, y, z)
            .hasTileEntity(world.getBlockMetadata(x, y, z));
    }
}
