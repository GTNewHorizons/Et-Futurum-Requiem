package ganymedes01.etfuturum.items;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.world.World;

public class ItemHoneyBottle extends BaseItem {

    public ItemHoneyBottle() {
        setNames("honey_bottle");
        setContainerItem(Items.glass_bottle);
        setMaxStackSize(16);
    }

    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) {
            player.removePotionEffect(Potion.poison.id);
        }
        if (player.capabilities.isCreativeMode) {
            return stack;
        }
        ItemStack emptyBottle = new ItemStack(Items.glass_bottle);
        if (--stack.stackSize <= 0) {
            return emptyBottle;
        }
        if (!player.inventory.addItemStackToInventory(emptyBottle) && !world.isRemote) {
            player.dropPlayerItemWithRandomChoice(emptyBottle, false);
        }
        return stack;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 32;
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.drink;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack itemStackIn, World worldIn, EntityPlayer player) {
        player.setItemInUse(itemStackIn, this.getMaxItemUseDuration(itemStackIn));
        return itemStackIn;
    }
}
