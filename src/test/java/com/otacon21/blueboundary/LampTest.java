package com.otacon21.blueboundary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

class LampTest {
    private static long cell(int x, int y, int z) {
        return BlockPos.asLong(x, y, z);
    }

    @Test
    void lampChangesAreTrackedForSync() {
        LineData d = new LineData();
        long pos = cell(5, 64, 5);
        d.setLamp(pos, 1);
        assertEquals(1, d.drainDelta().addedLamps.get(pos));
        d.setLamp(pos, 1); // sin cambio: nada que sincronizar
        assertTrue(d.drainDelta().isEmpty());
        d.setLamp(pos, 2);
        assertEquals(2, d.drainDelta().addedLamps.get(pos));
        d.removeLamp(pos);
        LineData.Delta delta = d.drainDelta();
        assertTrue(delta.removedLamps.contains(pos));
        assertTrue(d.lamps.isEmpty());
    }

    @Test
    void erasingLinesKeepsTheLamps() {
        LineData d = new LineData();
        d.addPoint(cell(0, 64, 0), new Vec3(0.5, 64, 0.5));
        d.setLamp(cell(3, 64, 3), 0);
        d.removeAll();
        assertTrue(d.points.isEmpty());
        assertEquals(1, d.lamps.size());
    }

    @Test
    void nearestLampsAreSortedByDistanceAndLimited() {
        LineData d = new LineData();
        d.setLamp(cell(30, 64, 0), 0);
        d.setLamp(cell(5, 64, 0), 1);
        d.setLamp(cell(12, 64, 0), 2);
        var list = d.nearestLamps(new Vec3(0.5, 64.5, 0.5), 2);
        assertEquals(2, list.size());
        assertEquals(cell(5, 64, 0), list.get(0).pos());
        assertEquals(cell(12, 64, 0), list.get(1).pos());
        assertEquals(4.5 + 0.5, list.get(0).distance(), 1e-9);
    }

    @Test
    void lampRevealsOnlyPointsInsideItsRadius() {
        Map<Long, Vec3> pts = new HashMap<>();
        long near = cell(3, 64, 0), edge = cell(8, 64, 0), far = cell(20, 64, 0), high = cell(1, 90, 1);
        for (long k : new long[] {near, edge, far, high}) {
            pts.put(k, new Vec3(BlockPos.getX(k) + 0.5, BlockPos.getY(k), BlockPos.getZ(k) + 0.5));
        }
        Map<Long, Integer> lamps = Map.of(cell(0, 64, 0), 8);
        Set<Long> revealed = ClientLines.computeRevealed(pts, lamps);
        assertTrue(revealed.contains(near));
        assertFalse(revealed.contains(far));
        assertFalse(revealed.contains(high)); // el radio es esférico: 26 bloques más arriba no cuenta
        assertTrue(ClientLines.computeRevealed(pts, Map.of()).isEmpty());
    }
}
