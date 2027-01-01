package ganymedes01.etfuturum.tileentities;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.world.World;

import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.compat.CompatGregTech;
import ganymedes01.etfuturum.compat.ModsList;
import ganymedes01.etfuturum.lib.Reference;

/**
 * A furnace with its own recipes that cooks twice as fast and burns its fuel twice as fast.
 */
public abstract class TileEntityFastFurnace extends TileEntityFurnace {

    private static final int INPUT = 0;
    private static final int FUEL = 1;
    private static final int OUTPUT = 2;
    private static final int COOK_TIME = 100;

    private final String name;
    private final ModBlocks unlitBlock;
    private final ModBlocks litBlock;

    protected TileEntityFastFurnace(String name, ModBlocks unlitBlock, ModBlocks litBlock) {
        this.name = name;
        this.unlitBlock = unlitBlock;
        this.litBlock = litBlock;
    }

    /**
     * @return what the item turns into, or null if this furnace can't cook it
     */
    public abstract ItemStack getCookingResult(ItemStack input);

    /**
     * Does not call the vanilla one, which has the wrong recipes and times. GT5U would also count its pollution twice.
     */
    @Override
    public void updateEntity() {
        boolean wasBurning = isBurning();
        if (wasBurning) {
            furnaceBurnTime--;
        }
        if (worldObj.isRemote) return;

        if (isBurning() || getStackInSlot(INPUT) != null && getStackInSlot(FUEL) != null) {
            cook();
        }
        if (isBurning() != wasBurning) {
            markDirty();
        }
        updateBlock();
        if (isBurning() && ModsList.GREGTECH_NH.isLoaded()) {
            CompatGregTech.addFurnacePollution(this);
        }
    }

    private void cook() {
        boolean canCook = getNextResult() != null;
        if (canCook && !isBurning()) {
            lightFuel();
        }
        if (!canCook || !isBurning()) {
            furnaceCookTime = 0;
        } else if (++furnaceCookTime >= COOK_TIME) { // Bellows from other mods can push it past the end
            furnaceCookTime = 0;
            smeltItem();
            markDirty();
        }
    }

    private void lightFuel() {
        currentItemBurnTime = furnaceBurnTime = getBurnTime(getStackInSlot(FUEL));
        if (isBurning()) {
            ItemStack used = decrStackSize(FUEL, 1);
            if (getStackInSlot(FUEL) == null) {
                setInventorySlotContents(
                    FUEL,
                    used.getItem()
                        .getContainerItem(used));
            }
            markDirty();
        }
    }

    @Override
    public void smeltItem() {
        ItemStack result = getNextResult();
        if (result == null) return;

        ItemStack output = getStackInSlot(OUTPUT);
        if (output == null) {
            setInventorySlotContents(OUTPUT, result.copy());
        } else {
            output.stackSize += result.stackSize;
        }
        decrStackSize(INPUT, 1);
    }

    /**
     * @return what comes out next, or null if there is nothing to cook or no room for it
     */
    private ItemStack getNextResult() {
        ItemStack input = getStackInSlot(INPUT);
        ItemStack output = getStackInSlot(OUTPUT);
        ItemStack result = input == null ? null : getCookingResult(input);
        if (result == null || output == null) return result;

        int room = Math.min(getInventoryStackLimit(), output.getMaxStackSize()) - output.stackSize;
        boolean stacks = output.isItemEqual(result) && ItemStack.areItemStackTagsEqual(output, result);
        return stacks && result.stackSize <= room ? result : null;
    }

    private static int getBurnTime(ItemStack fuel) {
        return getItemBurnTime(fuel) / 2;
    }

    /**
     * Compares with the block, because other mods can light the furnace or use up its fuel too.
     */
    private void updateBlock() {
        Block wrongBlock = (isBurning() ? unlitBlock : litBlock).get();
        if (worldObj.getBlock(xCoord, yCoord, zCoord) != wrongBlock) return;

        int meta = worldObj.getBlockMetadata(xCoord, yCoord, zCoord);
        worldObj.setBlock(xCoord, yCoord, zCoord, (isBurning() ? litBlock : unlitBlock).get(), meta, 3);
        // A newly placed furnace turns away from its neighbours, so turn it back
        worldObj.setBlockMetadataWithNotify(xCoord, yCoord, zCoord, meta, 2);
    }

    /**
     * Keeps the tile entity when the block only switches between lit and unlit.
     */
    @Override
    public boolean shouldRefresh(Block oldBlock, Block newBlock, int oldMeta, int newMeta, World world, int x, int y,
        int z) {
        return oldBlock.getClass() != newBlock.getClass();
    }

    @Override
    public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        furnaceBurnTime = compound.getInteger("BurnTime");
        // Hodgepodge saves the real value, and could be gone by now
        currentItemBurnTime = compound.hasKey("ItemBurnTime") ? compound.getInteger("ItemBurnTime")
            : getBurnTime(getStackInSlot(FUEL));
    }

    @Override
    public void writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setInteger("BurnTime", furnaceBurnTime); // Vanilla saves a short, too small for some fuels
    }

    @Override
    public String getInventoryName() {
        return hasCustomInventoryName() ? super.getInventoryName() : "container." + Reference.MOD_ID + "." + name;
    }

    @Override
    public int getCookProgressScaled(int scale) {
        return furnaceCookTime * scale / COOK_TIME;
    }
}
