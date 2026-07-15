package com.synthetech.recipe;

import com.synthetech.signal.WaveSignal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import org.jetbrains.annotations.Nullable;

public record ResonanceRecipeInput(ItemStack item, @Nullable WaveSignal signal) implements RecipeInput {
    @Override
    public ItemStack getItem(final int slot) {
        if (slot != 0) {
            throw new IllegalArgumentException("No item for slot " + slot);
        }
        return item;
    }

    @Override
    public int size() {
        return 1;
    }
}
