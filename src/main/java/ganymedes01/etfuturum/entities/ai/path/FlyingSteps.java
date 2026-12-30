package ganymedes01.etfuturum.entities.ai.path;

import net.minecraft.util.MathHelper;

import ganymedes01.etfuturum.entities.ai.path.PathSearch.Place;

/** From each place to all 26 around it, but diagonally only where nothing in between is blocked. */
public class FlyingSteps implements PathSearch.Steps {

    /** Where the 27 places are, seen from the one in the middle. */
    private static final int[] X = new int[27];
    private static final int[] Y = new int[27];
    private static final int[] Z = new int[27];
    private static final float[] DISTANCE = new float[27];
    /** For each of them the ones that have to be free to get there, one bit each. */
    private static final int[] NEEDED = new int[27];

    static {
        for (int i = 0; i < 27; i++) {
            X[i] = i / 9 - 1;
            Y[i] = i / 3 % 3 - 1;
            Z[i] = i % 3 - 1;
            DISTANCE[i] = MathHelper.sqrt_float(X[i] * X[i] + Y[i] * Y[i] + Z[i] * Z[i]);
        }
        for (int to = 0; to < 27; to++) {
            for (int via = 0; via < 27; via++) {
                if (isOnTheWay(X[via], X[to]) && isOnTheWay(Y[via], Y[to]) && isOnTheWay(Z[via], Z[to])) {
                    NEEDED[to] |= 1 << via;
                }
            }
        }
    }

    private static boolean isOnTheWay(int via, int to) {
        return via == 0 || via == to;
    }

    private final Place[] around = new Place[27];

    @Override
    public void from(Place place, PathSearch search) {
        int free = 0;
        for (int i = 0; i < 27; i++) {
            around[i] = search.place(place.xCoord + X[i], place.yCoord + Y[i], place.zCoord + Z[i]);
            // The mob is in the middle, so there it is free
            if (around[i] == place || around[i].isFree()) {
                free |= 1 << i;
            }
        }
        for (int i = 0; i < 27; i++) {
            if ((free & NEEDED[i]) == NEEDED[i]) {
                search.step(place, around[i], DISTANCE[i]);
            }
        }
    }
}
