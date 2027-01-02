package ganymedes01.etfuturum.entities.ai;

import net.minecraft.entity.ai.EntityAIBase;

import ganymedes01.etfuturum.entities.EntityFox;
import ganymedes01.etfuturum.entities.EntityFox.Pose;

/** Sits down for a while and looks around. */
public class EntityAIFoxSit extends EntityAIBase {

    private final EntityFox fox;
    private int looksLeft;
    private int lookTicks;
    private double lookX, lookZ;

    public EntityAIFoxSit(EntityFox fox) {
        this.fox = fox;
        setMutexBits(7);
    }

    @Override
    public boolean shouldExecute() {
        return fox.rollPerTick(0.01F) && canSit();
    }

    @Override
    public boolean continueExecuting() {
        return looksLeft > 0 && canSit();
    }

    private boolean canSit() {
        return fox.getAITarget() == null && fox.onGround
            && fox.getNavigator()
                .noPath()
            && fox.isSafe();
    }

    @Override
    public void startExecuting() {
        fox.setPose(Pose.SITTING);
        looksLeft = 2 + fox.getRNG()
            .nextInt(3);
        turnHead();
    }

    @Override
    public void resetTask() {
        fox.setPose(Pose.STANDING);
    }

    @Override
    public void updateTask() {
        if (--lookTicks <= 0) {
            looksLeft--;
            turnHead();
        }
        fox.getLookHelper()
            .setLookPosition(
                fox.posX + lookX,
                fox.posY + fox.getEyeHeight(),
                fox.posZ + lookZ,
                10F,
                fox.getVerticalFaceSpeed());
    }

    private void turnHead() {
        double direction = fox.getRNG()
            .nextDouble() * Math.PI
            * 2D;
        lookX = Math.cos(direction);
        lookZ = Math.sin(direction);
        lookTicks = 80 + fox.getRNG()
            .nextInt(20);
    }
}
