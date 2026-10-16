package com.otacon21.blueboundary;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

/**
 * Puntos y segmentos de una dimensión. Cada punto se identifica por su celda (BlockPos.asLong) y guarda la posición exacta.
 * Mantiene un índice por chunk (para consultas rápidas) y un registro de cambios para sincronizar a los clientes solo con la diferencia.
 */
public class LineData extends SavedData {
    public record Seg(long a, long b) {
        public static Seg of(long x, long y) {
            return x < y ? new Seg(x, y) : new Seg(y, x);
        }
    }

    /** Cambios acumulados desde la última sincronización. Se aplican en orden: borrados primero, altas después. */
    public static final class Delta {
        public boolean clear;
        public final Map<Long, Vec3> addedPoints = new HashMap<>();
        public final Set<Long> removedPoints = new HashSet<>();
        public final Set<Seg> addedSegs = new HashSet<>();
        public final Set<Seg> removedSegs = new HashSet<>();
        /** Lámparas añadidas o cambiadas: celda -> nivel de radio (0..2). */
        public final Map<Long, Integer> addedLamps = new HashMap<>();
        public final Set<Long> removedLamps = new HashSet<>();

        public boolean isEmpty() {
            return !clear && addedPoints.isEmpty() && removedPoints.isEmpty() && addedSegs.isEmpty() && removedSegs.isEmpty()
                    && addedLamps.isEmpty() && removedLamps.isEmpty();
        }

        public int size() {
            return addedPoints.size() + removedPoints.size() + addedSegs.size() + removedSegs.size()
                    + addedLamps.size() + removedLamps.size();
        }
    }

    /** Tamaño de las cubetas del índice espacial: 2^2 = 4 bloques de lado. */
    private static final int BUCKET_SHIFT = 2;

    private static final String NAME = "blue_boundary_lines";
    private static final SavedData.Factory<LineData> FACTORY = new SavedData.Factory<>(LineData::new, LineData::load, null);

    public final Map<Long, Vec3> points = new HashMap<>();
    public final Set<Seg> segs = new HashSet<>();
    /** Lámparas de límites colocadas en la dimensión: posición del bloque -> nivel de radio (0..2). */
    public final Map<Long, Integer> lamps = new HashMap<>();

    private Delta delta = new Delta();
    private Set<Long> connected;
    private Map<Long, List<Seg>> segIndex;
    private Map<Long, List<Long>> pointIndex;

    public static LineData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public boolean isEmpty() {
        return points.isEmpty();
    }

    public Delta drainDelta() {
        Delta d = delta;
        delta = new Delta();
        return d;
    }

    public void addPoint(long cell, Vec3 pos) {
        if (points.putIfAbsent(cell, pos) == null) {
            delta.addedPoints.put(cell, pos);
            changed();
        }
    }

    public void addSeg(long a, long b) {
        if (a != b && points.containsKey(a) && points.containsKey(b) && segs.add(Seg.of(a, b))) {
            delta.addedSegs.add(Seg.of(a, b));
            changed();
        }
    }

    public boolean removeSeg(Seg s) {
        if (!segs.remove(s)) return false;
        delta.addedSegs.remove(s);
        delta.removedSegs.add(s);
        changed();
        return true;
    }

    public boolean removePoint(long cell) {
        return removePoints(List.of(cell)) > 0;
    }

    /** Borra puntos y todas las líneas que tocan alguno de ellos (una sola pasada); devuelve cuántos puntos existían. */
    public int removePoints(java.util.Collection<Long> cells) {
        Set<Long> doomed = new HashSet<>(cells);
        int n = 0;
        for (long c : doomed) {
            if (points.remove(c) != null) {
                delta.addedPoints.remove(c);
                delta.removedPoints.add(c);
                n++;
            }
        }
        if (n == 0) return 0;
        segs.removeIf(s -> {
            if (!doomed.contains(s.a()) && !doomed.contains(s.b())) return false;
            delta.addedSegs.remove(s);
            delta.removedSegs.add(s);
            return true;
        });
        changed();
        return n;
    }

    /** Borra los puntos (y sus líneas) a {@code radius} bloques o menos de {@code center}; devuelve cuántos. */
    public int removeWithin(Vec3 center, double radius) {
        List<Long> doomed = new ArrayList<>();
        for (var e : points.entrySet()) {
            if (e.getValue().distanceToSqr(center) <= radius * radius) doomed.add(e.getKey());
        }
        return removePoints(doomed);
    }

    public void setLamp(long pos, int level) {
        Integer old = lamps.put(pos, level);
        if (old == null || old != level) {
            delta.addedLamps.put(pos, level);
            delta.removedLamps.remove(pos);
            setDirty();
        }
    }

    public void removeLamp(long pos) {
        if (lamps.remove(pos) != null) {
            delta.addedLamps.remove(pos);
            delta.removedLamps.add(pos);
            setDirty();
        }
    }

    public record LampInfo(long pos, int level, double distance) {}

