package com.synthetech.registry;

import com.synthetech.SyntheTech;
import com.synthetech.recipe.ResonanceRecipe;
import com.synthetech.recipe.ResonanceRecipeSerializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModRecipes {
    private static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, SyntheTech.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, SyntheTech.MOD_ID);

    public static final Supplier<RecipeType<ResonanceRecipe>> RESONANCE_TYPE = TYPES.register(
            "resonance_separation",
            () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(
                    SyntheTech.MOD_ID,
                    "resonance_separation"
            ))
    );

    public static final Supplier<RecipeSerializer<ResonanceRecipe>> RESONANCE_SERIALIZER = SERIALIZERS.register(
            "resonance_separation",
            ResonanceRecipeSerializer::new
    );

    private ModRecipes() {
    }

    public static void register(final IEventBus modBus) {
        TYPES.register(modBus);
        SERIALIZERS.register(modBus);
    }
}
