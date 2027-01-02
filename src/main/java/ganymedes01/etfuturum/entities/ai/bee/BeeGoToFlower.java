package ganymedes01.etfuturum.entities.ai.bee;

import net.minecraft.entity.ai.EntityAIBase;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.entities.EntityBee;

/** Flies back to the flower the bee remembers when it has found no other for a while. */
public class BeeGoToFlower extends EntityAIBase {

    private static final int GIVE_UP_AFTER = 2400;

    private final EntityBee bee;
    private int ticks;

    public BeeGoToFlower(EntityBee bee) {
        this.bee = bee;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        return bee.getFlower() != null && bee.getTicksWithoutNectar() > 600
            && !bee.hasNectar()
            && !bee.isAngry()
            && bee.distanceTo(bee.getFlower()) > 2;
    }

    @Override
    public void startExecuting() {
        ticks = 0;
    }

    @Override
    public void updateTask() {
        BlockPos flower = bee.getFlower();
        if (++ticks > GIVE_UP_AFTER || bee.distanceTo(flower) > EntityBee.MAX_DISTANCE) {
            bee.setFlower(null);
        } else if (bee.getNavigator()
            .noPath()) {
                bee.flyTowards(flower);
            }
    }

    @Override
    public void resetTask() {
        bee.getNavigator()
            .clearPathEntity();
    }
}
