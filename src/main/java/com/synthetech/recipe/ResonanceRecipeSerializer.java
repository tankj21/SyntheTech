package com.synthetech.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.synthetech.signal.WaveSignal;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;

public final class ResonanceRecipeSerializer implements RecipeSerializer<ResonanceRecipe> {
    private static final Codec<Double> TOLERANCE_CODEC = Codec.doubleRange(0.0, WaveSignal.MAX_FREQUENCY_HZ);

    public static final MapCodec<ResonanceRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("input").forGetter(ResonanceRecipe::input),
            WaveSignal.CODEC.fieldOf("required_signal").forGetter(ResonanceRecipe::requiredSignal),
            TOLERANCE_CODEC.optionalFieldOf(
                    "frequency_tolerance_hz",
                    ResonanceRecipe.DEFAULT_TOLERANCE_HZ
            ).forGetter(ResonanceRecipe::frequencyToleranceHz),
            ItemStack.CODEC.fieldOf("main_output").forGetter(ResonanceRecipe::mainOutput),
            ItemStack.OPTIONAL_CODEC.optionalFieldOf(
                    "secondary_output",
                    ItemStack.EMPTY
            ).forGetter(ResonanceRecipe::secondaryOutput)
    ).apply(instance, ResonanceRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, ResonanceRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, ResonanceRecipe::input,
            WaveSignal.STREAM_CODEC, ResonanceRecipe::requiredSignal,
            ByteBufCodecs.DOUBLE, ResonanceRecipe::frequencyToleranceHz,
            ItemStack.STREAM_CODEC, ResonanceRecipe::mainOutput,
            ItemStack.OPTIONAL_STREAM_CODEC, ResonanceRecipe::secondaryOutput,
            ResonanceRecipe::new
    );

    @Override
    public MapCodec<ResonanceRecipe> codec() {
        return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, ResonanceRecipe> streamCodec() {
        return STREAM_CODEC;
    }
}
