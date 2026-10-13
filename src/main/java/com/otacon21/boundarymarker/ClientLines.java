package com.otacon21.boundarymarker;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.world.phys.Vec3;

/** Copia en el cliente de las líneas de la dimensión actual. Solo se toca desde el hilo principal del cliente. */
public final class ClientLines {
    public static final Map<Long, Vec3> points = new HashMap<>();
    public static final Set<LineData.Seg> segs = new HashSet<>();

    private ClientLines() {}

    public static void apply(SyncPayload p) {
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
        points.clear();
        segs.clear();
    }
}
