package ganymedes01.etfuturum.inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.minecraft.enchantment.EnchantmentData;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import ganymedes01.etfuturum.ModBlocks;
import ganymedes01.etfuturum.api.EnchantingFuelRegistry;
import ganymedes01.etfuturum.lib.Reference;
import ganymedes01.etfuturum.storage.EtFuturumPlayer;

public class ContainerEnchantment extends Container {

    private static final int OFFERS = 3;
    private static final int ITEM = 0;
    private static final int FUEL = 1;

    public final IInventory tableInventory = new InventoryBasic("Enchant", true, 2) {

        @Override
        public void markDirty() {
            super.markDirty();
            onCraftMatrixChanged(this);
        }
    };

    /** What each offer costs, 0 for no offer. */
    public final int[] enchantLevels = new int[OFFERS];
    /** The enchantment each offer gives away in advance, -1 for none. */
    public final int[] enchantmentIds = { -1, -1, -1 };
    public final int[] enchantmentClueLevels = { -1, -1, -1 };
    /** Decides the offers. The client only gets a part of it, for the letters in the window. */
    public int enchantmentSeed;
    /** Pack makers can remove all fuels, enchanting is free of them then. */
    public final boolean noFuel = EnchantingFuelRegistry.getFuels()
        .isEmpty();

    private final World world;
    private final int x, y, z;
    private final int firstPlayerSlot;
    /** What each offer gives, only known on the server. */
    private final List<List<EnchantmentData>> offers = new ArrayList<>(
        Collections.nCopies(OFFERS, Collections.<EnchantmentData>emptyList()));
    private int[] sentValues;

    public ContainerEnchantment(InventoryPlayer playerInventory, World world, int x, int y, int z) {
        this.world = world;
        this.x = x;
        this.y = y;
        this.z = z;
        enchantmentSeed = EtFuturumPlayer.get(playerInventory.player)
            .getEnchantmentSeed();

        addSlotToContainer(new Slot(tableInventory, ITEM, noFuel ? 25 : 15, 47) {

            @Override
            public int getSlotStackLimit() {
                return 1;
            }
        });
        if (!noFuel) {
            addSlotToContainer(new Slot(tableInventory, FUEL, 35, 47) {

                @Override
                public boolean isItemValid(ItemStack stack) {
                    return EnchantingFuelRegistry.isFuel(stack);
                }
            });
        }

        firstPlayerSlot = inventorySlots.size();
        for (int i = 9; i < 36; i++) {
            addSlotToContainer(new Slot(playerInventory, i, 8 + i % 9 * 18, 84 + (i / 9 - 1) * 18));
        }
        for (int i = 0; i < 9; i++) {
            addSlotToContainer(new Slot(playerInventory, i, 8 + i * 18, 142));
        }
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return world.getBlock(x, y, z) == ModBlocks.ENCHANTMENT_TABLE.get()
            && player.getDistanceSq(x + 0.5, y + 0.5, z + 0.5) <= 64;
    }

    // Offers

    /** The same seed, item and shelves always lead to the same offers. */
    @Override
    public void onCraftMatrixChanged(IInventory inventory) {
        if (world.isRemote) return;

        ItemStack stack = tableInventory.getStackInSlot(ITEM);
        boolean enchantable = stack != null && stack.isItemEnchantable();
        int shelfPower = enchantable ? (int) getShelfPower() : 0;
        Random rand = new Random(enchantmentSeed);
        for (int i = 0; i < OFFERS; i++) {
            int cost = enchantable ? EnchantmentHelper.calcItemStackEnchantability(rand, i, shelfPower, stack) : 0;
            enchantLevels[i] = cost > i ? cost : 0;
        }
        for (int i = 0; i < OFFERS; i++) {
            List<EnchantmentData> offer = pickEnchantments(rand, stack, enchantLevels[i]);
            EnchantmentData hint = offer.isEmpty() ? null : offer.get(rand.nextInt(offer.size()));
            offers.set(i, offer);
            enchantmentIds[i] = hint == null ? -1 : hint.enchantmentobj.effectId;
            enchantmentClueLevels[i] = hint == null ? -1 : hint.enchantmentLevel;
        }
    }

    private static List<EnchantmentData> pickEnchantments(Random rand, ItemStack stack, int cost) {
        List<EnchantmentData> picked = cost == 0 ? null : EnchantmentHelper.buildEnchantmentList(rand, stack, cost);
        if (picked == null) return Collections.emptyList();
        if (stack.getItem() == Items.book && picked.size() > 1) picked.remove(rand.nextInt(picked.size()));
        return picked;
    }

