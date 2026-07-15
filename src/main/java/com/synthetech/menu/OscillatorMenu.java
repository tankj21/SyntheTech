package com.synthetech.menu;

import com.synthetech.registry.ModBlocks;
import com.synthetech.registry.ModMenus;
import com.synthetech.signal.Waveform;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class OscillatorMenu extends AbstractContainerMenu {
    public static final int DATA_COUNT = 4;
    public static final int ENERGY = 0;
    public static final int WAVEFORM = 1;
    public static final int FREQUENCY_MILLIHZ = 2;
    public static final int ACTIVE = 3;

    private final ContainerData data;
    private final ContainerLevelAccess access;
    private final BlockPos blockPos;

    public OscillatorMenu(
            final int containerId,
            final Inventory inventory,
            final RegistryFriendlyByteBuf extraData
    ) {
        this(
                containerId,
                inventory,
                extraData.readBlockPos(),
                ContainerLevelAccess.NULL,
                new SimpleContainerData(DATA_COUNT)
        );
    }

    public OscillatorMenu(
            final int containerId,
            final Inventory inventory,
            final BlockPos blockPos,
            final ContainerLevelAccess access,
            final ContainerData data
    ) {
        super(ModMenus.OSCILLATOR.get(), containerId);
        checkContainerDataCount(data, DATA_COUNT);
        this.blockPos = blockPos.immutable();
        this.access = access;
        this.data = data;
        addDataSlots(data);
    }

    public UiState uiState() {
        final var waveforms = Waveform.values();
        final var waveformIndex = Math.clamp(data.get(WAVEFORM), 0, waveforms.length - 1);
        return new UiState(
                data.get(ENERGY),
                waveforms[waveformIndex],
                data.get(FREQUENCY_MILLIHZ) / 1_000.0,
                data.get(ACTIVE) != 0
        );
    }

    public BlockPos blockPos() {
        return blockPos;
    }

    @Override
    public boolean stillValid(final Player player) {
        return stillValid(access, player, ModBlocks.OSCILLATOR.get());
    }

    @Override
    public ItemStack quickMoveStack(final Player player, final int index) {
        return ItemStack.EMPTY;
    }

    public record UiState(int energy, Waveform waveform, double frequencyHz, boolean active) {
    }
}
