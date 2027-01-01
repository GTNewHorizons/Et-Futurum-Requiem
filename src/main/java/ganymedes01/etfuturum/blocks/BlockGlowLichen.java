package ganymedes01.etfuturum.blocks;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.IShearable;
import net.minecraftforge.common.util.ForgeDirection;

import org.apache.commons.lang3.tuple.Pair;

import com.gtnewhorizon.gtnhlib.api.IBlockWithOutlineShape;
import com.gtnewhorizon.gtnhlib.api.OutlineShape;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.core.utils.helpers.BlockPos;
import ganymedes01.etfuturum.lib.RenderIDs;

public class BlockGlowLichen extends Block implements IShearable, IGrowable, IBlockWithOutlineShape {

    private static final int ALL_SIDES = 0b111111;
    private static final int LIGHT_LEVEL = 7;
    private static final double THICKNESS = 0.0625D;
    private static final AxisAlignedBB[] SIDE_BOXES = { AxisAlignedBB.getBoundingBox(0, 0, 0, 1, THICKNESS, 1),
        AxisAlignedBB.getBoundingBox(0, 1 - THICKNESS, 0, 1, 1, 1),
        AxisAlignedBB.getBoundingBox(0, 0, 0, 1, 1, THICKNESS),
        AxisAlignedBB.getBoundingBox(0, 0, 1 - THICKNESS, 1, 1, 1),
        AxisAlignedBB.getBoundingBox(0, 0, 0, THICKNESS, 1, 1),
        AxisAlignedBB.getBoundingBox(1 - THICKNESS, 0, 0, 1, 1, 1) };
    private static final OutlineShape[] SHAPES = createShapes();

    public BlockGlowLichen() {
        super(Material.vine);
        this.lightValue = LIGHT_LEVEL;
        this.setStepSound(soundTypeGrass)
            .setHardness(0.2F)
            .setCreativeTab(EtFuturum.creativeTabBlocks)
            .setBlockTextureName("glow_lichen")
            .setBlockName(Utils.getUnlocalisedName("glow_lichen"));
    }

    private static OutlineShape[] createShapes() {
        OutlineShape[] shapes = new OutlineShape[ALL_SIDES + 1];
        for (int sides = 0; sides <= ALL_SIDES; sides++) {
            List<AxisAlignedBB> boxes = new ArrayList<>();
            for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                if (hasSide(sides, side)) boxes.add(SIDE_BOXES[side.ordinal()]);
            }
            shapes[sides] = OutlineShape.of(boxes);
        }
        return shapes;
    }

    public static boolean hasSide(int sides, ForgeDirection side) {
        return (sides & side.flag) != 0;
    }

    @Override
    public OutlineShape getOutlineShape(World world, int x, int y, int z) {
        return SHAPES[world.getBlockMetadata(x, y, z) & ALL_SIDES];
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return RenderIDs.GLOW_LICHEN;
    }

    @Override
    public String getItemIconName() {
        return "glow_lichen";
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, int x, int y, int z, int side) {
        return isSupported(
            world,
            x,
            y,
            z,
            ForgeDirection.getOrientation(side)
                .getOpposite());
    }

    @Override
    public int onBlockPlaced(World world, int x, int y, int z, int side, float hitX, float hitY, float hitZ,
        int metadata) {
        return ForgeDirection.getOrientation(side)
            .getOpposite().flag;
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (world.isRemote) return;
        int sides = world.getBlockMetadata(x, y, z);
        int supportedSides = 0;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (hasSide(sides, side) && isSupported(world, x, y, z, side)) supportedSides |= side.flag;
        }
        if (supportedSides == 0) {
            world.setBlockToAir(x, y, z);
        } else if (supportedSides != sides) {
            world.setBlockMetadataWithNotify(x, y, z, supportedSides, 2);
        }
    }

    private static boolean isSupported(World world, int x, int y, int z, ForgeDirection side) {
        return world.isSideSolid(x + side.offsetX, y + side.offsetY, z + side.offsetZ, side.getOpposite());
    }

    @Override
    public float getPlayerRelativeBlockHardness(EntityPlayer player, World world, int x, int y, int z) {
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() instanceof ItemShears) {
            return 0.1F / this.getBlockHardness(world, x, y, z);
        }
        return super.getPlayerRelativeBlockHardness(player, world, x, y, z);
    }

    @Override
    public String getHarvestTool(int metadata) {
        return "shears";
    }

    @Override
    public Item getItemDropped(int metadata, Random random, int fortune) {
        return null;
    }

    @Override
    public boolean isShearable(ItemStack item, IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public ArrayList<ItemStack> onSheared(ItemStack item, IBlockAccess world, int x, int y, int z, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<>();
        drops.add(new ItemStack(this));
        return drops;
    }

    /** MCP name: {@code canFertilize} */
    @Override
    public boolean func_149851_a(World world, int x, int y, int z, boolean isRemote) {
        return !findSpreadSpots(world, new BlockPos(x, y, z)).isEmpty();
    }

    /** MCP name: {@code shouldFertilize} */
    @Override
    public boolean func_149852_a(World world, Random rand, int x, int y, int z) {
        return true;
    }

    /** MCP name: {@code fertilize} */
    @Override
    public void func_149853_b(World world, Random rand, int x, int y, int z) {
        List<Pair<BlockPos, ForgeDirection>> spots = findSpreadSpots(world, new BlockPos(x, y, z));
        if (spots.isEmpty()) return;
        Pair<BlockPos, ForgeDirection> spot = spots.get(rand.nextInt(spots.size()));
        BlockPos pos = spot.getLeft();
        int sides = isLichen(world, pos) ? world.getBlockMetadata(pos.getX(), pos.getY(), pos.getZ()) : 0;
        world.setBlock(pos.getX(), pos.getY(), pos.getZ(), this, sides | spot.getRight().flag, 3);
    }

    /** Each covered side can spread within its own block, along its surface, or around an outer corner. */
    private List<Pair<BlockPos, ForgeDirection>> findSpreadSpots(World world, BlockPos pos) {
        List<Pair<BlockPos, ForgeDirection>> spots = new ArrayList<>();
        int sides = world.getBlockMetadata(pos.getX(), pos.getY(), pos.getZ());
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (!hasSide(sides, side)) {
                boolean hasAdjacentSide = (sides & ~side.getOpposite().flag) != 0;
                if (hasAdjacentSide) addIfFree(spots, world, pos, side);
                continue;
            }
            for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
                if (direction == side || direction == side.getOpposite()) continue;
                BlockPos next = pos.offset(direction);
                if (!isAir(world, next) && !isLichen(world, next)) continue;
                if (isSupported(world, next.getX(), next.getY(), next.getZ(), side)) {
                    addIfFree(spots, world, next, side);
                } else {
                    addIfFree(spots, world, next.offset(side), direction.getOpposite());
                }
            }
        }
        return spots;
    }

    private void addIfFree(List<Pair<BlockPos, ForgeDirection>> spots, World world, BlockPos pos, ForgeDirection side) {
        boolean isFree = isAir(world, pos)
            || isLichen(world, pos) && !hasSide(world.getBlockMetadata(pos.getX(), pos.getY(), pos.getZ()), side);
        if (isFree && isSupported(world, pos.getX(), pos.getY(), pos.getZ(), side)) spots.add(Pair.of(pos, side));
    }

    private static boolean isAir(World world, BlockPos pos) {
        return world.isAirBlock(pos.getX(), pos.getY(), pos.getZ());
    }

    private boolean isLichen(World world, BlockPos pos) {
        return world.getBlock(pos.getX(), pos.getY(), pos.getZ()) == this;
    }
}
