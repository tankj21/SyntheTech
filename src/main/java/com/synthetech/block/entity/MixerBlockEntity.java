package com.synthetech.block.entity;

import com.synthetech.api.wave.IWaveHandler;
import com.synthetech.block.MixerBlock;
import com.synthetech.capability.ModCapabilities;
import com.synthetech.registry.ModBlockEntities;
import com.synthetech.signal.WaveSignal;
import com.synthetech.wave.CableNetworkManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class MixerBlockEntity extends BlockEntity {
    private static final double CANCELLATION_FREQUENCY_EPSILON_HZ = 0.001;
    private static final double CANCELLATION_PHASE_EPSILON_RADIANS = Math.toRadians(0.5);
    private static final double SILENCE_EPSILON = 1.0e-6;
    private static final String MODE_TAG = "mode";

    private List<WaveSignal> previousInputs = List.of();
    private Optional<WaveSignal> output = Optional.empty();
    private SynthesisMode mode = SynthesisMode.ADDITIVE;
    private final IWaveHandler outputHandler = () -> output;

    public MixerBlockEntity(final BlockPos pos, final BlockState state) {
        super(ModBlockEntities.MIXER.get(), pos, state);
    }

    public static void serverTick(
            final Level level,
            final BlockPos pos,
            final BlockState state,
            final MixerBlockEntity mixer
    ) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        final var outputSide = state.getValue(MixerBlock.FACING);
        final var inputs = new ArrayList<WaveSignal>(4);

        for (final var direction : Direction.values()) {
            if (!isInputSide(direction, outputSide)) {
                continue;
            }

            final var handler = serverLevel.getCapability(
                    ModCapabilities.WAVE,
                    pos.relative(direction),
                    direction.getOpposite()
            );
            if (handler != null) {
                handler.signal().ifPresent(inputs::add);
            }
        }

        final List<WaveSignal> immutableInputs = List.copyOf(inputs);
        if (immutableInputs.equals(mixer.previousInputs)) {
            return;
        }

        mixer.previousInputs = immutableInputs;
        final var nextOutput = mixer.synthesizeAll(immutableInputs);
        if (!nextOutput.equals(mixer.output)) {
            mixer.output = nextOutput;
            mixer.setChanged();
            CableNetworkManager.get(serverLevel).invalidateCable(pos.relative(outputSide));
        }
    }

    public Optional<WaveSignal> synthesize(final WaveSignal a, final WaveSignal b) {
        return switch (mode) {
            case ADDITIVE -> Optional.of(additive(a, b));
            case PHASE_CANCELLATION -> phaseCancellation(a, b);
        };
    }

    public @Nullable IWaveHandler waveHandler(final @Nullable Direction side) {
        return side == getBlockState().getValue(MixerBlock.FACING) ? outputHandler : null;
    }

    public SynthesisMode mode() {
        return mode;
    }

    public void setMode(final SynthesisMode mode) {
        if (this.mode == mode) {
            return;
        }
        this.mode = mode;
        previousInputs = List.of();
        setChanged();
        if (level instanceof ServerLevel serverLevel) {
            CableNetworkManager.get(serverLevel).invalidateCable(
                    worldPosition.relative(getBlockState().getValue(MixerBlock.FACING))
            );
        }
    }

    private Optional<WaveSignal> synthesizeAll(final List<WaveSignal> inputs) {
        if (inputs.isEmpty()) {
            return Optional.empty();
        }

        var result = Optional.of(inputs.getFirst());
        for (final var input : inputs.subList(1, inputs.size())) {
            result = result.isPresent()
                    ? synthesize(result.orElseThrow(), input)
                    : Optional.of(input);
        }
        return result;
    }

    private static WaveSignal additive(final WaveSignal a, final WaveSignal b) {
        final var dominantWaveform = a.amplitude() >= b.amplitude() ? a.waveform() : b.waveform();
        return new WaveSignal(
                a.waveform() == b.waveform() ? a.waveform() : dominantWaveform,
                Math.min(a.frequencyHz() + b.frequencyHz(), WaveSignal.MAX_FREQUENCY_HZ),
                Math.min(a.amplitude() + b.amplitude(), 1.0),
                normalizePhase(a.phaseShiftRadians() + b.phaseShiftRadians())
        );
    }

    private static Optional<WaveSignal> phaseCancellation(final WaveSignal a, final WaveSignal b) {
        final var phaseDelta = Math.abs(Math.IEEEremainder(
                a.phaseShiftRadians() - b.phaseShiftRadians(),
                2.0 * Math.PI
        ));
        final var cancels = a.waveform() == b.waveform()
                && Math.abs(a.frequencyHz() - b.frequencyHz()) <= CANCELLATION_FREQUENCY_EPSILON_HZ
                && Math.abs(phaseDelta - Math.PI) <= CANCELLATION_PHASE_EPSILON_RADIANS;

        if (!cancels) {
            return Optional.of(additive(a, b));
        }

        final var remainingAmplitude = Math.abs(a.amplitude() - b.amplitude());
        if (remainingAmplitude <= SILENCE_EPSILON) {
            return Optional.empty();
        }

        final var dominant = a.amplitude() >= b.amplitude() ? a : b;
        return Optional.of(new WaveSignal(
                dominant.waveform(),
                (a.frequencyHz() + b.frequencyHz()) / 2.0,
                remainingAmplitude,
                normalizePhase(dominant.phaseShiftRadians())
        ));
    }

    private static boolean isInputSide(final Direction side, final Direction outputSide) {
        return side != outputSide && side != Direction.DOWN;
    }

    private static double normalizePhase(final double phase) {
        final var turn = 2.0 * Math.PI;
        final var remainder = phase % turn;
        return remainder < 0.0 ? remainder + turn : remainder;
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString(MODE_TAG, mode.name().toLowerCase(Locale.ROOT));
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mode = SynthesisMode.fromSerializedName(tag.getString(MODE_TAG));
        previousInputs = List.of();
        output = Optional.empty();
    }

    public enum SynthesisMode {
        ADDITIVE,
        PHASE_CANCELLATION;

        private static SynthesisMode fromSerializedName(final String name) {
            for (final var value : values()) {
                if (value.name().equalsIgnoreCase(name)) {
                    return value;
                }
            }
            return ADDITIVE;
        }
    }
}
