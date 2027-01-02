package ganymedes01.etfuturum.enchantment;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;

import baubles.api.BaublesApi;
import baubles.common.container.InventoryBaubles;
import ganymedes01.etfuturum.ModEnchantments;
import ganymedes01.etfuturum.compat.ModsList;
import ganymedes01.etfuturum.configuration.configs.ConfigEnchantsPotions;
import ganymedes01.etfuturum.configuration.configs.ConfigModCompat;

public class Mending extends Enchantment {

    /** The held item and the armour, see {@link EntityPlayer#getEquipmentInSlot}. */
    private static final int EQUIPMENT_SLOTS = 5;
    private static final int DAMAGE_PER_XP = 2;

    public Mending() {
        super(ConfigEnchantsPotions.mendingID, 1, EnumEnchantmentType.breakable);
        Enchantment.addToBookList(this);
        setName("mending");
    }

    @Override
    public int getMinEnchantability(int level) {
        return 25;
    }

    @Override
    public int getMaxEnchantability(int level) {
        return 75;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack) {
        return stack != null && stack.getItem() == Items.book;
    }

    /** Repairs what the player holds and wears, in random order, and leaves the rest of the XP in the orb. */
    public static void repairGear(EntityPlayer player, EntityXPOrb orb) {
        IInventory baubles = ConfigModCompat.baublesMending && ModsList.BAUBLES.isLoaded()
            ? BaublesApi.getBaubles(player)
            : null;
        List<Integer> slots = new ArrayList<>();
        for (int slot = 0; slot < EQUIPMENT_SLOTS + (baubles == null ? 0 : baubles.getSizeInventory()); slot++) {
            if (canRepair(getStack(player, baubles, slot))) slots.add(slot);
        }
        Collections.shuffle(slots, player.getRNG());

        for (int slot : slots) {
            if (orb.xpValue <= 0) return;
            ItemStack stack = getStack(player, baubles, slot);
            int repaired = Math.min(orb.xpValue * DAMAGE_PER_XP, stack.getItemDamage());
            stack.setItemDamage(stack.getItemDamage() - repaired);
            orb.xpValue -= repaired / DAMAGE_PER_XP;
            if (slot >= EQUIPMENT_SLOTS) ((InventoryBaubles) baubles).syncSlotToClients(slot - EQUIPMENT_SLOTS);
        }
    }

    private static ItemStack getStack(EntityPlayer player, IInventory baubles, int slot) {
        return slot < EQUIPMENT_SLOTS ? player.getEquipmentInSlot(slot)
            : baubles.getStackInSlot(slot - EQUIPMENT_SLOTS);
    }

    private static boolean canRepair(ItemStack stack) {
        return EnchantmentHelper.getEnchantmentLevel(ModEnchantments.mending.effectId, stack) > 0
            && stack.isItemDamaged()
            && stack.getItem()
                .isRepairable();
    }
}
