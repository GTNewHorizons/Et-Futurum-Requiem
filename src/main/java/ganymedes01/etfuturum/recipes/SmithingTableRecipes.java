package ganymedes01.etfuturum.recipes;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;

import ganymedes01.etfuturum.ModItems;
import ganymedes01.etfuturum.configuration.configs.ConfigBlocksItems;

public class SmithingTableRecipes {

    private static final SmithingTableRecipes instance = new SmithingTableRecipes();
    private final List<SmithingTableRecipe> recipes = new ArrayList<>();

    public static SmithingTableRecipes getInstance() {
        return instance;
    }

    public static void init() {
        if (ConfigBlocksItems.enableNetherite) {
            SmithingTableRecipes.getInstance()
                .addRecipe(
                    new ItemStack(ModItems.NETHERITE_PICKAXE.get()),
                    "ingotNetherite",
                    new ItemStack(Items.diamond_pickaxe, 1, OreDictionary.WILDCARD_VALUE));
            SmithingTableRecipes.getInstance()
                .addRecipe(
                    new ItemStack(ModItems.NETHERITE_AXE.get()),
                    "ingotNetherite",
                    new ItemStack(Items.diamond_axe, 1, OreDictionary.WILDCARD_VALUE));
            SmithingTableRecipes.getInstance()
                .addRecipe(
                    new ItemStack(ModItems.NETHERITE_SPADE.get()),
                    "ingotNetherite",
                    new ItemStack(Items.diamond_shovel, 1, OreDictionary.WILDCARD_VALUE));
            SmithingTableRecipes.getInstance()
                .addRecipe(
                    new ItemStack(ModItems.NETHERITE_SWORD.get()),
                    "ingotNetherite",
                    new ItemStack(Items.diamond_sword, 1, OreDictionary.WILDCARD_VALUE));
            SmithingTableRecipes.getInstance()
                .addRecipe(
                    new ItemStack(ModItems.NETHERITE_HOE.get()),
                    "ingotNetherite",
                    new ItemStack(Items.diamond_hoe, 1, OreDictionary.WILDCARD_VALUE));

            SmithingTableRecipes.getInstance()
                .addRecipe(
                    new ItemStack(ModItems.NETHERITE_HELMET.get()),
                    "ingotNetherite",
                    new ItemStack(Items.diamond_helmet, 1, OreDictionary.WILDCARD_VALUE));
            SmithingTableRecipes.getInstance()
                .addRecipe(
                    new ItemStack(ModItems.NETHERITE_CHESTPLATE.get()),
                    "ingotNetherite",
                    new ItemStack(Items.diamond_chestplate, 1, OreDictionary.WILDCARD_VALUE));
            SmithingTableRecipes.getInstance()
                .addRecipe(
                    new ItemStack(ModItems.NETHERITE_LEGGINGS.get()),
                    "ingotNetherite",
                    new ItemStack(Items.diamond_leggings, 1, OreDictionary.WILDCARD_VALUE));
            SmithingTableRecipes.getInstance()
                .addRecipe(
                    new ItemStack(ModItems.NETHERITE_BOOTS.get()),
                    "ingotNetherite",
                    new ItemStack(Items.diamond_boots, 1, OreDictionary.WILDCARD_VALUE));
        }
    }

    public void addRecipe(ItemStack result, Object materialSlot, Object toolSlot) {
        instance.recipes.add(new SmithingTableRecipe(toolSlot, materialSlot, result, true));
    }

    public void addRecipeNoNBT(ItemStack result, Object materialSlot, Object toolSlot) {
        instance.recipes.add(new SmithingTableRecipe(toolSlot, materialSlot, result, false));
    }

    public void addRecipe(SmithingTableRecipe recipe) {
        instance.recipes.add(recipe);
    }

    public List<SmithingTableRecipe> getRecipes() {
        return recipes;
    }

    public ItemStack findMatchingRecipe(InventoryCrafting p_82787_1_, World p_82787_2_) {
        for (SmithingTableRecipe recipe : this.recipes) {
            if (recipe.matches(p_82787_1_, p_82787_2_)) {
                return recipe.getCraftingResult(p_82787_1_);
            }
        }

        return null;
    }

    public static class SmithingTableRecipe implements IRecipe {

        /**
         * Should we copy the NBT values from the tool slot?
         */
        private final boolean copyNBT;
        private final Object input;
        private final Object material;
        private final ItemStack output;

        public SmithingTableRecipe(Object toolSlot, Object materialSlot, ItemStack result, boolean copy) {
            input = asIngredient(toolSlot);
            material = asIngredient(materialSlot);
            output = result;
            copyNBT = copy;
        }

        /** An item stack, or the ore dictionary's own list, so that ores registered later count too. */
        private static Object asIngredient(Object given) {
            if (given instanceof String) return OreDictionary.getOres((String) given);
            if (given instanceof Block) return new ItemStack((Block) given, 1, OreDictionary.WILDCARD_VALUE);
            if (given instanceof Item) return new ItemStack((Item) given);
            if (given instanceof ItemStack) return ((ItemStack) given).copy();
            throw new IllegalArgumentException(
                "A smithing table recipe needs an item, a block, an item stack or an ore dictionary name, not "
                    + given);
        }

        @SuppressWarnings("unchecked")
        private static boolean accepts(Object ingredient, ItemStack stack) {
            if (ingredient instanceof ItemStack) {
                return OreDictionary.itemMatches((ItemStack) ingredient, stack, false);
            }
            for (ItemStack ore : (List<ItemStack>) ingredient) {
                if (OreDictionary.itemMatches(ore, stack, false)) return true;
            }
            return false;
        }

        // TODO: Check if vanilla copies the whole tag compound or just the name and enchantments.
        @Override
        public ItemStack getCraftingResult(InventoryCrafting var1) {
            ItemStack stack = output.copy();
            if (copyNBT) {
                ItemStack toCopy = var1.getStackInSlot(0);
                if (toCopy.hasTagCompound()) {
                    stack.setTagCompound(
                        (NBTTagCompound) toCopy.getTagCompound()
                            .copy());
                }
                if (toCopy.isItemStackDamageable() && stack.isItemStackDamageable()) {
                    stack.setItemDamage(toCopy.getItemDamage());
                }
            }
            return stack;
        }

        /**
         * Returns the size of the recipe area
         */
        @Override
        public int getRecipeSize() {
            return 2;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return output;
        }

        public Object getInputItem() {
            return input;
        }

        public Object getMaterial() {
            return material;
        }

        /**
         * Used to check if a recipe matches current crafting inventory
         */
        @Override
        public boolean matches(InventoryCrafting inv, World world) {
            return accepts(input, inv.getStackInSlot(0)) && accepts(material, inv.getStackInSlot(1));
        }
    }
}
