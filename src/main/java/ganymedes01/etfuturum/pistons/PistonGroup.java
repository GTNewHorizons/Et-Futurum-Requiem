package ganymedes01.etfuturum.pistons;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockPistonMoving;
import net.minecraft.block.BlockSnow;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityPiston;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.api.PistonBehaviorRegistry;
import ganymedes01.etfuturum.mixins.early.pistons.PistonAccessor;

/** All blocks a piston moves at once: those in a line, and what slime and honey in that line hold on to. */
public class PistonGroup {

    private static final int MAX_BLOCKS = 12;
    /** Tells the clients, but not the neighbours. */
    private static final int NO_NEIGHBOURS = 2;

    private final World world;
    private final BlockPos piston;
    private final int facing;
    private final boolean extending;
    /** The way the blocks move. */
    private final ForgeDirection direction;

    private final List<BlockPos> moving = new ArrayList<>();
    private final List<BlockPos> breaking = new ArrayList<>();
    private final boolean movable;
    private boolean sticky;
    private TileEntityPiston[] movedBlocks;
    private PistonGroupEntities entities;

    public PistonGroup(World world, int x, int y, int z, int facing, boolean extending) {
        this.world = world;
        this.piston = new BlockPos(x, y, z);
        this.facing = facing;
        this.extending = extending;

        ForgeDirection front = ForgeDirection.getOrientation(facing);
        direction = extending ? front : front.getOpposite();
        BlockPos first = piston.offset(front);
        movable = collect(extending ? first : first.offset(front));
    }

    /** Without anything sticky, vanilla can do the work. */
    public boolean isSticky() {
        return sticky;
    }

    public boolean isMovable() {
        return movable;
    }

    private boolean collect(BlockPos first) {
        if (!addWithBlocksAhead(first)) return false;
        // The list grows during the loop
        for (int i = 0; i < moving.size(); i++) {
            BlockPos pos = moving.get(i);
            Block block = getBlock(pos);
            int meta = getMeta(pos);
            if (!PistonBehaviorRegistry.isStickyBlock(block, meta)) continue;

            sticky = true;
            for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                BlockPos neighbour = pos.offset(side);
                if (sticksTo(neighbour, block, meta) && !addWithBlocksAhead(neighbour)) return false;
            }
        }
        return true;
    }

    /** False if something in the way can't move. */
    private boolean addWithBlocksAhead(BlockPos pos) {
        while (!moving.contains(pos)) {
            if (!isInWorld(pos)) return false;
            if (world.isAirBlock(pos.x, pos.y, pos.z)) return true;
            if (!canMove(pos, true)) return false;
            if (getBlock(pos).getMobilityFlag() == 1) {
                breaking.add(pos);
                return true;
            }
            if (moving.size() == MAX_BLOCKS) return false;
            moving.add(pos);
            pos = pos.offset(direction);
        }
        return true;
    }

    private boolean sticksTo(BlockPos neighbour, Block stickyBlock, int stickyMeta) {
        if (!isInWorld(neighbour) || !canMove(neighbour, false)) return false;
        Block block = getBlock(neighbour);
        int meta = getMeta(neighbour);
        if (PistonBehaviorRegistry.isStickyBlock(block, meta)) return block == stickyBlock && meta == stickyMeta;
        return !PistonBehaviorRegistry.isNonStickyBlock(block, meta);
    }

    private boolean isInWorld(BlockPos pos) {
        return pos.y > 0 && pos.y < world.getHeight();
    }

    private boolean canMove(BlockPos pos, boolean mayBreak) {
        return !pos.equals(piston)
            && PistonAccessor.etfu$canPushBlock(getBlock(pos), world, pos.x, pos.y, pos.z, mayBreak);
    }

    /**
     * The moved blocks are all taken out before the first is put back, and their neighbours hear of it later. Otherwise
     * a rail could drop because the block below it is already gone, and still be moved.
     */
    public void move() {
        entities = new PistonGroupEntities(world, moving, direction);

        for (BlockPos pos : breaking) {
            Block block = getBlock(pos);
            // Vanilla drops nothing for snow
            if (!(block instanceof BlockSnow)) block.dropBlockAsItem(world, pos.x, pos.y, pos.z, getMeta(pos), 0);
            // Tells the neighbours at once, like vanilla, or the other half of a door would drop a second one
            world.setBlockToAir(pos.x, pos.y, pos.z);
        }
        moving.removeIf(this::hasDropped);

        // Taken from the top down and put back from the bottom up, so that rails always have a block below them
        moving.sort(Comparator.comparingInt(pos -> pos.y));
        movedBlocks = new TileEntityPiston[moving.size()];
        for (int i = moving.size() - 1; i >= 0; i--) {
            BlockPos from = moving.get(i);
            movedBlocks[i] = (TileEntityPiston) BlockPistonMoving
                .getTileEntity(getBlock(from), getMeta(from), facing, extending, false);
            world.setBlock(from.x, from.y, from.z, Blocks.air, 0, NO_NEIGHBOURS);
        }
        for (int i = 0; i < movedBlocks.length; i++) {
            BlockPos to = moving.get(i)
                .offset(direction);
            TileEntityPiston block = movedBlocks[i];
            ((IMovingBlock) block).etfu$setGroupEntities(entities);
            world.setBlock(to.x, to.y, to.z, Blocks.piston_extension, block.getBlockMetadata(), NO_NEIGHBOURS);
            world.setTileEntity(to.x, to.y, to.z, block);
        }
    }

    /** A carpet drops, for example, if the pumpkin below it breaks. */
    private boolean hasDropped(BlockPos pos) {
        if (!world.isAirBlock(pos.x, pos.y, pos.z)) return false;
        // Only the server knows, so a client still moves the block and has to be corrected
        BlockPos to = pos.offset(direction);
        world.markBlockForUpdate(to.x, to.y, to.z);
        return true;
    }

    /** Vanilla has put the head in, but it has to treat entities like the rest of the group. */
    public void addHead() {
        BlockPos pos = piston.offset(direction);
        TileEntity head = world.getTileEntity(pos.x, pos.y, pos.z);
        if (head instanceof IMovingBlock) ((IMovingBlock) head).etfu$setGroupEntities(entities);
    }

    public void notifyNeighbours() {
        for (int i = 0; i < movedBlocks.length; i++) {
            BlockPos from = moving.get(i);
            BlockPos to = from.offset(direction);
            Block block = movedBlocks[i].getStoredBlockID();
            world.notifyBlocksOfNeighborChange(from.x, from.y, from.z, block);
            if (!moving.contains(to)) world.notifyBlocksOfNeighborChange(to.x, to.y, to.z, block);
        }
    }

    private Block getBlock(BlockPos pos) {
        return world.getBlock(pos.x, pos.y, pos.z);
    }

    private int getMeta(BlockPos pos) {
        return world.getBlockMetadata(pos.x, pos.y, pos.z);
    }
}
