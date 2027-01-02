package ganymedes01.etfuturum.client;

import java.util.Random;

import net.minecraft.util.MathHelper;

import ganymedes01.etfuturum.core.utils.RandomXoshiro256StarStar;

/**
 * When, where and how bright the End flashes. The world's time is cut into intervals with one flash each. The number of
 * the interval is the seed of its flash, so everyone sees the same one.
 */
public class EndFlashState {

    private static final int INTERVAL = 600;

    private long interval = -1;
    private long lastFlash = -1;
    private int time;

    private int start;
    private int duration;
    private float xAngle;
    private float yAngle;

    /**
     * Forgets the last flash, so that one going on right now counts as starting.
     */
    public void reset() {
        lastFlash = -1;
    }

    /**
     * @return whether a flash starts. Not again when the server sets the client's time back by a few ticks.
     */
    public boolean tick(long worldTime) {
        time = (int) (worldTime % INTERVAL);
        if (interval != worldTime / INTERVAL) {
            interval = worldTime / INTERVAL;
            Random rand = new RandomXoshiro256StarStar(interval);
            start = rand.nextInt(201);
            duration = 100 + rand.nextInt(281);
            xAngle = -60 + rand.nextFloat() * 70;
            yAngle = -180 + rand.nextFloat() * 360;
        }
        if (time < start - 20) {
            lastFlash = -1;
        }
        if (getIntensity(0) > 0 && interval != lastFlash) {
            lastFlash = interval;
            return true;
        }
        return false;
    }

    public float getIntensity(float partialTicks) {
        float age = time + partialTicks - start;
        return age > 0 && age < duration ? MathHelper.sin(age / duration * (float) Math.PI) : 0;
    }

    /**
     * The rotationPitch of a player who looks at the flash.
     */
    public float getXAngle() {
        return xAngle;
    }

    /**
     * The rotationYaw of a player who looks at the flash.
     */
    public float getYAngle() {
        return yAngle;
    }
}
