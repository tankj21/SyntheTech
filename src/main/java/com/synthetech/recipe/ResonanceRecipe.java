package com.synthetech.recipe;

import com.synthetech.registry.ModRecipes;
import com.synthetech.signal.WaveSignal;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ResonanceRecipe implements Recipe<ResonanceRecipeInput> {
    public static final double DEFAULT_TOLERANCE_HZ = 5.0;

    private final Ingredient input;
    private final WaveSignal requiredSignal;
    private final double frequencyToleranceHz;
    private final ItemStack mainOutput;
    private final ItemStack secondaryOutput;

    public ResonanceRecipe(
            final Ingredient input,
            final WaveSignal requiredSignal,
            final double frequencyToleranceHz,
            final ItemStack mainOutput,
            final ItemStack secondaryOutput
    ) {
        this.input = input;
        this.requiredSignal = requiredSignal;
        this.frequencyToleranceHz = frequencyToleranceHz;
        this.mainOutput = mainOutput;
        this.secondaryOutput = secondaryOutput;
    }

    @Override
    public boolean matches(final ResonanceRecipeInput input, final Level level) {
        return this.input.test(input.item()) && matchesSignal(input.signal());
    }

    public boolean matchesSignal(final @Nullable WaveSignal received) {
        return received != null
                && received.waveform() == requiredSignal.waveform()
                && Math.abs(received.frequencyHz() - requiredSignal.frequencyHz()) <= frequencyToleranceHz;
    }

    @Override
    public ItemStack assemble(final ResonanceRecipeInput input, final HolderLookup.Provider registries) {
        return mainOutput.copy();
    }

    @Override
    public ItemStack getResultItem(final HolderLookup.Provider registries) {
        return mainOutput;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        final var ingredients = NonNullList.<Ingredient>create();
        ingredients.add(input);
        return ingredients;
    }

    @Override
    public boolean canCraftInDimensions(final int width, final int height) {
        return width * height >= 1;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.RESONANCE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.RESONANCE_TYPE.get();
    }

    public Ingredient input() {
        return input;
    }

    public WaveSignal requiredSignal() {
        return requiredSignal;
    }

    public double frequencyToleranceHz() {
        return frequencyToleranceHz;
    }

    public ItemStack mainOutput() {
        return mainOutput;
    }

    public ItemStack secondaryOutput() {
        return secondaryOutput;
    }
}
