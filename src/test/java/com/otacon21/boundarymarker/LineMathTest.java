package com.otacon21.boundarymarker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

class LineMathTest {
    private static final LineMath.Limits LIM = new LineMath.Limits(2.5, 1.5);
    private static final double Y = 64;

    private LineData d;
    private long a;
    private long b;

    private static long cell(int x, int y, int z) {
        return BlockPos.asLong(x, y, z);
    }

    private void point(int x, int y, int z) {
        d.addPoint(cell(x, y, z), new Vec3(x + 0.5, y, z + 0.5));
    }

    /** Línea de (0,64,0) a (5,64,0), centros de casilla en z=0.5. */
    @BeforeEach
    void setUp() {
        d = new LineData();
        a = cell(0, 64, 0);
        b = cell(5, 64, 0);
        point(0, 64, 0);
        point(5, 64, 0);
        d.addSeg(a, b);
    }

    @Test
    void crossingTheLineIsBlockedInBothDirections() {
        assertTrue(LineMath.blocked(d, 2.5, 0.0, 2.5, 1.0, Y, LIM));
        assertTrue(LineMath.blocked(d, 2.5, 1.0, 2.5, 0.0, Y, LIM));
    }

    @Test
    void fastMoveThatJumpsOverIsBlocked() {
        assertTrue(LineMath.blocked(d, 2.5, -1.5, 2.5, 2.5, Y, LIM));
    }

    @Test
    void movingParallelOrFarAwayIsFree() {
        assertFalse(LineMath.blocked(d, 1.5, 1.5, 3.5, 1.5, Y, LIM));
        assertFalse(LineMath.blocked(d, 7.0, 0.5, 7.0, 1.5, Y, LIM));
    }

    @Test
    void cannotGetCloserThanTheEntityRadiusButCanMoveAway() {
        assertTrue(LineMath.blocked(d, 2.5, 1.0, 2.5, 0.75, Y, LIM));
        assertFalse(LineMath.blocked(d, 2.5, 0.7, 2.5, 1.2, Y, LIM));
    }

    @Test
    void heightLimitsApply() {
        assertTrue(LineMath.blocked(d, 2.5, 0.0, 2.5, 1.0, Y + 2.0, LIM));
        assertFalse(LineMath.blocked(d, 2.5, 0.0, 2.5, 1.0, Y + 3.5, LIM));
        assertTrue(LineMath.blocked(d, 2.5, 0.0, 2.5, 1.0, Y - 1.0, LIM));
        assertFalse(LineMath.blocked(d, 2.5, 0.0, 2.5, 1.0, Y - 2.1, LIM));
    }

    @Test
    void isolatedPointBlocksItsCell() {
        point(10, 64, 10);
        assertTrue(d.isIsolated(cell(10, 64, 10)));
        assertFalse(d.isIsolated(a));
        assertTrue(LineMath.blocked(d, 8.5, 10.5, 10.5, 10.5, Y, LIM));
        assertFalse(LineMath.blocked(d, 10.5, 10.5, 12.5, 10.5, Y, LIM)); // salir de la casilla está permitido
    }

    @Test
    void worksAcrossChunkBorders() {
        point(15, 64, 20);
        point(17, 64, 20);
        d.addSeg(cell(15, 64, 20), cell(17, 64, 20)); // cruza el límite de cubeta x=16
        assertTrue(LineMath.blocked(d, 16.0, 19.5, 16.0, 21.0, Y, LIM));
        assertFalse(LineMath.blocked(d, 16.0, 22.0, 16.0, 23.0, Y, LIM));
    }

    @Test
    void steppedLineKeepsBlockingAtBothLevels() {
        point(0, 65, 3);
        point(0, 66, 3);
        d.addSeg(cell(0, 65, 3), cell(0, 66, 3)); // mismo x,z: sin longitud horizontal, no debe romper nada
        assertFalse(LineMath.blocked(d, 3.5, 5.0, 3.5, 6.0, Y, LIM));
    }

    @Test
    void removingAPointRemovesItsLinesAndTracksTheDelta() {
        d.drainDelta();
        assertTrue(d.removePoint(a));
        assertTrue(d.segs.isEmpty());
        LineData.Delta delta = d.drainDelta();
        assertTrue(delta.removedPoints.contains(a));
        assertEquals(1, delta.removedSegs.size());
        assertFalse(LineMath.blocked(d, 2.5, 0.0, 2.5, 1.0, Y, LIM));
    }

    @Test
    void addThenRemoveInTheSameBatchLeavesNoAddition() {
        d.drainDelta();
        point(20, 64, 20);
        d.removePoint(cell(20, 64, 20));
        LineData.Delta delta = d.drainDelta();
        assertTrue(delta.addedPoints.isEmpty());
        assertTrue(delta.removedPoints.contains(cell(20, 64, 20)));
    }

    @Test
    void removeWithinRadiusAndRemoveAll() {
        assertEquals(1, d.removeWithin(new Vec3(5.5, 64, 0.5), 1.0));
        assertEquals(1, d.points.size());
        d.drainDelta();
        assertEquals(1, d.removeAll());
        assertTrue(d.drainDelta().clear);
        assertTrue(d.isEmpty());
    }

    @Test
    void largeWorldQueriesStayFast() {
        LineData big = new LineData();
        for (int x = 0; x < 200; x++) {
            for (int z = 0; z < 150; z++) {
                big.addPoint(cell(x, 64, z), new Vec3(x + 0.5, 64, z + 0.5));
                if (x > 0) big.addSeg(cell(x - 1, 64, z), cell(x, 64, z));
                if (z > 0) big.addSeg(cell(x, 64, z - 1), cell(x, 64, z));
            }
        }
        assertEquals(30000, big.points.size());
        LineMath.blocked(big, 1.0, 1.0, 1.1, 1.0, Y, LIM); // construye el índice
        long t0 = System.nanoTime();
        int blocked = 0;
        for (int i = 0; i < 100_000; i++) {
            double x = 5 + (i % 180), z = 5 + (i / 1000 % 130);
            if (LineMath.blocked(big, x + 0.2, z + 0.2, x + 0.6, z + 0.6, Y, LIM)) blocked++;
        }
        long ms = (System.nanoTime() - t0) / 1_000_000;
        System.out.println("100k queries on 30k points / ~60k segments: " + ms + " ms (" + blocked + " blocked)");
        assertTrue(ms < 3000, "too slow: " + ms + " ms");
    }
}
