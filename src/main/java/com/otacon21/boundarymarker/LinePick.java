package com.otacon21.boundarymarker;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Qué punto o tramo de línea apunta el jugador con la mirada (sirve aunque floten sin bloque debajo). */
public final class LinePick {
    /** Distancia máxima a la mirada para contar un clic sobre una línea. */
    private static final double LINE_TOLERANCE = 0.15;

    /** Exactamente uno de {@code point} / {@code seg} es no nulo. */
    public record Result(Long point, LineData.Seg seg, double distance) {}

    private LinePick() {}

    public static Result pick(LineData d, Vec3 eye, Vec3 dir, double maxDist) {
        Vec3 end = eye.add(dir.scale(maxDist));
        Long bestPoint = null;
        double bestPointT = Double.MAX_VALUE;
        for (var e : d.points.entrySet()) {
            Vec3 p = e.getValue();
            AABB box = new AABB(p.x - 0.5, p.y, p.z - 0.5, p.x + 0.5, p.y + 0.1, p.z + 0.5);
            var hit = box.clip(eye, end);
            if (hit.isPresent()) {
                double t = hit.get().distanceTo(eye);
                if (t < bestPointT) {
                    bestPointT = t;
                    bestPoint = e.getKey();
                }
            }
        }
        LineData.Seg bestSeg = null;
        double bestSegT = Double.MAX_VALUE;
        for (LineData.Seg s : d.segs) {
            Vec3 a = d.points.get(s.a());
            Vec3 b = d.points.get(s.b());
            if (a == null || b == null) continue;
            for (Vec3[] piece : path(s, a, b)) {
                double t = rayToSegment(eye, dir, maxDist, piece[0], piece[1]);
                if (t >= 0 && t < bestSegT) {
                    bestSegT = t;
                    bestSeg = s;
                }
            }
        }
        // Un punto gana a una línea a igual distancia (el clic sobre el punto lo borra entero).
        if (bestPoint != null && bestPointT - 0.3 <= bestSegT) return new Result(bestPoint, null, bestPointT);
        if (bestSeg != null) return new Result(null, bestSeg, bestSegT);
        return null;
    }

    /** Tramos que se dibujan para un segmento (con desnivel: suelo bajo, subida por la pared, suelo alto). */
    private static List<Vec3[]> path(LineData.Seg s, Vec3 a, Vec3 b) {
        List<Vec3[]> out = new ArrayList<>();
        if (BlockPos.getY(s.a()) == BlockPos.getY(s.b())) {
            out.add(new Vec3[] {a, b});
        } else {
            Vec3 lo = a.y < b.y ? a : b;
            Vec3 hi = a.y < b.y ? b : a;
            Vec3 m1 = new Vec3((lo.x + hi.x) / 2, lo.y, (lo.z + hi.z) / 2);
            Vec3 m2 = new Vec3(m1.x, hi.y, m1.z);
            out.add(new Vec3[] {lo, m1});
            out.add(new Vec3[] {m1, m2});
            out.add(new Vec3[] {m2, hi});
        }
        return out;
    }

    /** Distancia a lo largo del rayo del punto más cercano al segmento, o -1 si queda a más de LINE_TOLERANCE. */
    private static double rayToSegment(Vec3 o, Vec3 d, double max, Vec3 p0, Vec3 p1) {
        Vec3 u = p1.subtract(p0);
        Vec3 w = p0.subtract(o);
        double a = u.dot(u);
        if (a < 1e-9) return -1;
        double b = u.dot(d), d1 = u.dot(w), e = d.dot(w);
        double den = a - b * b;
        double s = den < 1e-9 ? 0 : Math.max(0, Math.min(1, (b * e - d1) / den));
        double t = Math.max(0, Math.min(max, e + s * b));
        s = Math.max(0, Math.min(1, (t * b - d1) / a));
        Vec3 onSeg = p0.add(u.scale(s));
        Vec3 onRay = o.add(d.scale(t));
        return onSeg.distanceTo(onRay) <= LINE_TOLERANCE ? t : -1;
    }
}
