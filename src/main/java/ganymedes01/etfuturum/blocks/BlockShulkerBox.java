package ganymedes01.etfuturum.blocks;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockRedstoneWire;
import net.minecraft.block.material.Material;
import net.minecraft.client.particle.EffectRenderer;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.EntityDragon;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagByte;
import net.minecraft.nbt.NBTTagCompound;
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
import ganymedes01.etfuturum.compat.ModsList;
import ganymedes01.etfuturum.configuration.configs.ConfigBlocksItems;
import ganymedes01.etfuturum.configuration.configs.ConfigModCompat;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.items.ItemShulkerBoxUpgrade;
import ganymedes01.etfuturum.lib.GUIIDs;
import ganymedes01.etfuturum.recipes.ModRecipes;
import ganymedes01.etfuturum.spectator.SpectatorMode;
import ganymedes01.etfuturum.tileentities.TileEntityShulkerBox;
import ganymedes01.etfuturum.tileentities.TileEntityShulkerBox.ShulkerBoxType;

public class BlockShulkerBox extends BlockContainer {

    /** Undyed, then the colors. */
    @SideOnly(Side.CLIENT)
    public IIcon[] colorIcons;
    /** Set while particles are made, vanilla asks for their icon without a position. */
    @SideOnly(Side.CLIENT)
    private IIcon particleIcon;

    /** Server only: the items of the boxes removed at removedTime, null for those that were handed out. */
    private final Map<List<Integer>, ItemStack> removedBoxes = new HashMap<>();
    private long removedTime;

    public BlockShulkerBox() {
        super(Material.rock);
        setHardness(2F);
        setStepSound(soundTypeStone);
        setBlockName(Utils.getUnlocalisedName("shulker_box"));
        setCreativeTab(EtFuturum.creativeTabBlocks);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityShulkerBox();
    }

    private static TileEntityShulkerBox getBox(IBlockAccess world, int x, int y, int z) {
        return world.getTileEntity(x, y, z) instanceof TileEntityShulkerBox box ? box : null;
    }

    // The box as an item

    /** An empty box. A normal undyed one gets no tag, like a crafted one. */
    private ItemStack createItem(ShulkerBoxType type, int color) {
        ItemStack item = new ItemStack(this);
        if (type != ShulkerBoxType.VANILLA) {
            item.setTagInfo("Type", new NBTTagByte((byte) type.ordinal()));
        }
        if (color > 0) {
            item.setTagInfo("Color", new NBTTagByte((byte) color));
        }
        return item;
    }

    /** The box with everything in it. Copies the contents, the box keeps its own. */
    private ItemStack createFullItem(TileEntityShulkerBox box) {
        ItemStack item = createItem(box.type, box.color);
        if (!isEmpty(box)) {
            item.setTagInfo(
                "Items",
                Utils.writeItemStacksToNBT(box.chestContents)
                    .copy());
        }
        if (box.hasCustomInventoryName()) {
            item.setStackDisplayName(box.getInventoryName());
        }
        return item;
    }

    private static boolean isEmpty(TileEntityShulkerBox box) {
        return Arrays.stream(box.chestContents)
            .allMatch(Objects::isNull);
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack item) {
        TileEntityShulkerBox box = getBox(world, x, y, z);
        if (box == null) return;

        if (item.hasTagCompound()) {
            // A creative player keeps the item, so the box needs its own copy
            NBTTagCompound tag = (NBTTagCompound) item.getTagCompound()
                .copy();
            box.type = ShulkerBoxType.get(tag.getByte("Type"));
            box.color = TileEntityShulkerBox.getColor(tag);
            box.chestContents = new ItemStack[box.getSizeInventory()];
            Utils.loadItemStacksFromNBT(tag.getTagList("Items", 10), box.chestContents);
        }
        if (item.hasDisplayName()) {
            box.setCustomName(item.getDisplayName());
        }
        box.markDirty();
    }

