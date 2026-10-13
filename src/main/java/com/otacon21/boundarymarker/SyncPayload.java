package com.otacon21.boundarymarker;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Cambio de líneas hacia el cliente. Se aplica en orden: vaciar (si {@code clear}), borrados y altas.
 * Una sincronización completa son varios paquetes pequeños: el primero con {@code clear}.
 */
public record SyncPayload(boolean clear, List<Long> removedPoints, List<LineData.Seg> removedSegs,
        Map<Long, Vec3> points, List<LineData.Seg> segs) implements CustomPacketPayload {
    public static final Type<SyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(BoundaryMarker.MODID, "sync"));

    public static final StreamCodec<FriendlyByteBuf, SyncPayload> CODEC = StreamCodec.of(SyncPayload::write, SyncPayload::read);

    private static void write(FriendlyByteBuf buf, SyncPayload p) {
        buf.writeBoolean(p.clear);
        buf.writeVarInt(p.removedPoints.size());
        p.removedPoints.forEach(buf::writeLong);
        writeSegs(buf, p.removedSegs);
        buf.writeVarInt(p.points.size());
        p.points.forEach((cell, v) -> {
            buf.writeLong(cell);
            buf.writeDouble(v.x);
            buf.writeDouble(v.y);
            buf.writeDouble(v.z);
        });
        writeSegs(buf, p.segs);
    }

    private static SyncPayload read(FriendlyByteBuf buf) {
        boolean clear = buf.readBoolean();
        int n = buf.readVarInt();
        List<Long> removedPoints = new ArrayList<>(n);
        for (int i = 0; i < n; i++) removedPoints.add(buf.readLong());
        List<LineData.Seg> removedSegs = readSegs(buf);
        int m = buf.readVarInt();
        Map<Long, Vec3> pts = new HashMap<>();
        for (int i = 0; i < m; i++) {
            long cell = buf.readLong();
            pts.put(cell, new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
        }
        return new SyncPayload(clear, removedPoints, removedSegs, pts, readSegs(buf));
    }

    private static void writeSegs(FriendlyByteBuf buf, List<LineData.Seg> segs) {
        buf.writeVarInt(segs.size());
        for (LineData.Seg s : segs) {
            buf.writeLong(s.a());
            buf.writeLong(s.b());
        }
    }

    private static List<LineData.Seg> readSegs(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        List<LineData.Seg> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) out.add(new LineData.Seg(buf.readLong(), buf.readLong()));
        return out;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
