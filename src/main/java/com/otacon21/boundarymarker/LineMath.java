package com.otacon21.boundarymarker;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Geometría (en el plano XZ, con filtro por altura) para decidir si un movimiento cruza una línea o entra en un punto. */
public final class LineMath {
    /** Radio aproximado del aldeano: no se acerca a una línea más que esto. */
    public static final double R = 0.3;
    /** Margen extra alrededor de la casilla de un punto suelto. */
    private static final double CELL_MARGIN = 0.2;

    private LineMath() {}

    /** Alcance vertical de las líneas: cuánto por encima y por debajo de su suelo siguen bloqueando. */
    public record Limits(double above, double below) {
        public static Limits fromConfig() {
            return new Limits(Config.HEIGHT_ABOVE.get(), Config.DEPTH_BELOW.get());
        }
    }

    /** ¿Está prohibido pasar de (ox,oz) a (nx,nz) a altura y? */
    public static boolean blocked(LineData d, double ox, double oz, double nx, double nz, double y, Limits lim) {
        double minX = Math.min(ox, nx) - 2, maxX = Math.max(ox, nx) + 2;
        double minZ = Math.min(oz, nz) - 2, maxZ = Math.max(oz, nz) + 2;
        boolean[] hit = {false};
        d.forEachSegNear(minX, minZ, maxX, maxZ, s -> {
            if (hit[0]) return;
            Vec3 a = d.points.get(s.a());
            Vec3 b = d.points.get(s.b());
            if (a == null || b == null) return;
            if (Math.max(ox, nx) < Math.min(a.x, b.x) - R || Math.min(ox, nx) > Math.max(a.x, b.x) + R
                    || Math.max(oz, nz) < Math.min(a.z, b.z) - R || Math.min(oz, nz) > Math.max(a.z, b.z) + R) return;
            if (y < Math.min(a.y, b.y) - lim.below() || y > Math.max(a.y, b.y) + lim.above()) return;
            double dn = distSeg(nx, nz, a.x, a.z, b.x, b.z);
            if (dn < R && dn < distSeg(ox, oz, a.x, a.z, b.x, b.z) - 1e-9) hit[0] = true;
            else if (intersects(ox, oz, nx, nz, a.x, a.z, b.x, b.z)) hit[0] = true;
        });
        if (hit[0]) return true;
        d.forEachPointNear(minX, minZ, maxX, maxZ, key -> {
            if (hit[0] || !d.isIsolated(key)) return;
            Vec3 p = d.points.get(key);
            if (p == null || y < p.y - lim.below() || y > p.y + lim.above()) return;
            double cMinX = Mth.floor(p.x) - CELL_MARGIN, cMaxX = Mth.floor(p.x) + 1 + CELL_MARGIN;
            double cMinZ = Mth.floor(p.z) - CELL_MARGIN, cMaxZ = Mth.floor(p.z) + 1 + CELL_MARGIN;
            boolean inNew = nx > cMinX && nx < cMaxX && nz > cMinZ && nz < cMaxZ;
            boolean inOld = ox > cMinX && ox < cMaxX && oz > cMinZ && oz < cMaxZ;
            if (inNew && !inOld) hit[0] = true;
        });
        return hit[0];
    }

    private static double distSeg(double px, double pz, double ax, double az, double bx, double bz) {
        double dx = bx - ax, dz = bz - az;
        double len2 = dx * dx + dz * dz;
        double t = len2 < 1e-12 ? 0 : Mth.clamp(((px - ax) * dx + (pz - az) * dz) / len2, 0, 1);
        double cx = ax + t * dx - px, cz = az + t * dz - pz;
        return Math.sqrt(cx * cx + cz * cz);
    }

    private static boolean intersects(double ax, double az, double bx, double bz, double cx, double cz, double dx, double dz) {
        double d1 = cross(cx, cz, dx, dz, ax, az);
        double d2 = cross(cx, cz, dx, dz, bx, bz);
        double d3 = cross(ax, az, bx, bz, cx, cz);
        double d4 = cross(ax, az, bx, bz, dx, dz);
        return d1 * d2 < 0 && d3 * d4 < 0;
    }

    private static double cross(double ax, double az, double bx, double bz, double px, double pz) {
        return (bx - ax) * (pz - az) - (bz - az) * (px - ax);
    }
}
