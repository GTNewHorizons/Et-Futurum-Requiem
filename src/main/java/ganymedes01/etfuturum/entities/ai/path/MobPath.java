package ganymedes01.etfuturum.entities.ai.path;

import net.minecraft.entity.Entity;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;

/** A path that knows where it was meant to go and whether it gets there. */
public class MobPath extends PathEntity {

    public final PathPoint target;
    public final int closeness;
    public final float effort;
    /** False if it only leads to the nearest place that could be found. */
    public final boolean arrives;

    public MobPath(PathPoint[] points, PathPoint target, int closeness, float effort, boolean arrives) {
        super(points);
        this.target = target;
        this.closeness = closeness;
        this.effort = effort;
        this.arrives = arrives;
    }

    /** The middle of the place at its lower edge. Vanilla's is half a block off for mobs that are whole blocks wide. */
    @Override
    public Vec3 getVectorFromIndex(Entity mob, int index) {
        PathPoint point = getPathPointFromIndex(index);
        double middle = MathHelper.ceiling_float_int(mob.width) / 2D;
        return Vec3.createVectorHelper(point.xCoord + middle, point.yCoord, point.zCoord + middle);
    }
}
