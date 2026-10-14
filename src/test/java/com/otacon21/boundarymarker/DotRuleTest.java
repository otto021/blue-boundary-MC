package com.otacon21.boundarymarker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Regla visual: punto en extremos, esquinas, cruces y sueltos; sin punto donde la línea pasa recta. */
class DotRuleTest {
    private final Map<Long, Vec3> pts = new HashMap<>();
    private final Set<LineData.Seg> segs = new HashSet<>();

    private long p(int x, int z) {
        long k = BlockPos.asLong(x, 64, z);
        pts.put(k, new Vec3(x + 0.5, 64, z + 0.5));
        return k;
    }

    private void link(long a, long b) {
        segs.add(LineData.Seg.of(a, b));
    }

    @Test
    void straightRunKeepsDotsOnlyAtTheEnds() {
        long a = p(0, 0), b = p(1, 0), c = p(2, 0), d = p(3, 0);
        link(a, b);
        link(b, c);
        link(c, d);
        Set<Long> dots = ClientLines.computeDots(pts, segs);
        assertEquals(Set.of(a, d), dots);
    }

    @Test
    void cornersAndJunctionsKeepTheirDot() {
        long a = p(0, 0), b = p(1, 0), c = p(1, 1); // esquina en b
        link(a, b);
        link(b, c);
        assertTrue(ClientLines.computeDots(pts, segs).contains(b));
        long d = p(2, 0), e = p(1, -1); // b pasa a ser un cruce de 4
        link(b, d);
        link(b, e);
        assertTrue(ClientLines.computeDots(pts, segs).contains(b));
    }

    @Test
    void loneAndDiagonalRunsBehave() {
        long lone = p(10, 10);
        long a = p(0, 5), b = p(1, 6), c = p(2, 7); // diagonal recta
        link(a, b);
        link(b, c);
        Set<Long> dots = ClientLines.computeDots(pts, segs);
        assertTrue(dots.contains(lone));
        assertFalse(dots.contains(b));
        assertTrue(dots.contains(a) && dots.contains(c));
    }
}
