package com.synthetech.signal;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Arrays;
import java.util.Locale;

public enum Waveform {
    SINE("sine"),
    SQUARE("square"),
    TRIANGLE("triangle"),
    SAWTOOTH("sawtooth"),
    NOISE("noise");

    public static final Codec<Waveform> CODEC = Codec.STRING.comapFlatMap(
            Waveform::decode,
            Waveform::serializedName
    );

    public static final StreamCodec<ByteBuf, Waveform> STREAM_CODEC =
            ByteBufCodecs.STRING_UTF8.map(Waveform::fromSerializedName, Waveform::serializedName);

    private final String serializedName;

    Waveform(final String serializedName) {
        this.serializedName = serializedName;
    }

    public String serializedName() {
        return serializedName;
    }

    public static Waveform fromSerializedName(final String name) {
        return Arrays.stream(values())
                .filter(value -> value.serializedName.equals(name.toLowerCase(Locale.ROOT)))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown waveform: " + name));
    }

    private static DataResult<Waveform> decode(final String name) {
        try {
            return DataResult.success(fromSerializedName(name));
        } catch (final IllegalArgumentException exception) {
            return DataResult.error(exception::getMessage);
        }
    }
}
