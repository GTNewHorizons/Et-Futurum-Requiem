package ganymedes01.etfuturum.entities.ai.bee;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;

import ganymedes01.etfuturum.entities.EntityBee;

/** Flies at whoever the bee is angry at and stings. */
public class BeeAttack extends EntityAIBase {

    private static final double REACH = 0.8D;

    private final EntityBee bee;
    private int nextPath;
    private int nextSting;

    public BeeAttack(EntityBee bee) {
        this.bee = bee;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        return bee.isAngry() && bee.getAttackTarget() != null;
    }

    @Override
    public void startExecuting() {
        nextPath = 0;
    }

    @Override
    public void updateTask() {
        EntityLivingBase target = bee.getAttackTarget();
        bee.getLookHelper()
            .setLookPositionWithEntity(target, 30, 30);
        if (bee.ticksExisted >= nextPath) {
            nextPath = bee.ticksExisted + 4
                + bee.getRNG()
                    .nextInt(7);
            bee.getNavigator()
                .tryMoveToEntityLiving(target, 1.4D);
        }
        if (bee.ticksExisted >= nextSting && bee.boundingBox.expand(REACH, REACH, REACH)
            .intersectsWith(target.boundingBox)
            && bee.getEntitySenses()
                .canSee(target)) {
            nextSting = bee.ticksExisted + 20;
            bee.attackEntityAsMob(target);
        }
    }

    @Override
    public void resetTask() {
        bee.getNavigator()
            .clearPathEntity();
    }
}
