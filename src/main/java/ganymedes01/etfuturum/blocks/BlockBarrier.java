package ganymedes01.etfuturum.blocks;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Random;

import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.blockpos.BlockPos;

import cpw.mods.fml.client.FMLClientHandler;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.client.particle.CustomParticles;
import ganymedes01.etfuturum.client.particle.InnerBlockParticleFX;

public class BlockBarrier extends BaseBlock implements IFloatingParticleBlock {

    /**
     * Caches barrier particles spawned, so we don't just spam barrier particles. Weak, or they would keep an old world.
     */
    protected static final Map<BlockPos, WeakReference<EntityFX>> INVISIBLE_BLOCK_FX_MAP = new HashMap<>();

    public BlockBarrier() {
        super(Material.rock);
        setBlockUnbreakable();
        setResistance(2000000F);
        setLightOpacity(0);
        setNames("barrier");
        useNeighborBrightness = true;
        canBlockGrass = false;
    }

    @Override
    public Item getItemDropped(int meta, Random random, int fortune) {
        return null;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random rand) {
        EntityPlayer player = Minecraft.getMinecraft().thePlayer;
        ItemStack heldItem = FMLClientHandler.instance()
            .getClient().thePlayer.getHeldItem();

        if (player.capabilities.isCreativeMode && heldItem != null
            && heldItem.getItem() == Item.getItemFromBlock(this)) {
            BlockPos pos = new BlockPos(x, y, z);
            WeakReference<EntityFX> shown = INVISIBLE_BLOCK_FX_MAP.get(pos);
            if (shown == null || isGone(shown, world)) {
                forgetGoneParticles(world);
                INVISIBLE_BLOCK_FX_MAP.put(
                    pos,
                    new WeakReference<>(CustomParticles.spawnInvisibleBlockParticle(world, x + .5F, y + .5F, z + .5F)));
            }
        }
    }

    @SideOnly(Side.CLIENT)
    private static boolean isGone(WeakReference<EntityFX> shown, World world) {
        return !(shown.get() instanceof InnerBlockParticleFX particle) || particle.isGone(world);
    }

    @SideOnly(Side.CLIENT)
    private static void forgetGoneParticles(World world) {
        // No lambda here, it would not be stripped from the server
        Iterator<WeakReference<EntityFX>> particles = INVISIBLE_BLOCK_FX_MAP.values()
            .iterator();
        while (particles.hasNext()) {
            if (isGone(particles.next(), world)) particles.remove();
        }
    }

    @Override
    public int getMobilityFlag() {
        return 2;
    }

    @Override
    public int getRenderType() {
        return -1;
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
    public boolean isNormalCube() {
        return true;
    }

    @Override
    public boolean isBlockSolid(IBlockAccess worldIn, int x, int y, int z, int side) {
        return true;
    }

    @Override
    public boolean isNormalCube(IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public boolean isSideSolid(IBlockAccess world, int x, int y, int z, ForgeDirection side) {
        return true;
    }

    @Override
    public boolean canEntityDestroy(IBlockAccess world, int x, int y, int z, Entity entity) {
        return false;
    }

    @Override
    public IIcon getParticleName(int meta) {
        return blockIcon;
    }
}
