package ganymedes01.etfuturum.blocks;

import java.util.ArrayList;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemShears;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.Explosion;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.ForgeEventFactory;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.client.particle.CustomParticles;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.tileentities.TileEntityBeeHive;

/** Meta 2-5 is the side of the front. 6 more if the hive is full of honey. */
public class BlockBeeHive extends BaseBlock implements ITileEntityProvider {

    private static final int FULL = 6;
    private static final int HONEY_COLOR = 0xFFE79E16;

    private boolean isNest;
    private boolean burns;
    @SideOnly(Side.CLIENT)
    private IIcon top, bottom, front, frontHoney;

    public BlockBeeHive() {
        super(Material.wood);
        setStepSound(soundTypeWood);
        setToolClass("axe", 0);
    }

    /** @param type beehive or bee_nest */
    public BlockBeeHive setHiveType(String type, boolean burns) {
        isNest = type.equals("bee_nest");
        this.burns = burns;
        setHardness(isNest ? 0.3F : 0.6F);
        setNames(type);
        return this;
    }

    public static ForgeDirection getFront(int meta) {
        int side = meta % FULL;
        return side < 2 ? ForgeDirection.SOUTH : ForgeDirection.getOrientation(side);
    }

    public static void showHoney(World world, int x, int y, int z, boolean full) {
        int side = getFront(world.getBlockMetadata(x, y, z)).ordinal();
        world.setBlockMetadataWithNotify(x, y, z, full ? side + FULL : side, 3);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityBeeHive();
    }

    private static TileEntityBeeHive getHive(IBlockAccess world, int x, int y, int z) {
        return world.getTileEntity(x, y, z) instanceof TileEntityBeeHive hive ? hive : null;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int[] sides = { 2, 5, 3, 4 };
        int turn = MathHelper.floor_double(placer.rotationYaw * 4 / 360 + 0.5D) & 3;
        world.setBlockMetadataWithNotify(x, y, z, sides[turn], 2);
        TileEntityBeeHive hive = getHive(world, x, y, z);
        if (!world.isRemote && hive != null && stack.hasTagCompound()) {
            hive.readContents(
                stack.getTagCompound()
                    .getCompoundTag("BlockEntityTag"));
            hive.setHoneyLevel(hive.getHoneyLevel()); // shows it
        }
    }

