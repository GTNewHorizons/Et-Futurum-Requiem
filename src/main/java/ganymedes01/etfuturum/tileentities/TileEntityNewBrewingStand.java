package ganymedes01.etfuturum.tileentities;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Items;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityBrewingStand;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.event.ForgeEventFactory;

import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.api.BrewingFuelRegistry;
import ganymedes01.etfuturum.lib.Reference;

/** The vanilla brewing stand with a fuel slot and dragon's breath. */
public class TileEntityNewBrewingStand extends TileEntityBrewingStand {

    private static final int INGREDIENT_SLOT = 3;
    private static final int FUEL_SLOT = 4;
    private static final int[] SLOTS_FROM_SIDES = { 0, 1, 2, FUEL_SLOT };

    private int fuel, currentFuel;
    private boolean couldBrew;

    public TileEntityNewBrewingStand() {
        // Vanilla sizes everything, saving included, by this array
        brewingItemStacks = new ItemStack[5];
    }

    @Override
    public void updateEntity() {
        ItemStack fuelStack = brewingItemStacks[FUEL_SLOT];
        if (fuel <= 0 && fuelStack != null) {
            fuel = currentFuel = BrewingFuelRegistry.getBrewingAmount(fuelStack);
            if (--fuelStack.stackSize <= 0) {
                brewingItemStacks[FUEL_SLOT] = fuelStack.getItem()
                    .hasContainerItem(fuelStack)
                        ? fuelStack.getItem()
                            .getContainerItem(fuelStack)
                        : null;
            }
            markDirty();
        }
        super.updateEntity();
    }

    @Override
    protected boolean canBrew() {
        couldBrew = fuel > 0
            && (isDragonBreath(brewingItemStacks[INGREDIENT_SLOT]) ? hasSplashPotion() : super.canBrew());
        return couldBrew;
    }

    private boolean hasSplashPotion() {
        for (int i = 0; i < INGREDIENT_SLOT; i++) {
            ItemStack stack = brewingItemStacks[i];
            if (stack != null && stack.getItem() == Items.potionitem && ItemPotion.isSplash(stack.getItemDamage())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isDragonBreath(ItemStack stack) {
        return stack != null && stack.getItem() == ModItems.DRAGON_BREATH.get();
    }

    @Override
    protected void brewPotions() {
        ItemStack ingredient = ItemStack.copyItemStack(brewingItemStacks[INGREDIENT_SLOT]);
        if (isDragonBreath(ingredient)) {
            brewLingeringPotions();
            return;
        }

        // Vanilla only asks canBrew() here if no other mod cancelled the brewing
        couldBrew = false;
        super.brewPotions();
        if (!couldBrew) {
            return;
        }
        if (ingredient.stackSize > 1 && ingredient.getItem()
            .hasContainerItem(ingredient)) {
            // Vanilla replaced the whole stack with one container item: drop that and put the rest back
            dropItem(brewingItemStacks[INGREDIENT_SLOT]);
            ingredient.stackSize--;
            brewingItemStacks[INGREDIENT_SLOT] = ingredient;
        }
        finishBrewing();
    }

    /** Doesn't call vanilla, which would tell other mods that the brew is done before the potions are lingering */
    private void brewLingeringPotions() {
        if (ForgeEventFactory.onPotionAttemptBreaw(brewingItemStacks) || !canBrew()) {
            return;
        }
        for (int i = 0; i < INGREDIENT_SLOT; i++) {
            ItemStack potion = brewingItemStacks[i];
            if (potion != null && potion.getItem() instanceof ItemPotion
                && ItemPotion.isSplash(potion.getItemDamage())) {
                brewingItemStacks[i] = ModItems.LINGERING_POTION.newItemStack(potion.stackSize, potion.getItemDamage());
            }
        }

        ItemStack breath = brewingItemStacks[INGREDIENT_SLOT];
        ItemStack bottle = breath.getItem()
            .getContainerItem(breath);
        if (--breath.stackSize > 0) {
            dropItem(bottle);
        } else {
            brewingItemStacks[INGREDIENT_SLOT] = bottle;
        }
        ForgeEventFactory.onPotionBrewed(brewingItemStacks);
        finishBrewing();
    }

    private void finishBrewing() {
        fuel--;
        worldObj
            .playSound(xCoord, yCoord, zCoord, Reference.MCAssetVer + ":block.brewing_stand.brew", 1.0F, 1.0F, true);
    }

    private void dropItem(ItemStack stack) {
        if (worldObj.isRemote || stack == null) {
            return;
        }
        EntityItem item = new EntityItem(
            worldObj,
            xCoord + 0.15D + worldObj.rand.nextFloat() * 0.7D,
            yCoord + 0.15D + worldObj.rand.nextFloat() * 0.7D,
            zCoord + 0.15D + worldObj.rand.nextFloat() * 0.7D,
            stack);
        item.delayBeforeCanPickup = 10;
        worldObj.spawnEntityInWorld(item);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        if (nbt.hasKey("Fuel", Constants.NBT.TAG_SHORT)) {
            fuel = nbt.getShort("Fuel");
            if (fuel > 0) currentFuel = 30;
        } else {
            fuel = nbt.getInteger("Fuel");
            currentFuel = nbt.getInteger("CurrentFuel");
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setInteger("Fuel", fuel);
        nbt.setInteger("CurrentFuel", currentFuel);
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return slot == FUEL_SLOT ? BrewingFuelRegistry.isFuel(stack) : super.isItemValidForSlot(slot, stack);
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return side == 0 || side == 1 ? super.getAccessibleSlotsFromSide(side) : SLOTS_FROM_SIDES;
    }

    public int getFuel() {
        return fuel;
    }

    public int getCurrentFuel() {
        return currentFuel;
    }

    public void setFuel(int fuel) {
        this.fuel = fuel;
    }

    public void setCurrentFuel(int currentFuel) {
        this.currentFuel = currentFuel;
    }
}
