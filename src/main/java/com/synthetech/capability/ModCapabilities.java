package com.synthetech.capability;

import com.synthetech.SyntheTech;
import com.synthetech.api.wave.IWaveHandler;
import com.synthetech.block.entity.OscillatorBlockEntity;
import com.synthetech.block.entity.MixerBlockEntity;
import com.synthetech.registry.ModBlockEntities;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;

public final class ModCapabilities {
    public static final BlockCapability<IWaveHandler, @Nullable Direction> WAVE =
            BlockCapability.createSided(
                    ResourceLocation.fromNamespaceAndPath(SyntheTech.MOD_ID, "wave"),
                    IWaveHandler.class
            );

    private ModCapabilities() {
    }

    public static void register(final RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                WAVE,
                ModBlockEntities.OSCILLATOR.get(),
                OscillatorBlockEntity::waveHandler
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.OSCILLATOR.get(),
                (oscillator, side) -> oscillator.energyStorage()
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.SEPARATOR.get(),
                (separator, side) -> separator.itemHandler()
        );
        event.registerBlockEntity(
                Capabilities.EnergyStorage.BLOCK,
                ModBlockEntities.SEPARATOR.get(),
                (separator, side) -> separator.energyStorage()
        );
        event.registerBlockEntity(
                WAVE,
                ModBlockEntities.CABLE.get(),
                (cable, side) -> cable.waveHandler()
        );
        event.registerBlockEntity(
                WAVE,
                ModBlockEntities.MIXER.get(),
                MixerBlockEntity::waveHandler
        );
    }
}
