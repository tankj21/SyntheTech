package com.synthetech.block.entity;

import com.synthetech.api.wave.IWaveHandler;
import com.synthetech.registry.ModBlockEntities;
import com.synthetech.wave.CableNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;

public final class CableBlockEntity extends BlockEntity {
    private final IWaveHandler waveHandler = () -> level instanceof ServerLevel serverLevel
            ? CableNetworkManager.get(serverLevel).signalAt(worldPosition)
            : Optional.empty();

    public CableBlockEntity(final BlockPos pos, final BlockState state) {
        super(ModBlockEntities.CABLE.get(), pos, state);
    }

    public IWaveHandler waveHandler() {
        return waveHandler;
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel serverLevel) {
            CableNetworkManager.get(serverLevel).invalidateAround(worldPosition);
        }
    }

    @Override
    public void setRemoved() {
        if (level instanceof ServerLevel serverLevel) {
            CableNetworkManager.get(serverLevel).forget(worldPosition);
        }
        super.setRemoved();
    }
}
