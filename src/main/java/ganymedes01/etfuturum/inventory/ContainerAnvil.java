package ganymedes01.etfuturum.inventory;

import java.util.Map;
import java.util.Set;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerRepair;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

import org.apache.commons.lang3.StringUtils;

import ganymedes01.etfuturum.ModBlocks;

public class ContainerAnvil extends ContainerRepair {

    /** From here on only creative players get a result. */
    private static final int TOO_EXPENSIVE = 40;
    private static final int NO_RESULT = -1;

    private final EntityPlayer player;
    private String repairedItemName;
    private final int x, y, z;
    private final World world;

    public ContainerAnvil(EntityPlayer player, World world, int x, int y, int z) {
        super(player.inventory, world, x, y, z, player);
        this.player = player;
        this.x = x;
        this.y = y;
        this.z = z;
        this.world = world;
    }

    @Override
    public boolean canInteractWith(EntityPlayer _player) {
        return world.getBlock(x, y, z) == ModBlocks.ANVIL.get()
            && _player.getDistanceSq(x + 0.5D, y + 0.5D, z + 0.5D) <= 64.0D;
    }

    @Override
    public void updateRepairOutput() {
        outputSlot.setInventorySlotContents(0, null);
        maximumCost = 0;

        ItemStack left = inputSlots.getStackInSlot(0);
        ItemStack right = inputSlots.getStackInSlot(1);
        if (left == null) return;
        // Not before the line above: when a result is taken, vanilla empties the left slot and then still needs this
        stackSizeToBeUsedInRepair = 0;

        ItemStack result = left.copy();
        int workCost = left.getRepairCost();
        int price = 0;
        if (right != null) {
            workCost += right.getRepairCost();
            if (!ForgeHooks.onAnvilChange(this, left, right, outputSlot, repairedItemName, workCost)) return;
            price = applyRight(result, right);
            if (price == NO_RESULT) return;
        }

        boolean renamed = rename(result);
        if (price > 0) {
            maximumCost = workCost + price + (renamed ? 1 : 0);
            result.setRepairCost(Math.max(left.getRepairCost(), right.getRepairCost()) * 2 + 1);
        } else if (renamed) {
            maximumCost = Math.min(workCost + 1, TOO_EXPENSIVE - 1);
        } else {
            return;
        }

        if (maximumCost < TOO_EXPENSIVE || player.capabilities.isCreativeMode) {
            outputSlot.setInventorySlotContents(0, result);
        }
        detectAndSendChanges();
    }

    /** Repairs or enchants with the right item. Returns the price or {@link #NO_RESULT}. */
    private int applyRight(ItemStack result, ItemStack right) {
        if (result.isItemStackDamageable() && result.getItem()
            .getIsRepairable(result, right)) {
            return repairWithMaterial(result, right);
        }
        if (right.getItem() == Items.enchanted_book) {
            return result.getItem()
                .isBookEnchantable(result, right) ? addEnchantments(result, right) : NO_RESULT;
        }
        if (result.getItem() == right.getItem() && result.isItemStackDamageable() && !result.getHasSubtypes()) {
            int price = addEnchantments(result, right);
            return price == NO_RESULT ? NO_RESULT : price + combineDurability(result, right);
        }
        return NO_RESULT;
    }

    /** Each material restores a quarter for one level. */
    private int repairWithMaterial(ItemStack result, ItemStack material) {
        int damage = result.getItemDamage();
        int quarter = result.getMaxDamage() / 4;
        if (damage <= 0 || quarter == 0) return NO_RESULT;

        int needed = (damage + quarter - 1) / quarter;
        int used = Math.min(needed, material.stackSize);
        result.setItemDamage(Math.max(damage - used * quarter, 0));
        stackSizeToBeUsedInRepair = used;
        return used;
    }

    private static int combineDurability(ItemStack result, ItemStack right) {
        int full = result.getMaxDamage();
        int leftOnRight = right.getMaxDamage() - right.getItemDamage();
        int damage = Math.max(result.getItemDamage() - leftOnRight - full * 12 / 100, 0);
        if (damage >= result.getItemDamage()) return 0;

        result.setItemDamage(damage);
        return 2;
    }

    private int addEnchantments(ItemStack result, ItemStack right) {
        Map<Integer, Integer> enchantments = EnchantmentHelper.getEnchantments(result);
        boolean fitsAll = player.capabilities.isCreativeMode || result.getItem() == Items.enchanted_book;
        boolean fromBook = right.getItem() == Items.enchanted_book;
        boolean added = false;
        boolean refused = false;
        int price = 0;

        for (Map.Entry<Integer, Integer> entry : EnchantmentHelper.getEnchantments(right)
            .entrySet()) {
            int id = entry.getKey();
            Enchantment enchantment = Enchantment.enchantmentsList[id];
            // From a mod that is gone
            if (enchantment == null) continue;

            int conflicts = countConflicts(enchantment, enchantments.keySet());
            price += conflicts;
            if (conflicts > 0 || !fitsAll && !enchantment.canApply(result)) {
                refused = true;
                continue;
            }

            int before = enchantments.getOrDefault(id, 0);
            int level = before == entry.getValue() ? before + 1 : Math.max(before, entry.getValue());
            level = Math.min(level, enchantment.getMaxLevel());
            enchantments.put(id, level);
            price += level * pricePerLevel(enchantment, fromBook);
            added = true;
        }

        if (!added) return refused ? NO_RESULT : 0;
        EnchantmentHelper.setEnchantments(enchantments, result);
        return result.stackSize > 1 ? Math.max(price, TOO_EXPENSIVE) : price;
    }

    private static int countConflicts(Enchantment enchantment, Set<Integer> others) {
        int conflicts = 0;
        for (int id : others) {
            Enchantment other = Enchantment.enchantmentsList[id];
            if (other == null || other == enchantment) continue;
            // Mods may only answer in one direction
            if (!enchantment.canApplyTogether(other) || !other.canApplyTogether(enchantment)) conflicts++;
        }
        return conflicts;
    }

    private static int pricePerLevel(Enchantment enchantment, boolean fromBook) {
        int weight = enchantment.getWeight();
        int price = weight >= 10 ? 1 : weight >= 5 ? 2 : weight >= 2 ? 4 : 8;
        return fromBook ? Math.max(price / 2, 1) : price;
    }

    /** An empty name takes the item's own name off. */
    private boolean rename(ItemStack result) {
        if (StringUtils.isBlank(repairedItemName)) {
            if (!result.hasDisplayName()) return false;
            result.func_135074_t();
            return true;
        }
        if (repairedItemName.equals(result.getDisplayName())) return false;
        result.setStackDisplayName(repairedItemName);
        return true;
    }

    @Override
    public void updateItemName(String name) {
        repairedItemName = name;
        super.updateItemName(name);
    }
}
