package ganymedes01.etfuturum.elytra;

import net.minecraft.entity.player.EntityPlayer;

/** How a player holds the wings, for drawing them: three angles in degrees. */
public class ElytraWings {

    // Tips away from the back, spread to the side, twist
    private static final float[] RESTING = { 15, 15, 0 };
    private static final float[] SNEAKING = { 40, 45, 5 };
    private static final float[] GLIDING = { 20, 90, 0 };

    private float[] previous = RESTING;
    private float[] current = RESTING;

    public void tick(EntityPlayer player, boolean gliding) {
        float[] goal = player.isSneaking() ? SNEAKING : RESTING;
        if (gliding) {
            goal = mix(GLIDING, RESTING, getSinkingShare(player));
        }
        previous = current;
        current = mix(current, goal, 0.3F);
    }

    public float[] getAngles(float partialTicks) {
        return mix(previous, current, partialTicks);
    }

    /** 0 for level flight or climbing, 1 for falling straight down. */
    private static float getSinkingShare(EntityPlayer player) {
        if (player.motionY >= 0) return 0;
        double speed = Math.sqrt(ElytraFlight.getSpeedSquared(player));
        return (float) Math.pow(-player.motionY / speed, 1.5D);
    }

    private static float[] mix(float[] from, float[] to, float share) {
        float[] mixed = new float[from.length];
        for (int i = 0; i < mixed.length; i++) {
            mixed[i] = from[i] + (to[i] - from[i]) * share;
        }
        return mixed;
    }
}
