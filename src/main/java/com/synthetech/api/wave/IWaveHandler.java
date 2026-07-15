package com.synthetech.api.wave;

import com.synthetech.signal.WaveSignal;

import java.util.Optional;

/** A side-specific, read-only wave output. */
@FunctionalInterface
public interface IWaveHandler {
    Optional<WaveSignal> signal();

    default boolean isActive() {
        return signal().isPresent();
    }
}
