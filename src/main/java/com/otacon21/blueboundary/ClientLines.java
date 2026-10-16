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

    /** /bb view: ver todas las líneas sin llevar el lápiz. Es por sesión: se apaga al salir del mundo. */
    public static volatile boolean viewAll;
    private static Set<Long> dots;

    private ClientLines() {}

    /**
     * Puntos que se dibujan como "punto": sueltos, extremos, esquinas y cruces. Un punto por el que la línea pasa recta
     * (dos vecinos en direcciones opuestas) no se dibuja, igual que en el polvo de redstone.
     */
    public static Set<Long> dotPoints() {
        if (dots == null) dots = computeDots(points, segs);
        return dots;
    }

    private static void invalidate() {
        dots = null;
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
        points.putAll(p.points());
        segs.addAll(p.segs());
    }

    public static void clear() {
        invalidate();
        points.clear();
        segs.clear();
    }
}
