package com.otacon21.blueboundary;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Mantiene a los clientes al día: solo los cambios en cada edición, y todo (en paquetes pequeños) al entrar o cambiar de dimensión. */
@EventBusSubscriber(modid = BlueBoundary.MODID)
public class LineSync {
    private static final int POINTS_PER_PACKET = 2000;
    private static final int SEGS_PER_PACKET = 4000;
    /** Con más cambios que esto de una vez (p. ej. un borrado masivo) se reenvía todo en lugar del diferencial. */
    private static final int MAX_DELTA = 5000;

    /** Envía a los jugadores de la dimensión lo que cambió desde la última vez. */
    public static void flush(ServerLevel level) {
        LineData data = LineData.get(level);
        LineData.Delta d = data.drainDelta();
        if (d.isEmpty()) return;
        if (d.clear || d.size() > MAX_DELTA) {
            for (ServerPlayer p : level.players()) fullSync(p, data);
            return;
        }
        PacketDistributor.sendToPlayersInDimension(level, new SyncPayload(false, new ArrayList<>(d.removedPoints),
                new ArrayList<>(d.removedSegs), d.addedPoints, new ArrayList<>(d.addedSegs),
                radii(d.addedLamps), new ArrayList<>(d.removedLamps)));
    }

    /** Niveles de lámpara -> radio en bloques según la configuración actual del servidor. */
    private static Map<Long, Integer> radii(Map<Long, Integer> levels) {
        Map<Long, Integer> out = new java.util.HashMap<>();
        levels.forEach((pos, level) -> out.put(pos, Config.lampRadius(level)));
        return out;
    }

    public static void fullSync(ServerPlayer player) {
        fullSync(player, LineData.get(player.serverLevel()));
    }

    private static void fullSync(ServerPlayer player, LineData data) {
        List<Map.Entry<Long, Vec3>> pts = new ArrayList<>(data.points.entrySet());
        List<LineData.Seg> segs = new ArrayList<>(data.segs);
        boolean first = true;
        int pi = 0, si = 0;
        do {
            Map<Long, Vec3> pBatch = new java.util.HashMap<>();
            for (int n = 0; pi < pts.size() && n < POINTS_PER_PACKET; n++, pi++) pBatch.put(pts.get(pi).getKey(), pts.get(pi).getValue());
            List<LineData.Seg> sBatch = new ArrayList<>();
            for (int n = 0; si < segs.size() && n < SEGS_PER_PACKET; n++, si++) sBatch.add(segs.get(si));
            PacketDistributor.sendToPlayer(player, new SyncPayload(first, List.of(), List.of(), pBatch, sBatch,
                    first ? radii(data.lamps) : Map.of(), List.of()));
            first = false;
        } while (pi < pts.size() || si < segs.size());
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) fullSync(p);
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) fullSync(p);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) fullSync(p);
    }
}
