package ganymedes01.etfuturum.entities.ai.bee;

import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.util.Vec3;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.entities.EntityBee;
import ganymedes01.etfuturum.entities.ai.path.AirTargets;

/** Flies around, but not too far away from the bee's hive. */
public class BeeWander extends EntityAIBase {

    /** 1 in 10 per tick. Tasks are only asked every third tick. */
    private static final double CHANCE = 1 - Math.pow(0.9D, 3);

    private final EntityBee bee;
    private final AirTargets targets;

    public BeeWander(EntityBee bee, AirTargets targets) {
        this.bee = bee;
        this.targets = targets;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        return bee.getNavigator()
            .noPath()
            && bee.getRNG()
                .nextDouble() < CHANCE;
    }

    @Override
    public boolean continueExecuting() {
        return !bee.getNavigator()
            .noPath();
    }

    @Override
    public void startExecuting() {
        double yaw = Math.toRadians(bee.rotationYaw);
        double x = -Math.sin(yaw);
        double z = Math.cos(yaw);
        BlockPos hive = bee.getHive();
        if (hive != null && bee.distanceTo(hive) > 24) {
            x = hive.x + 0.5D - bee.posX;
            z = hive.z + 0.5D - bee.posZ;
        }
        Vec3 place = targets.around(x, z, Math.PI / 2, 8, 7, 0);
        if (place == null) {
            place = targets.around(x, z, Math.PI / 2, 8, 4, -2);
        }
        if (place != null) {
            bee.getNavigator()
                .tryMoveToXYZ(place.xCoord, place.yCoord, place.zCoord, 1);
        }
    }
}
