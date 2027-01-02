package ganymedes01.etfuturum.entities.ai;

import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.Vec3;

import ganymedes01.etfuturum.entities.EntityFox;

/** Runs away from players and wild wolves. */
public class EntityAIFoxFlee extends EntityAIBase {

    private static final double PLAYER_RANGE = 16D;
    private static final double WOLF_RANGE = 8D;
    private static final double HEIGHT_RANGE = 3D;

    private final EntityFox fox;
    private Entity threat;
    private PathEntity path;

    public EntityAIFoxFlee(EntityFox fox) {
        this.fox = fox;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        if (fox.isAngry()) return false;
        threat = findThreat();
        if (threat == null) return false;

        Vec3 spot = RandomPositionGenerator
            .findRandomTargetBlockAwayFrom(fox, 16, 7, Vec3.createVectorHelper(threat.posX, threat.posY, threat.posZ));
        if (spot == null) return false;
        path = fox.getNavigator()
            .getPathToXYZ(spot.xCoord, spot.yCoord, spot.zCoord);
        if (path == null) return false;
        // The spot can be out of reach, what counts is where the path ends
        PathPoint end = path.getFinalPathPoint();
        return end != null
            && threat.getDistanceSq(end.xCoord, end.yCoord, end.zCoord) > threat.getDistanceSqToEntity(fox);
    }

    private Entity findThreat() {
        for (EntityPlayer player : fox.worldObj.playerEntities) {
            if (fox.getDistanceSqToEntity(player) < PLAYER_RANGE * PLAYER_RANGE
                && Math.abs(player.posY - fox.posY) <= HEIGHT_RANGE
                && !fox.ignoresPlayer(player)
                && fox.getEntitySenses()
                    .canSee(player)) {
                return player;
            }
        }
        for (EntityWolf wolf : fox.worldObj
            .getEntitiesWithinAABB(EntityWolf.class, fox.boundingBox.expand(WOLF_RANGE, HEIGHT_RANGE, WOLF_RANGE))) {
            if (!wolf.isTamed() && fox.getEntitySenses()
                .canSee(wolf)) {
                return wolf;
            }
        }
        return null;
    }

    @Override
    public boolean continueExecuting() {
        return !fox.getNavigator()
            .noPath();
    }

    @Override
    public void startExecuting() {
        fox.getNavigator()
            .setPath(path, 1.6D);
    }

    @Override
    public void updateTask() {
        fox.getNavigator()
            .setSpeed(fox.getDistanceSqToEntity(threat) < 7D * 7D ? 1.4D : 1.6D);
    }

    @Override
    public void resetTask() {
        threat = null;
        path = null;
    }
}
