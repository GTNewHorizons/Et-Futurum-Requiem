package ganymedes01.etfuturum.blocks.ores;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.core.utils.Utils;

public class BlockDeepslateRedstoneOre extends BlockDeepslateOre {

    public final boolean isLit;

    public BlockDeepslateRedstoneOre(boolean lit) {
        super(lit ? Blocks.lit_redstone_ore : Blocks.redstone_ore);
        isLit = lit;
        if (lit) {
            setCreativeTab(null);
            setBlockName(Utils.getUnlocalisedName("deepslate_lit_redstone_ore"));
            setTickRandomly(true);
        }
    }

    @Override
    public void onBlockClicked(World world, int x, int y, int z, EntityPlayer player) {
        lightUp(world, x, y, z).onBlockClicked(world, x, y, z, player);
    }

    @Override
    public void onEntityWalking(World world, int x, int y, int z, Entity entity) {
        lightUp(world, x, y, z).onEntityWalking(world, x, y, z, entity);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float subX,
        float subY, float subZ) {
        return lightUp(world, x, y, z).onBlockActivated(world, x, y, z, player, side, subX, subY, subZ);
    }

    /** Returns the lit vanilla ore, which only makes particles when it is touched. */
    private Block lightUp(World world, int x, int y, int z) {
        if (!isLit) {
            world.setBlock(x, y, z, ModBlocks.DEEPSLATE_LIT_REDSTONE_ORE.get());
        }
        return Blocks.lit_redstone_ore;
    }

    @Override
    public void updateTick(World world, int x, int y, int z, Random random) {
        if (isLit) {
            world.setBlock(x, y, z, ModBlocks.DEEPSLATE_REDSTONE_ORE.get());
        }
    }

    @Override
    protected ItemStack createStackedBlock(int meta) {
        return ModBlocks.DEEPSLATE_REDSTONE_ORE.newItemStack();
    }

    @Override
    public Item getItem(World world, int x, int y, int z) {
        return ModBlocks.DEEPSLATE_REDSTONE_ORE.getItem();
    }
}
