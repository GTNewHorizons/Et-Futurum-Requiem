package ganymedes01.etfuturum.entities.ai;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.util.MathHelper;

import ganymedes01.etfuturum.entities.EntityFox;
import ganymedes01.etfuturum.entities.EntityFox.Pose;

/**
 * Walks up to prey, crouches and pounces once. The pose of the fox says which part of the hunt it is in. Prey that is
 * close from the start, close after the pounce or under a low roof is left to the normal attack.
 */
public class EntityAIFoxHunt extends EntityAIBase {

    private static final double POUNCE_RANGE = 6D;
    private static final double BITE_RANGE = 2D;

    private final EntityFox fox;
    private int nextPathIn;
    private int stuckTicks;
    private boolean hasPounced;
    private boolean hasBitten;

    public EntityAIFoxHunt(EntityFox fox) {
        this.fox = fox;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        return isFarPrey(fox.getAttackTarget());
    }

    private boolean isFarPrey(Entity target) {
        return EntityFox.isPrey(target) && fox.getDistanceToEntity(target) > POUNCE_RANGE;
    }

    @Override
    public boolean continueExecuting() {
        if (!isInterruptible()) return true;
        if (hasPounced) return false; // It has landed. Only prey that is far away again starts a new hunt
        EntityLivingBase target = fox.getAttackTarget();
        return isFarPrey(target) || EntityFox.isPrey(target) && isWayFree(target);
    }

    @Override
    public boolean isInterruptible() {
        return !fox.isPouncing() && !fox.isStuckInSnow();
    }

    @Override
    public void startExecuting() {
        nextPathIn = 0;
        hasPounced = false;
    }

    @Override
    public void resetTask() {
        fox.setPose(Pose.STANDING);
        fox.getNavigator()
            .clearPathEntity();
    }

    @Override
    public void updateTask() {
        if (fox.isPouncing()) {
            fly();
        } else if (fox.isStuckInSnow()) {
            struggle();
        } else {
            stalk(fox.getAttackTarget());
        }
    }

    private void stalk(EntityLivingBase prey) {
        fox.getLookHelper()
            .setLookPositionWithEntity(prey, 30F, 30F);
        if (!isFarPrey(prey) && fox.onGround && !fox.isInWater()) {
            fox.getNavigator()
                .clearPathEntity();
            fox.setPose(Pose.CROUCHING);
            nextPathIn = 0;
            if (fox.isFullyCrouched()) {
                pounce(prey);
            }
            return;
        }

        fox.setPose(Pose.STANDING);
        if (--nextPathIn <= 0) {
            nextPathIn = 20;
            fox.getNavigator()
                .tryMoveToEntityLiving(prey, 1.5D);
        }
    }

    /** Whether the three blocks above the ground are free all the way to the prey. */
    private boolean isWayFree(Entity prey) {
        int y = MathHelper.floor_double(fox.boundingBox.minY + 0.5D);
        for (double part = 0D; part <= 1D; part += 0.125D) {
            int x = MathHelper.floor_double(fox.posX + (prey.posX - fox.posX) * part);
            int z = MathHelper.floor_double(fox.posZ + (prey.posZ - fox.posZ) * part);
            for (int height = 0; height < 3; height++) {
                if (fox.worldObj.getBlock(x, y + height, z)
                    .getMaterial()
                    .blocksMovement()) return false;
            }
        }
        return true;
    }

    private void pounce(EntityLivingBase prey) {
        double direction = Math.atan2(prey.posZ - fox.posZ, prey.posX - fox.posX);
        fox.rotationYaw = (float) Math.toDegrees(direction) - 90F;
        fox.motionX = Math.cos(direction) * 0.8D;
        fox.motionY = 0.9D;
        fox.motionZ = Math.sin(direction) * 0.8D;
        fox.setPose(Pose.POUNCING);
        hasPounced = true;
        hasBitten = false;
    }

    private void fly() {
        EntityLivingBase prey = fox.getAttackTarget();
        if (!hasBitten && prey != null && fox.getDistanceToEntity(prey) <= BITE_RANGE) {
            hasBitten = fox.attackEntityAsMob(prey);
        }
        if (!fox.onGround && !fox.isInWater()) return;

        if (!hasBitten && getBlockAtFeet().getMaterial() == Material.snow) {
            fox.setPose(Pose.STUCK);
            fox.setAttackTarget(null);
            stuckTicks = 40;
        } else {
            fox.setPose(Pose.STANDING);
        }
    }

    private void struggle() {
        if (--stuckTicks <= 0) {
            fox.setPose(Pose.STANDING);
        } else if (fox.getRNG()
            .nextInt(5) == 0) {
                fox.worldObj.playAuxSFX(
                    2001, // the block's break effect
                    MathHelper.floor_double(fox.posX),
                    MathHelper.floor_double(fox.boundingBox.minY),
                    MathHelper.floor_double(fox.posZ),
                    Block.getIdFromBlock(getBlockAtFeet()));
            }
    }

    private Block getBlockAtFeet() {
        return fox.worldObj.getBlock(
            MathHelper.floor_double(fox.posX),
            MathHelper.floor_double(fox.boundingBox.minY),
            MathHelper.floor_double(fox.posZ));
    }
}
