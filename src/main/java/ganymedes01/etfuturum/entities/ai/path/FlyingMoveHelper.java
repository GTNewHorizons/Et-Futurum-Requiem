package ganymedes01.etfuturum.entities.ai.path;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityMoveHelper;
import net.minecraft.util.MathHelper;

import ganymedes01.etfuturum.entities.attributes.EtFuturumEntityAttributes;

/** Flies a mob to where its tasks and its navigator want it. */
public class FlyingMoveHelper extends EntityMoveHelper {

    /** What is left of a mob's motion after each tick in the air. */
    private static final double DRAG = 0.91D;
    /** How far a mob still gets without pushing, in ticks at its speed. */
    private static final double COASTING = DRAG / (1 - DRAG);
    /** Vanilla stops everything that is slower than this. */
    private static final double TOO_SLOW = 0.005D;

    private final FlyingMob flyer;
    private final boolean hovers;
    private boolean moving;
    private double lastMotionX;
    private double lastMotionY;
    private double lastMotionZ;

    /**
     * @param hovers whether it stays in the air with nothing to do, otherwise it falls
     */
    public <T extends EntityLiving & FlyingMob> FlyingMoveHelper(T mob, boolean hovers) {
        super(mob);
        this.flyer = mob;
        this.hovers = hovers;
    }

    /** How many blocks a tick the mob gets when it flies at this speed for a while. */
    public static double blocksPerTick(EntityLiving mob, double speed) {
        return push(mob, speed) / (1 - DRAG);
    }

    /** How much a mob in the air adds to its motion each tick. The 0.98 is in vanilla's onLivingUpdate. */
    private static double push(EntityLiving mob, double speed) {
        return speed * flyingSpeed(mob) * 0.98D * mob.jumpMovementFactor;
    }

    private static double flyingSpeed(EntityLiving mob) {
        return mob.getEntityAttribute(EtFuturumEntityAttributes.flyingSpeed)
            .getAttributeValue();
    }

    @Override
    public boolean isUpdating() {
        return moving;
    }

    @Override
    public void setMoveTo(double x, double y, double z, double speed) {
        super.setMoveTo(x, y, z, speed);
        moving = true;
    }

    @Override
    public void onUpdateMoveHelper() {
        entity.setMoveForward(0);
        if (moving) {
            moving = false;
            flyer.setFlying(true);
            keepSlowMotion();
            double x = posX - entity.posX;
            double y = posY - entity.posY;
            double z = posZ - entity.posZ;
            double sideways = Math.sqrt(x * x + z * z);
            if (sideways > 0.05D) {
                float yaw = (float) Math.toDegrees(Math.atan2(z, x)) - 90;
                entity.rotationYaw += MathHelper
                    .clamp_float(MathHelper.wrapAngleTo180_float(yaw - entity.rotationYaw), -90, 90);
                double walkingSpeed = entity.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                    .getAttributeValue();
                entity.setAIMoveSpeed((float) (speed * (entity.onGround ? walkingSpeed : flyingSpeed(entity))));
                double motion = (entity.motionX * x + entity.motionZ * z) / sideways;
                entity.moveForward *= Math.max(0, howHard(sideways, motion));
            }
            entity.motionY += push(entity, speed) * howHard(y, entity.motionY);
        } else if (!hovers) {
            flyer.setFlying(false);
        }
    }

    /** From 1, as hard as it can, to -1, the other way. Less when the mob gets there without pushing. */
    private static double howHard(double distance, double motion) {
        return MathHelper.clamp_double((distance - motion * COASTING) * 4, -1, 1);
    }

    /** Slow mobs would never get going if vanilla stopped them every tick. */
    private void keepSlowMotion() {
        if (entity.motionX == 0 && Math.abs(lastMotionX) < TOO_SLOW) {
            entity.motionX = lastMotionX;
        }
        if (entity.motionY == 0 && Math.abs(lastMotionY) < TOO_SLOW) {
            entity.motionY = lastMotionY;
        }
        if (entity.motionZ == 0 && Math.abs(lastMotionZ) < TOO_SLOW) {
            entity.motionZ = lastMotionZ;
        }
    }

    /** Vanilla has pulled the mob down in this tick. Takes that back and slows it up and down as much as sideways. */
    public void afterMove() {
        if (entity.isInWater() || entity.handleLavaMovement()) {
            entity.motionY += 0.02D;
        } else {
            entity.motionY = (entity.motionY / 0.98D + 0.08D) * DRAG;
        }
        lastMotionX = entity.motionX;
        lastMotionY = entity.motionY;
        lastMotionZ = entity.motionZ;
    }
}
