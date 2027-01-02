package ganymedes01.etfuturum.world.generate.structure;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHugeMushroom;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.util.WeightedRandomChestContent;
import net.minecraft.world.World;
import net.minecraftforge.common.ChestGenHooks;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.blocks.BlockBubbleColumn;
import ganymedes01.etfuturum.core.utils.structurenbt.BlockStateContainer;
import ganymedes01.etfuturum.world.EtFuturumWorldListener;
import ganymedes01.etfuturum.world.generate.structure.RuinedPortalKind.Place;

/** One ruined portal: finds its height, then places its blocks and what is around them. */
class RuinedPortal {

    private static final int LOWEST_IN_MOUNTAIN = 70;
    private static final int LOWEST = 15;
    /** How far below its bottom layer the ground may be. */
    private static final int MAX_GAP = 3;

    /** Chance in percent for netherrack on the ground, by the distance from the middle. */
    private static final int[] NETHERRACK_CHANCES = { 100, 100, 100, 100, 100, 100, 100, 90, 90, 80, 70, 60, 40, 20 };

    private final World world;
    private final Random rand;
    private final RuinedPortalKind kind;
    private final Place place;
    private final RuinedPortalTemplate template;
    private final ForgeDirection direction;

    private final int middleX;
    private final int middleZ;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;
    private final boolean cold;

    private BlockPos chest;
    private final List<BlockPos> magmaBlocks = new ArrayList<>();
    /** The netherrack and magma placed on the ground around the portal. */
    private final Set<BlockPos> burntGround = new LinkedHashSet<>();

    RuinedPortal(World world, Random rand, RuinedPortalKind kind, RuinedPortalTemplate template,
        ForgeDirection direction, int middleX, int middleZ) {
        this.world = world;
        this.rand = rand;
        this.kind = kind;
        this.template = template;
        this.direction = direction;
        this.middleX = middleX;
        this.middleZ = middleZ;
        place = kind.pickPlace(rand);

        BlockPos size = template.getSize(direction);
        minX = middleX - size.getX() / 2;
        minZ = middleZ - size.getZ() / 2;
        maxX = minX + size.getX() - 1;
        maxZ = minZ + size.getZ() - 1;
        minY = findHeight(size.getY());
        maxY = minY + size.getY() - 1;
        cold = kind.canBeCold && world.getBiomeGenForCoords(middleX, middleZ)
            .getFloatTemperature(middleX, minY, middleZ) < 0.15F;
    }

    /** All reasons not to build a portal here belong in this method. Nothing is placed before it is asked. */
    boolean isSpotFine() {
        return minY >= 1 && maxY < world.getHeight() && hasGroundBelow();
    }

