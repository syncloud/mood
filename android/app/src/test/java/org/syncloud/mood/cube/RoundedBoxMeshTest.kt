package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class RoundedBoxMeshTest {

    private val generator = RoundedBoxMesh()
    private val mesh = generator.build()
    private val n = generator.samples.size

    @Test
    fun samplesRunFromEdgeToEdgeThroughTheFlatPart() {
        assertEquals(2 * RoundedBoxMesh.DEFAULT_BEVEL_SEGMENTS + RoundedBoxMesh.DEFAULT_FLAT_SEGMENTS + 1, n)
        assertEquals(-1f, generator.samples.first(), 0.0001f)
        assertEquals(1f, generator.samples.last(), 0.0001f)
        assertTrue(generator.samples.zipWithNext().all { (a, b) -> b > a })
        assertTrue(generator.samples.any { abs(it + (1f - RoundedBoxMesh.DEFAULT_RADIUS)) < 0.0001f })
    }

    @Test
    fun vertexAndIndexCounts() {
        assertEquals(6 * n * n, mesh.vertexCount)
        assertEquals(6 * (n - 1) * (n - 1) * 6, mesh.indices.size)
        assertTrue(mesh.vertexCount < 65_536)
        assertTrue(mesh.indices.all { (it.toInt() and 0xFFFF) < mesh.vertexCount })
    }

    @Test
    fun normalsAreUnitLength() {
        (0 until mesh.vertexCount).forEach { i ->
            val normal = mesh.normal(i)
            assertEquals(1f, sqrt(normal.x * normal.x + normal.y * normal.y + normal.z * normal.z), 0.0001f)
        }
    }

    @Test
    fun boxFitsTheUnitCubeAndTouchesEveryFace() {
        val xs = (0 until mesh.vertexCount).map { mesh.position(it).x }
        val ys = (0 until mesh.vertexCount).map { mesh.position(it).y }
        val zs = (0 until mesh.vertexCount).map { mesh.position(it).z }
        listOf(xs, ys, zs).forEach { values ->
            assertEquals(1f, values.max(), 0.0001f)
            assertEquals(-1f, values.min(), 0.0001f)
        }
    }

    @Test
    fun frontCentreIsFlatAndFacesTheViewer() {
        val centre = (0 until mesh.vertexCount).first { mesh.face(it) == BoxFace.FRONT.ordinal && mesh.u(it) == 0.5f && mesh.v(it) == 0.5f }

        assertEquals(Vec3(0f, 0f, 1f), mesh.position(centre))
        assertEquals(Vec3(0f, 0f, 1f), mesh.normal(centre))
    }

    @Test
    fun normalsPointOutwards() {
        (0 until mesh.vertexCount).forEach { i ->
            val p = mesh.position(i)
            val normal = mesh.normal(i)
            assertTrue(p.x * normal.x + p.y * normal.y + p.z * normal.z > 0f)
        }
    }

    @Test
    fun edgesOfNeighbouringFacesMeet() {
        val frontEdge = (0 until mesh.vertexCount).first { mesh.face(it) == BoxFace.FRONT.ordinal && mesh.u(it) == 0f && mesh.v(it) == 0.5f }
        val leftEdge = (0 until mesh.vertexCount).first { mesh.face(it) == BoxFace.LEFT.ordinal && mesh.u(it) == 1f && mesh.v(it) == 0.5f }

        assertClose(mesh.position(frontEdge), mesh.position(leftEdge))
        assertClose(mesh.normal(frontEdge), mesh.normal(leftEdge))
    }

    @Test
    fun uvsAndFaceIdsCoverEveryFace() {
        (0 until mesh.vertexCount).forEach { i ->
            assertTrue(mesh.u(i) in 0f..1f)
            assertTrue(mesh.v(i) in 0f..1f)
        }
        assertEquals(BoxFace.entries.map { it.ordinal }.toSet(), (0 until mesh.vertexCount).map { mesh.face(it) }.toSet())
    }

    @Test
    fun trianglesWindCounterClockwiseFromOutside() {
        for (t in mesh.indices.indices step 3) {
            val a = mesh.position(mesh.indices[t].toInt())
            val b = mesh.position(mesh.indices[t + 1].toInt())
            val c = mesh.position(mesh.indices[t + 2].toInt())
            val ux = b.x - a.x
            val uy = b.y - a.y
            val uz = b.z - a.z
            val vx = c.x - a.x
            val vy = c.y - a.y
            val vz = c.z - a.z
            val cross = Vec3(uy * vz - uz * vy, uz * vx - ux * vz, ux * vy - uy * vx)
            val length = sqrt(cross.x * cross.x + cross.y * cross.y + cross.z * cross.z)
            if (length > 1e-7f) {
                val normal = mesh.normal(mesh.indices[t].toInt())
                assertTrue(cross.x * normal.x + cross.y * normal.y + cross.z * normal.z > 0f)
            }
        }
    }

    private fun assertClose(expected: Vec3, actual: Vec3) {
        assertEquals(expected.x, actual.x, 0.0001f)
        assertEquals(expected.y, actual.y, 0.0001f)
        assertEquals(expected.z, actual.z, 0.0001f)
    }
}
