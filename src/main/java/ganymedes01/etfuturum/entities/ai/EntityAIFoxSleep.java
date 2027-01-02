package ganymedes01.etfuturum.entities.ai;

import net.minecraft.entity.ai.EntityAIBase;

import ganymedes01.etfuturum.entities.EntityFox;
import ganymedes01.etfuturum.entities.EntityFox.Pose;

/** Sleeps by day, under a roof but not in the dark, and with nothing worrying around. */
public class EntityAIFoxSleep extends EntityAIBase {

    private final EntityFox fox;
    private int sleepAt;

    public EntityAIFoxSleep(EntityFox fox) {
        this.fox = fox;
        setMutexBits(7);
        delay();
    }

    private void delay() {
        sleepAt = fox.ticksExisted + fox.getRNG()
            .nextInt(140);
    }

    /** For a fox that was asleep when it was saved. */
    public void skipDelay() {
        sleepAt = 0;
    }

    @Override
    public boolean shouldExecute() {
        if (!canSleep()) {
            delay();
            return false;
        }
        return fox.ticksExisted >= sleepAt;
    }

    @Override
    public boolean continueExecuting() {
        return canSleep();
    }

    private boolean canSleep() {
        return fox.worldObj.isDaytime() // never in a thunderstorm
            && fox.getAttackTarget() == null
            && fox.onGround
            && !fox.isInWater()
            && fox.getNavigator()
                .noPath()
            && !fox.isUnderSky()
            && !fox.isDark(fox.posX, fox.boundingBox.minY, fox.posZ)
            && fox.isSafe();
    }

    @Override
    public void startExecuting() {
        fox.setPose(Pose.SLEEPING);
    }

    @Override
    public void resetTask() {
        fox.setPose(Pose.STANDING);
        delay();
    }
}
