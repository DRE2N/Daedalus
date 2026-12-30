package com.magmaguy.freeminecraftmodels.packets;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PacketBatchTest {

    private record Sent(String viewer, Packet<?> packet) {
    }

    private final List<Sent> sent = new ArrayList<>();
    private final PacketBatch<String> batch = new PacketBatch<>((viewer, packet) -> sent.add(new Sent(viewer, packet)));

    private static ClientboundRemoveEntitiesPacket packet() {
        return new ClientboundRemoveEntitiesPacket(1);
    }

    private static List<Packet<?>> contents(Packet<?> packet) {
        List<Packet<?>> contents = new ArrayList<>();
        assertInstanceOf(ClientboundBundlePacket.class, packet).subPackets().forEach(contents::add);
        return contents;
    }

    @Test
    void everyViewerGetsOneBundleInOrder() {
        List<ClientboundRemoveEntitiesPacket> packets = IntStream.range(0, 5).mapToObj(i -> packet()).toList();
        batch.collect(() -> {
            for (var packet : packets) {
                batch.add("A", packet);
                batch.add("B", packet);
            }
            assertEquals(0, sent.size());
        });
        assertEquals(2, sent.size());
        for (Sent one : sent) assertEquals(packets, contents(one.packet));
    }

    @Test
    void withoutABatchPacketsAreSentAtOnce() {
        var packet = packet();
        batch.add("A", packet);
        assertSame(packet, sent.getFirst().packet);
    }

    @Test
    void aSinglePacketNeedsNoBundle() {
        var packet = packet();
        batch.collect(() -> batch.add("A", packet));
        assertSame(packet, sent.getFirst().packet);
        assertEquals(1, sent.size());
    }

    @Test
    void theOutermostBatchSends() {
        batch.collect(() -> {
            batch.collect(() -> batch.add("A", packet()));
            batch.add("A", packet());
            assertEquals(0, sent.size());
        });
        assertEquals(1, sent.size());
        assertEquals(2, contents(sent.getFirst().packet).size());
    }

    @Test
    void aFlushKeepsTheOrder() {
        var first = packet();
        var second = packet();
        batch.collect(() -> {
            batch.add("A", first);
            batch.sendQueued();
            assertEquals(List.of(new Sent("A", first)), sent);
            batch.add("A", second);
        });
        assertEquals(List.of(new Sent("A", first), new Sent("A", second)), sent);
    }

    @Test
    void bundlesAreUnpackedAsTheyCannotBeNested() {
        var add = packet();
        var data = packet();
        var update = packet();
        batch.collect(() -> {
            batch.add("A", new ClientboundBundlePacket(List.of(add, data)));
            batch.add("A", update);
        });
        assertEquals(List.of(add, data, update), contents(sent.getFirst().packet));
    }

    /** The client disconnects if there are more than 4096 packets in a bundle. */
    @Test
    void tooManyPacketsAreSplit() {
        batch.collect(() -> {
            for (int i = 0; i < 4096 * 2 + 1; i++) batch.add("A", packet());
        });
        assertEquals(3, sent.size());
        assertEquals(4096, contents(sent.get(0).packet).size());
        assertEquals(4096, contents(sent.get(1).packet).size());
        assertInstanceOf(ClientboundRemoveEntitiesPacket.class, sent.get(2).packet);
    }

    @Test
    void aBrokenConnectionDoesNotAffectTheOthers() {
        PacketBatch<String> broken = new PacketBatch<>((viewer, packet) -> {
            if (viewer.equals("broken")) throw new IllegalStateException();
            sent.add(new Sent(viewer, packet));
        });
        assertThrows(IllegalStateException.class, () -> broken.collect(() -> {
            for (String viewer : List.of("A", "broken", "B")) broken.add(viewer, packet());
        }));
        assertEquals(2, sent.size());
        broken.collect(() -> { });
        assertEquals(2, sent.size());
    }

    @Test
    void checksRunOnceAfterEverythingIsSent() {
        List<Integer> sentBefore = new ArrayList<>();
        batch.collect(() -> {
            batch.add("A", packet());
            batch.addCheck(() -> sentBefore.add(sent.size()));
            batch.add("B", packet());
            batch.sendQueued();
            assertEquals(List.of(2), sentBefore);
        });
        assertEquals(List.of(2), sentBefore);
    }

    @Test
    void withoutABatchThereIsNothingToCheck() {
        batch.addCheck(() -> sent.add(null));
        batch.collect(() -> batch.add("A", packet()));
        assertEquals(1, sent.size());
    }

    @Test
    void aBrokenCheckDoesNotStopTheOthers() {
        List<String> ran = new ArrayList<>();
        assertThrows(IllegalStateException.class, () -> batch.collect(() -> {
            batch.addCheck(() -> { throw new IllegalStateException("broken on purpose"); });
            batch.addCheck(() -> ran.add("second"));
        }));
        assertEquals(List.of("second"), ran);
    }
}
