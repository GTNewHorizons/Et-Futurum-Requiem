package ganymedes01.etfuturum.blocks;

import java.util.Random;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemSword;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.util.ForgeDirection;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.client.sound.ModSounds;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.lib.RenderIDs;

public class BlockBamboo extends BaseBlock implements IPlantable, IGrowable {

    private static final int MAX_HEIGHT = 16;

    public IIcon[] leaves;

    public BlockBamboo() {
        super(Material.wood);
        setBlockTextureName("bamboo_stalk");
        setHarvestLevel("axe", 0);
        setBlockSound(ModSounds.soundBamboo);
        setHardness(1);
        setResistance(1);
        setTickRandomly(true);
        setLightOpacity(0);
    }

    @Override
    public float getPlayerRelativeBlockHardness(EntityPlayer player, World worldIn, int x, int y, int z) {
        if (player.getCurrentEquippedItem() != null) {
            Set<String> classes = player.getCurrentEquippedItem()
                .getItem()
                .getToolClasses(player.getCurrentEquippedItem());
            if (player.getCurrentEquippedItem()
                .getItem() instanceof ItemSword || classes.contains("sword")) {
                return Float.POSITIVE_INFINITY; // Insta-break regardless of mining fatigue
            }
        }
        return super.getPlayerRelativeBlockHardness(player, worldIn, x, y, z);
    }

