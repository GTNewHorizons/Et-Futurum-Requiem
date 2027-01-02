package ganymedes01.etfuturum.inventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerBrewingStand;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.api.BrewingFuelRegistry;
import ganymedes01.etfuturum.tileentities.TileEntityNewBrewingStand;

public class ContainerNewBrewingStand extends ContainerBrewingStand {

    /** Vanilla's 4 brewing slots come first, then the player's 36, then the fuel. */
    private static final int PLAYER_SLOTS = 4, FUEL_SLOT = 40;

    private final TileEntityNewBrewingStand tile;
    private int prevFuel, prevCurrentFuel;

    public ContainerNewBrewingStand(InventoryPlayer playerInvt, TileEntityNewBrewingStand tile) {
        super(playerInvt, tile);
        this.tile = tile;
        for (int i = 0; i < 3; i++) {
            getSlot(i).yDisplayPosition += 5; // The potions sit lower in our texture
        }
        addSlotToContainer(new Slot(tile, 4, 17, 17) {

            @Override
            public boolean isItemValid(ItemStack stack) {
                return BrewingFuelRegistry.isFuel(stack);
            }
        });
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for (Object crafter : crafters) {
            ICrafting icrafting = (ICrafting) crafter;
            if (prevFuel != tile.getFuel()) icrafting.sendProgressBarUpdate(this, 1, tile.getFuel());
            if (prevCurrentFuel != tile.getCurrentFuel())
                icrafting.sendProgressBarUpdate(this, 2, tile.getCurrentFuel());
        }
        prevFuel = tile.getFuel();
        prevCurrentFuel = tile.getCurrentFuel();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int id, int value) {
        super.updateProgressBar(id, value);
        if (id == 1) tile.setFuel(value);
        else if (id == 2) tile.setCurrentFuel(value);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int slotIndex) {
        Slot slot = getSlot(slotIndex);
        ItemStack stack = slot.getStack();
        if (stack == null) {
            return null;
        }
        boolean fromFuel = slotIndex == FUEL_SLOT;
        boolean toFuel = slotIndex >= PLAYER_SLOTS && !fromFuel && BrewingFuelRegistry.isFuel(stack);
        if (!fromFuel && !toFuel) {
            return super.transferStackInSlot(player, slotIndex);
        }

        ItemStack original = stack.copy();
        boolean moved = fromFuel ? mergeItemStack(stack, PLAYER_SLOTS, FUEL_SLOT, true)
            : mergeItemStack(stack, FUEL_SLOT, FUEL_SLOT + 1, false);
        if (!moved) {
            return null;
        }
        slot.putStack(stack.stackSize > 0 ? stack : null);
        return original;
    }
}
