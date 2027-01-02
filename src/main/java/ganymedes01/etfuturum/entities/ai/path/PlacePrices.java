package ganymedes01.etfuturum.entities.ai.path;

import static ganymedes01.etfuturum.entities.ai.path.BlockKinds.DANGER;
import static ganymedes01.etfuturum.entities.ai.path.BlockKinds.NARROW;
import static ganymedes01.etfuturum.entities.ai.path.BlockKinds.SOLID;
import static ganymedes01.etfuturum.entities.ai.path.BlockKinds.TALL;
import static ganymedes01.etfuturum.entities.ai.path.BlockKinds.WATER;

import net.minecraft.entity.Entity;
import net.minecraft.util.MathHelper;

/**
 * What it costs a mob to be at a place. A place is the block at the lower corner of the mob, which fills as many blocks
 * from there as its size rounded up. The worst of them decides.
 */
public class PlacePrices {

    public static final float BLOCKED = -1;

    public float water = 8;
    public float nearWater = 8;
    public float nearDanger = 8;
    /** Right above something solid, so that mobs rather fly a little higher. */
    public float nearGround = 1;

    private final Entity mob;

    public PlacePrices(Entity mob) {
        this.mob = mob;
    }

    public int getWidth() {
        return MathHelper.ceiling_float_int(mob.width);
    }

    public int getHeight() {
        return MathHelper.ceiling_float_int(mob.height);
    }

    public BlockKinds readBlocks() {
        return new BlockKinds(mob.worldObj, getWidth(), getHeight());
    }

    public float at(BlockKinds blocks, int x, int y, int z) {
        int inside = kindsInside(blocks, x, y, z);
        int below = blocks.inside(x, y - 1, z);
        if ((inside & (SOLID | TALL | DANGER)) != 0 || (below & (TALL | DANGER)) != 0
            || (inside & WATER) != 0 && water < 0) {
            return BLOCKED;
        }
        int around = blocks.inside(x, y - 2, z) & WATER;
        for (int by = y - 1; by <= y + blocks.height; by++) {
            around |= blocks.around(x, by, z);
        }
        float price = (below & SOLID) != 0 ? nearGround : 0;
        if ((inside & WATER) != 0) {
            price = Math.max(price, water);
        }
        if ((around & WATER) != 0) {
            price = Math.max(price, nearWater);
        }
        if ((around & DANGER) != 0 || y < 0) { // or below the world
            price = Math.max(price, nearDanger);
        }
        return price;
    }

    /** Whether the mob has to go through an open door here. */
    public boolean isNarrow(BlockKinds blocks, int x, int y, int z) {
        return (kindsInside(blocks, x, y, z) & NARROW) != 0;
    }

    private static int kindsInside(BlockKinds blocks, int x, int y, int z) {
        int kinds = 0;
        for (int by = y; by < y + blocks.height; by++) {
            kinds |= blocks.inside(x, by, z);
        }
        return kinds;
    }
}
