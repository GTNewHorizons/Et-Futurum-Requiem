package ganymedes01.etfuturum.entities.ai.path;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.MathHelper;

import it.unimi.dsi.fastutil.longs.LongHeapPriorityQueue;

/**
 * Finds a cheap way from one place to another. This is A*: it always goes on from the place with the lowest price so
 * far plus the distance that is left. It does not know how the mob moves, {@link Steps} tells it.
 */
public class PathSearch {

    /** Which places are one step away from another. */
    public interface Steps {

        /** Calls {@link PathSearch#step} for every place the mob can get to from here. */
        void from(Place place, PathSearch search);
    }

    public static class Place extends PathPoint {

        /** What it costs to be here. */
        public final float price;
        /** Price and length of the cheapest known way to here, and the place before this one on it. */
        private float cost = Float.MAX_VALUE;
        private float length;
        private Place previous;
        /** The shortest it can be from here to the target. */
        private float left;
        /** Its number in {@link PathSearch#reached}, or -1. */
        private int number = -1;
        private boolean done;

        private Place(int x, int y, int z, float price) {
            super(x, y, z);
            this.price = price;
        }

        public boolean isFree() {
            return price >= 0;
        }
    }

    /**
     * The distance that is left counts this much more than the way so far. The search then heads for the target and
     * looks at far fewer places. In return a path can cost up to this much more than the best one.
     */
    private static final float HURRY = 1.5F;
    private static final float SQRT_2 = MathHelper.sqrt_float(2);
    private static final float SQRT_3 = MathHelper.sqrt_float(3);

    private final BlockKinds blocks;
    private final PlacePrices prices;
    private final Steps steps;
    private final CubeMap<Place[]> cubes = new CubeMap<>((x, y, z) -> new Place[CubeMap.SIZE]);
    private final List<Place> reached = new ArrayList<>();
    /**
     * What to look at next, lowest number first. Each number has what the whole way would cost in its upper half, and
     * the number of the place in its lower half.
     */
    private final LongHeapPriorityQueue open = new LongHeapPriorityQueue();
    private int targetX;
    private int targetY;
    private int targetZ;
    private float maxLength;

    public PathSearch(PlacePrices prices, Steps steps) {
        this.blocks = prices.readBlocks();
        this.prices = prices;
        this.steps = steps;
    }

    /** The place with its price, which is looked up only once. */
    public Place place(int x, int y, int z) {
        Place[] cube = cubes.get(x, y, z);
        int index = CubeMap.index(x, y, z);
        if (cube[index] == null) {
            cube[index] = new Place(x, y, z, prices.at(blocks, x, y, z));
        }
        return cube[index];
    }

    /** Whether the mob can be here and go on in every direction, so not in an open door or next to a fire. */
    public boolean isWideOpen(int x, int y, int z) {
        Place place = place(x, y, z);
        return place.isFree() && place.price <= prices.nearGround && !prices.isNarrow(blocks, x, y, z);
    }

    /**
     * Finds the way from one of the start places to the target.
     *
     * @param closeness how far from the target it may end, counted in blocks along the axes
     * @param maxPlaces how many places it looks at before it gives up
     * @return the way to the target, or to the nearest place found if there is none. Empty without a start.
     */
    public List<Place> find(List<Place> starts, int x, int y, int z, int closeness, float maxLength, int maxPlaces) {
        targetX = x;
        targetY = y;
        targetZ = z;
        this.maxLength = maxLength;
        for (Place start : starts) {
            reach(start, null, 0, 0);
        }
        Place nearest = null;
        int looked = 0;
        while (looked < maxPlaces && !open.isEmpty()) {
            Place place = reached.get((int) open.dequeueLong());
            if (place.done) {
                continue; // it was in there twice, because a cheaper way was found later
            }
            place.done = true;
            looked++;
            if (nearest == null || place.left < nearest.left) {
                nearest = place;
            }
            if (Math.abs(x - place.xCoord) + Math.abs(y - place.yCoord) + Math.abs(z - place.zCoord) <= closeness) {
                nearest = place;
                break;
            }
            steps.from(place, this);
        }
        List<Place> way = new ArrayList<>();
        for (Place place = nearest; place != null; place = place.previous) {
            way.add(place);
        }
        Collections.reverse(way);
        return way;
    }

    /** Remembers the way over one place to the next, if it is the cheapest so far. */
    public void step(Place from, Place to, float distance) {
        float cost = from.cost + distance + to.price;
        float length = from.length + distance;
        if (!to.done && cost < to.cost && length <= maxLength) {
            reach(to, from, cost, length);
        }
    }

    private void reach(Place place, Place previous, float cost, float length) {
        if (place.number < 0) {
            place.number = reached.size();
            place.left = distanceLeft(place);
            reached.add(place);
        }
        place.previous = previous;
        place.cost = cost;
        place.length = length;
        open.enqueue((long) Float.floatToIntBits(cost + HURRY * place.left) << 32 | place.number);
    }

    /** Length of the shortest way to the target in steps to the 26 places around each place. */
    private float distanceLeft(Place place) {
        int x = Math.abs(targetX - place.xCoord);
        int y = Math.abs(targetY - place.yCoord);
        int z = Math.abs(targetZ - place.zCoord);
        int most = Math.max(x, Math.max(y, z));
        int least = Math.min(x, Math.min(y, z));
        int middle = x + y + z - most - least;
        return (most - middle) + (middle - least) * SQRT_2 + least * SQRT_3;
    }
}
