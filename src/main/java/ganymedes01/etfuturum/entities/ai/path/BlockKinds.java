package ganymedes01.etfuturum.entities.ai.path;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockTrapDoor;
import net.minecraft.block.material.Material;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import ganymedes01.etfuturum.blocks.BlockBerryBush;
import ganymedes01.etfuturum.blocks.BlockMagma;
import ganymedes01.etfuturum.compat.ExternalContent;

/**
 * Sorts the blocks of a world into a few kinds. Reads each block only once, so make a new one when blocks may have
 * changed. Never loads a chunk. Each kind is a bit, so that several fit into one number.
 */
public class BlockKinds {

    /** Air and everything a mob can go through. */
    public static final byte OPEN = 1;
    /** A mob fits through, but not in every direction: open doors. */
    public static final byte NARROW = 2;
    public static final byte SOLID = 4;
    /** Solid, and the place right above it can't be used either: fences. */
    public static final byte TALL = 8;
    public static final byte WATER = 16;
    /** Hurts mobs that touch it. */
    public static final byte DANGER = 32;

    /** The lit campfires of other mods. */
    private static final Set<Block> CAMPFIRES = Stream
        .of(
            ExternalContent.Blocks.CFB_CAMPFIRE,
            ExternalContent.Blocks.CFB_SOUL_CAMPFIRE,
            ExternalContent.Blocks.CFB_FOXFIRE_CAMPFIRE,
            ExternalContent.Blocks.CFB_SHADOW_CAMPFIRE,
            ExternalContent.Blocks.BAMBOO_CAMPFIRE)
        .map(ExternalContent.Blocks::get)
        .filter(Objects::nonNull)
        .collect(Collectors.toSet());

    private final World world;
    public final int width;
    public final int height;
    private final List<AxisAlignedBB> boxes = new ArrayList<>();
    private final CubeMap<Cube> cubes = new CubeMap<>((x, y, z) -> new Cube(x >> 4, z >> 4));

    /** What is known so far. 0 is what nobody asked about yet. */
    private class Cube {

        /** Null if it is not loaded. */
        final Chunk chunk;
        final byte[] kinds = new byte[CubeMap.SIZE];
        final byte[] inside = new byte[CubeMap.SIZE];
        final byte[] around = new byte[CubeMap.SIZE];

        Cube(int chunkX, int chunkZ) {
            chunk = world.getChunkProvider()
                .chunkExists(chunkX, chunkZ) ? world.getChunkFromChunkCoords(chunkX, chunkZ) : null;
        }
    }

    /** The size is the mob's, in whole blocks. */
    public BlockKinds(World world, int width, int height) {
        this.world = world;
        this.width = width;
        this.height = height;
    }

    public byte get(int x, int y, int z) {
        Cube cube = cubes.get(x, y, z);
        int index = CubeMap.index(x, y, z);
        if (cube.kinds[index] == 0) {
            cube.kinds[index] = read(cube.chunk, x, y, z);
        }
        return cube.kinds[index];
    }

    /** All kinds of blocks at one height that a mob at this place would be in. */
    public int inside(int x, int y, int z) {
        byte[] inside = cubes.get(x, y, z).inside;
        int index = CubeMap.index(x, y, z);
        if (inside[index] == 0) {
            inside[index] = layer(x, y, z, 0);
        }
        return inside[index];
    }

    /** The same with the blocks next to the mob. */
    public int around(int x, int y, int z) {
        byte[] around = cubes.get(x, y, z).around;
        int index = CubeMap.index(x, y, z);
        if (around[index] == 0) {
            around[index] = layer(x, y, z, 1);
        }
        return around[index];
    }

    private byte layer(int x, int y, int z, int margin) {
        byte kinds = 0;
        for (int bx = x - margin; bx < x + width + margin; bx++) {
            for (int bz = z - margin; bz < z + width + margin; bz++) {
                kinds |= get(bx, y, bz);
            }
        }
        return kinds;
    }

    private byte read(Chunk chunk, int x, int y, int z) {
        if (chunk == null) {
            return SOLID;
        }
        if (y < 0 || y > 255) {
            return OPEN;
        }
        Block block = chunk.getBlock(x & 15, y, z & 15);
        Material material = block.getMaterial();
        if (material == Material.air) {
            return OPEN;
        }
        if (isDangerous(block, x, y, z)) {
            return DANGER;
        }
        if (material.isLiquid()) {
            return WATER;
        }
        if (block.isNormalCube()) {
            return SOLID;
        }
        if (block instanceof BlockCocoa) {
            return TALL;
        }
        if (block instanceof BlockTrapDoor) { // its getBlocksMovement is meant for walking over it
            return BlockTrapDoor.func_150118_d(chunk.getBlockMetadata(x & 15, y, z & 15)) ? NARROW : SOLID;
        }
        if (!world.checkChunksExist(x - 1, y, z - 1, x + 1, y, z + 1)) {
            return SOLID; // fences and others look at the blocks next to them
        }
        boxes.clear();
        AxisAlignedBB whole = AxisAlignedBB.getBoundingBox(x, y, z, x + 1, y + 1, z + 1);
        block.addCollisionBoxesToList(world, x, y, z, whole, boxes, null);
        if (boxes.isEmpty()) {
            return OPEN;
        }
        for (AxisAlignedBB box : boxes) {
            if (box.maxY > y + 1) {
                return TALL;
            }
        }
        return block.getBlocksMovement(world, x, y, z) ? NARROW : SOLID;
    }

    private boolean isDangerous(Block block, int x, int y, int z) {
        Material material = block.getMaterial();
        return material == Material.lava || material == Material.fire
            || material == Material.cactus
            || block instanceof BlockMagma
            || block instanceof BlockBerryBush
            || CAMPFIRES.contains(block)
            || block.isBurning(world, x, y, z);
    }
}