    // Taking honey

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        ItemStack held = player.getCurrentEquippedItem();
        if (held == null) {
            return false;
        }
        boolean shears = held.getItem() instanceof ItemShears && ModItems.HONEYCOMB.isEnabled();
        boolean bottle = held.getItem() == Items.glass_bottle && ModItems.HONEY_BOTTLE.isEnabled();
        if (!shears && !bottle) {
            return false;
        }
        if (world.isRemote) {
            return world.getBlockMetadata(x, y, z) >= FULL;
        }
        TileEntityBeeHive hive = getHive(world, x, y, z);
        if (hive == null || hive.getHoneyLevel() < TileEntityBeeHive.MAX_HONEY) {
            return false;
        }
        if (shears) {
            held.damageItem(1, player);
            dropBlockAsItem(world, x, y, z, ModItems.HONEYCOMB.newItemStack(3));
            playSound(world, x, y, z, "block.beehive.shear");
        } else {
            fillBottle(player, held);
            playSound(world, x, y, z, "item.bottle.fill");
        }
        if (!hive.isSmoked()) {
            hive.letAllOut(player);
        }
        hive.setHoneyLevel(0);
        return true;
    }

    private static void fillBottle(EntityPlayer player, ItemStack bottles) {
        ItemStack honey = ModItems.HONEY_BOTTLE.newItemStack();
        if (!player.capabilities.isCreativeMode && --bottles.stackSize <= 0) {
            player.setCurrentItemOrArmor(0, honey);
        } else if (!player.inventory.addItemStackToInventory(honey)) {
            player.dropPlayerItemWithRandomChoice(honey, false);
        }
    }

    private static void playSound(World world, int x, int y, int z, String name) {
        world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, Reference.MCAssetVer + ":" + name, 1, 1);
    }

    // Breaking. Whoever is still in the hive when the block goes away comes out in breakBlock.

    /** Without the item the bees have to come out. */
    private static boolean canDropItem(World world) {
        return world.getGameRules()
            .getGameRuleBooleanValue("doTileDrops");
    }

    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z, boolean willHarvest) {
        if (willHarvest) {
            return true; // harvestBlock still needs the hive and removes it
        }
        TileEntityBeeHive hive = getHive(world, x, y, z);
        if (!world.isRemote && hive != null) {
            if (!player.capabilities.isCreativeMode) {
                hive.letAllOut(player);
            } else if (canDropItem(world) && !(hive.hasNoBees() && hive.getHoneyLevel() == 0)) {
                dropBlockAsItem(world, x, y, z, hive.takeAsItem());
            }
        }
        return super.removedByPlayer(world, player, x, y, z, false);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, int x, int y, int z, int meta) {
        TileEntityBeeHive hive = getHive(world, x, y, z);
        if (hive != null && EnchantmentHelper.getSilkTouchModifier(player) && canDropItem(world)) {
            player.addStat(StatList.mineBlockStatArray[getIdFromBlock(this)], 1);
            player.addExhaustion(0.025F);
            ArrayList<ItemStack> drops = new ArrayList<>();
            drops.add(hive.takeAsItem());
            ForgeEventFactory.fireBlockHarvesting(drops, world, this, x, y, z, meta, 0, 1, true, player);
            for (ItemStack drop : drops) {
                dropBlockAsItem(world, x, y, z, drop);
            }
        } else {
            super.harvestBlock(world, player, x, y, z, meta);
            if (hive != null) {
                hive.letAllOut(player);
            }
        }
        if (hive != null) {
            world.setBlockToAir(x, y, z);
        }
    }

    @Override
    public void onBlockExploded(World world, int x, int y, int z, Explosion explosion) {
        super.onBlockExploded(world, x, y, z, explosion);
        if (!world.isRemote) {
            TileEntityBeeHive.angerBeesAround(world, x, y, z);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntityBeeHive hive = getHive(world, x, y, z);
        // Forge puts back the old block when a mod doesn't allow placing the hive. The bees are still in the item then.
        if (!world.isRemote && hive != null && !world.restoringBlockSnapshots) {
            hive.letAllOut();
        }
        world.func_147453_f(x, y, z, block); // comparators
        super.breakBlock(world, x, y, z, block, meta);
    }

    /** Explosions don't destroy the item. */
    @Override
    public void dropBlockAsItemWithChance(World world, int x, int y, int z, int meta, float chance, int fortune) {
        super.dropBlockAsItemWithChance(world, x, y, z, meta, 1, fortune);
    }

    @Override
    public int quantityDropped(Random random) {
        return isNest ? 0 : 1;
    }

    // Comparator and fire

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World world, int x, int y, int z, int side) {
        TileEntityBeeHive hive = getHive(world, x, y, z);
        return hive == null ? 0 : hive.getHoneyLevel();
    }

    @Override
    public int getFlammability(IBlockAccess world, int x, int y, int z, ForgeDirection face) {
        return !burns ? 0 : isNest ? 30 : 5;
    }

    @Override
    public int getFireSpreadSpeed(IBlockAccess world, int x, int y, int z, ForgeDirection face) {
        return burns ? 20 : 0;
    }

    // Look

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World world, int x, int y, int z, Random random) {
        if (world.getBlockMetadata(x, y, z) >= FULL && random.nextFloat() < 0.7F
            && world.getBlock(x, y - 1, z)
                .getCollisionBoundingBoxFromPool(world, x, y - 1, z) == null) {
            CustomParticles.spawnDrippingParticleWithSound(
                world,
                x + random.nextFloat(),
                y - 0.05D,
                z + random.nextFloat(),
                Reference.MCAssetVer + ":block.beehive.drip",
                HONEY_COLOR);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (side == getFront(meta).ordinal()) {
            return meta >= FULL ? frontHoney : front;
        }
        return side == 0 ? bottom : side == 1 ? top : blockIcon;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        String name = getTextureName();
        blockIcon = register.registerIcon(name + "_side");
        front = register.registerIcon(name + "_front");
        frontHoney = register.registerIcon(name + "_front_honey");
        top = register.registerIcon(name + (isNest ? "_top" : "_end"));
        bottom = register.registerIcon(name + (isNest ? "_bottom" : "_end"));
    }
}
