package ganymedes01.etfuturum.client.particle;

import net.minecraft.world.World;

/** A petal that falls from cherry leaves, drifts to one side and turns. */
public class CherryLeafFX extends EtFuturumFXParticle {

    private static final int LIFETIME = 300;

    /** Radians from +x towards +z. */
    private final double driftDirection = Math.toRadians(particleRand.nextDouble() * 60);
    private double driftSpeed;
    private double fallSpeed;
    /** Radians per tick. */
    private double spin = randomSign() * Math.toRadians(1.5);
    private final double spinChange = randomSign() * Math.toRadians(0.0125);

    public CherryLeafFX(World world, double x, double y, double z) {
        super(
            world,
            x,
            y,
            z,
            0,
            0,
            0,
            LIFETIME,
            particleRand.nextBoolean() ? 0.5F : 0.75F,
            0xFFFFFFFF,
            "textures/particle/cherry_" + particleRand.nextInt(12) + ".png",
            1);
        noClip = false;
        setSize(particleScale * 0.1F, particleScale * 0.1F);
        yOffset = height / 2;
        // setSize only moves two sides of the box, so put it around the petal again
        setPosition(x, y, z);
    }

    private static int randomSign() {
        return particleRand.nextBoolean() ? 1 : -1;
    }

    @Override
    public void onUpdate() {
        // The speed is set again every tick, so the drag that vanilla adds has no effect
        driftSpeed += 0.005 * Math.pow((particleAge + 1D) / LIFETIME, 1.25);
        fallSpeed += 0.00075;
        motionX = driftSpeed * Math.cos(driftDirection);
        motionY = -fallSpeed;
        motionZ = driftSpeed * Math.sin(driftDirection);
        super.onUpdate();

        particleAngle += spin;
        spin += spinChange;

        if (onGround || isCollidedHorizontally) setDead();
    }
}
