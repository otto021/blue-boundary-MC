package com.otacon21.boundarymarker;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/** Impide que las entidades afectadas (por defecto aldeanos y mercaderes) crucen las líneas. */
@EventBusSubscriber(modid = BoundaryMarker.MODID)
public class LineGuard {
    private static final Map<Mob, Vec3> OLD = new WeakHashMap<>();

    @SubscribeEvent
    public static void pre(EntityTickEvent.Pre e) {
        if (e.getEntity() instanceof Mob m && !m.level().isClientSide && Config.affects(m)) OLD.put(m, m.position());
    }

    @SubscribeEvent
    public static void post(EntityTickEvent.Post e) {
        if (!(e.getEntity() instanceof Mob m) || !(m.level() instanceof ServerLevel level)) return;
        Vec3 o = OLD.remove(m);
        if (o == null) return;
        LineData d = LineData.get(level);
        if (d.isEmpty()) return;
        double nx = m.getX(), nz = m.getZ(), y = m.getY();
        double dx = nx - o.x, dz = nz - o.z;
        double moved = dx * dx + dz * dz;
        if (moved < 1e-8 || moved > 16) return; // quieto, o teletransporte
        LineMath.Limits lim = LineMath.Limits.fromConfig();
        if (!LineMath.blocked(d, o.x, o.z, nx, nz, y, lim)) return;

        double fx = o.x, fz = o.z;
        if (!LineMath.blocked(d, o.x, o.z, nx, o.z, y, lim)) fx = nx;
        else if (!LineMath.blocked(d, o.x, o.z, o.x, nz, y, lim)) fz = nz;
        m.setPos(fx, y, fz);
        Vec3 mv = m.getDeltaMovement();
        m.setDeltaMovement(fx == nx ? mv.x : 0, mv.y, fz == nz ? mv.z : 0);
        if (fx == o.x && fz == o.z) m.getNavigation().stop();
    }
}
