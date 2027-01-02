package ganymedes01.etfuturum.tileentities;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.blocks.itemblocks.ItemBlockShulkerBox;
import ganymedes01.etfuturum.configuration.configs.ConfigFunctions;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.recipes.ModRecipes;

public class TileEntityShulkerBox extends TileEntity implements IInventory {

    public static final String[] tiers = { "iron", "gold", "diamond", "copper", "silver", "crystal", "obsidian" };

    private static final int LID_TICKS = 10;
    private static final int SHOWN_KINDS = 8;
    private static final int SHOWN_PER_KIND = 96;

    public ShulkerBoxType type = ShulkerBoxType.VANILLA;
    /** 0 is undyed. */
    public byte color;
    /** The side the lid is on. */
    public byte facing = 1;
    public ItemStack[] chestContents = new ItemStack[type.size];
    private String customName;

    private int players;
    private boolean opening;
    private int lid;
    private int prevLid;

    /** What the clients were last told to show in a crystal box. */
    private NBTTagList sentDisplay = new NBTTagList();
    /** Client only: what to show in a crystal box, the largest amount first. */
    public ItemStack[] display = new ItemStack[SHOWN_KINDS];

    // Lid

    @Override
    public void updateEntity() {
        prevLid = lid;
        if (opening && lid < LID_TICKS) {
            lid++;
            pushEntities();
        } else if (!opening && lid > 0) {
            lid--;
        }
    }

    /** From 0, closed, to 1. */
    public float getLid(float partialTicks) {
        return (prevLid + (lid - prevLid) * partialTicks) / LID_TICKS;
    }

    /** How far the lid sticks out, in blocks. */
    public float getLidHeight() {
        return 0.5F * lid / LID_TICKS;
    }

    /** A closed box cannot open if the collision box of a block reaches into the half block its lid needs. */
    public boolean canOpen() {
        ForgeDirection front = ForgeDirection.getOrientation(facing);
        // The collision box of a carpet is flat, so it reaches into nothing
        boolean carpet = front != ForgeDirection.DOWN
            && worldObj.getBlock(xCoord + front.offsetX, yCoord + front.offsetY, zCoord + front.offsetZ)
                .getMaterial() == Material.carpet;
        return lid > 0 || !carpet && worldObj.func_147461_a(getSpaceInFront(0.5D))
            .isEmpty();
    }

    /** Runs on the client too, as players are moved by their own client. */
    private void pushEntities() {
        ForgeDirection front = ForgeDirection.getOrientation(facing);
        AxisAlignedBB space = getSpaceInFront(getLidHeight());
        for (Entity entity : worldObj.getEntitiesWithinAABB(Entity.class, space)) {
            if (!entity.noClip && !(entity instanceof EntityHanging)) { // hanging ones break when moved
                AxisAlignedBB body = entity.boundingBox;
                entity.moveEntity(
                    getPush(front.offsetX, space.minX - body.maxX, space.maxX - body.minX),
                    getPush(front.offsetY, space.minY - body.maxY, space.maxY - body.minY),
                    getPush(front.offsetZ, space.minZ - body.maxZ, space.maxZ - body.minZ));
            }
        }
    }

    /** The way out of the lid along one axis, plus a small gap. */
    private static double getPush(int direction, double back, double forth) {
        return direction == 0 ? 0D : direction < 0 ? back - 0.01D : forth + 0.01D;
    }

    /** The space in front of the closed lid, this deep. */
    private AxisAlignedBB getSpaceInFront(double depth) {
        ForgeDirection front = ForgeDirection.getOrientation(facing);
        return AxisAlignedBB
            .getBoundingBox(
                xCoord + Math.max(0, front.offsetX),
                yCoord + Math.max(0, front.offsetY),
                zCoord + Math.max(0, front.offsetZ),
                xCoord + Math.min(1, 1 + front.offsetX),
                yCoord + Math.min(1, 1 + front.offsetY),
                zCoord + Math.min(1, 1 + front.offsetZ))
            .addCoord(front.offsetX * depth, front.offsetY * depth, front.offsetZ * depth);
    }

    @Override
    public void openInventory() {
        changePlayers(1);
    }

    @Override
    public void closeInventory() {
        changePlayers(-1);
    }

    private void changePlayers(int change) {
        // The server tells the clients. A box that was removed has no lid left to close
        if (worldObj.isRemote || isInvalid()) return;

        players = Math.max(0, players + change);
        worldObj.addBlockEvent(xCoord, yCoord, zCoord, getBlockType(), 1, players);
        boolean opened = change > 0;
        if (players == (opened ? 1 : 0)) {
            worldObj.playSoundEffect(
                xCoord + 0.5D,
                yCoord + 0.5D,
                zCoord + 0.5D,
                Reference.MCAssetVer + ":block.shulker_box." + (opened ? "open" : "close"),
                0.5F,
                0.9F + 0.1F * worldObj.rand.nextFloat());
        }
    }

    @Override
    public boolean receiveClientEvent(int id, int value) {
        if (id != 1) return false;
        opening = value > 0;
        return true;
    }

