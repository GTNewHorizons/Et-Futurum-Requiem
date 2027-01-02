package ganymedes01.etfuturum.entities.ai.path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.MathHelper;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import ganymedes01.etfuturum.entities.ai.path.PathSearch.Place;

/**
 * Finds paths through the air and follows them. Vanilla's tasks can use it like their own navigator, but what they say
 * about doors, water and sun has no effect: {@link #prices} decides where the mob goes.
 */
public class FlyingNavigator extends PathNavigate {

    /** Places a search may look at for each block a path may be long. */
    private static final int PLACES_PER_BLOCK = 16;
    /**
     * Ticks between two looks at the blocks on the way, and between two searches for a target that can't be reached.
     */
    private static final int LOOK_INTERVAL = 20;

    /** How far above the ground to fly, or mobs get caught on the edges of blocks. */
    private static final double CLEARANCE = 0.1D;

    public final PlacePrices prices;
    private final float maxLength;
    private int lastSearch = -LOOK_INTERVAL;
    /** Since when and from where the mob flies to the point it is heading for. */
    private int pointTime;
    private Vec3 pointStart;
    /** When and where it last was seen getting on. */
    private int checkTime;
    private Vec3 checkPlace;

    /**
     * @param maxLength how many blocks long a path can be
     */
    public FlyingNavigator(EntityLiving mob, World world, float maxLength) {
        super(mob, world);
        this.prices = new PlacePrices(mob);
        this.maxLength = maxLength;
    }

    @Override
    public float getPathSearchRange() {
        return maxLength;
    }

    @Override
    public PathEntity getPathToXYZ(double x, double y, double z) {
        return findPath(x, y, z, 0, 1);
    }

    @Override
    public PathEntity getPathToEntityLiving(Entity target) {
        return findPath(target.posX, target.boundingBox.minY, target.posZ, 0, 1);
    }

    @Override
    public boolean tryMoveToXYZ(double x, double y, double z, double speed) {
        return setPath(getPathToXYZ(x, y, z), speed);
    }

    /**
     * Finds a path, or keeps the current one if it leads to the same target.
     *
     * @param closeness how far from the target it may end, counted in blocks along the axes
     * @param effort    how much harder than usual to search. Matters only when the way is hard to find.
     * @return a path that may only lead part of the way, see {@link MobPath#arrives}. Null if the mob can't move.
     */
    public MobPath findPath(double x, double y, double z, int closeness, float effort) {
        if (theEntity.isRiding()) {
            return null;
        }
        PathPoint target = placeAround(x, y, z);
        if (currentPath instanceof MobPath path && path.target.equals(target)
            && path.closeness == closeness
            && path.effort == effort) {
            boolean triedJustNow = !path.arrives && totalTicks - lastSearch < LOOK_INTERVAL;
            if (!path.isFinished() || triedJustNow) {
                return path;
            }
        }
        lastSearch = totalTicks;
        PathSearch search = new PathSearch(prices, new FlyingSteps());
        // Nobody gets into a wall, so next to it has to do. The path doesn't arrive then.
        int nextTo = search.place(target.xCoord, target.yCoord, target.zCoord)
            .isFree() ? 0 : 1;
        List<Place> way = search.find(
            findStarts(search),
            target.xCoord,
            target.yCoord,
            target.zCoord,
            Math.max(closeness, nextTo),
            maxLength,
            (int) (PLACES_PER_BLOCK * maxLength * effort));
        if (way.isEmpty()) {
            return null;
        }
        Place end = way.get(way.size() - 1);
        int missing = Math.abs(end.xCoord - target.xCoord) + Math.abs(end.yCoord - target.yCoord)
            + Math.abs(end.zCoord - target.zCoord);
        PathPoint[] points = straighten(way, search).toArray(new PathPoint[0]);
        return new MobPath(points, target, closeness, effort, missing <= closeness);
    }

    /** The place whose middle is the closest to this position. */
    private PathPoint placeAround(double x, double y, double z) {
        double toCorner = (1 - prices.getWidth()) / 2D;
        return new PathPoint(
            MathHelper.floor_double(x + toCorner),
            MathHelper.floor_double(y),
            MathHelper.floor_double(z + toCorner));
    }