    /** False on cliffs, where part of the portal would hang in the air. */
    private boolean hasGroundBelow() {
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int y = minY;
                while (!isGround(x, y, z)) {
                    y--;
                    if (y < minY - MAX_GAP) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    void build() {
        template.place(this, world, rand, minX, minY, minZ, direction);
        if (chest != null) {
            fillChest();
        }
        burnGround();
        hangColumns();
        if (kind == RuinedPortalKind.JUNGLE) {
            growLeaves();
        }
        if (kind == RuinedPortalKind.JUNGLE || kind == RuinedPortalKind.SWAMP) {
            growVines();
        }
        if (ModBlocks.BUBBLE_COLUMN.isEnabled()) {
            startBubbleColumns();
        }
    }

    // Where it goes

    private int findHeight(int sizeY) {
        int ground = getGround(middleX, middleZ);
        int justBuried = ground - sizeY;
        int y = switch (place) {
            case ON_GROUND, SEA_FLOOR -> ground;
            case PARTLY_BURIED -> justBuried + 2 + rand.nextInt(7);
            case INSIDE_MOUNTAIN -> pickHeight(LOWEST_IN_MOUNTAIN, justBuried);
            case UNDERGROUND -> pickHeight(LOWEST, justBuried);
        };
        while (y > LOWEST && countCornersInGround(y) < 3) {
            y--;
        }
        return y;
    }

    private int pickHeight(int lowest, int highest) {
        return highest <= lowest ? highest : lowest + rand.nextInt(highest - lowest + 1);
    }

    private int countCornersInGround(int y) {
        int corners = 0;
        for (int x : new int[] { minX, maxX }) {
            for (int z : new int[] { minZ, maxZ }) {
                if (isGround(x, y, z)) {
                    corners++;
                }
            }
        }
        return corners;
    }

    /** The height of the topmost ground block. */
    private int getGround(int x, int z) {
        int y = world.getChunkFromBlockCoords(x, z)
            .getTopFilledSegment() + 15;
        while (y > 0 && !isGround(x, y, z)) {
            y--;
        }
        return y;
    }

    private boolean isGround(int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        Material material = block.getMaterial();
        if (block.isAir(world, x, y, z) || block.isLeaves(world, x, y, z) || block.isWood(world, x, y, z)) {
            return false;
        }
        if (material == Material.plants || material == Material.vine
            || material == Material.cactus
            || material == Material.gourd
            || material == Material.snow
            || block instanceof BlockHugeMushroom) {
            return false;
        }
        return place != Place.SEA_FLOOR || material.isSolid() && material != Material.ice;
    }

    // The blocks of the portal

    /** What the portal places for a block of its template. Null leaves the block of the world. */
    BlockStateContainer chooseBlock(int x, int y, int z, BlockStateContainer state) {
        if (state.getBlock() == Blocks.air && !place.hasAirPocket() || isKept(x, y, z)) {
            return null;
        }
        BlockStateContainer chosen = changeBlock(state);
        Block block = chosen.getBlock();
        if (!block.isOpaqueCube() && isLava(x, y, z)) {
            return null;
        }
        if (block == Blocks.chest) {
            chest = new BlockPos(x, y, z);
        } else if (block == ModBlocks.MAGMA.get()) {
            magmaBlocks.add(new BlockPos(x, y, z));
        }
        return chosen;
    }

    private BlockStateContainer changeBlock(BlockStateContainer state) {
        Block block = state.getBlock();
        if (block == Blocks.gold_block) {
            return rand.nextInt(100) < 30 ? new BlockStateContainer(Blocks.air) : state;
        }
        if (block.getMaterial() == Material.lava) {
            if (place == Place.SEA_FLOOR) {
                return new BlockStateContainer(getMagma());
            }
            if (cold) {
                return new BlockStateContainer(Blocks.netherrack);
            }
            return rand.nextInt(100) < 20 ? new BlockStateContainer(getMagma()) : state;
        }
        if (block == Blocks.netherrack) {
            return new BlockStateContainer(pickNetherrack());
        }
        return RuinedPortalAgeing.age(state, kind.mossiness, rand);
    }

    private Block pickNetherrack() {
        return !cold && rand.nextInt(100) < 7 ? getMagma() : Blocks.netherrack;
    }

    private static Block getMagma() {
        return ModBlocks.MAGMA.isEnabled() ? ModBlocks.MAGMA.get() : Blocks.netherrack;
    }

    /** NBTStructure can fill chests too, but it takes its random numbers from the world. */
    private void fillChest() {
        if (world.getTileEntity(chest.getX(), chest.getY(), chest.getZ()) instanceof IInventory inventory) {
            ChestGenHooks loot = ChestGenHooks.getInfo(WorldGenRuinedPortal.RUINED_PORTAL_LOOT);
            WeightedRandomChestContent.generateChestContents(rand, loot.getItems(rand), inventory, loot.getCount(rand));
        }
    }

    // The netherrack around it

    private void burnGround() {
        int averageWidth = (maxX - minX + 1 + maxZ - minZ + 1) / 2;
        int shift = rand.nextInt(Math.max(0, 7 - averageWidth / 2) + 1);
        int reach = NETHERRACK_CHANCES.length - 1;
        for (int x = middleX - reach; x <= middleX + reach; x++) {
            for (int z = middleZ - reach; z <= middleZ + reach; z++) {
                int distance = Math.abs(x - middleX) + Math.abs(z - middleZ) + shift;
                if (distance <= reach && isInLoadedChunks(x, z) && rand.nextInt(100) < NETHERRACK_CHANCES[distance]) {
                    burnGroundAt(x, z);
                }
            }
        }
    }

    private void burnGroundAt(int x, int z) {
        int y = getGround(x, z);
        if (place != Place.ON_GROUND && place != Place.SEA_FLOOR) {
            y = Math.min(y, minY);
        }
        if (Math.abs(y - minY) <= 3 && !world.isAirBlock(x, y, z) && canBecomeNetherrack(x, y, z)) {
            placeNetherrack(x, y, z);
            burntGround.add(new BlockPos(x, y, z));
        }
    }

    /** Lets netherrack hang down from the burnt ground and from the netherrack in the portal's bottom layer. */
    private void hangColumns() {
        Set<BlockPos> tops = new LinkedHashSet<>(burntGround);
        for (BlockPos pos : BlockPos.getAllInBox(minX, minY, minZ, maxX, minY, maxZ)) {
            if (world.getBlock(pos.getX(), minY, pos.getZ()) == Blocks.netherrack) {
                tops.add(pos.copy());
            }
        }
        for (BlockPos top : tops) {
            int length = 1;
            while (length < 9 && rand.nextBoolean()) {
                length++;
            }
            for (int y = top.getY() - 1; y >= top.getY() - length; y--) {
                if (canBecomeNetherrack(top.getX(), y, top.getZ())) {
                    placeNetherrack(top.getX(), y, top.getZ());
                }
            }
        }
    }

    private boolean canBecomeNetherrack(int x, int y, int z) {
        return y >= 1 && world.getBlock(x, y, z) != Blocks.obsidian && !isLava(x, y, z) && !isKept(x, y, z);
    }

    private void placeNetherrack(int x, int y, int z) {
        Block block = pickNetherrack();
        world.setBlock(x, y, z, block, 0, 2);
        if (block == ModBlocks.MAGMA.get()) {
            magmaBlocks.add(new BlockPos(x, y, z));
        }
    }

    // Extras

    private void growLeaves() {
        // Some of the burnt ground is in the portal's box too, but each block gets only one try
        Set<BlockPos> places = new LinkedHashSet<>(burntGround);
        for (BlockPos pos : BlockPos.getAllInBox(minX, minY, minZ, maxX, maxY, maxZ)) {
            places.add(pos.copy());
        }
        for (BlockPos pos : places) {
            int above = pos.getY() + 1;
            if (world.getBlock(pos.getX(), pos.getY(), pos.getZ()) == Blocks.netherrack
                && world.isAirBlock(pos.getX(), above, pos.getZ())
                && rand.nextBoolean()) {
                // Jungle leaves that never decay
                world.setBlock(pos.getX(), above, pos.getZ(), Blocks.leaves, 3 + 4, 2);
            }
        }
    }

    private void growVines() {
        for (BlockPos pos : BlockPos.getAllInBox(minX, minY, minZ, maxX, maxY, maxZ)) {
            Block block = world.getBlock(pos.getX(), pos.getY(), pos.getZ());
            if (block.isAir(world, pos.getX(), pos.getY(), pos.getZ()) || block == Blocks.vine) {
                continue;
            }
            ForgeDirection side = ForgeDirection.getOrientation(2 + rand.nextInt(4));
            int x = pos.getX() + side.offsetX;
            int z = pos.getZ() + side.offsetZ;
            if (isInLoadedChunks(x, z) && world.isAirBlock(x, pos.getY(), z)
                && block.isSideSolid(world, pos.getX(), pos.getY(), pos.getZ(), side)) {
                world.setBlock(x, pos.getY(), z, Blocks.vine, getVineMeta(side), 2);
            }
        }
    }

    /** The side is the one of the block the vine hangs on. */
    private static int getVineMeta(ForgeDirection side) {
        return switch (side) {
            case NORTH -> 1;
            case EAST -> 2;
            case SOUTH -> 4;
            default -> 8;
        };
    }

    /** Magma does this by itself, but not while a chunk is being populated. */
    private void startBubbleColumns() {
        for (BlockPos pos : magmaBlocks) {
            int x = pos.getX();
            int y = pos.getY();
            int z = pos.getZ();
            Block magma = world.getBlock(x, y, z);
            if (magma == ModBlocks.MAGMA.get()
                && BlockBubbleColumn
                    .isFullVanillaWater(world.getBlock(x, y + 1, z), world.getBlockMetadata(x, y + 1, z))
                && isInLoadedChunks(x - 1, z - 1)
                && isInLoadedChunks(x + 1, z + 1)) {
                int meta = EtFuturumWorldListener.bubbleColumnMap.get(magma);
                world.setBlock(x, y + 1, z, ModBlocks.BUBBLE_COLUMN.get(), meta, 2);
            }
        }
    }

    // What is in the world

    /** These four chunks exist while the game populates one. Touching others would make it generate them. */
    private boolean isInLoadedChunks(int x, int z) {
        int firstX = ((middleX - 8) >> 4) << 4;
        int firstZ = ((middleZ - 8) >> 4) << 4;
        return x >= firstX && x < firstX + 32 && z >= firstZ && z < firstZ + 32;
    }

    private boolean isLava(int x, int y, int z) {
        return world.getBlock(x, y, z)
            .getMaterial() == Material.lava;
    }

    /** Unbreakable blocks, spawners and everything with an inventory. A portal never replaces them. */
    private boolean isKept(int x, int y, int z) {
        Block block = world.getBlock(x, y, z);
        return block == Blocks.mob_spawner || block.getBlockHardness(world, x, y, z) < 0
            || world.getTileEntity(x, y, z) instanceof IInventory;
    }
}
