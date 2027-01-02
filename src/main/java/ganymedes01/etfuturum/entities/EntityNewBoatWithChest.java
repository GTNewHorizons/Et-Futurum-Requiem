package ganymedes01.etfuturum.entities;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;

import ganymedes01.etfuturum.configuration.configs.ConfigFunctions;

/** A boat with a chest in place of the second seat. */
public class EntityNewBoatWithChest extends EntityNewBoat implements IInventory {

    private static final int SLOTS = 27;

    private final InventoryBasic chest = new InventoryBasic("", false, SLOTS);
    private boolean isChangingDimension;
    private EntityPlayer leavingPlayer;

    public EntityNewBoatWithChest(World world) {
        super(world);
    }

    @Override
    protected boolean hasSecondSeat() {
        return false;
    }

    @Override
    protected float getSingleSeatOffset() {
        return 0.15F;
    }

    public float getChestXOffset() {
        return isRaft() ? -0.46875F : -0.5F;
    }

    public float getChestHeight() {
        return isRaft() ? 0.15625F : -0.2F;
    }

    public float getChestZOffset() {
        return isRaft() ? -1.15F : -1.1F;
    }

    @Override
    public boolean interactFirst(EntityPlayer player) {
        boolean isTaken = riddenByEntity != null && riddenByEntity != player;
        if (!player.isSneaking() && !isTaken) {
            return super.interactFirst(player);
        }
        if (!worldObj.isRemote) {
            player.displayGUIChest(this);
        }
        return true;
    }

    @Override
    protected void dropBoat() {
        if (ConfigFunctions.dropVehiclesTogether) {
            entityDropItem(getBoatStack(true), 0F);
        } else {
            super.dropBoat();
            entityDropItem(new ItemStack(Blocks.chest), 0F);
        }
    }

    // What happens to the contents when the boat leaves the world

    /** The new world gets a copy of this boat, made after this one has been removed. */
    @Override
    public void travelToDimension(int dimension) {
        isChangingDimension = true;
        super.travelToDimension(dimension);
        isChangingDimension = false;
        if (isDead) {
            emptyChest(false);
        }
    }

    /** From now on this player is saved together with the boat, and the boat is removed for that reason. */
    public void setLeavingPlayer(EntityPlayer player) {
        leavingPlayer = player;
    }

    @Override
    public void setDead() {
        if (!worldObj.isRemote && !isDead) {
            for (EntityPlayer player : worldObj.playerEntities) {
                if (player.openContainer instanceof ContainerChest
                    && ((ContainerChest) player.openContainer).getLowerChestInventory() == this) {
                    player.closeScreen();
                }
            }
            if (!isChangingDimension) {
                boolean isSaved = leavingPlayer != null && riddenByEntity == leavingPlayer;
                emptyChest(!isSaved);
            }
        }
        super.setDead();
    }

    private void emptyChest(boolean drop) {
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = chest.getStackInSlotOnClosing(slot);
            if (drop && stack != null) {
                entityDropItem(stack, 0F);
            }
        }
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound nbt) {
        super.writeEntityToNBT(nbt);
        NBTTagList items = new NBTTagList();
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = chest.getStackInSlot(slot);
            if (stack != null) {
                NBTTagCompound item = stack.writeToNBT(new NBTTagCompound());
                item.setByte("Slot", (byte) slot);
                items.appendTag(item);
            }
        }
        nbt.setTag("Items", items);
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound nbt) {
        super.readEntityFromNBT(nbt);
        NBTTagList items = nbt.getTagList("Items", 10);
        for (int i = 0; i < items.tagCount(); i++) {
            NBTTagCompound item = items.getCompoundTagAt(i);
            int slot = item.getByte("Slot");
            if (slot >= 0 && slot < SLOTS) {
                chest.setInventorySlotContents(slot, ItemStack.loadItemStackFromNBT(item));
            }
        }
    }

    // Inventory

    @Override
    public int getSizeInventory() {
        return SLOTS;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return chest.getStackInSlot(slot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int amount) {
        return chest.decrStackSize(slot, amount);
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int slot) {
        return chest.getStackInSlotOnClosing(slot);
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        chest.setInventorySlotContents(slot, stack);
    }

    @Override
    public String getInventoryName() {
        return hasCustomInventoryName() ? getBoatName() : "container.etfuturum.chest_boat";
    }

    @Override
    public boolean hasCustomInventoryName() {
        return getBoatName() != null;
    }

    @Override
    public int getInventoryStackLimit() {
        return chest.getInventoryStackLimit();
    }

    @Override
    public void markDirty() {}

    /** Not once the boat is destroyed or unloaded, or somebody could take items out of what is left of it. */
    @Override
    public boolean isUseableByPlayer(EntityPlayer player) {
        return !isDead && player.worldObj == worldObj
            && worldObj.getEntityByID(getEntityId()) == this
            && player.getDistanceSqToEntity(this) <= 64D;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return !isDead;
    }
}
