package ganymedes01.etfuturum.recipes.crafting;

import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.RecipeFireworks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/**
 * Vanilla firework crafting, except that rockets come in threes and keep their flight time without a star.
 */
public class RecipeFixedFireworks extends RecipeFireworks {

    @Override
    public boolean matches(InventoryCrafting grid, World world) {
        if (!super.matches(grid, world)) {
            return false;
        }

        ItemStack result = this.field_92102_a;
        if (result.getItem() == Items.fireworks) {
            result.stackSize = 3;

            NBTTagCompound tag = result.getTagCompound();
            NBTTagCompound fireworks = tag.getCompoundTag("Fireworks");
            fireworks.setByte("Flight", (byte) countGunpowder(grid));
            if (fireworks.getTagList("Explosions", 10)
                .tagCount() == 0) {
                fireworks.removeTag("Explosions");
            }
            tag.setTag("Fireworks", fireworks);
        }
        return true;
    }

    private static int countGunpowder(InventoryCrafting grid) {
        int count = 0;
        for (int slot = 0; slot < grid.getSizeInventory(); slot++) {
            ItemStack stack = grid.getStackInSlot(slot);
            if (stack != null && stack.getItem() == Items.gunpowder) {
                count++;
            }
        }
        return count;
    }
}
