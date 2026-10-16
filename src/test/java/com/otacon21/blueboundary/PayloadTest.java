package com.otacon21.blueboundary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

/** Lo que se escribe en la red debe leerse igual: cualquier campo mal ordenado desconecta al cliente. */
class PayloadTest {
    @Test
    void syncPayloadSurvivesTheWire() {
        SyncPayload sent = new SyncPayload(true, List.of(7L, 8L), List.of(LineData.Seg.of(1, 2)),
                Map.of(5L, new Vec3(1.5, 64, 2.5)), List.of(LineData.Seg.of(3, 4), LineData.Seg.of(5, 6)),
                Map.of(100L, 16, 200L, 32), List.of(300L));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SyncPayload.CODEC.encode(buf, sent);
        SyncPayload got = SyncPayload.CODEC.decode(buf);
        assertEquals(sent, got);
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void emptyAndViewPayloads() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SyncPayload empty = new SyncPayload(false, List.of(), List.of(), Map.of(), List.of(), Map.of(), List.of());
        SyncPayload.CODEC.encode(buf, empty);
        assertEquals(empty, SyncPayload.CODEC.decode(buf));
        ViewPayload.CODEC.encode(buf, new ViewPayload(true));
        ViewPayload.CODEC.encode(buf, new ViewPayload(false));
        assertTrue(ViewPayload.CODEC.decode(buf).enabled());
        assertFalse(ViewPayload.CODEC.decode(buf).enabled());
    }
}
