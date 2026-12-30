package ganymedes01.etfuturum.compat.cthandlers;

import ganymedes01.etfuturum.recipes.BlastFurnaceRecipes;
import minetweaker.api.item.IIngredient;
import minetweaker.api.item.IItemStack;
import stanhebben.zenscript.annotations.ZenClass;
import stanhebben.zenscript.annotations.ZenMethod;

/**
 * The output comes first, then the input:
 * mods.etfuturum.blastFurnace.addRecipe(<minecraft:gold_block>, <minecraft:iron_block>, 4.0D);
 * mods.etfuturum.blastFurnace.remove(<minecraft:gold_ingot>, <minecraft:gold_ore>);
 */
@ZenClass("mods.etfuturum.blastFurnace")
public class CTBlastFurnace {

    private static final CookingRecipeEditor RECIPES = new CookingRecipeEditor(
        "blast furnace",
        BlastFurnaceRecipes.smelting().smeltingList,
        BlastFurnaceRecipes.smelting().experienceList,
        BlastFurnaceRecipes.smelting().smeltingBlacklist);

    @ZenMethod
    public static void addRecipe(IItemStack output, IIngredient input) {
        RECIPES.add(output, input, 0);
    }

    @ZenMethod
    public static void addRecipe(IItemStack output, IIngredient input, double xp) {
        RECIPES.add(output, input, xp);
    }

    @ZenMethod
    public static void remove(IItemStack output) {
        RECIPES.remove(output, null);
    }

    @ZenMethod
    public static void remove(IItemStack output, IIngredient input) {
        RECIPES.remove(output, input);
    }
}
