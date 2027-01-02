package ganymedes01.etfuturum.entities.ai.path;

import com.gtnewhorizon.gtnhlib.util.CoordinatePacker;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

/** Holds something for each cube of 8x8x8 blocks that is asked for. Much faster than a map with single blocks. */
public class CubeMap<T> {

    /** Blocks in a cube. */
    public static final int SIZE = 512;

    public interface Maker<T> {

        /** Makes what belongs to the cube around this block. */
        T make(int x, int y, int z);
    }

    private final Maker<T> maker;
    private final Long2ObjectOpenHashMap<T> cubes = new Long2ObjectOpenHashMap<>();
    /** The last cubes asked for. Cubes that touch each other never share a slot. */
    private final Object[] recent = new Object[8];
    private final long[] recentKeys = new long[8];

    public CubeMap(Maker<T> maker) {
        this.maker = maker;
    }

    /** The number of a block in its cube. */
    public static int index(int x, int y, int z) {
        return (x & 7) << 6 | (y & 7) << 3 | z & 7;
    }

    @SuppressWarnings("unchecked")
    public T get(int x, int y, int z) {
        int slot = (x >> 3 & 1) << 2 | (y >> 3 & 1) << 1 | z >> 3 & 1;
        long key = CoordinatePacker.pack(x >> 3, y >> 3, z >> 3);
        if (recent[slot] == null || recentKeys[slot] != key) {
            T cube = cubes.get(key);
            if (cube == null) {
                cubes.put(key, cube = maker.make(x, y, z));
            }
            recent[slot] = cube;
            recentKeys[slot] = key;
        }
        return (T) recent[slot];
    }
}