    /** The lid turns, so its corners stick out at the sides. */
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord, yCoord, zCoord, xCoord + 1, yCoord + 1, zCoord + 1)
            .expand(0.5D, 0.5D, 0.5D);
    }

    // Saving and sending

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        readSettings(tag);
        chestContents = new ItemStack[type.size];
        Utils.loadItemStacksFromNBT(tag.getTagList("Items", 10), chestContents);
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        writeSettings(tag);
        tag.setTag("Items", Utils.writeItemStacksToNBT(chestContents));
    }

    private void readSettings(NBTTagCompound tag) {
        type = ShulkerBoxType.get(tag.getByte("Type"));
        color = getColor(tag);
        facing = getNumber(tag, "Facing", 5);
        customName = tag.hasKey("CustomName") ? tag.getString("CustomName") : null;
    }

    /** The color of a box or its item. */
    public static byte getColor(NBTTagCompound tag) {
        return getNumber(tag, "Color", ModRecipes.dye_names.length);
    }

    /** Unknown numbers, from edited data, count as 0. */
    private static byte getNumber(NBTTagCompound tag, String key, int last) {
        byte number = tag.getByte(key);
        return number >= 0 && number <= last ? number : 0;
    }

    private void writeSettings(NBTTagCompound tag) {
        tag.setByte("Type", (byte) type.ordinal());
        tag.setByte("Color", color);
        tag.setByte("Facing", facing);
        if (hasCustomInventoryName()) {
            tag.setString("CustomName", customName);
        }
    }

    /** The clients never get the contents, only what a crystal box shows. */
    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeSettings(tag);
        if (type == ShulkerBoxType.CRYSTAL) {
            sentDisplay = createDisplay();
            tag.setTag("Display", sentDisplay);
        }
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        NBTTagCompound tag = packet.func_148857_g();
        readSettings(tag);
        chestContents = Arrays.copyOf(chestContents, type.size); // an open window still shows them
        display = new ItemStack[SHOWN_KINDS];
        Utils.loadItemStacksFromNBT(tag.getTagList("Display", 10), display);
    }

    private NBTTagList createDisplay() {
        List<ItemStack> kinds = new ArrayList<>();
        for (ItemStack stack : chestContents) {
            if (stack != null) {
                addToKinds(kinds, stack);
            }
        }
        kinds.sort(Comparator.comparingInt(kind -> -kind.stackSize));
        return Utils.writeItemStacksToNBT(
            kinds.stream()
                .limit(SHOWN_KINDS)
                .toArray(ItemStack[]::new));
    }

    private static void addToKinds(List<ItemStack> kinds, ItemStack stack) {
        for (ItemStack kind : kinds) {
            if (kind.isItemEqual(stack) && ItemStack.areItemStackTagsEqual(kind, stack)) {
                kind.stackSize = Math.min(SHOWN_PER_KIND, kind.stackSize + stack.stackSize);
                return;
            }
        }
        kinds.add(stack.copy());
    }

    @Override
    public void markDirty() {
        super.markDirty();
        if (type == ShulkerBoxType.CRYSTAL && worldObj != null
            && !worldObj.isRemote
            && !createDisplay().equals(sentDisplay)) {
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    /** To a type with at least as many slots. */
    public void upgrade(ShulkerBoxType to) {
        type = to;
        chestContents = Arrays.copyOf(chestContents, type.size);
        markDirty();
        worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
    }

    // Inventory

    public int getRowSize() {
        return type.rowSize;
    }

    @Override
    public int getSizeInventory() {
        return type.size;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return chestContents[slot];
    }

    @Override
    public ItemStack decrStackSize(int slot, int count) {
        ItemStack stack = chestContents[slot];
        if (stack == null) return null;

        ItemStack taken = stack.splitStack(Math.min(count, stack.stackSize));
        if (stack.stackSize == 0) {
            chestContents[slot] = null;
        }
        markDirty();
        return taken;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return decrStackSize(slot, Integer.MAX_VALUE);
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        if (stack != null && stack.stackSize > getInventoryStackLimit()) {
            stack.stackSize = getInventoryStackLimit();
        }
        chestContents[slot] = stack;
        markDirty();
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    /** Nothing goes into a box that was just broken, it would be lost. */
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return !isInvalid() && !(stack.getItem() instanceof ItemBlockShulkerBox)
            && !ConfigFunctions.shulkerBans.contains(stack.getItem());
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64D;
    }

    @Override
    public String getInventoryName() {
        return hasCustomInventoryName() ? customName : "container.etfuturum.shulker_box";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return customName != null && !customName.isEmpty();
    }

    public void setCustomName(String name) {
        customName = name;
        markDirty();
    }

    /** Saved by number, so new ones go to the end. */
    public enum ShulkerBoxType {

        VANILLA(27, 9, 184, 168, null),
        IRON(54, 9, 184, 202, "ironcontainer"),
        GOLD(81, 9, 184, 256, "goldcontainer"),
        DIAMOND(108, 12, 238, 256, "diamondcontainer"),
        COPPER(45, 9, 184, 184, "coppercontainer"),
        SILVER(72, 9, 184, 238, "silvercontainer"),
        CRYSTAL(108, 12, 238, 256, "diamondcontainer"),
        OBSIDIAN(108, 12, 238, 256, "diamondcontainer");

        public static final ShulkerBoxType[] VALUES = values();

        private final int size;
        private final int rowSize;
        private final int xSize;
        private final int ySize;
        private final String guiTextureName;

        ShulkerBoxType(int size, int rowSize, int xSize, int ySize, String guiTextureName) {
            this.size = size;
            this.rowSize = rowSize;
            this.xSize = xSize;
            this.ySize = ySize;
            this.guiTextureName = guiTextureName;
        }

        /** An unknown number is a normal box. */
        public static ShulkerBoxType get(int number) {
            return number >= 0 && number < VALUES.length ? VALUES[number] : VANILLA;
        }

        public int getRowSize() {
            return rowSize;
        }

        public int getXSize() {
            return xSize;
        }

        public int getYSize() {
            return ySize;
        }

        public String getGuiTextureName() {
            return guiTextureName;
        }
    }
}
