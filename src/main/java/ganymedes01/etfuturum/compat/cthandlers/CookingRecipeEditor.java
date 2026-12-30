package ganymedes01.etfuturum.compat.cthandlers;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;

import ganymedes01.etfuturum.compat.CompatCraftTweaker;
import ganymedes01.etfuturum.core.utils.ItemStackMap;
import ganymedes01.etfuturum.core.utils.ItemStackSet;
import minetweaker.IUndoableAction;
import minetweaker.MineTweakerAPI;
import minetweaker.api.item.IIngredient;
import minetweaker.api.item.IItemStack;
import minetweaker.mc1710.item.MCItemStack;

/** Lets scripts change the recipes of the blast furnace or the smoker. */
class CookingRecipeEditor {

    private final String machine;
    private final ItemStackMap<ItemStack> results;
    private final ItemStackMap<Float> experience;
    private final ItemStackSet blocked;

    CookingRecipeEditor(String machine, ItemStackMap<ItemStack> results, ItemStackMap<Float> experience,
        ItemStackSet blocked) {
        this.machine = machine;
        this.results = results;
        this.experience = experience;
        this.blocked = blocked;
    }

    void add(IItemStack output, IIngredient input, double xp) {
        if (output == null || input == null || input.getItems() == null) {
            MineTweakerAPI.logError("Cannot turn " + input + " into a " + machine + " recipe");
            return;
        }
        ItemStack result = CompatCraftTweaker.getItemStack(output);
        ItemStack[] inputs = CompatCraftTweaker.getItemStacks(input.getItems());
        String what = " " + machine + " recipe for " + input;
        MineTweakerAPI.apply(new Edit("Adding" + what, "Removing" + what, edit -> {
            for (ItemStack stack : inputs) {
                edit.put(results, stack, result);
                edit.remove(blocked, stack);
            }
            edit.put(experience, result, (float) xp);
        }));
    }

    /** @param input null for every recipe with this output */
    void remove(IItemStack output, IIngredient input) {
        if (output == null) throw new IllegalArgumentException("output cannot be null");

        ItemStackMap<ItemStack> all = new ItemStackMap<>();
        all.putAll(
            FurnaceRecipes.smelting()
                .getSmeltingList());
        all.putAll(results);
        List<ItemStack> inputs = new ArrayList<>();
        all.forEach((stack, result) -> {
            if (!blocked.contains(stack) && output.matches(new MCItemStack(result))
                && (input == null || input.matches(new MCItemStack(stack)))) {
                inputs.add(stack);
            }
        });
        if (inputs.isEmpty()) {
            MineTweakerAPI.logWarning("No " + machine + " recipes for " + output);
            return;
        }

        String what = " " + inputs.size() + " " + machine + " recipes";
        MineTweakerAPI.apply(new Edit("Removing" + what, "Restoring" + what, edit -> {
            for (ItemStack stack : inputs) {
                edit.remove(experience, edit.remove(results, stack));
                edit.put(blocked, stack, stack);
            }
        }));
    }

    /** Remembers what each change replaced, so that a script reload brings back exactly that. */
    private static class Edit implements IUndoableAction {

        private final String description;
        private final String undoDescription;
        private final Consumer<Edit> changes;
        private final Deque<Runnable> undo = new ArrayDeque<>();

        Edit(String description, String undoDescription, Consumer<Edit> changes) {
            this.description = description;
            this.undoDescription = undoDescription;
            this.changes = changes;
        }

        <T> void put(ItemStackMap<T> map, ItemStack key, T value) {
            T before = map.put(key, value);
            undo.push(before == null ? () -> map.remove(key) : () -> map.put(key, before));
        }

        <T> T remove(ItemStackMap<T> map, ItemStack key) {
            T before = map.remove(key);
            if (before != null) undo.push(() -> map.put(key, before));
            return before;
        }

        @Override
        public void apply() {
            changes.accept(this);
        }

        @Override
        public boolean canUndo() {
            return true;
        }

        @Override
        public void undo() {
            while (!undo.isEmpty()) {
                undo.pop()
                    .run();
            }
        }

        @Override
        public String describe() {
            return description;
        }

        @Override
        public String describeUndo() {
            return undoDescription;
        }

        @Override
        public Object getOverrideKey() {
            return null;
        }
    }
}
