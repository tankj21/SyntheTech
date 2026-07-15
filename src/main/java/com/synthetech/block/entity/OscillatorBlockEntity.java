package com.synthetech.block.entity;

import com.synthetech.api.wave.IWaveHandler;
import com.synthetech.block.OscillatorBlock;
import com.synthetech.menu.OscillatorMenu;
import com.synthetech.registry.ModBlockEntities;
import com.synthetech.signal.WaveSignal;
import com.synthetech.signal.Waveform;
import com.synthetech.wave.CableNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

public final class OscillatorBlockEntity extends BlockEntity implements MenuProvider {
    public static final int ENERGY_CAPACITY = 20_000;
    public static final int MAX_RECEIVE = 400;
    public static final int ENERGY_PER_TICK = 20;

    private static final String ENERGY_TAG = "energy";
    private static final String SIGNAL_TAG = "signal";

    private WaveSignal configuredSignal = new WaveSignal(Waveform.SINE, 440.0, 1.0, 0.0);
    private boolean active;

    private final MachineEnergyStorage energy = new MachineEnergyStorage();
    private final ContainerData menuData = new ContainerData() {
        @Override
        public int get(final int index) {
            return switch (index) {
                case OscillatorMenu.ENERGY -> energy.getEnergyStored();
                case OscillatorMenu.WAVEFORM -> configuredSignal.waveform().ordinal();
                case OscillatorMenu.FREQUENCY_MILLIHZ -> (int) Math.round(configuredSignal.frequencyHz() * 1_000.0);
                case OscillatorMenu.ACTIVE -> active ? 1 : 0;
                default -> throw new IndexOutOfBoundsException(index);
            };
        }

        @Override
        public void set(final int index, final int value) {
            // Server-authoritative view; client uses SimpleContainerData.
        }

        @Override
        public int getCount() {
            return OscillatorMenu.DATA_COUNT;
        }
    };
    private final IWaveHandler waveOutput = () -> active
            ? Optional.of(configuredSignal)
            : Optional.empty();

    public OscillatorBlockEntity(final BlockPos pos, final BlockState state) {
        super(ModBlockEntities.OSCILLATOR.get(), pos, state);
    }

    public static void serverTick(
            final Level level,
            final BlockPos pos,
            final BlockState state,
            final OscillatorBlockEntity oscillator
    ) {
        final var shouldBeActive = oscillator.energy.consume(ENERGY_PER_TICK);
        oscillator.setActive(shouldBeActive);

        if (state.getValue(OscillatorBlock.ACTIVE) != shouldBeActive) {
            level.setBlock(pos, state.setValue(OscillatorBlock.ACTIVE, shouldBeActive), Block.UPDATE_CLIENTS);
        }
    }

    public IEnergyStorage energyStorage() {
        return energy;
    }

    public @Nullable IWaveHandler waveHandler(final @Nullable Direction side) {
        final var outputSide = getBlockState().getValue(OscillatorBlock.FACING);
        return side == outputSide ? waveOutput : null;
    }

    public WaveSignal configuredSignal() {
        return configuredSignal;
    }

    public void setConfiguredSignal(final WaveSignal signal) {
        if (!configuredSignal.equals(signal)) {
            configuredSignal = signal;
            setChanged();
            invalidateOutputNetwork();
        }
    }

    public boolean isActive() {
        return active;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.synthetech.oscillator");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(
            final int containerId,
            final Inventory inventory,
            final Player player
    ) {
        return new OscillatorMenu(
                containerId,
                inventory,
                worldPosition,
                ContainerLevelAccess.create(level, worldPosition),
                menuData
        );
    }

    private void setActive(final boolean active) {
        if (this.active != active) {
            this.active = active;
            setChanged();
            invalidateOutputNetwork();
        }
    }

    private void invalidateOutputNetwork() {
        if (level instanceof ServerLevel serverLevel) {
            CableNetworkManager.get(serverLevel).invalidateCable(
                    worldPosition.relative(getBlockState().getValue(OscillatorBlock.FACING))
            );
        }
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(ENERGY_TAG, energy.getEnergyStored());
        WaveSignal.CODEC.encodeStart(NbtOps.INSTANCE, configuredSignal)
                .result()
                .ifPresent(encoded -> tag.put(SIGNAL_TAG, encoded));
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy.setStoredEnergy(tag.getInt(ENERGY_TAG));
        if (tag.contains(SIGNAL_TAG)) {
            WaveSignal.CODEC.parse(NbtOps.INSTANCE, tag.get(SIGNAL_TAG))
                    .result()
                    .ifPresent(signal -> configuredSignal = signal);
        }
        active = false;
    }

    private final class MachineEnergyStorage extends EnergyStorage {
        private MachineEnergyStorage() {
            super(ENERGY_CAPACITY, MAX_RECEIVE, 0);
        }

        private void setStoredEnergy(final int energy) {
            this.energy = Math.clamp(energy, 0, capacity);
        }

        @Override
        public int receiveEnergy(final int amount, final boolean simulate) {
            final var received = super.receiveEnergy(amount, simulate);
            if (received > 0 && !simulate) {
                OscillatorBlockEntity.this.setChanged();
            }
            return received;
        }

        private boolean consume(final int amount) {
            if (energy < amount) {
                return false;
            }
            energy -= amount;
            OscillatorBlockEntity.this.setChanged();
            return true;
        }
    }
}
