package com.magmaguy.freeminecraftmodels.packets;

import net.minecraft.network.protocol.BundlerInfo;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Collects what a thread has to tell each player and sends it as one bundle. The server flushes every packet that does not
 * come from the main thread on its own, and that costs far more than the packet. The client also applies a bundle at once,
 * so no bone is ahead of the others.
 * <p>
 * Every thread has its own batch, so packets of different threads can overtake each other. The client ignores an update that
 * arrives before its entity does, so whoever shows one looks at it again {@link #afterSending}. Whoever shows or hides
 * something also has to {@link #flush()} before another thread may do the same.
 */
public final class PacketBatch<V> {

    private static final ThreadLocal<PacketBatch<ServerPlayer>> CURRENT =
            ThreadLocal.withInitial(() -> new PacketBatch<>((viewer, packet) -> viewer.connection.send(packet)));

    private final BiConsumer<V, Packet<?>> connection;
    private final Map<V, List<Packet<? super ClientGamePacketListener>>> queued = new IdentityHashMap<>();
    private final List<Runnable> checks = new ArrayList<>();
    private int depth = 0;

    PacketBatch(BiConsumer<V, Packet<?>> connection) {
        this.connection = connection;
    }

    /** Sends everything that the action has for a player together. Can be nested, then the outermost one sends. */
    public static void together(Runnable action) {
        CURRENT.get().collect(action);
    }

    /** Sends what this thread has collected so far, without waiting for the end. */
    public static void flush() {
        CURRENT.get().sendQueued();
    }

    static void send(ServerPlayer viewer, Packet<?> packet) {
        CURRENT.get().add(viewer, packet);
    }

    /** Runs the check once everything collected so far is on its way. Not at all without a batch, as nothing has to wait then. */
    static void afterSending(Runnable check) {
        CURRENT.get().addCheck(check);
    }

    /** Past the batch, for the checks. */
    static void sendNow(ServerPlayer viewer, Packet<?> packet) {
        CURRENT.get().connection.accept(viewer, packet);
    }

    void addCheck(Runnable check) {
        if (depth > 0) checks.add(check);
    }

    void collect(Runnable action) {
        depth++;
        try {
            action.run();
        } finally {
            if (--depth == 0) sendQueued();
        }
    }

    @SuppressWarnings("unchecked")
    void add(V viewer, Packet<?> packet) {
        if (depth == 0) {
            connection.accept(viewer, packet);
            return;
        }
        List<Packet<? super ClientGamePacketListener>> packets = queued.computeIfAbsent(viewer, ignored -> new ArrayList<>());
        // A bundle cannot contain another one
        if (packet instanceof ClientboundBundlePacket bundle) bundle.subPackets().forEach(packets::add);
        else packets.add((Packet<? super ClientGamePacketListener>) packet);
    }

    void sendQueued() {
        if (queued.isEmpty() && checks.isEmpty()) return;
        RuntimeException failure = null;
        for (Map.Entry<V, List<Packet<? super ClientGamePacketListener>>> entry : queued.entrySet()) {
            try {
                sendAll(entry.getKey(), entry.getValue());
            } catch (RuntimeException e) {
                // The others still need theirs
                failure = e;
            }
        }
        queued.clear();
        List<Runnable> due = List.copyOf(checks);
        checks.clear();
        for (Runnable check : due) {
            try {
                check.run();
            } catch (RuntimeException e) {
                failure = e;
            }
        }
        if (failure != null) throw failure;
    }

    private void sendAll(V viewer, List<Packet<? super ClientGamePacketListener>> packets) {
        for (int from = 0; from < packets.size(); from += BundlerInfo.BUNDLE_SIZE_LIMIT) {
            int to = Math.min(packets.size(), from + BundlerInfo.BUNDLE_SIZE_LIMIT);
            connection.accept(viewer, to - from == 1 ? packets.get(from) : new ClientboundBundlePacket(packets.subList(from, to)));
        }
    }
}
