package ganymedes01.etfuturum.entities.ai.path;

import java.util.Random;

import net.minecraft.entity.EntityCreature;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/** Random places in the air for mobs to fly to. */
public class AirTargets {

    private static final int TRIES = 10;
    private static final double NARROW = Math.toRadians(18);

    private final EntityCreature mob;
    private final PlacePrices prices;

    public AirTargets(EntityCreature mob, PlacePrices prices) {
        this.mob = mob;
        this.prices = prices;
    }

    /** A place roughly towards another, see {@link #around}. */
    public Vec3 towards(double x, double z, int sideways, int upDown, int shift) {
        return around(x - mob.posX, z - mob.posZ, NARROW, sideways, upDown, shift);
    }

    /**
     * A place near the mob. Air is better than a plant, and it never is in water or anywhere else that costs the mob
     * something.
     *
     * @param x      the direction together with z
     * @param angle  how far off that direction it can be on each side
     * @param upDown how far up or down it can be
     * @param shift  how much higher all of that is
     * @return null if there is none
     */
    public Vec3 around(double x, double z, double angle, int sideways, int upDown, int shift) {
        Random rand = mob.getRNG();
        BlockKinds blocks = prices.readBlocks();
        double middle = prices.getWidth() / 2D;
        Vec3 best = null;
        for (int i = 0; i < TRIES; i++) {
            double direction = Math.atan2(z, x) + (rand.nextDouble() * 2 - 1) * angle;
            double distance = Math.sqrt(rand.nextDouble()) * sideways;
            int px = MathHelper.floor_double(mob.posX - middle + Math.cos(direction) * distance + 0.5D);
            int py = MathHelper.floor_double(mob.posY) + rand.nextInt(upDown * 2 + 1) - upDown + shift;
            int pz = MathHelper.floor_double(mob.posZ - middle + Math.sin(direction) * distance + 0.5D);
            if (isSolid(blocks, px, py, pz)) {
                py = above(blocks, px, py, pz, 1 + rand.nextInt(3));
            }
            float price = prices.at(blocks, px, py, pz);
            if (price < 0 || price > prices.nearGround || !mob.isWithinHomeDistance(px, py, pz)) {
                continue;
            }
            Vec3 place = Vec3.createVectorHelper(px + middle, py, pz + middle);
            if (mob.worldObj.isAirBlock(px, py, pz)) {
                return place;
            }
            best = place;
        }
        return best;
    }

    /** Goes up out of the ground and then some blocks more, as long as nothing is in the way. */
    private static int above(BlockKinds blocks, int x, int y, int z, int more) {
        while (y < 256 && isSolid(blocks, x, y, z)) {
            y++;
        }
        for (int i = 1; i < more && !isSolid(blocks, x, y + 1, z); i++) {
            y++;
        }
        return y;
    }

    private static boolean isSolid(BlockKinds blocks, int x, int y, int z) {
        byte kind = blocks.get(x, y, z);
        return kind == BlockKinds.SOLID || kind == BlockKinds.TALL;
    }
}
