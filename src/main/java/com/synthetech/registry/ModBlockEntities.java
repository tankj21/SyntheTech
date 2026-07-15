package com.synthetech.registry;

import com.synthetech.SyntheTech;
import com.synthetech.block.entity.OscillatorBlockEntity;
import com.synthetech.block.entity.SeparatorBlockEntity;
import com.synthetech.block.entity.CableBlockEntity;
import com.synthetech.block.entity.MixerBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModBlockEntities {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SyntheTech.MOD_ID);

    public static final Supplier<BlockEntityType<OscillatorBlockEntity>> OSCILLATOR =
            BLOCK_ENTITIES.register("oscillator", () -> BlockEntityType.Builder.of(
                    OscillatorBlockEntity::new,
                    ModBlocks.OSCILLATOR.get()
            ).build(null));

    public static final Supplier<BlockEntityType<SeparatorBlockEntity>> SEPARATOR =
            BLOCK_ENTITIES.register("separator", () -> BlockEntityType.Builder.of(
                    SeparatorBlockEntity::new,
                    ModBlocks.SEPARATOR.get()
            ).build(null));

    public static final Supplier<BlockEntityType<CableBlockEntity>> CABLE =
            BLOCK_ENTITIES.register("wave_cable", () -> BlockEntityType.Builder.of(
                    CableBlockEntity::new,
                    ModBlocks.WAVE_CABLE.get()
            ).build(null));

    public static final Supplier<BlockEntityType<MixerBlockEntity>> MIXER =
            BLOCK_ENTITIES.register("mixer", () -> BlockEntityType.Builder.of(
                    MixerBlockEntity::new,
                    ModBlocks.MIXER.get()
            ).build(null));

    private ModBlockEntities() {
    }

    public static void register(final IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
    }
}
