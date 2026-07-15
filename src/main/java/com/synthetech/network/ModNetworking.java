package com.synthetech.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ModNetworking {
    private static final String PROTOCOL_VERSION = "1";

    private ModNetworking() {
    }

    public static void register(final RegisterPayloadHandlersEvent event) {
        event.registrar(PROTOCOL_VERSION).playToServer(
                SetOscillatorSettingsPayload.TYPE,
                SetOscillatorSettingsPayload.STREAM_CODEC,
                SetOscillatorSettingsPayload::handle
        );
    }
}
