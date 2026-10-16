package com.otacon21.blueboundary;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.world.phys.Vec3;

/** Copia en el cliente de las líneas de la dimensión actual. Solo se toca desde el hilo principal del cliente. */
public final class ClientLines {
    public static final Map<Long, Vec3> points = new HashMap<>();
    public static final Set<LineData.Seg> segs = new HashSet<>();

    /** Lámparas: posición del bloque -> radio en bloques. */
    public static final Map<Long, Integer> lamps = new HashMap<>();
    /** /bb view: ver todas las líneas sin llevar el lápiz. Es por sesión: se apaga al salir del mundo. */
    public static volatile boolean viewAll;
    private static Set<Long> dots;
    private static Set<Long> revealed;
    private static java.util.List<LineData.Seg> revealedSegs;

    private ClientLines() {}

    /**
     * Puntos que se dibujan como "punto": sueltos, extremos, esquinas y cruces. Un punto por el que la línea pasa recta
     * (dos vecinos en direcciones opuestas) no se dibuja, igual que en el polvo de redstone.
     */
    public static Set<Long> dotPoints() {
        if (dots == null) dots = computeDots(points, segs);
        return dots;
    }

    /** Puntos que alguna lámpara revela (a su radio o menos). */
    public static Set<Long> revealedPoints() {
        if (revealed == null) revealed = computeRevealed(points, lamps);
        return revealed;
    }

    /** Tramos con al menos un extremo revelado, para que una línea no se corte justo en el borde del radio. */
    public static java.util.List<LineData.Seg> revealedSegments() {
        if (revealedSegs == null) {
            Set<Long> r = revealedPoints();
            revealedSegs = new java.util.ArrayList<>();
            for (LineData.Seg s : segs) if (r.contains(s.a()) || r.contains(s.b())) revealedSegs.add(s);
        }
        return revealedSegs;
    }

    static Set<Long> computeRevealed(Map<Long, Vec3> pts, Map<Long, Integer> lampRadii) {
        Set<Long> result = new HashSet<>();
        if (lampRadii.isEmpty()) return result;
        for (var lamp : lampRadii.entrySet()) {
            long lp = lamp.getKey();
            double lx = net.minecraft.core.BlockPos.getX(lp) + 0.5, ly = net.minecraft.core.BlockPos.getY(lp) + 0.5,
                    lz = net.minecraft.core.BlockPos.getZ(lp) + 0.5;
            double r2 = (double) lamp.getValue() * lamp.getValue();
            for (var p : pts.entrySet()) {
                Vec3 v = p.getValue();
                double dx = v.x - lx, dy = v.y - ly, dz = v.z - lz;
                if (dx * dx + dy * dy + dz * dz <= r2) result.add(p.getKey());
            }
        }
        return result;
    }

    private static void invalidate() {
        dots = null;
        revealed = null;
        revealedSegs = null;
    }

    static Set<Long> computeDots(Map<Long, Vec3> pts, Set<LineData.Seg> segments) {
        Map<Long, java.util.List<double[]>> dirs = new HashMap<>();
        for (LineData.Seg s : segments) {
            Vec3 a = pts.get(s.a());
            Vec3 b = pts.get(s.b());
            if (a == null || b == null) continue;
            double dx = b.x - a.x, dz = b.z - a.z;
            double len = Math.hypot(dx, dz);
            double nx = len < 1e-6 ? 0 : dx / len, nz = len < 1e-6 ? 0 : dz / len;
            dirs.computeIfAbsent(s.a(), k -> new java.util.ArrayList<>()).add(new double[] {nx, nz});
            dirs.computeIfAbsent(s.b(), k -> new java.util.ArrayList<>()).add(new double[] {-nx, -nz});
        }
        Set<Long> result = new HashSet<>();
        for (Long key : pts.keySet()) {
            java.util.List<double[]> d = dirs.get(key);
            boolean straight = d != null && d.size() == 2
                    && d.get(0)[0] * d.get(1)[0] + d.get(0)[1] * d.get(1)[1] < -0.99;
            if (!straight) result.add(key);
        }
        return result;
    }

    public static void apply(SyncPayload p) {
        invalidate();
        if (p.clear()) clear();
        if (!p.removedPoints().isEmpty()) {
            Set<Long> gone = new HashSet<>(p.removedPoints());
            gone.forEach(points::remove);
            segs.removeIf(s -> gone.contains(s.a()) || gone.contains(s.b()));
        }
        p.removedSegs().forEach(segs::remove);
        p.removedLamps().forEach(lamps::remove);
        lamps.putAll(p.lamps());
        points.putAll(p.points());
        segs.addAll(p.segs());
    }

    public static void clear() {
        invalidate();
        points.clear();
        segs.clear();
        lamps.clear();
    }
}
