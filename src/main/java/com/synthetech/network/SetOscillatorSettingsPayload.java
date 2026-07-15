package com.synthetech.network;

import com.synthetech.SyntheTech;
import com.synthetech.block.entity.OscillatorBlockEntity;
import com.synthetech.menu.OscillatorMenu;
import com.synthetech.signal.WaveSignal;
import com.synthetech.signal.Waveform;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SetOscillatorSettingsPayload(
        BlockPos pos,
        Waveform waveform,
        double frequencyHz
) implements CustomPacketPayload {
    public static final Type<SetOscillatorSettingsPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(SyntheTech.MOD_ID, "set_oscillator_settings")
    );

    public static final StreamCodec<ByteBuf, SetOscillatorSettingsPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, SetOscillatorSettingsPayload::pos,
            Waveform.STREAM_CODEC, SetOscillatorSettingsPayload::waveform,
            ByteBufCodecs.DOUBLE, SetOscillatorSettingsPayload::frequencyHz,
            SetOscillatorSettingsPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(
            final SetOscillatorSettingsPayload payload,
            final IPayloadContext context
    ) {
        if (!(context.player() instanceof ServerPlayer player)
                || !(player.containerMenu instanceof OscillatorMenu menu)
                || !menu.blockPos().equals(payload.pos)
                || !menu.stillValid(player)
                || !isValidFrequency(payload.frequencyHz)
                || player.distanceToSqr(Vec3.atCenterOf(payload.pos)) > 64.0
                || !player.level().isLoaded(payload.pos)) {
            return;
        }

        if (player.level().getBlockEntity(payload.pos) instanceof OscillatorBlockEntity oscillator) {
            final var current = oscillator.configuredSignal();
            oscillator.setConfiguredSignal(new WaveSignal(
                    payload.waveform,
                    payload.frequencyHz,
                    current.amplitude(),
                    current.phaseShiftRadians()
            ));
        }
    }

    private static boolean isValidFrequency(final double frequencyHz) {
        return Double.isFinite(frequencyHz)
                && frequencyHz >= 0.0
                && frequencyHz <= WaveSignal.MAX_FREQUENCY_HZ;
    }
}