    @Override
    public boolean canPlaceBlockAt(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y - 1, z);
        return ModBlocks.BAMBOO_SAPLING.get()
            .canPlaceBlockAt(world, x, y, z) || block == ModBlocks.BAMBOO_SAPLING.get() || block == this;
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, int x, int y, int z, int side) {
        Block block = world.getBlock(x, y - 1, z);
        return ModBlocks.BAMBOO_SAPLING.get()
            .canPlaceBlockOnSide(world, x, y, z, side) || block == ModBlocks.BAMBOO_SAPLING.get() || block == this;
    }

    @Override
    public boolean canBlockStay(World world, int x, int y, int z) {
        Block block = world.getBlock(x, y - 1, z);
        return ModBlocks.BAMBOO_SAPLING.get()
            .canBlockStay(world, x, y, z) || block == ModBlocks.BAMBOO_SAPLING.get() || block == this;
    }

    @Override
    public int getMobilityFlag() {
        return 1;
    }

    /**
     * Ticks the block if it's been scheduled
     */
    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) {
        if (!canBlockStay(world, x, y, z)) {
            // Breaks it with sound, particles and drops
            world.func_147480_a(x, y, z, true);
        } else if (rand.nextInt(3) == 0 && canGrow(world, x, y, z) && world.getFullBlockLightValue(x, y + 1, z) >= 9) {
            grow(world, x, y, z, rand);
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        int meta = world.getBlockMetadata(x, y, z);
        if (!canBlockStay(world, x, y, z)) {
            world.scheduleBlockUpdate(x, y, z, this, 1);
        } else if (getStalkSize(meta) == 0 && world.getBlock(x, y + 1, z) == this
            && getStalkSize(world.getBlockMetadata(x, y + 1, z)) == 1) {
                world.setBlockMetadataWithNotify(x, y, z, setStalkSize(meta, true), 3);
            }
    }

    private int findTop(World world, int x, int y, int z) {
        while (world.getBlock(x, y + 1, z) == this) {
            y++;
        }
        return y;
    }

    private int countBlocks(World world, int x, int top, int z) {
        int height = 1;
        while (world.getBlock(x, top - height, z) == this) {
            height++;
        }
        return height;
    }

    private boolean canGrow(World world, int x, int top, int z) {
        return getStage(world.getBlockMetadata(x, top, z)) == 0 && top + 1 < world.getHeight()
            && world.isAirBlock(x, top + 1, z)
            && countBlocks(world, x, top, z) < MAX_HEIGHT;
    }

    /** Adds a block on top, then gives the whole stalk its thickness and leaves. */
    private void grow(World world, int x, int top, int z, Random rand) {
        int height = countBlocks(world, x, top, z) + 1;
        // A thick stalk that was cut short stays thick
        boolean thick = height >= 4 || getStalkSize(world.getBlockMetadata(x, top, z)) == 1;
        boolean finished = height == MAX_HEIGHT || height >= 12 && rand.nextInt(4) == 0;
        world.setBlock(x, top + 1, z, this, setStage(0, finished), 3);

        for (int fromTop = 0; fromTop < height; fromTop++) {
            int y = top + 1 - fromTop;
            int meta = setStalkSize(world.getBlockMetadata(x, y, z), thick);
            world.setBlockMetadataWithNotify(x, y, z, setLeavesSize(meta, getLeaves(fromTop, height)), 2);
        }
    }

    /** The upper 3 blocks have leaves, but never the lowest block. Large ones come at the top from 4 blocks on. */
    private static int getLeaves(int fromTop, int height) {
        if (fromTop < 2 && fromTop < height - 3) return 2;
        return fromTop < 3 && fromTop < height - 1 ? 1 : 0;
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float subX, float subY, float subZ, int meta) {
        if (world.getBlock(x, y - 1, z) == this) {
            int metaLower = world.getBlockMetadata(x, y - 1, z);
            int bambooMeta = 0;
            bambooMeta = setStalkSize(bambooMeta, getStalkSize(metaLower) == 1);
            bambooMeta = setStage(bambooMeta, getStage(metaLower) == 1);
            return bambooMeta;
        }
        return super.onBlockPlaced(world, x, y, z, side, subX, subY, subZ, meta);
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return ModItems.BAMBOO.get();
    }

    @Override
    public Item getItem(World worldIn, int x, int y, int z) {
        return ModItems.BAMBOO.get();
    }

    @Override
    public void registerBlockIcons(IIconRegister reg) {
        super.registerBlockIcons(reg);
        leaves = new IIcon[] { reg.registerIcon("bamboo_singleleaf"), reg.registerIcon("bamboo_small_leaves"),
            reg.registerIcon("bamboo_large_leaves") };
    }

    @Override
    public int getRenderType() {
        return RenderIDs.BAMBOO;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return side > 1
            || (!(world.getBlock(x, y, z) instanceof BlockBamboo) && super.shouldSideBeRendered(world, x, y, z, side));
    }

    public static int getLeavesSize(int meta) {
        return (meta & (0x4 | 0x2)) >> 1;
    }

    public static int setLeavesSize(int meta, int size) {
        meta &= ~(0x4 | 0x2);
        return meta | (size == 0 ? 0b0000 : size == 1 ? 0b0010 : 0b0100);
    }

    public static int getStage(int meta) {
        return meta >> 3;
    }

    public static int setStage(int meta, boolean complete) {
        return complete ? meta | 0x8 : meta & ~0x8;
    }

    public static int getStalkSize(int meta) {
        return meta & 1;
    }

    public static int setStalkSize(int meta, boolean large) {
        return large ? meta | 0x1 : meta & ~0x1;
    }

    private static final Vec3 OFFSET_VEC = Vec3.createVectorHelper(0.5D, 0D, 0.5D);

    public static Vec3 getOffset(int x, int z) {
        OFFSET_VEC.xCoord = 0.1875D
            + ((double) (Math.abs(Utils.cantor(x * 2654435761L, z * -2654435761L)) % 41) * 0.015625D);
        OFFSET_VEC.zCoord = 0.1875D
            + ((double) (Math.abs(Utils.cantor(z * 2654435761L, x * -2654435761L)) % 41) * 0.015625D);
        // 0.8125
        return OFFSET_VEC;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        Vec3 offsetBox = getOffset(x, z);
        int meta = world.getBlockMetadata(x, y, z);
        double size = 0.1875D;
        if (getLeavesSize(meta) == 2) {
            size += 0.125D;
        }
        setBlockBounds(
            (float) (offsetBox.xCoord - size),
            0,
            (float) (offsetBox.zCoord - size),
            (float) (offsetBox.xCoord + size),
            1,
            (float) (offsetBox.zCoord + size));
    }

    @Override
    public AxisAlignedBB getSelectedBoundingBoxFromPool(World world, int x, int y, int z) {
        Vec3 offsetBox = getOffset(x, z);
        int meta = world.getBlockMetadata(x, y, z);
        double size = 0.1875D;
        if (getLeavesSize(meta) == 2) {
            size += 0.125D;
        }
        return AxisAlignedBB.getBoundingBox(
            x + offsetBox.xCoord - size,
            y,
            z + offsetBox.zCoord - size,
            x + offsetBox.xCoord + size,
            y + 1,
            z + offsetBox.zCoord + size);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        Vec3 offsetBox = getOffset(x, z);
        double size = 0.09375D;
        return AxisAlignedBB.getBoundingBox(
            x + offsetBox.xCoord - size,
            y,
            z + offsetBox.zCoord - size,
            x + offsetBox.xCoord + size,
            y + 1,
            z + offsetBox.zCoord + size);
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean isFlammable(IBlockAccess world, int x, int y, int z, ForgeDirection face) {
        return true;
    }

    @Override
    public int getFlammability(IBlockAccess world, int x, int y, int z, ForgeDirection face) {
        return 60;
    }

    @Override
    public int getFireSpreadSpeed(IBlockAccess world, int x, int y, int z, ForgeDirection face) {
        return 30;
    }

    @Override
    public EnumPlantType getPlantType(IBlockAccess world, int x, int y, int z) {
        return EnumPlantType.Plains;
    }

    @Override
    public Block getPlant(IBlockAccess world, int x, int y, int z) {
        return world.getBlock(x, y, z);
    }

    @Override
    public int getPlantMetadata(IBlockAccess world, int x, int y, int z) {
        return 0;
    }

    /**
     * MCP name: {@code canFertilize}
     */
    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean unused) {
        return canGrow(world, x, findTop(world, x, y, z), z);
    }

    /**
     * MCP name: {@code shouldFertilize}
     */
    @Override
    public boolean func_149852_a(World world, Random rand, int x, int y, int z) {
        return true;
    }

    /**
     * MCP name: {@code fertilize}
     */
    @Override
    public void func_149853_b(World world, Random rand, int x, int y, int z) {
        int blocks = 1 + rand.nextInt(2);
        for (int top = findTop(world, x, y, z); blocks > 0 && canGrow(world, x, top, z); top++) {
            grow(world, x, top, z, rand);
            blocks--;
        }
    }

}
