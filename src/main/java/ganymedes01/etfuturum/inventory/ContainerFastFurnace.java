package ganymedes01.etfuturum.inventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.ContainerFurnace;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;

import ganymedes01.etfuturum.tileentities.TileEntityFastFurnace;

public class ContainerFastFurnace extends ContainerFurnace {

    private static final int INVENTORY = 3;
    private static final int HOTBAR = 30;
    private static final int END = 39;

    private final TileEntityFastFurnace furnace;

    public ContainerFastFurnace(InventoryPlayer inventory, TileEntityFastFurnace furnace) {
        super(inventory, furnace);
        this.furnace = furnace;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (index < INVENTORY) return super.transferStackInSlot(player, index);

        // The vanilla one would put everything a normal furnace can smelt into the input slot
        Slot slot = getSlot(index);
        ItemStack stack = slot.getStack();
        if (stack == null) return null;

        ItemStack before = stack.copy();
        boolean moved;
        if (furnace.getCookingResult(stack) != null) {
            moved = mergeItemStack(stack, 0, 1, false);
        } else if (TileEntityFurnace.isItemFuel(stack)) {
            moved = mergeItemStack(stack, 1, 2, false);
        } else if (index < HOTBAR) {
            moved = mergeItemStack(stack, HOTBAR, END, false);
        } else {
            moved = mergeItemStack(stack, INVENTORY, HOTBAR, false);
        }
        if (!moved) return null;

        slot.putStack(stack.stackSize == 0 ? null : stack);
        return before;
    }
}