    /** Adds up the ring two blocks away. The block halfway to the table must leave the way free. */
    private float getShelfPower() {
        float power = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) != 2 && Math.abs(dz) != 2) continue;
                for (int shelfY = y; shelfY <= y + 1; shelfY++) {
                    if (isFree(x + dx / 2, shelfY, z + dz / 2)) {
                        power += ForgeHooks.getEnchantPower(world, x + dx, shelfY, z + dz);
                    }
                }
            }
        }
        return power;
    }

    private boolean isFree(int x, int y, int z) {
        return world.isAirBlock(x, y, z) || world.getBlock(x, y, z)
            .isReplaceable(world, x, y, z);
    }

    // Buying

    public boolean hasFuelFor(int offer) {
        ItemStack fuel = tableInventory.getStackInSlot(FUEL);
        return noFuel || fuel != null && fuel.stackSize > offer && EnchantingFuelRegistry.isFuel(fuel);
    }

    public boolean isUsable(EntityPlayer player, int offer) {
        return enchantLevels[offer] > 0 && (player.capabilities.isCreativeMode
            || hasFuelFor(offer) && player.experienceLevel >= enchantLevels[offer]);
    }

    @Override
    public boolean enchantItem(EntityPlayer player, int offer) {
        if (offer < 0 || offer >= OFFERS || enchantmentIds[offer] < 0 || !isUsable(player, offer)) return false;
        if (world.isRemote) return true;

        ItemStack stack = tableInventory.getStackInSlot(ITEM);
        List<EnchantmentData> enchantments = offers.get(offer);
        if (!noFuel && !player.capabilities.isCreativeMode) useFuel(offer + 1);
        player.addExperienceLevel(-(offer + 1));
        enchantmentSeed = player.getRNG()
            .nextInt();
        EtFuturumPlayer.get(player)
            .setEnchantmentSeed(enchantmentSeed);

        boolean isBook = stack.getItem() == Items.book;
        if (isBook) stack.func_150996_a(Items.enchanted_book);
        for (EnchantmentData enchantment : enchantments) {
            if (isBook) Items.enchanted_book.addEnchantment(stack, enchantment);
            else stack.addEnchantment(enchantment.enchantmentobj, enchantment.enchantmentLevel);
        }
        tableInventory.setInventorySlotContents(ITEM, stack);

        world.playSoundEffect(
            x + 0.5,
            y + 0.5,
            z + 0.5,
            Reference.MCAssetVer + ":block.enchantment_table.use",
            1,
            0.9F + world.rand.nextFloat() * 0.1F);
        return true;
    }

    private void useFuel(int amount) {
        ItemStack fuel = tableInventory.getStackInSlot(FUEL);
        ItemStack emptied = fuel.stackSize == amount ? fuel.getItem()
            .getContainerItem(fuel) : null;
        tableInventory.decrStackSize(FUEL, amount);
        if (emptied != null && !moveToPlayer(emptied)) tableInventory.setInventorySlotContents(FUEL, emptied);
    }

    // Moving items

    /** Returns whether all of it fitted, the rest stays in the stack. */
    private boolean moveToPlayer(ItemStack stack) {
        mergeItemStack(stack, firstPlayerSlot, inventorySlots.size(), true);
        return stack.stackSize == 0;
    }

    @Override
    public ItemStack slotClick(int slotId, int button, int mode, EntityPlayer player) {
        boolean isNumberKey = mode == 2 && button >= 0 && button < 9;
        if (isNumberKey && slotId == ITEM && !getSlot(ITEM).getHasStack()) {
            // Vanilla would put the whole stack in
            getSlot(ITEM).putStack(player.inventory.decrStackSize(button, 1));
            return null;
        }
        return super.slotClick(slotId, button, mode, player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        ItemStack stack = slot.getStack();
        if (stack == null) return null;
        ItemStack before = stack.copy();

        if (index < firstPlayerSlot) {
            moveToPlayer(stack);
        } else if (!noFuel && EnchantingFuelRegistry.isFuel(stack)) {
            mergeItemStack(stack, FUEL, FUEL + 1, false);
        } else if (!getSlot(ITEM).getHasStack()) {
            getSlot(ITEM).putStack(stack.splitStack(1));
        }

        if (stack.stackSize == before.stackSize) return null;
        slot.putStack(stack.stackSize == 0 ? null : stack);
        return before;
    }

    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (world.isRemote) return;

        for (int slot = 0; slot < tableInventory.getSizeInventory(); slot++) {
            ItemStack stack = tableInventory.getStackInSlot(slot);
            if (stack == null) continue;
            tableInventory.setInventorySlotContents(slot, null);
            // The inventory of a dead or leaving player was dropped or saved before
            if (player.isEntityAlive() && moveToPlayer(stack)) continue;
            player.dropPlayerItemWithRandomChoice(stack, false);
        }
    }

    // Telling the client

    @Override
    public void addCraftingToCrafters(ICrafting listener) {
        sentValues = null;
        super.addCraftingToCrafters(listener);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        int[] values = getValuesToSend();
        for (int i = 0; i < values.length; i++) {
            if (sentValues != null && sentValues[i] == values[i]) continue;
            for (ICrafting listener : crafters) {
                listener.sendProgressBarUpdate(this, i, values[i]);
            }
        }
        sentValues = values;
    }

    /** Only 16 bits of each value arrive. */
    private int[] getValuesToSend() {
        int[] values = new int[3 * OFFERS + 1];
        System.arraycopy(enchantLevels, 0, values, 0, OFFERS);
        System.arraycopy(enchantmentIds, 0, values, OFFERS, OFFERS);
        System.arraycopy(enchantmentClueLevels, 0, values, 2 * OFFERS, OFFERS);
        values[3 * OFFERS] = enchantmentSeed >> 16;
        return values;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int id, int value) {
        switch (id / OFFERS) {
            case 0 -> enchantLevels[id] = value;
            case 1 -> enchantmentIds[id % OFFERS] = value;
            case 2 -> enchantmentClueLevels[id % OFFERS] = value;
            default -> enchantmentSeed = value;
        }
    }
}
