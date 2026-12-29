package ganymedes01.etfuturum.blocks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.tileentities.TileEntityBanner;

public class BlockBanner extends BlockContainer {

    /** The banners removed in this tick, by dimension and position: some ask for the drops only after the removal. */
    private final Map<List<Integer>, ItemStack> removed = new HashMap<>();
    private long removedAt;

    public BlockBanner() {
        super(Material.wood);
        disableStats();
        setHardness(1.0F);
        setStepSound(soundTypeWood);
        setBlockName(Utils.getUnlocalisedName("banner"));
        setCreativeTab(EtFuturum.creativeTabBlocks);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityBanner();
    }

    private static TileEntityBanner getBanner(IBlockAccess world, int x, int y, int z) {
        return world.getTileEntity(x, y, z) instanceof TileEntityBanner banner ? banner : null;
    }

    /** The side is the one the banner is on: 1 for standing banners, 2 to 5 for those on a wall. */
    @Override
    public boolean canPlaceBlockOnSide(World world, int x, int y, int z, int side) {
        ForgeDirection facing = ForgeDirection.getOrientation(side);
        return facing != ForgeDirection.DOWN
            && world.getBlock(x - facing.offsetX, y - facing.offsetY, z - facing.offsetZ)
                .getMaterial()
                .isSolid();
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        TileEntityBanner banner = getBanner(world, x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        if (banner != null && !canPlaceBlockOnSide(world, x, y, z, banner.isStanding ? 1 : meta)) {
            dropBlockAsItem(world, x, y, z, meta, 0);
            world.setBlockToAir(x, y, z);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntityBanner banner = getBanner(world, x, y, z);
        if (banner != null) {
            if (removedAt != world.getTotalWorldTime()) removed.clear();
            removedAt = world.getTotalWorldTime();
            removed.put(getKey(world, x, y, z), banner.createStack());
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    private static List<Integer> getKey(World world, int x, int y, int z) {
        return Arrays.asList(world.provider.dimensionId, x, y, z);
    }

    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        ArrayList<ItemStack> drops = new ArrayList<>();
        ItemStack gone = removedAt == world.getTotalWorldTime() ? removed.get(getKey(world, x, y, z)) : null;
        if (gone != null && getBanner(world, x, y, z) == null) drops.add(gone.copy());
        else drops.add(getPickBlock(null, world, x, y, z));
        return drops;
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z) {
        TileEntityBanner banner = getBanner(world, x, y, z);
        return banner == null ? new ItemStack(this) : banner.createStack();
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        TileEntityBanner banner = getBanner(world, x, y, z);
        if (banner == null || banner.isStanding) {
            setBlockBounds(0.25F, 0, 0.25F, 0.75F, 1, 0.75F);
            return;
        }
        ForgeDirection facing = ForgeDirection.getOrientation(world.getBlockMetadata(x, y, z));
        setBlockBounds(
            facing.offsetX < 0 ? 0.875F : 0,
            0,
            facing.offsetZ < 0 ? 0.875F : 0,
            facing.offsetX > 0 ? 0.125F : 1,
            0.78125F,
            facing.offsetZ > 0 ? 0.125F : 1);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return null;
    }

    /** True means that mobs can walk through. */
    @Override
    public boolean getBlocksMovement(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    /** Only the tile entity gets drawn. */
    @Override
    public int getRenderType() {
        return -1;
    }

    /** For the particles. */
    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return Blocks.planks.getIcon(side, 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {}

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (int color = 0; color < 16; color++) list.add(new ItemStack(item, 1, color));
    }
}