    /** Las {@code limit} lámparas más cercanas a {@code from}, de más cerca a más lejos. */
    public List<LampInfo> nearestLamps(Vec3 from, int limit) {
        List<LampInfo> out = new ArrayList<>();
        for (var e : lamps.entrySet()) {
            long p = e.getKey();
            double dx = net.minecraft.core.BlockPos.getX(p) + 0.5 - from.x;
            double dy = net.minecraft.core.BlockPos.getY(p) + 0.5 - from.y;
            double dz = net.minecraft.core.BlockPos.getZ(p) + 0.5 - from.z;
            out.add(new LampInfo(p, e.getValue(), Math.sqrt(dx * dx + dy * dy + dz * dz)));
        }
        out.sort(java.util.Comparator.comparingDouble(LampInfo::distance));
        return out.size() > limit ? new ArrayList<>(out.subList(0, limit)) : out;
    }

    public int removeAll() {
        int n = points.size();
        points.clear();
        segs.clear();
        delta = new Delta();
        delta.clear = true;
        changed();
        return n;
    }

    /** Un punto que no es extremo de ningún segmento: bloquea su casilla entera. */
    public boolean isIsolated(long cell) {
        if (connected == null) {
            connected = new HashSet<>();
            for (Seg s : segs) {
                connected.add(s.a());
                connected.add(s.b());
            }
        }
        return !connected.contains(cell);
    }

    /** Recorre los segmentos registrados en los chunks que cubre el rectángulo XZ dado (puede repetir alguno). */
    public void forEachSegNear(double minX, double minZ, double maxX, double maxZ, Consumer<Seg> action) {
        ensureIndex();
        if (segIndex.isEmpty()) return;
        for (int cx = Mth.floor(minX) >> BUCKET_SHIFT; cx <= Mth.floor(maxX) >> BUCKET_SHIFT; cx++) {
            for (int cz = Mth.floor(minZ) >> BUCKET_SHIFT; cz <= Mth.floor(maxZ) >> BUCKET_SHIFT; cz++) {
                List<Seg> bucket = segIndex.get(ChunkPos.asLong(cx, cz));
                if (bucket != null) bucket.forEach(action);
            }
        }
    }

    /** Recorre los puntos (celdas) de los chunks que cubre el rectángulo XZ dado. */
    public void forEachPointNear(double minX, double minZ, double maxX, double maxZ, Consumer<Long> action) {
        ensureIndex();
        if (pointIndex.isEmpty()) return;
        for (int cx = Mth.floor(minX) >> BUCKET_SHIFT; cx <= Mth.floor(maxX) >> BUCKET_SHIFT; cx++) {
            for (int cz = Mth.floor(minZ) >> BUCKET_SHIFT; cz <= Mth.floor(maxZ) >> BUCKET_SHIFT; cz++) {
                List<Long> bucket = pointIndex.get(ChunkPos.asLong(cx, cz));
                if (bucket != null) bucket.forEach(action);
            }
        }
    }

    private void ensureIndex() {
        if (segIndex != null) return;
        segIndex = new HashMap<>();
        pointIndex = new HashMap<>();
        for (Seg s : segs) {
            Vec3 a = points.get(s.a());
            Vec3 b = points.get(s.b());
            if (a == null || b == null) continue;
            for (int cx = Mth.floor(Math.min(a.x, b.x)) >> BUCKET_SHIFT; cx <= Mth.floor(Math.max(a.x, b.x)) >> BUCKET_SHIFT; cx++) {
                for (int cz = Mth.floor(Math.min(a.z, b.z)) >> BUCKET_SHIFT; cz <= Mth.floor(Math.max(a.z, b.z)) >> BUCKET_SHIFT; cz++) {
                    segIndex.computeIfAbsent(ChunkPos.asLong(cx, cz), k -> new ArrayList<>()).add(s);
                }
            }
        }
        for (var e : points.entrySet()) {
            Vec3 p = e.getValue();
            pointIndex.computeIfAbsent(ChunkPos.asLong(Mth.floor(p.x) >> BUCKET_SHIFT, Mth.floor(p.z) >> BUCKET_SHIFT), k -> new ArrayList<>()).add(e.getKey());
        }
    }

    private void changed() {
        connected = null;
        segIndex = null;
        pointIndex = null;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag pts = new ListTag();
        points.forEach((cell, v) -> {
            CompoundTag t = new CompoundTag();
            t.putLong("c", cell);
            t.putDouble("x", v.x);
            t.putDouble("y", v.y);
            t.putDouble("z", v.z);
            pts.add(t);
        });
        tag.put("points", pts);
        ListTag sg = new ListTag();
        for (Seg s : segs) {
            CompoundTag t = new CompoundTag();
            t.putLong("a", s.a());
            t.putLong("b", s.b());
            sg.add(t);
        }
        tag.put("segments", sg);
        ListTag lp = new ListTag();
        lamps.forEach((pos, level) -> {
            CompoundTag t = new CompoundTag();
            t.putLong("p", pos);
            t.putInt("l", level);
            lp.add(t);
        });
        tag.put("lamps", lp);
        return tag;
    }

    private static LineData load(CompoundTag tag, HolderLookup.Provider registries) {
        LineData d = new LineData();
        for (Tag raw : tag.getList("points", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            d.points.put(t.getLong("c"), new Vec3(t.getDouble("x"), t.getDouble("y"), t.getDouble("z")));
        }
        for (Tag raw : tag.getList("segments", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            d.segs.add(Seg.of(t.getLong("a"), t.getLong("b")));
        }
        for (Tag raw : tag.getList("lamps", Tag.TAG_COMPOUND)) {
            CompoundTag t = (CompoundTag) raw;
            d.lamps.put(t.getLong("p"), t.getInt("l"));
        }
        return d;
    }
}
