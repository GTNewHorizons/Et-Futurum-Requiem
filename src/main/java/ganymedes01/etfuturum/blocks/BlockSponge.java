package ganymedes01.etfuturum.blocks;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.client.sound.ModSounds;
import ganymedes01.etfuturum.configuration.configs.ConfigSounds;
import ganymedes01.etfuturum.configuration.configs.ConfigWorld;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.lib.Reference;

public class BlockSponge extends BaseSubtypesBlock {

    private static final int MAX_STEPS = 6;
    private static final int MAX_WATER = 64;

    public BlockSponge() {
        super(Material.sponge, "sponge", "wet_sponge");
        setHardness(0.6F);
        setBlockSound(ModSounds.soundSponge);
        setBlockTextureName("sponge");
        setBlockName(Utils.getUnlocalisedName("sponge"));
        setCreativeTab(EtFuturum.creativeTabBlocks);
    }

    @Override
    public String getNameFor(ItemStack stack) {
        return stack.getItemDamage() == 1 ? getTypes()[1] : Blocks.sponge.getUnlocalizedName();
    }

    @Override
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        list.add(new ItemStack(item, 1, 1));
    }

    @Override
    public Item getItem(World world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        return Item.getItemFromBlock(
            ConfigWorld.tileReplacementMode == -1 || meta == 1 ? ModBlocks.SPONGE.get() : Blocks.sponge);
    }

    @Override
    public Item getItemDropped(int meta, Random rand, int fortune) {
        return Item.getItemFromBlock(
            ConfigWorld.tileReplacementMode == -1 || meta == 1 ? ModBlocks.SPONGE.get() : Blocks.sponge);
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        if (world.getBlockMetadata(x, y, z) == 0) {
            soakUpWater(world, x, y, z);
        } else if (world.provider.isHellWorld && world instanceof WorldServer server) {
            dryUp(server, x, y, z);
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        if (world.getBlockMetadata(x, y, z) == 0) {
            soakUpWater(world, x, y, z);
        }
    }

    private static void soakUpWater(World world, int x, int y, int z) {
        if (world.isRemote) return;
        Set<BlockPos> water = findWater(world, new BlockPos(x, y, z));
        if (water.isEmpty()) return;

        // Wet first, because taking the water next to it updates the sponge again
        world.setBlockMetadataWithNotify(x, y, z, 1, 2);
        for (BlockPos pos : water) {
            world.setBlockToAir(pos.x, pos.y, pos.z);
        }
        if (ConfigSounds.newBlockSounds) {
            world.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, Reference.MCAssetVer + ":block.sponge.absorb", 1, 1);
        }
    }

    /** Goes one step further through the water each time, so the nearest blocks come first. */
    private static Set<BlockPos> findWater(World world, BlockPos sponge) {
        Set<BlockPos> water = new LinkedHashSet<>();
        List<BlockPos> reached = Collections.singletonList(sponge);
        for (int step = 0; step < MAX_STEPS; step++) {
            List<BlockPos> next = new ArrayList<>();
            for (BlockPos pos : reached) {
                for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
                    BlockPos neighbor = pos.offset(side);
                    if (water.size() < MAX_WATER && isWater(world, neighbor) && water.add(neighbor)) {
                        next.add(neighbor);
                    }
                }
            }
            reached = next;
        }
        return water;
    }

    private static boolean isWater(World world, BlockPos pos) {
        // The blocks around it are updated when it is taken, so their chunks have to be loaded too
        return world.doChunksNearChunkExist(pos.x, pos.y, pos.z, 1) && world.getBlock(pos.x, pos.y, pos.z)
            .getMaterial() == Material.water;
    }

    private static void dryUp(WorldServer world, int x, int y, int z) {
        world.setBlockMetadataWithNotify(x, y, z, 0, 2);
        world.playSoundEffect(
            x + 0.5,
            y + 0.5,
            z + 0.5,
            Reference.MCAssetVer + ":block.wet_sponge.dries",
            1,
            0.7F + world.rand.nextFloat() * 0.14F);
        // Name, middle, count, spread, speed
        world.func_147487_a("cloud", x + 0.5, y + 1.2, z + 0.5, 8, 0.25, 0, 0.25, 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random rand) {
        if (world.getBlockMetadata(x, y, z) != 1) return;
        ForgeDirection side = ForgeDirection.getOrientation(rand.nextInt(6));
        if (side == ForgeDirection.UP
            || world.isSideSolid(x + side.offsetX, y + side.offsetY, z + side.offsetZ, side.getOpposite())) return;

        double dripX = side.offsetX == 0 ? rand.nextDouble() : 0.5 + side.offsetX * 0.55;
        double dripY = side == ForgeDirection.DOWN ? -0.05 : rand.nextDouble() * 0.8;
        double dripZ = side.offsetZ == 0 ? rand.nextDouble() : 0.5 + side.offsetZ * 0.55;
        world.spawnParticle("dripWater", x + dripX, y + dripY, z + dripZ, 0, 0, 0);
    }
}
