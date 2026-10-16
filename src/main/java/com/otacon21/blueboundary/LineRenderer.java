package com.otacon21.blueboundary;

import java.util.Set;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Dibuja las líneas azules sobre el suelo mientras el jugador lleva el lápiz en alguna mano. */
@EventBusSubscriber(modid = BlueBoundary.MODID, value = Dist.CLIENT)
public class LineRenderer {
    private static final ResourceLocation LINE = ResourceLocation.fromNamespaceAndPath(BlueBoundary.MODID, "textures/entity/line.png");
    private static final ResourceLocation DOT = ResourceLocation.fromNamespaceAndPath(BlueBoundary.MODID, "textures/entity/dot.png");
    private static final float LIFT = 0.02f;

    @SubscribeEvent
    public static void render(RenderLevelStageEvent e) {
        // Antes de la capa translúcida: así el agua se dibuja encima y las líneas se ven desde fuera del agua.
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || ClientLines.points.isEmpty()) return;
        // Con el lápiz en cualquier mano (o con /bb view) se ve todo; sin él, solo lo que alcanza alguna lámpara de límites.
        boolean all = ClientLines.viewAll || p.getMainHandItem().is(BlueBoundary.PENCIL.get()) || p.getOffhandItem().is(BlueBoundary.PENCIL.get());
        if (!all && ClientLines.lamps.isEmpty()) return;
        Iterable<LineData.Seg> segsToDraw = all ? ClientLines.segs : ClientLines.revealedSegments();
        Set<Long> dotsToDraw = ClientLines.dotPoints();
        Set<Long> revealed = all ? null : ClientLines.revealedPoints();

        PoseStack ps = e.getPoseStack();
        Vec3 cam = e.getCamera().getPosition();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ps.last().pose();

        RenderType lineType = RenderType.entityCutoutNoCull(LINE);
        VertexConsumer lc = buf.getBuffer(lineType);
        for (LineData.Seg s : segsToDraw) {
            Vec3 a = ClientLines.points.get(s.a());
            Vec3 b = ClientLines.points.get(s.b());
            if (a == null || b == null) continue;
            if (BlockPos.getY(s.a()) == BlockPos.getY(s.b())) {
                strip(lc, m, a.x, a.y, a.z, b.x, b.y, b.z);
                continue;
            }
            // Desnivel: tramo por el suelo bajo hasta la pared, subida pegada a la pared y tramo por el suelo alto.
            Vec3 lo = a.y < b.y ? a : b;
            Vec3 hi = a.y < b.y ? b : a;
            double mx = (lo.x + hi.x) / 2, mz = (lo.z + hi.z) / 2;
            strip(lc, m, lo.x, lo.y, lo.z, mx, lo.y, mz);
            strip(lc, m, mx, hi.y, mz, hi.x, hi.y, hi.z);
            double dx = lo.x - hi.x, dz = lo.z - hi.z;
            double len = Math.hypot(dx, dz);
            if (len < 1e-4) continue;
            float nx = (float) (dx / len), nz = (float) (dz / len);
            float px = -nz * 0.5f, pz = nx * 0.5f;
            float wx = (float) mx + nx * LIFT, wz = (float) mz + nz * LIFT;
            float y0 = (float) lo.y + LIFT, y1 = (float) hi.y;
            float v = y1 - y0;
            vertex(lc, m, wx - px, y0, wz - pz, 0, 0, nx, 0, nz);
            vertex(lc, m, wx + px, y0, wz + pz, 1, 0, nx, 0, nz);
            vertex(lc, m, wx + px, y1, wz + pz, 1, v, nx, 0, nz);
            vertex(lc, m, wx - px, y1, wz - pz, 0, v, nx, 0, nz);
        }
        buf.endBatch(lineType);

        RenderType dotType = RenderType.entityCutoutNoCull(DOT);
        VertexConsumer dc = buf.getBuffer(dotType);
        for (Long dotKey : dotsToDraw) {
            if (revealed != null && !revealed.contains(dotKey)) continue;
            Vec3 pt = ClientLines.points.get(dotKey);
            if (pt == null) continue;
            float y = (float) pt.y + LIFT * 1.5f;
            float x = (float) pt.x, z = (float) pt.z;
            vertex(dc, m, x - 0.5f, y, z - 0.5f, 0, 0);
            vertex(dc, m, x + 0.5f, y, z - 0.5f, 1, 0);
            vertex(dc, m, x + 0.5f, y, z + 0.5f, 1, 1);
            vertex(dc, m, x - 0.5f, y, z + 0.5f, 0, 1);
        }
        buf.endBatch(dotType);
        ps.popPose();
    }

    /** Tira plana de ancho 1 sobre el suelo entre dos puntos (puede tener pendiente suave). */
    private static void strip(VertexConsumer vc, Matrix4f m, double ax, double ay, double az, double bx, double by, double bz) {
        double dx = bx - ax, dz = bz - az;
        double len = Math.hypot(dx, dz);
        if (len < 1e-4) return;
        float px = (float) (-dz / len * 0.5), pz = (float) (dx / len * 0.5);
        float y0 = (float) ay + LIFT, y1 = (float) by + LIFT;
        float v = (float) len;
        vertex(vc, m, (float) ax - px, y0, (float) az - pz, 0, 0);
        vertex(vc, m, (float) ax + px, y0, (float) az + pz, 1, 0);
        vertex(vc, m, (float) bx + px, y1, (float) bz + pz, 1, v);
        vertex(vc, m, (float) bx - px, y1, (float) bz - pz, 0, v);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v) {
        vertex(vc, m, x, y, z, u, v, 0, 1, 0);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, float x, float y, float z, float u, float v, float nx, float ny, float nz) {
        vc.addVertex(m, x, y, z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(nx, ny, nz);
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        ClientLines.clear();
        ClientLines.viewAll = false;
    }
}
