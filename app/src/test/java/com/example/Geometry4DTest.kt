package com.example

import com.example.domain.Geometry4D
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs

class Geometry4DTest {
    @Test fun hypercubeTopology() {
        val g = Geometry4D
        assertEquals(16, g.vertices.toSet().size)
        assertEquals(32, g.edges.size)
        assertEquals(32, g.edges.toSet().size)
        for (i in 0..15) assertEquals(4, g.edges.count { it.a == i || it.b == i })
        for (e in g.edges) {
            assertEquals(1 shl e.axis, e.a xor e.b)
        }
    }

    @Test fun rotationsAreIsometriesAndProjectionIsFinite() {
        val g = Geometry4D
        for (plane in Geometry4D.Plane.values()) for (p in g.vertices) for (i in -36..36) {
            val angle = i * PI / 18
            val q = g.rotate(p, plane, angle)
            assertEquals(p.squaredNorm(), q.squaredNorm(), 1e-10)
            val back = g.rotate(q, plane, -angle)
            assertTrue(abs(back.x-p.x)+abs(back.y-p.y)+abs(back.z-p.z)+abs(back.w-p.w) < 1e-10)
            val projected = g.project(q)
            assertTrue(projected.x.isFinite() && projected.y.isFinite())
        }
    }

    @Test fun standardSphereSections() {
        assertEquals(1.0, Geometry4D.sphereSliceRadius(0.0), 0.0)
        assertEquals(0.0, Geometry4D.sphereSliceRadius(1.0), 0.0)
        assertEquals(0.0, Geometry4D.sphereSliceRadius(-1.0), 0.0)
        assertEquals(0.8, Geometry4D.sphereSliceRadius(0.6), 1e-12)
        assertTrue(runCatching { Geometry4D.sphereSliceRadius(Double.NaN) }.isFailure)
        assertTrue(runCatching { Geometry4D.sphereSliceRadius(1.1) }.isFailure)
    }
}
