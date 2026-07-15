package com.synthetech.wave;

import com.synthetech.block.CableBlock;
import com.synthetech.capability.ModCapabilities;
import com.synthetech.signal.WaveSignal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;

/** Server-thread-only, derived cache. Nothing here needs persistence. */
public final class CableNetworkManager {
    private static final int MAX_NETWORK_SIZE = 16_384;
    private static final Map<ServerLevel, CableNetworkManager> INSTANCES =
            Collections.synchronizedMap(new WeakHashMap<>());

    private final ServerLevel level;
    private final Map<BlockPos, NetworkCache> membership = new HashMap<>();

    private CableNetworkManager(final ServerLevel level) {
        this.level = level;
    }

    public static CableNetworkManager get(final ServerLevel level) {
        return INSTANCES.computeIfAbsent(level, CableNetworkManager::new);
    }

    public Optional<WaveSignal> signalAt(final BlockPos cablePos) {
        if (!(level.getBlockState(cablePos).getBlock() instanceof CableBlock)) {
            membership.remove(cablePos);
            return Optional.empty();
        }

        final var cached = membership.get(cablePos);
        return cached != null && cached.valid
                ? cached.signal
                : rebuild(cablePos);
    }

    public void invalidateAround(final BlockPos changedPos) {
        invalidate(membership.get(changedPos));
        for (final var direction : Direction.values()) {
            invalidate(membership.get(changedPos.relative(direction)));
        }
    }

    public void invalidateCable(final BlockPos cablePos) {
        invalidate(membership.get(cablePos));
    }

    public void forget(final BlockPos cablePos) {
        invalidate(membership.remove(cablePos));
    }

    private Optional<WaveSignal> rebuild(final BlockPos start) {
        final var queue = new ArrayDeque<BlockPos>();
        final Set<BlockPos> cables = new HashSet<>();
        final var sources = new ArrayList<SignalSource>();
        queue.add(start.immutable());

        while (!queue.isEmpty() && cables.size() < MAX_NETWORK_SIZE) {
            final var cablePos = queue.removeFirst();
            if (!cables.add(cablePos)
                    || !level.hasChunkAt(cablePos)
                    || !(level.getBlockState(cablePos).getBlock() instanceof CableBlock)) {
                continue;
            }

            for (final var direction : Direction.values()) {
                final var neighborPos = cablePos.relative(direction);
                if (!level.hasChunkAt(neighborPos)) {
                    continue;
                }

                if (level.getBlockState(neighborPos).getBlock() instanceof CableBlock) {
                    if (!cables.contains(neighborPos)) {
                        queue.addLast(neighborPos.immutable());
                    }
                    continue;
                }

                final var handler = level.getCapability(
                        ModCapabilities.WAVE,
                        neighborPos,
                        direction.getOpposite()
                );
                if (handler != null) {
                    handler.signal().ifPresent(signal -> sources.add(
                            new SignalSource(neighborPos.immutable(), direction.getOpposite(), signal)
                    ));
                }
            }
        }

        final var signal = sources.stream()
                .max(Comparator.comparingDouble((SignalSource source) -> source.signal.amplitude())
                        .thenComparingLong(source -> -source.pos.asLong())
                        .thenComparingInt(source -> -source.side.ordinal()))
                .map(SignalSource::signal);
        final var network = new NetworkCache(signal);
        cables.forEach(pos -> membership.put(pos, network));
        return signal;
    }

    private static void invalidate(final NetworkCache network) {
        if (network != null) {
            network.valid = false;
        }
    }

    private record SignalSource(BlockPos pos, Direction side, WaveSignal signal) {
    }

    private static final class NetworkCache {
        private final Optional<WaveSignal> signal;
        private boolean valid = true;

        private NetworkCache(final Optional<WaveSignal> signal) {
            this.signal = signal;
        }
    }
}
