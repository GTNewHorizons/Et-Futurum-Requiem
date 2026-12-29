package ganymedes01.etfuturum.pistons;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.api.PistonBehaviorRegistry;

/**
 * What a {@link PistonGroup} does to entities while it moves, on top of vanilla's pushing. Slime throws what is in its
 * way, honey carries what stands on it. Players are only moved by their own client.
 */
public class PistonGroupEntities {

    private static final double ROUNDING = 0.01;
    /** So that honey also carries what stands on a carpet on top of it. */
    private static final double REACH = 0.5;
    /** How much of its speed something on the ground keeps, compared to something in the air. */
    private static final double GROUND_FRICTION = 0.6;
    private static final double GRAVITY = 0.08;

    private final World world;
    private final ForgeDirection direction;
    /** The solid part of each slime block, where it started. */
    private final List<AxisAlignedBB> slime = new ArrayList<>();
    /** How high the feet of everything were that stood on the blocks when they started, if they move sideways. */
    private final Map<Entity, Double> standing = new HashMap<>();
    private final Set<Entity> onHoney = new HashSet<>();
    /** Players on the server, if their own client carries or throws them. */
    private final Set<Entity> leftToClient = new HashSet<>();
    private double progress;

    PistonGroupEntities(World world, List<BlockPos> blocks, ForgeDirection direction) {
        this.world = world;
        this.direction = direction;
        for (BlockPos pos : blocks) {
            Block block = world.getBlock(pos.x, pos.y, pos.z);
            int meta = world.getBlockMetadata(pos.x, pos.y, pos.z);
            AxisAlignedBB box = block.getCollisionBoundingBoxFromPool(world, pos.x, pos.y, pos.z);
            if (box == null) continue;
            if (PistonBehaviorRegistry.bouncesEntities(block, meta)) slime.add(box);
            if (direction.offsetY == 0) findStanding(pos, box.maxY, PistonBehaviorRegistry.pullsEntities(block, meta));
        }
        carry(0, 0);
    }

    private void findStanding(BlockPos pos, double top, boolean honey) {
        AxisAlignedBB above = AxisAlignedBB
            .getBoundingBox(pos.x, top - ROUNDING, pos.z, pos.x + 1, top + REACH, pos.z + 1);
        for (Entity entity : getEntities(above)) {
            double height = entity.boundingBox.minY;
            if (!entity.onGround || entity.ridingEntity != null || height < above.minY || height > above.maxY) continue;
            if (entity instanceof EntityPlayerMP) {
                leftToClient.add(entity);
                continue;
            }
            standing.put(entity, height);
            // The middle is above only one block, so nothing is carried twice
            if (honey && MathHelper.floor_double(entity.posX) == pos.x
                && MathHelper.floor_double(entity.posZ) == pos.z) {
                onHoney.add(entity);
            }
        }
    }

    /**
     * Every moving block calls this before it moves on, because any of them can be the first in a tick.
     *
     * @param newProgress how far the blocks have moved after this tick, from 0 to 1
     */
    public void moveTo(double newProgress) {
        double step = newProgress - progress;
        carry(step, 0);
        if (step > 0) throwEntities(step);
        progress = newProgress;
    }

    /** If the server pushed them too, it would not accept what the client says, and would send them back. */
    public boolean isLeftToClient(Entity entity) {
        return leftToClient.contains(entity);
    }

    /** The blocks are solid again. The gravity presses what stands on them down, so that it is on the ground. */
    public void arrive() {
        carry(0, GRAVITY);
    }

    /**
     * Holds up everything that stands on the blocks until they have arrived: a moving block is not solid where it comes
     * from, so it would sink in and get stuck. What is on honey also moves along.
     */
    private void carry(double step, double gravity) {
        for (Map.Entry<Entity, Double> entry : standing.entrySet()) {
            Entity entity = entry.getKey();
            double sunk = entry.getValue() - entity.boundingBox.minY;
            boolean hasLeft = sunk < -ROUNDING || sunk > REACH;
            if (hasLeft) continue;
            if (!entity.onGround) {
                entity.motionX *= GROUND_FRICTION;
                entity.motionZ *= GROUND_FRICTION;
            }
            double distance = onHoney.contains(entity) ? step : 0;
            if (distance != 0 || sunk != 0) {
                // On the ground, a sneaking player would stop at the edge
                entity.onGround = false;
                entity.moveEntity(direction.offsetX * distance, sunk, direction.offsetZ * distance);
            }
            entity.motionY = -gravity;
            entity.fallDistance = 0;
            entity.onGround = true;
        }
    }

    private void throwEntities(double step) {
        for (AxisAlignedBB start : slime) {
            AxisAlignedBB swept = start
                .getOffsetBoundingBox(
                    direction.offsetX * progress,
                    direction.offsetY * progress,
                    direction.offsetZ * progress)
                .addCoord(direction.offsetX * step, direction.offsetY * step, direction.offsetZ * step)
                .contract(ROUNDING, ROUNDING, ROUNDING);
            for (Entity entity : getEntities(swept)) {
                if (entity instanceof EntityPlayerMP) {
                    leftToClient.add(entity);
                    continue;
                }
                if (direction.offsetX != 0) entity.motionX = direction.offsetX;
                if (direction.offsetY != 0) entity.motionY = direction.offsetY;
                if (direction.offsetZ != 0) entity.motionZ = direction.offsetZ;
            }
        }
    }

    private List<Entity> getEntities(AxisAlignedBB box) {
        // Items also get noClip while they are inside a block
        return world.selectEntitiesWithinAABB(Entity.class, box, e -> !e.noClip || e instanceof EntityItem);
    }
}
