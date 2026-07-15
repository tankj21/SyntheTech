package com.synthetech.registry;

import com.synthetech.SyntheTech;
import com.synthetech.signal.WaveSignal;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModDataComponents {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, SyntheTech.MOD_ID);

    public static final Supplier<DataComponentType<WaveSignal>> WAVE_SIGNAL =
            COMPONENTS.registerComponentType("wave_signal", builder -> builder
                    .persistent(WaveSignal.CODEC)
                    .networkSynchronized(WaveSignal.STREAM_CODEC));

    private ModDataComponents() {
    }

    public static void register(final IEventBus modBus) {
        COMPONENTS.register(modBus);
    }
}
