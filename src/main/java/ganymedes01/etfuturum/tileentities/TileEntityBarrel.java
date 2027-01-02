package ganymedes01.etfuturum.tileentities;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.core.utils.Utils;
import ganymedes01.etfuturum.inventory.ContainerChestGeneric;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.spectator.SpectatorMode;

public class TileEntityBarrel extends TileEntity implements IInventory {

    /** Added to the metadata of an open barrel. */
    private static final int OPEN = 8;
    private static final int RECOUNT_TICKS = 200;

    public BarrelType type;
    public ItemStack[] chestContents;
    /** Only counted on the server. */
    public int numPlayersUsing;
    private String customName;
    // TODO: Fish barrel Easter Egg

    public TileEntityBarrel() {
        this(BarrelType.VANILLA);
    }

    public TileEntityBarrel(BarrelType type) {
        this.type = type;
        chestContents = new ItemStack[type.getSize()];
    }

    // Opening and closing

    @Override
    public void openInventory() {
        setPlayersUsing(numPlayersUsing + 1);
    }

    @Override
    public void closeInventory() {
        setPlayersUsing(numPlayersUsing - 1);
    }

    /** Closes a barrel that nobody uses any more, if its window was never closed properly. */
    public void recountPlayers() {
        int players = 0;
        for (EntityPlayer player : worldObj.playerEntities) {
            if (player.openContainer instanceof ContainerChestGeneric window && window.getLowerChestInventory() == this
                && !SpectatorMode.isSpectator(player)) {
                players++;
            }
        }
        setPlayersUsing(players);
    }

    private void setPlayersUsing(int players) {
        if (worldObj.isRemote || isInvalid()) return;

        numPlayersUsing = Math.max(0, players);
        boolean open = numPlayersUsing > 0;
        if (open) {
            worldObj.scheduleBlockUpdate(xCoord, yCoord, zCoord, getBlockType(), RECOUNT_TICKS);
        }

        int meta = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        if (open != meta >= OPEN) {
            worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, meta ^ OPEN, 2);
            worldObj.playSoundEffect(
                xCoord + 0.5D,
                yCoord + 0.5D,
                zCoord + 0.5D,
                Reference.MCAssetVer + ":block.barrel." + (open ? "open" : "close"),
                0.5F,
                0.9F + 0.1F * worldObj.rand.nextFloat());
        }
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    // Saving and sending

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        // Barrels from before the iron ones have no type, which gives 0, the vanilla one
        int number = compound.getByte("Type");
        type = number >= 0 && number < BarrelType.VALUES.length ? BarrelType.VALUES[number] : BarrelType.VANILLA;
        chestContents = new ItemStack[type.getSize()];
        Utils.loadItemStacksFromNBT(compound.getTagList("Items", 10), chestContents);
        customName = compound.getString("CustomName");
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setByte("Type", (byte) type.ordinal());
        compound.setTag("Items", Utils.writeItemStacksToNBT(chestContents));
        if (hasCustomInventoryName()) {
            compound.setString("CustomName", customName);
        }
    }

    /** The clients only need the name, for the window. */
    @Override
    public Packet getDescriptionPacket() {
        if (!hasCustomInventoryName()) return null;

        NBTTagCompound compound = new NBTTagCompound();
        compound.setString("CustomName", customName);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 0, compound);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity packet) {
        customName = packet.func_148857_g()
            .getString("CustomName");
    }

    // Inventory

    /** Takes everything out at once. */
    public ItemStack[] removeContents() {
        ItemStack[] contents = chestContents;
        chestContents = new ItemStack[type.getSize()];
        return contents;
    }

    @Override
    public int getSizeInventory() {
        return type.getSize();
    }

    public int getRowSize() {
        return type.getRowSize();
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

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return true;
    }

    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return worldObj.getTileEntity(xCoord, yCoord, zCoord) == this
            && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64D;
    }

    @Override
    public String getInventoryName() {
        return hasCustomInventoryName() ? customName : "container." + Reference.MOD_ID + ".barrel";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return customName != null && !customName.isEmpty();
    }

    public void setCustomName(String name) {
        customName = name;
    }

    public enum BarrelType {

        VANILLA(27, 9, 184, 168, null),
        IRON(54, 9, 184, 202, "ironcontainer"),
        GOLD(81, 9, 184, 256, "goldcontainer"),
        DIAMOND(108, 12, 238, 256, "diamondcontainer"),
        COPPER(45, 9, 184, 184, "coppercontainer"),
        SILVER(72, 9, 184, 238, "silvercontainer"),
        STEEL(72, 9, 184, 238, "silvercontainer"),
        OBSIDIAN(108, 12, 238, 256, "diamondcontainer"),
        DARKSTEEL(135, 15, 292, 256, "netheritecontainer"),
        NETHERITE(135, 15, 292, 256, "netheritecontainer");

        public static final BarrelType[] VALUES = values();

        private final int size;
        private final int rowSize;
        private final int xSize;
        private final int ySize;
        private final String guiTextureName;

        BarrelType(int size, int rowSize, int xSize, int ySize, String guiTextureName) {
            this.size = size;
            this.rowSize = rowSize;
            this.xSize = xSize;
            this.ySize = ySize;
            this.guiTextureName = guiTextureName;
        }

        public Block getBlock() {
            return switch (this) {
                case VANILLA -> ModBlocks.BARREL.get();
                case IRON -> ModBlocks.IRON_BARREL.get();
                case GOLD -> ModBlocks.GOLD_BARREL.get();
                case DIAMOND -> ModBlocks.DIAMOND_BARREL.get();
                case COPPER -> ModBlocks.COPPER_BARREL.get();
                case SILVER -> ModBlocks.SILVER_BARREL.get();
                case STEEL -> ModBlocks.STEEL_BARREL.get();
                case OBSIDIAN -> ModBlocks.OBSIDIAN_BARREL.get();
                case DARKSTEEL -> ModBlocks.DARKSTEEL_BARREL.get();
                case NETHERITE -> ModBlocks.NETHERITE_BARREL.get();
            };
        }

        public int getSize() {
            return size;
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
