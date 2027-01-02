package ganymedes01.etfuturum.blocks;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.item.EntityMinecart;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.client.sound.ModSounds;
import ganymedes01.etfuturum.elytra.ElytraFlight;
import ganymedes01.etfuturum.entities.EntityNewBoat;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.lib.RenderIDs;
import ganymedes01.etfuturum.spectator.SpectatorMode;

public class BlockHoney extends BaseBlock {

    /** How far the solid part is away from the edge of the block, at the sides and at the top. */
    private static final double GAP = 0.0625;
    /** How far above the block it still slows and holds back jumps. */
    private static final double REACH = 0.5;

    @SideOnly(Side.CLIENT)
    private IIcon topIcon;
    @SideOnly(Side.CLIENT)
    private IIcon bottomIcon;

    public BlockHoney() {
        super(Material.clay);
        setHardness(0);
        setResistance(0);
        setNames("honey_block");
        setBlockSound(ModSounds.soundHoneyBlock);
    }

    /** Slows what has its feet in this block, {@link #slowAbove} does it for living things a bit further up. */
    @Override
    public void onEntityCollidedWithBlock(World world, int x, int y, int z, Entity entity) {
        double feet = entity.boundingBox.minY;
        // An entity can touch several honey blocks, only the one below its middle slows it.
        if (y == MathHelper.floor_double(feet) && x == MathHelper.floor_double(entity.posX)
            && z == MathHelper.floor_double(entity.posZ)) {
            slow(entity);
        }

        if (!entity.onGround && entity.motionY < -0.08 && feet < y + 1 - GAP) {
            AxisAlignedBB solidPart = getCollisionBoundingBoxFromPool(world, x, y, z);
            // Made a bit narrower, because rounding can put an entity slightly into the block it leans on.
            boolean besideIt = !entity.boundingBox.contract(0.01, 0, 0.01)
                .intersectsWith(solidPart);
            if (besideIt) slide(entity);
        }
    }

    /** For living things that hop on honey or stand on something thin on top of it, once per tick. */
    public static void slowAbove(EntityLivingBase entity) {
        double feet = entity.boundingBox.minY;
        boolean inBlockAbove = MathHelper.floor_double(feet) != MathHelper.floor_double(feet - REACH);
        if (inBlockAbove && isHoneyAt(entity, feet - REACH)) slow(entity);
    }

    /** Halves the jump, but not the part that comes from Jump Boost. */
    public static void holdBackJump(EntityLivingBase entity) {
        double feet = entity.boundingBox.minY;
        if (!isHoneyAt(entity, feet) && !isHoneyAt(entity, feet - REACH)) return;
        double boost = getJumpBoost(entity) * 0.1;
        entity.motionY = (entity.motionY - boost) / 2 + boost;
    }

    private static boolean isHoneyAt(Entity entity, double y) {
        int x = MathHelper.floor_double(entity.posX);
        int z = MathHelper.floor_double(entity.posZ);
        return entity.worldObj.getBlock(x, MathHelper.floor_double(y), z) instanceof BlockHoney;
    }

    private static int getJumpBoost(EntityLivingBase entity) {
        PotionEffect effect = entity.getActivePotionEffect(Potion.jump);
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }

    private static void slow(Entity entity) {
        if (entity instanceof EntityPlayer player
            && (player.capabilities.isFlying || ElytraFlight.isGliding(player) || SpectatorMode.isSpectator(player)))
            return;
        entity.motionX *= 0.4;
        entity.motionZ *= 0.4;
    }

    private void slide(Entity entity) {
        double speed = -0.05;
        if (entity.motionY < -0.13) {
            entity.motionX *= speed / entity.motionY;
            entity.motionZ *= speed / entity.motionY;
        }
        entity.motionY = speed;
        entity.fallDistance = 0;

        if (entity instanceof EntityLivingBase || entity instanceof EntityMinecart
            || entity instanceof EntityTNTPrimed
            || entity instanceof EntityBoat
            || entity instanceof EntityNewBoat) {
            Random rand = entity.worldObj.rand;
            if (rand.nextInt(5) == 0) playSlideSound(entity);
            if (rand.nextInt(5) == 0) spawnParticles(entity, 5);
        }
    }

    /** Shortens the fall so that vanilla does a fifth of its usual damage. */
    @Override
    public void onFallenUpon(World world, int x, int y, int z, Entity entity, float distance) {
        playSlideSound(entity);
        spawnParticles(entity, 10);

        int freeBlocks = 3;
        if (entity instanceof EntityLivingBase living) freeBlocks += getJumpBoost(living);
        int usualDamage = MathHelper.ceiling_float_int(distance - freeBlocks);
        if (usualDamage > 0) entity.fallDistance = freeBlocks + usualDamage / 5;
    }

    /** The server sends the sound to everyone nearby, on the client this does nothing. */
    private static void playSlideSound(Entity entity) {
        if (entity.worldObj.isRemote) return;
        entity.worldObj.playSoundAtEntity(entity, Reference.MCAssetVer + ":block.honey_block.slide", 1, 1);
    }

    /** The server sends the particles to everyone nearby, on the client this does nothing. */
    private void spawnParticles(Entity entity, int count) {
        if (!(entity.worldObj instanceof WorldServer world)) return;
        String name = "blockcrack_" + Block.getIdFromBlock(this) + "_0";
        world.func_147487_a(name, entity.posX, entity.boundingBox.minY, entity.posZ, count, 0, 0, 0, 0);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        return AxisAlignedBB.getBoundingBox(x + GAP, y, z + GAP, x + 1 - GAP, y + 1 - GAP, z + 1 - GAP);
    }

    @Override
    public boolean isSideSolid(IBlockAccess world, int x, int y, int z, ForgeDirection side) {
        return true;
    }

    @Override
    public boolean canCreatureSpawn(EnumCreatureType type, IBlockAccess world, int x, int y, int z) {
        return false;
    }

    @Override
    public MapColor getMapColor(int meta) {
        return MapColor.adobeColor;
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
        return RenderIDs.HONEY_BLOCK;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderBlockPass() {
        return 1;
    }

    /** The coordinates are those of the block next to this one. */
    @Override
    @SideOnly(Side.CLIENT)
    public boolean shouldSideBeRendered(IBlockAccess world, int x, int y, int z, int side) {
        return world.getBlock(x, y, z) != this && super.shouldSideBeRendered(world, x, y, z, side);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side == 0 ? bottomIcon : side == 1 ? topIcon : blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        blockIcon = register.registerIcon(getTextureName() + "_side");
        topIcon = register.registerIcon(getTextureName() + "_top");
        bottomIcon = register.registerIcon(getTextureName() + "_bottom");
    }
}