    @Override
    public ItemStack getPickBlock(MovingObjectPosition target, World world, int x, int y, int z, EntityPlayer player) {
        TileEntityShulkerBox box = getBox(world, x, y, z);
        return box == null ? new ItemStack(this) : createItem(box.type, box.color);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        boolean allTypes = ModsList.IRON_CHEST.isLoaded() && ConfigModCompat.shulkerBoxesIronChest;
        int colors = ConfigBlocksItems.enableDyedShulkerBoxes ? ModRecipes.dye_names.length : 0;
        for (ShulkerBoxType type : ShulkerBoxType.VALUES) {
            if (type == ShulkerBoxType.VANILLA || allTypes) {
                for (int color = 0; color <= colors; color++) {
                    list.add(createItem(type, color));
                }
            }
        }
    }

    // Breaking

    private static List<Integer> getPlace(World world, int x, int y, int z) {
        return Arrays.asList(world.provider.dimensionId, x, y, z);
    }

    /**
     * Whatever removes the box: the contents are in its item now, so an open window or a pipe must not reach them.
     * Vanilla and many mods ask for the drops only after this, so the item is kept until the tick is over.
     */
    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntityShulkerBox box = getBox(world, x, y, z);
        if (box != null && !world.isRemote) {
            if (removedTime != world.getTotalWorldTime()) {
                removedTime = world.getTotalWorldTime();
                removedBoxes.clear();
            }
            removedBoxes.put(getPlace(world, x, y, z), createFullItem(box));
            box.chestContents = new ItemStack[box.getSizeInventory()];
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    /** Asking changes nothing while the box is there. Once it is removed, only the first one to ask gets it. */
    @Override
    public ArrayList<ItemStack> getDrops(World world, int x, int y, int z, int meta, int fortune) {
        TileEntityShulkerBox box = getBox(world, x, y, z);
        List<Integer> place = getPlace(world, x, y, z);
        boolean removed = box == null && !world.isRemote
            && removedTime == world.getTotalWorldTime()
            && removedBoxes.containsKey(place);
        if (box == null && !removed) return super.getDrops(world, x, y, z, meta, fortune);

        ArrayList<ItemStack> drops = new ArrayList<>();
        ItemStack item = removed ? removedBoxes.put(place, null) : createFullItem(box);
        if (item != null) {
            drops.add(item);
        }
        return drops;
    }

    /** In creative nothing asks for the drops, but the contents must not be lost. */
    @Override
    public boolean removedByPlayer(World world, EntityPlayer player, int x, int y, int z) {
        TileEntityShulkerBox box = getBox(world, x, y, z);
        boolean drop = !world.isRemote && player.capabilities.isCreativeMode && box != null && !isEmpty(box);
        if (!super.removedByPlayer(world, player, x, y, z)) return false;

        if (drop) {
            for (ItemStack item : getDrops(world, x, y, z, 0, 0)) {
                world.spawnEntityInWorld(new EntityItem(world, x + 0.5D, y + 0.5D, z + 0.5D, item));
            }
        }
        return true;
    }

    /** Explosions drop only some of the blocks, but always a box. */
    @Override
    public void dropBlockAsItemWithChance(World world, int x, int y, int z, int meta, float chance, int fortune) {
        super.dropBlockAsItemWithChance(world, x, y, z, meta, 1F, fortune);
    }

    /** The dragon removes blocks without dropping them. */
    @Override
    public boolean canEntityDestroy(IBlockAccess world, int x, int y, int z, Entity entity) {
        return !(entity instanceof EntityDragon) && super.canEntityDestroy(world, x, y, z, entity);
    }

    @Override
    public float getExplosionResistance(Entity exploder, World world, int x, int y, int z, double explosionX,
        double explosionY, double explosionZ) {
        TileEntityShulkerBox box = getBox(world, x, y, z);
        return box != null && box.type == ShulkerBoxType.OBSIDIAN ? 10000F : getExplosionResistance(exploder);
    }

    /** Pistons break it. */
    @Override
    public int getMobilityFlag() {
        return 1;
    }

    /** Anything can harvest it, an empty hand too. */
    @Override
    public boolean canHarvestBlock(EntityPlayer player, int meta) {
        return true;
    }

    /** Vanilla would take the material into account and be slower without a pickaxe. */
    @Override
    public float getPlayerRelativeBlockHardness(EntityPlayer player, World world, int x, int y, int z) {
        return player.getBreakSpeed(this, false, 0, x, y, z) / getBlockHardness(world, x, y, z) / 30F;
    }

    // Using

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX,
        float hitY, float hitZ) {
        TileEntityShulkerBox box = getBox(world, x, y, z);
        if (!world.isRemote && box != null
            && (SpectatorMode.isSpectator(player) || !upgrade(box, player) && box.canOpen())) {
            player.openGui(EtFuturum.instance, GUIIDs.SHULKER_BOX, world, x, y, z);
        }
        return true;
    }

