package com.otacon21.blueboundary;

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
 * Cambio de líneas y lámparas hacia el cliente (el radio de las lámparas va ya en bloques). Se aplica en orden: vaciar (si {@code clear}), borrados y altas.
 * Una sincronización completa son varios paquetes pequeños: el primero con {@code clear}.
 */
public record SyncPayload(boolean clear, List<Long> removedPoints, List<LineData.Seg> removedSegs,
        Map<Long, Vec3> points, List<LineData.Seg> segs,
        Map<Long, Integer> lamps, List<Long> removedLamps) implements CustomPacketPayload {
    public static final Type<SyncPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(BlueBoundary.MODID, "sync"));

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
        buf.writeVarInt(p.lamps.size());
        p.lamps.forEach((pos, radius) -> {
            buf.writeLong(pos);
            buf.writeVarInt(radius);
        });
        buf.writeVarInt(p.removedLamps.size());
        p.removedLamps.forEach(buf::writeLong);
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
        List<LineData.Seg> segs = readSegs(buf);
        int l = buf.readVarInt();
        Map<Long, Integer> lamps = new HashMap<>();
        for (int i = 0; i < l; i++) lamps.put(buf.readLong(), buf.readVarInt());
        int r = buf.readVarInt();
        List<Long> removedLamps = new ArrayList<>(r);
        for (int i = 0; i < r; i++) removedLamps.add(buf.readLong());
        return new SyncPayload(clear, removedPoints, removedSegs, pts, segs, lamps, removedLamps);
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
