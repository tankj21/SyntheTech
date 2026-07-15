package com.synthetech.signal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Objects;

/**
 * A value object containing signal state only. Registry IDs, channel IDs and
 * machine ownership deliberately belong to their respective domain objects.
 */
public record WaveSignal(
        Waveform waveform,
        double frequencyHz,
        double amplitude,
        double phaseShiftRadians
) {
    public static final double MAX_FREQUENCY_HZ = 1_000_000.0;

    private static final Codec<Double> FREQUENCY_CODEC = Codec.doubleRange(0.0, MAX_FREQUENCY_HZ);
    private static final Codec<Double> AMPLITUDE_CODEC = Codec.doubleRange(0.0, 1.0);
    private static final Codec<Double> PHASE_CODEC = Codec.DOUBLE.validate(value -> Double.isFinite(value)
            ? DataResult.success(value)
            : DataResult.error(() -> "phase_shift_radians must be finite"));

    public static final Codec<WaveSignal> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Waveform.CODEC.fieldOf("waveform").forGetter(WaveSignal::waveform),
            FREQUENCY_CODEC.fieldOf("frequency_hz").forGetter(WaveSignal::frequencyHz),
            AMPLITUDE_CODEC.fieldOf("amplitude").forGetter(WaveSignal::amplitude),
            PHASE_CODEC.fieldOf("phase_shift_radians").forGetter(WaveSignal::phaseShiftRadians)
    ).apply(instance, WaveSignal::new));

    public static final StreamCodec<ByteBuf, WaveSignal> STREAM_CODEC = StreamCodec.composite(
            Waveform.STREAM_CODEC, WaveSignal::waveform,
            ByteBufCodecs.DOUBLE, WaveSignal::frequencyHz,
            ByteBufCodecs.DOUBLE, WaveSignal::amplitude,
            ByteBufCodecs.DOUBLE, WaveSignal::phaseShiftRadians,
            WaveSignal::new
    );

    public WaveSignal {
        Objects.requireNonNull(waveform, "waveform");
        requireFiniteInRange(frequencyHz, 0.0, MAX_FREQUENCY_HZ, "frequencyHz");
        requireFiniteInRange(amplitude, 0.0, 1.0, "amplitude");
        if (!Double.isFinite(phaseShiftRadians)) {
            throw new IllegalArgumentException("phaseShiftRadians must be finite");
        }
    }

    public static WaveSignal silent(final Waveform waveform) {
        return new WaveSignal(waveform, 0.0, 0.0, 0.0);
    }

    public WaveSignal withPhaseShift(final double radians) {
        return new WaveSignal(waveform, frequencyHz, amplitude, radians);
    }

    public double normalizedPhaseShift() {
        final var turn = 2.0 * Math.PI;
        final var remainder = phaseShiftRadians % turn;
        return remainder < 0.0 ? remainder + turn : remainder;
    }

    private static void requireFiniteInRange(
            final double value,
            final double min,
            final double max,
            final String name
    ) {
        if (!Double.isFinite(value) || value < min || value > max) {
            throw new IllegalArgumentException("%s must be finite and in [%s, %s]: %s"
                    .formatted(name, min, max, value));
        }
    }
}