    /**
     * Where the mob is. If that is blocked, it sits on a fence, on a slab or in a wall. Then these are the free places
     * around that it can get to, or all free places if it is stuck.
     */
    private List<Place> findStarts(PathSearch search) {
        PathPoint here = placeAround(theEntity.posX, theEntity.boundingBox.minY, theEntity.posZ);
        Place place = search.place(here.xCoord, here.yCoord, here.zCoord);
        if (place.isFree()) {
            return Collections.singletonList(place);
        }
        List<Place> free = new ArrayList<>();
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    place = search.place(here.xCoord + x, here.yCoord + y, here.zCoord + z);
                    if (place.isFree()) {
                        free.add(place);
                    }
                }
            }
        }
        List<Place> reachable = new ArrayList<>(free);
        reachable.removeIf(start -> !canMoveTo(start));
        return reachable.isEmpty() ? free : reachable;
    }

    private boolean canMoveTo(Place place) {
        double middle = prices.getWidth() / 2D;
        return worldObj
            .func_147461_a(
                theEntity.boundingBox.addCoord(
                    place.xCoord + middle - theEntity.posX,
                    place.yCoord - theEntity.boundingBox.minY,
                    place.zCoord + middle - theEntity.posZ))
            .isEmpty();
    }

    /** Leaves out all places the mob can fly past in a straight line. */
    private List<PathPoint> straighten(List<Place> way, PathSearch search) {
        List<PathPoint> points = new ArrayList<>();
        points.add(way.get(0));
        int last = 0;
        for (int next = 2; next < way.size(); next++) {
            if (!isStraight(way.get(last), way.get(next), search, true)) {
                last = next - 1;
                points.add(way.get(last));
            }
        }
        if (way.size() > 1) {
            points.add(way.get(way.size() - 1));
        }
        return points;
    }

    /**
     * Whether nothing is in the way between two places.
     *
     * @param wide false if doors and places that cost something are fine, too
     */
    private boolean isStraight(PathPoint from, PathPoint to, PathSearch search, boolean wide) {
        double middle = prices.getWidth() / 2D;
        double side = Math.min(theEntity.width / 2 + 0.1D, middle);
        int parts = Math.max(1, MathHelper.ceiling_float_int(from.distanceTo(to) * 4));
        for (int i = 0; i <= parts; i++) {
            double part = (double) i / parts;
            double x = from.xCoord + middle + (to.xCoord - from.xCoord) * part;
            double y = from.yCoord + (to.yCoord - from.yCoord) * part;
            double z = from.zCoord + middle + (to.zCoord - from.zCoord) * part;
            // The lower corners of all places the mob touches here
            int maxX = lastPlace(x + side, prices.getWidth());
            int maxY = lastPlace(y + theEntity.height, prices.getHeight());
            int maxZ = lastPlace(z + side, prices.getWidth());
            for (int px = MathHelper.floor_double(x - side); px <= maxX; px++) {
                for (int py = MathHelper.floor_double(y); py <= maxY; py++) {
                    for (int pz = MathHelper.floor_double(z - side); pz <= maxZ; pz++) {
                        if (wide ? !search.isWideOpen(px, py, pz)
                            : !search.place(px, py, pz)
                                .isFree()) {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }

    private static int lastPlace(double edge, int size) {
        return MathHelper.ceiling_double_int(edge - 0.001D) - size;
    }

    @Override
    public boolean setPath(PathEntity path, double speed) {
        if (path != currentPath) {
            currentPath = null; // or vanilla would keep a finished path with the same points
            headForNextPoint();
        }
        return super.setPath(path, speed);
    }

    private void headForNextPoint() {
        pointTime = checkTime = totalTicks;
        pointStart = checkPlace = position();
    }

    private Vec3 position() {
        return Vec3.createVectorHelper(theEntity.posX, theEntity.boundingBox.minY, theEntity.posZ);
    }

    @Override
    public void onUpdateNavigation() {
        totalTicks++;
        while (!noPath() && isAt(currentPath.getPosition(theEntity))) {
            currentPath.incrementPathIndex();
            headForNextPoint();
        }
        if (noPath()) {
            return;
        }
        if (theEntity.isRiding() || isStuck()) {
            clearPathEntity();
            return;
        }
        if (totalTicks - lastSearch >= LOOK_INTERVAL && totalTicks % LOOK_INTERVAL == 0 && isBlocked()) {
            searchAgain();
        }
        if (!noPath()) {
            Vec3 point = currentPath.getPosition(theEntity);
            theEntity.getMoveHelper()
                .setMoveTo(point.xCoord, point.yCoord + CLEARANCE, point.zCoord, speed);
        }
    }

    private boolean isAt(Vec3 point) {
        return Math.abs(theEntity.posX - point.xCoord) <= 0.5D && Math.abs(theEntity.posZ - point.zCoord) <= 0.5D
            && Math.abs(theEntity.boundingBox.minY - point.yCoord) < 1;
    }

    /**
     * Whether the mob got less than two thirds as far as it could in 100 ticks, or takes far too long for one point.
     */
    private boolean isStuck() {
        double blocksPerTick = FlyingMoveHelper.blocksPerTick(theEntity, speed);
        if (totalTicks - checkTime >= 100) {
            Vec3 here = position();
            if (here.distanceTo(checkPlace) < 100 * blocksPerTick * 2 / 3) {
                return true;
            }
            checkTime = totalTicks;
            checkPlace = here;
        }
        double distance = pointStart.distanceTo(currentPath.getPosition(theEntity));
        return totalTicks - pointTime > 3 * distance / blocksPerTick + 20;
    }

    /** Whether a block was placed on the rest of the path. */
    private boolean isBlocked() {
        PathSearch search = new PathSearch(prices, new FlyingSteps());
        for (int i = Math.max(currentPath.getCurrentPathIndex(), 1); i < currentPath.getCurrentPathLength(); i++) {
            if (!isStraight(
                currentPath.getPathPointFromIndex(i - 1),
                currentPath.getPathPointFromIndex(i),
                search,
                false)) {
                return true;
            }
        }
        return false;
    }

    private void searchAgain() {
        if (currentPath instanceof MobPath path) {
            clearPathEntity();
            double middle = prices.getWidth() / 2D;
            setPath(
                findPath(
                    path.target.xCoord + middle,
                    path.target.yCoord,
                    path.target.zCoord + middle,
                    path.closeness,
                    path.effort),
                speed);
        } else {
            clearPathEntity(); // from another mod, nobody knows where it was meant to go
        }
    }
}