    /** An upgrade is named after the types it goes from and to, like "copper_iron_upgrade". */
    private static boolean upgrade(TileEntityShulkerBox box, EntityPlayer player) {
        ItemStack held = player.getHeldItem();
        if (held == null || !(held.getItem() instanceof ItemShulkerBoxUpgrade upgrade)) return false;

        String[] types = upgrade.types[held.getItemDamage() % upgrade.types.length].toUpperCase(Locale.ROOT)
            .split("_");
        if (!types[0].equals(box.type.name())) return false;

        box.upgrade(ShulkerBoxType.valueOf(types[1]));
        if (!player.capabilities.isCreativeMode) {
            held.stackSize--;
        }
        return true;
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World world, int x, int y, int z, int side) {
        return Container.calcRedstoneFromInventory(getBox(world, x, y, z));
    }

    // Shape and look

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        TileEntityShulkerBox box = getBox(world, x, y, z);
        float lid = box == null ? 0F : box.getLidHeight();
        ForgeDirection front = ForgeDirection.getOrientation(box == null ? 1 : box.facing);
        setBlockBounds(
            Math.min(0F, front.offsetX * lid),
            Math.min(0F, front.offsetY * lid),
            Math.min(0F, front.offsetZ * lid),
            Math.max(1F, 1F + front.offsetX * lid),
            Math.max(1F, 1F + front.offsetY * lid),
            Math.max(1F, 1F + front.offsetZ * lid));
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World world, int x, int y, int z) {
        setBlockBoundsBasedOnState(world, x, y, z);
        return super.getCollisionBoundingBoxFromPool(world, x, y, z);
    }

    /** Drawn by TileEntityShulkerBoxRenderer. */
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
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister register) {
        colorIcons = new IIcon[1 + ModRecipes.dye_names.length];
        colorIcons[0] = register.registerIcon("shulker_box");
        for (int i = 1; i < colorIcons.length; i++) {
            colorIcons[i] = register.registerIcon(ModRecipes.dye_names[i - 1] + "_shulker_box");
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(IBlockAccess world, int x, int y, int z, int side) {
        TileEntityShulkerBox box = getBox(world, x, y, z);
        return colorIcons[box == null ? 0 : box.color];
    }

    /** Vanilla's sprinting and landing particles stay invisible, ClientEventHandler adds some of the right color. */
    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return particleIcon != null ? particleIcon : BlockRedstoneWire.getRedstoneWireIcon("cross_overlay");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean addHitEffects(World world, MovingObjectPosition target, EffectRenderer effects) {
        particleIcon = getIcon(world, target.blockX, target.blockY, target.blockZ, target.sideHit);
        effects.addBlockHitEffects(target.blockX, target.blockY, target.blockZ, target.sideHit);
        particleIcon = null;
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean addDestroyEffects(World world, int x, int y, int z, int meta, EffectRenderer effects) {
        if (particleIcon != null) return false; // called by the method below

        particleIcon = getIcon(world, x, y, z, 0);
        effects.addBlockDestroyEffects(x, y, z, this, meta);
        particleIcon = null;
        return true;
    }
}
