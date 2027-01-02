package ganymedes01.etfuturum.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockIce;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.core.utils.Utils;

/** The metadata is how far the ice has cracked. */
public class BlockFrostedIce extends BlockIce {

    private static final int STAGES = 4;
    /** A longer line would overflow the stack. */
    private static final int MAX_NESTED_MELTS = 64;

    private int nestedMelts;

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public BlockFrostedIce() {
        setHardness(0.5F);
        setLightOpacity(3);
        setStepSound(soundTypeGlass);
        setTickRandomly(false);
        setBlockName(Utils.getUnlocalisedName("frosted_ice"));
        setCreativeTab(null);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        scheduleCheck(world, x, y, z, 60, 120);
    }

    private void scheduleCheck(World world, int x, int y, int z, int minTicks, int maxTicks) {
        world.scheduleBlockUpdate(x, y, z, this, MathHelper.getRandomIntegerInRange(world.rand, minTicks, maxTicks));
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random rand) {
        int neededLight = 11 - world.getBlockMetadata(x, y, z) - getLightOpacity();
        boolean cracks = world.getBlockLightValue(x, y, z) > neededLight
            && (countFrostedNeighbours(world, x, y, z) < 4 || rand.nextInt(3) == 0);
        if (!cracks) {
            scheduleCheck(world, x, y, z, 20, 40);
            return;
        }

        crack(world, x, y, z);
        if (world.getBlock(x, y, z) == this) return;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            int sideX = x + side.offsetX;
            int sideY = y + side.offsetY;
            int sideZ = z + side.offsetZ;
            if (world.getBlock(sideX, sideY, sideZ) == this) crack(world, sideX, sideY, sideZ);
        }
    }

    private void crack(World world, int x, int y, int z) {
        int stage = world.getBlockMetadata(x, y, z) + 1;
        if (stage < STAGES) {
            world.setBlockMetadataWithNotify(x, y, z, stage, 2);
            scheduleCheck(world, x, y, z, 20, 40);
        } else {
            melt(world, x, y, z);
        }
    }

    private void melt(World world, int x, int y, int z) {
        nestedMelts++;
        try {
            world.setBlock(x, y, z, world.provider.isHellWorld ? Blocks.air : Blocks.flowing_water);
        } finally {
            nestedMelts--;
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block oldNeighbour) {
        if (oldNeighbour != this || nestedMelts >= MAX_NESTED_MELTS) return;
        if (countFrostedNeighbours(world, x, y, z) < 2) melt(world, x, y, z);
    }

    private int countFrostedNeighbours(World world, int x, int y, int z) {
        int count = 0;
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (world.getBlock(x + side.offsetX, y + side.offsetY, z + side.offsetZ) == this) count++;
        }
        return count;
    }

    /** There is no item for Silk Touch to drop. */
    @Override
    protected ItemStack createStackedBlock(int meta) {
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getItem(World world, int x, int y, int z) {
        return Item.getItemFromBlock(Blocks.ice);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return icons[meta % STAGES];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        icons = new IIcon[STAGES];
        for (int stage = 0; stage < STAGES; stage++) {
            icons[stage] = register.registerIcon("frosted_ice_" + stage);
        }
        blockIcon = icons[0];
    }
}
