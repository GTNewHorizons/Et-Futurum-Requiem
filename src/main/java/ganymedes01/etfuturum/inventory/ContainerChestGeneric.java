package ganymedes01.etfuturum.inventory;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import ganymedes01.etfuturum.spectator.SpectatorMode;

/** Barrels and shulker boxes of any size. */
public class ContainerChestGeneric extends Container {

    private static final int SLOT_SIZE = 18;

    // InventoryBogoSorter reads these two by name
    private final IInventory chestInventory;
    private final int rowSize;

    public ContainerChestGeneric(IInventory player, IInventory chest) {
        this(player, chest, 9, false);
    }

    /** @param slim the window has no title */
    public ContainerChestGeneric(IInventory player, IInventory chest, int rowSize, boolean slim) {
        int chestSize = chest.getSizeInventory();
        chestInventory = chest;
        this.rowSize = Math.min(rowSize, chestSize);
        if (chestSize % this.rowSize != 0) {
            throw new IllegalArgumentException(
                "Non-rectangular inventory. " + chestSize + " slots, " + this.rowSize + " columns.");
        }

        int chestX = slim ? 12 : 8;
        int chestY = slim ? 8 : 18;
        for (int i = 0; i < chestSize; i++) {
            int x = chestX + i % this.rowSize * SLOT_SIZE;
            int y = chestY + i / this.rowSize * SLOT_SIZE;
            addSlotToContainer(new Slot(chest, i, x, y) {

                @Override
                public boolean isItemValid(ItemStack stack) {
                    return inventory.isItemValidForSlot(getSlotIndex(), stack);
                }
            });
        }

        // centred under the chest rows
        int playerX = chestX + (this.rowSize - 9) * SLOT_SIZE / 2;
        int bagY = chestY + chestSize / this.rowSize * SLOT_SIZE + (slim ? 4 : 13);
        int hotbarY = bagY + 3 * SLOT_SIZE + 4;
        for (int i = 0; i < 27; i++) {
            addSlotToContainer(new Slot(player, i + 9, playerX + i % 9 * SLOT_SIZE, bagY + i / 9 * SLOT_SIZE));
        }
        for (int i = 0; i < 9; i++) {
            addSlotToContainer(new Slot(player, i, playerX + i * SLOT_SIZE, hotbarY));
        }

        if (!(player instanceof InventoryPlayer bag) || !SpectatorMode.isSpectator(bag.player)) {
            chest.openInventory();
        }
    }

    public IInventory getLowerChestInventory() {
        return chestInventory;
    }

    public int getRowSize() {
        return rowSize;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return chestInventory.isUseableByPlayer(player);
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        if (SpectatorMode.isSpectator(player)) return;
        super.onContainerClosed(player);
        chestInventory.closeInventory();
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot clicked = inventorySlots.get(index);
        ItemStack stack = clicked.getStack();
        if (stack == null) return null;

        int chestSize = chestInventory.getSizeInventory();
        boolean fromChest = index < chestSize;
        int start = fromChest ? chestSize : 0;
        int end = fromChest ? inventorySlots.size() : chestSize;

        // mergeItemStack doesn't ask the slots, and shulker boxes must stay out of shulker boxes
        for (Slot slot : inventorySlots.subList(start, end)) {
            if (!slot.isItemValid(stack)) return null;
        }

        ItemStack before = stack.copy();
        if (!mergeItemStack(stack, start, end, fromChest)) return null;
        clicked.putStack(stack.stackSize == 0 ? null : stack);
        return before;
    }
}
