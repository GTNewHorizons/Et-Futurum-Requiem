package ganymedes01.etfuturum.entities.ai;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.RandomPositionGenerator;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.Vec3;

import ganymedes01.etfuturum.entities.EntityRabbit;

/** Runs away from players, wolves and monsters it can see. */
public class EntityAIRabbitFlee extends EntityAIBase {

    private static final double PLAYER_RANGE = 8D;
    private static final double WOLF_RANGE = 10D;
    private static final double MONSTER_RANGE = 4D;

    private final EntityRabbit rabbit;
    private final double speed;
    private PathEntity path;

    public EntityAIRabbitFlee(EntityRabbit rabbit, double speed) {
        this.rabbit = rabbit;
        this.speed = speed;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        Entity threat = findThreat();
        if (threat == null) return false;

        Vec3 spot = RandomPositionGenerator.findRandomTargetBlockAwayFrom(
            rabbit,
            16,
            7,
            Vec3.createVectorHelper(threat.posX, threat.posY, threat.posZ));
        if (spot == null) return false;
        path = rabbit.getNavigator()
            .getPathToXYZ(spot.xCoord, spot.yCoord, spot.zCoord);
        if (path == null) return false;
        // The spot can be out of reach, what counts is where the path ends
        PathPoint end = path.getFinalPathPoint();
        return end != null && threat.getDistanceSq(end.xCoord + 0.5D, end.yCoord, end.zCoord + 0.5D)
            > threat.getDistanceSqToEntity(rabbit);
    }

    private Entity findThreat() {
        // Leaves out players in creative and spectator mode, and only finds sneaking ones within 80% of the range
        EntityPlayer player = rabbit.worldObj.getClosestVulnerablePlayerToEntity(rabbit, PLAYER_RANGE);
        if (player != null && rabbit.getEntitySenses()
            .canSee(player)) {
            return player;
        }
        List<EntityCreature> creatures = rabbit.worldObj.selectEntitiesWithinAABB(
            EntityCreature.class,
            rabbit.boundingBox.expand(WOLF_RANGE, 3D, WOLF_RANGE),
            this::isThreat);
        return creatures.isEmpty() ? null : creatures.get(0);
    }

    private boolean isThreat(Entity entity) {
        double range = entity instanceof EntityWolf ? WOLF_RANGE : entity instanceof EntityMob ? MONSTER_RANGE : 0D;
        return rabbit.getDistanceSqToEntity(entity) < range * range && rabbit.getEntitySenses()
            .canSee(entity);
    }

    @Override
    public boolean continueExecuting() {
        return !rabbit.getNavigator()
            .noPath();
    }

    @Override
    public void startExecuting() {
        rabbit.getNavigator()
            .setPath(path, speed);
    }
}
