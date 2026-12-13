package com.example.gl

import android.opengl.GLES30
import com.example.engine.WorldMap
import com.example.model.AccessoryStyle
import com.example.model.BackpackStyle
import com.example.model.BattleMapId
import com.example.model.HairStyle
import com.example.model.HeadgearStyle
import com.example.model.OutfitStyle
import com.example.model.WeaponCategory
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GlMesh(
    val vaoId: Int,
    val vboId: Int,
    val vertexCount: Int
) {
    fun draw(mode: Int = GLES30.GL_TRIANGLES) {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArrays(mode, 0, vertexCount)
    }

    fun release() {
        GLES30.glDeleteBuffers(1, intArrayOf(vboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

class WorldChunkMesh(
    val mesh: GlMesh,
    val centerX: Float,
    val centerY: Float,
    val centerZ: Float,
    val radius: Float
) {
    fun draw() = mesh.draw()
    fun release() = mesh.release()
}

class InstancedMesh(
    val vaoId: Int,
    val geomVboId: Int,
    val instanceVboIds: IntArray,
    val vertexCount: Int,
    val maxInstances: Int
) {
    fun drawInstanced(instanceCount: Int) {
        if (instanceCount <= 0) return
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawArraysInstanced(GLES30.GL_TRIANGLES, 0, vertexCount, instanceCount.coerceAtMost(maxInstances))
    }

    fun updateInstanceBuffer(slotIndex: Int, data: FloatArray, floatCount: Int, bufferScratch: FloatBuffer) {
        if (floatCount <= 0) return
        bufferScratch.clear()
        bufferScratch.put(data, 0, floatCount)
        bufferScratch.position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, instanceVboIds[slotIndex])
        GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, floatCount * 4, bufferScratch)
    }

    fun release() {
        GLES30.glDeleteBuffers(instanceVboIds.size, instanceVboIds, 0)
        GLES30.glDeleteBuffers(1, intArrayOf(geomVboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }
}

class MeshAccumulator(initialFloats: Int = 65536) {
    private var data = FloatArray(initialFloats)
    private var count = 0

    private fun ensureCapacity(extra: Int) {
        if (count + extra > data.size) {
            data = data.copyOf(maxOf(data.size * 2, count + extra))
        }
    }

    fun addVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        ensureCapacity(9)
        data[count++] = x
        data[count++] = y
        data[count++] = z
        data[count++] = nx
        data[count++] = ny
        data[count++] = nz
        data[count++] = r
        data[count++] = g
        data[count++] = b
    }

    fun addTri(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        addVertex(x1, y1, z1, nx, ny, nz, r, g, b)
        addVertex(x2, y2, z2, nx, ny, nz, r, g, b)
        addVertex(x3, y3, z3, nx, ny, nz, r, g, b)
    }

    fun addQuad(
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        x4: Float, y4: Float, z4: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float
    ) {
        addTri(x1, y1, z1, x2, y2, z2, x3, y3, z3, nx, ny, nz, r, g, b)
        addTri(x1, y1, z1, x3, y3, z3, x4, y4, z4, nx, ny, nz, r, g, b)
    }

    fun addBox(
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        r: Float, g: Float, b: Float
    ) {
        addQuad(minX, maxY, minZ, minX, maxY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, 0f, 1f, 0f, r, g, b)
        addQuad(minX, minY, maxZ, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, 0f, -1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f)
        addQuad(minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, 0f, 0f, 1f, r * 0.94f, g * 0.94f, b * 0.94f)
        addQuad(maxX, minY, minZ, minX, minY, minZ, minX, maxY, minZ, maxX, maxY, minZ, 0f, 0f, -1f, r * 0.90f, g * 0.90f, b * 0.90f)
        addQuad(maxX, minY, maxZ, maxX, minY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, 1f, 0f, 0f, r * 0.92f, g * 0.92f, b * 0.92f)
        addQuad(minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, -1f, 0f, 0f, r * 0.87f, g * 0.87f, b * 0.87f)
    }

    fun addTaperedBox(
        cx: Float, minY: Float, cz: Float,
        halfWBottom: Float, halfDBottom: Float,
        halfWTop: Float, halfDTop: Float,
        height: Float,
        r: Float, g: Float, b: Float
    ) {
        val maxY = minY + height
        // Top & Bottom
        addQuad(cx - halfWTop, maxY, cz - halfDTop, cx - halfWTop, maxY, cz + halfDTop, cx + halfWTop, maxY, cz + halfDTop, cx + halfWTop, maxY, cz - halfDTop, 0f, 1f, 0f, r, g, b)
        addQuad(cx - halfWBottom, minY, cz + halfDBottom, cx - halfWBottom, minY, cz - halfDBottom, cx + halfWBottom, minY, cz - halfDBottom, cx + halfWBottom, minY, cz + halfDBottom, 0f, -1f, 0f, r * 0.72f, g * 0.72f, b * 0.72f)
        // Front (-Z) & Back (+Z)
        addQuad(cx + halfWBottom, minY, cz - halfDBottom, cx - halfWBottom, minY, cz - halfDBottom, cx - halfWTop, maxY, cz - halfDTop, cx + halfWTop, maxY, cz - halfDTop, 0f, 0.1f, -1f, r * 0.95f, g * 0.95f, b * 0.95f)
        addQuad(cx - halfWBottom, minY, cz + halfDBottom, cx + halfWBottom, minY, cz + halfDBottom, cx + halfWTop, maxY, cz + halfDTop, cx - halfWTop, maxY, cz + halfDTop, 0f, 0.1f, 1f, r * 0.90f, g * 0.90f, b * 0.90f)
        // Right (+X) & Left (-X)
        addQuad(cx + halfWBottom, minY, cz + halfDBottom, cx + halfWBottom, minY, cz - halfDBottom, cx + halfWTop, maxY, cz - halfDTop, cx + halfWTop, maxY, cz + halfDTop, 1f, 0.1f, 0f, r * 0.92f, g * 0.92f, b * 0.92f)
        addQuad(cx - halfWBottom, minY, cz - halfDBottom, cx - halfWBottom, minY, cz + halfDBottom, cx - halfWTop, maxY, cz + halfDTop, cx - halfWTop, maxY, cz - halfDTop, -1f, 0.1f, 0f, r * 0.88f, g * 0.88f, b * 0.88f)
    }

    data class LatheRing(
        val y: Float,
        val rx: Float,
        val rz: Float = rx,
        val ox: Float = 0f,
        val oz: Float = 0f,
        val r: Float = 1f,
        val g: Float = 1f,
        val b: Float = 1f
    )

    fun addSmoothLathe(
        cx: Float,
        cz: Float,
        rings: List<LatheRing>,
        segments: Int,
        zScale: Float = 1.0f,
        capBottom: Boolean = true,
        capTop: Boolean = true
    ) {
        if (rings.size < 2 || segments < 3) return
        val nRings = rings.size
        val twoPi = 2f * PI.toFloat()

        // Compute smooth vertical slope per ring
        val ringNy = FloatArray(nRings)
        for (k in 0 until nRings) {
            val prev = rings[(k - 1).coerceAtLeast(0)]
            val next = rings[(k + 1).coerceAtMost(nRings - 1)]
            val dy = (next.y - prev.y).let { if (kotlin.math.abs(it) < 1e-4f) 0.001f else it }
            val dr = ((next.rx + next.rz) - (prev.rx + prev.rz)) * 0.5f
            ringNy[k] = -dr / dy
        }

        for (k in 0 until nRings - 1) {
            val rb = rings[k]
            val rt = rings[k + 1]
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * twoPi
                val a1 = ((i + 1).toFloat() / segments) * twoPi
                val c0 = cos(a0); val s0 = sin(a0)
                val c1 = cos(a1); val s1 = sin(a1)

                val x0b = cx + rb.ox + c0 * rb.rx; val z0b = cz + rb.oz + s0 * rb.rz * zScale
                val x1b = cx + rb.ox + c1 * rb.rx; val z1b = cz + rb.oz + s1 * rb.rz * zScale
                val x0t = cx + rt.ox + c0 * rt.rx; val z0t = cz + rt.oz + s0 * rt.rz * zScale
                val x1t = cx + rt.ox + c1 * rt.rx; val z1t = cz + rt.oz + s1 * rt.rz * zScale

                fun normX(c: Float, s: Float, r: LatheRing, nyRaw: Float): Triple<Float, Float, Float> {
                    val nx = if (r.rx > 1e-4f) c / r.rx else c
                    val nz = if (r.rz * zScale > 1e-4f) s / (r.rz * zScale) else s
                    val radialLen = kotlin.math.sqrt(nx * nx + nz * nz).coerceAtLeast(1e-4f)
                    val ux = nx / radialLen
                    val uz = nz / radialLen
                    val len = kotlin.math.sqrt(ux * ux + nyRaw * nyRaw + uz * uz).coerceAtLeast(1e-4f)
                    return Triple(ux / len, nyRaw / len, uz / len)
                }

                val n0b = normX(c0, s0, rb, ringNy[k])
                val n1b = normX(c1, s1, rb, ringNy[k])
                val n0t = normX(c0, s0, rt, ringNy[k + 1])
                val n1t = normX(c1, s1, rt, ringNy[k + 1])

                // Outward CCW winding: p1b -> p0b -> p0t -> p1t
                addVertex(x1b, rb.y, z1b, n1b.first, n1b.second, n1b.third, rb.r, rb.g, rb.b)
                addVertex(x0b, rb.y, z0b, n0b.first, n0b.second, n0b.third, rb.r, rb.g, rb.b)
                addVertex(x0t, rt.y, z0t, n0t.first, n0t.second, n0t.third, rt.r, rt.g, rt.b)

                addVertex(x1b, rb.y, z1b, n1b.first, n1b.second, n1b.third, rb.r, rb.g, rb.b)
                addVertex(x0t, rt.y, z0t, n0t.first, n0t.second, n0t.third, rt.r, rt.g, rt.b)
                addVertex(x1t, rt.y, z1t, n1t.first, n1t.second, n1t.third, rt.r, rt.g, rt.b)
            }
        }

        if (capBottom && (rings.first().rx > 0.004f || rings.first().rz > 0.004f)) {
            val r0 = rings.first()
            val cbx = cx + r0.ox
            val cbz = cz + r0.oz
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * twoPi
                val a1 = ((i + 1).toFloat() / segments) * twoPi
                val x0 = cbx + cos(a0) * r0.rx; val z0 = cbz + sin(a0) * r0.rz * zScale
                val x1 = cbx + cos(a1) * r0.rx; val z1 = cbz + sin(a1) * r0.rz * zScale
                addTri(cbx, r0.y, cbz, x0, r0.y, z0, x1, r0.y, z1, 0f, -1f, 0f, r0.r * 0.8f, r0.g * 0.8f, r0.b * 0.8f)
            }
        }
        if (capTop && (rings.last().rx > 0.004f || rings.last().rz > 0.004f)) {
            val rN = rings.last()
            val ctx = cx + rN.ox
            val ctz = cz + rN.oz
            for (i in 0 until segments) {
                val a0 = (i.toFloat() / segments) * twoPi
                val a1 = ((i + 1).toFloat() / segments) * twoPi
                val x0 = ctx + cos(a0) * rN.rx; val z0 = ctz + sin(a0) * rN.rz * zScale
                val x1 = ctx + cos(a1) * rN.rx; val z1 = ctz + sin(a1) * rN.rz * zScale
                addTri(ctx, rN.y, ctz, x1, rN.y, z1, x0, rN.y, z0, 0f, 1f, 0f, rN.r, rN.g, rN.b)
            }
        }
    }

    fun addOrientedLimb(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        r0: Float, r1: Float,
        segments: Int,
        r: Float, g: Float, b: Float,
        capStart: Boolean = true,
        capEnd: Boolean = true
    ) {
        val dx = x1 - x0
        val dy = y1 - y0
        val dz = z1 - z0
        val len = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz)
        if (len < 1e-4f) return
        val ax = dx / len; val ay = dy / len; val az = dz / len

        // Orthonormal basis (u, v) perpendicular to axis (ax, ay, az)
        var rx = 1f; var ry = 0f; var rz = 0f
        if (kotlin.math.abs(ax) > 0.85f) {
            rx = 0f; ry = 1f; rz = 0f
        }
        // u = normalize(axis x ref)
        var ux = ay * rz - az * ry
        var uy = az * rx - ax * rz
        var uz = ax * ry - ay * rx
        val uLen = kotlin.math.sqrt(ux * ux + uy * uy + uz * uz).coerceAtLeast(1e-4f)
        ux /= uLen; uy /= uLen; uz /= uLen
        // v = axis x u
        val vx = ay * uz - az * uy
        val vy = az * ux - ax * uz
        val vz = ax * uy - ay * ux

        val twoPi = 2f * PI.toFloat()
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * twoPi
            val a1 = ((i + 1).toFloat() / segments) * twoPi
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            val n0x = uComponent(ux, vx, c0, s0); val n0y = uComponent(uy, vy, c0, s0); val n0z = uComponent(uz, vz, c0, s0)
            val n1x = uComponent(ux, vx, c1, s1); val n1y = uComponent(uy, vy, c1, s1); val n1z = uComponent(uz, vz, c1, s1)

            val p0bx = x0 + n0x * r0; val p0by = y0 + n0y * r0; val p0bz = z0 + n0z * r0
            val p1bx = x0 + n1x * r0; val p1by = y0 + n1y * r0; val p1bz = z0 + n1z * r0
            val p0tx = x1 + n0x * r1; val p0ty = y1 + n0y * r1; val p0tz = z1 + n0z * r1
            val p1tx = x1 + n1x * r1; val p1ty = y1 + n1y * r1; val p1tz = z1 + n1z * r1

            addVertex(p1bx, p1by, p1bz, n1x, n1y, n1z, r * 0.94f, g * 0.94f, b * 0.94f)
            addVertex(p0bx, p0by, p0bz, n0x, n0y, n0z, r * 0.94f, g * 0.94f, b * 0.94f)
            addVertex(p0tx, p0ty, p0tz, n0x, n0y, n0z, r, g, b)

            addVertex(p1bx, p1by, p1bz, n1x, n1y, n1z, r * 0.94f, g * 0.94f, b * 0.94f)
            addVertex(p0tx, p0ty, p0tz, n0x, n0y, n0z, r, g, b)
            addVertex(p1tx, p1ty, p1tz, n1x, n1y, n1z, r, g, b)

            if (capStart && r0 > 0.003f) {
                addTri(x0, y0, z0, p0bx, p0by, p0bz, p1bx, p1by, p1bz, -ax, -ay, -az, r * 0.85f, g * 0.85f, b * 0.85f)
            }
            if (capEnd && r1 > 0.003f) {
                addTri(x1, y1, z1, p1tx, p1ty, p1tz, p0tx, p0ty, p0tz, ax, ay, az, r, g, b)
            }
        }
    }

    private fun uComponent(u: Float, v: Float, c: Float, s: Float): Float = u * c + v * s

    fun addCylinder(
        cx: Float, baseY: Float, cz: Float,
        radiusBottom: Float, radiusTop: Float, height: Float,
        segments: Int, r: Float, g: Float, b: Float,
        capped: Boolean = true,
        zScale: Float = 1.0f
    ) {
        val topY = baseY + height
        val slopeNy = (radiusBottom - radiusTop) / height.coerceAtLeast(0.01f)
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segments) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)

            val x0b = cx + c0 * radiusBottom; val z0b = cz + s0 * radiusBottom * zScale
            val x1b = cx + c1 * radiusBottom; val z1b = cz + s1 * radiusBottom * zScale
            val x0t = cx + c0 * radiusTop; val z0t = cz + s0 * radiusTop * zScale
            val x1t = cx + c1 * radiusTop; val z1t = cz + s1 * radiusTop * zScale

            val n0Len = kotlin.math.sqrt(c0 * c0 + slopeNy * slopeNy + (s0 / zScale) * (s0 / zScale)).coerceAtLeast(1e-4f)
            val n1Len = kotlin.math.sqrt(c1 * c1 + slopeNy * slopeNy + (s1 / zScale) * (s1 / zScale)).coerceAtLeast(1e-4f)
            val n0x = c0 / n0Len; val n0y = slopeNy / n0Len; val n0z = (s0 / zScale) / n0Len
            val n1x = c1 / n1Len; val n1y = slopeNy / n1Len; val n1z = (s1 / zScale) / n1Len

            // Outward CCW with smooth per-vertex normals
            addVertex(x1b, baseY, z1b, n1x, n1y, n1z, r, g, b)
            addVertex(x0b, baseY, z0b, n0x, n0y, n0z, r, g, b)
            addVertex(x0t, topY, z0t, n0x, n0y, n0z, r, g, b)

            addVertex(x1b, baseY, z1b, n1x, n1y, n1z, r, g, b)
            addVertex(x0t, topY, z0t, n0x, n0y, n0z, r, g, b)
            addVertex(x1t, topY, z1t, n1x, n1y, n1z, r, g, b)

            if (capped && radiusTop > 0.008f) {
                addTri(cx, topY, cz, x1t, topY, z1t, x0t, topY, z0t, 0f, 1f, 0f, r, g, b)
            }
        }
    }

    fun buildGlMesh(): GlMesh {
        val floats = count
        val vertexCount = floats / 9
        val bb: ByteBuffer = ByteBuffer.allocateDirect(floats * 4).order(ByteOrder.nativeOrder())
        val fb: FloatBuffer = bb.asFloatBuffer()
        fb.put(data, 0, floats)
        fb.position(0)

        val vao = IntArray(1)
        val vbo = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(1, vbo, 0)

        GLES30.glBindVertexArray(vao[0])
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, floats * 4, fb, GLES30.GL_STATIC_DRAW)

        val stride = 9 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 3, GLES30.GL_FLOAT, false, stride, 6 * 4)

        GLES30.glBindVertexArray(0)
        return GlMesh(vao[0], vbo[0], vertexCount)
    }
}

object MeshBuilder {

    fun buildTerrainMesh(map: WorldMap, resolution: Int): GlMesh {
        val acc = MeshAccumulator(resolution * resolution * 54)
        val min = -map.halfSize - 25f
        val max = map.halfSize + 25f
        val step = (max - min) / resolution

        val n00 = FloatArray(3)
        val n10 = FloatArray(3)
        val n01 = FloatArray(3)
        val n11 = FloatArray(3)
        val c00 = FloatArray(3)
        val c10 = FloatArray(3)
        val c01 = FloatArray(3)
        val c11 = FloatArray(3)

        for (gz in 0 until resolution) {
            val z0 = min + gz * step
            val z1 = z0 + step
            for (gx in 0 until resolution) {
                val x0 = min + gx * step
                val x1 = x0 + step

                val y00 = map.getHeight(x0, z0)
                val y10 = map.getHeight(x1, z0)
                val y01 = map.getHeight(x0, z1)
                val y11 = map.getHeight(x1, z1)

                map.getTerrainNormal(x0, z0, n00)
                map.getTerrainNormal(x1, z0, n10)
                map.getTerrainNormal(x0, z1, n01)
                map.getTerrainNormal(x1, z1, n11)

                map.getTerrainColor(x0, z0, y00, n00[1], c00)
                map.getTerrainColor(x1, z0, y10, n10[1], c10)
                map.getTerrainColor(x0, z1, y01, n01[1], c01)
                map.getTerrainColor(x1, z1, y11, n11[1], c11)

                acc.addVertex(x0, y00, z0, n00[0], n00[1], n00[2], c00[0], c00[1], c00[2])
                acc.addVertex(x0, y01, z1, n01[0], n01[1], n01[2], c01[0], c01[1], c01[2])
                acc.addVertex(x1, y11, z1, n11[0], n11[1], n11[2], c11[0], c11[1], c11[2])

                acc.addVertex(x0, y00, z0, n00[0], n00[1], n00[2], c00[0], c00[1], c00[2])
                acc.addVertex(x1, y11, z1, n11[0], n11[1], n11[2], c11[0], c11[1], c11[2])
                acc.addVertex(x1, y10, z0, n10[0], n10[1], n10[2], c10[0], c10[1], c10[2])
            }
        }
        return acc.buildGlMesh()
    }

    fun buildWorldBuildingsMesh(map: WorldMap): GlMesh {
        val acc = MeshAccumulator(84000)
        for (b in map.boxes) {
            acc.addBox(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, b.r, b.g, b.b)
        }
        return acc.buildGlMesh()
    }

    fun buildWorldBuildingsQuadrants(map: WorldMap): List<WorldChunkMesh> {
        val buckets = Array(4) { ArrayList<com.example.engine.WorldBox>(160) }
        for (b in map.boxes) {
            val cx = (b.minX + b.maxX) * 0.5f
            val cz = (b.minZ + b.maxZ) * 0.5f
            buckets[map.quadrantFor(cx, cz)].add(b)
        }
        val chunks = ArrayList<WorldChunkMesh>(4)
        for (q in 0 until 4) {
            val list = buckets[q]
            if (list.isEmpty()) continue
            var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var minZ = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
            val acc = MeshAccumulator(list.size * 220)
            for (b in list) {
                acc.addBox(b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ, b.r, b.g, b.b)
                if (b.minX < minX) minX = b.minX
                if (b.minY < minY) minY = b.minY
                if (b.minZ < minZ) minZ = b.minZ
                if (b.maxX > maxX) maxX = b.maxX
                if (b.maxY > maxY) maxY = b.maxY
                if (b.maxZ > maxZ) maxZ = b.maxZ
            }
            val cx = (minX + maxX) * 0.5f
            val cy = (minY + maxY) * 0.5f
            val cz = (minZ + maxZ) * 0.5f
            val dx = maxX - cx; val dy = maxY - cy; val dz = maxZ - cz
            val radius = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz) + 2f
            chunks.add(WorldChunkMesh(acc.buildGlMesh(), cx, cy, cz, radius))
        }
        return chunks
    }

    fun buildWorldFoliageMesh(map: WorldMap): GlMesh {
        val acc = MeshAccumulator(96000)
        appendFoliageProps(acc, map, map.trees, map.rocks)
        return acc.buildGlMesh()
    }

    fun buildWorldFoliageQuadrants(map: WorldMap): List<WorldChunkMesh> {
        val treeBuckets = Array(4) { ArrayList<com.example.engine.TreeProp>(64) }
        val rockBuckets = Array(4) { ArrayList<com.example.engine.RockProp>(32) }
        for (t in map.trees) treeBuckets[map.quadrantFor(t.x, t.z)].add(t)
        for (r in map.rocks) rockBuckets[map.quadrantFor(r.x, r.z)].add(r)

        val chunks = ArrayList<WorldChunkMesh>(4)
        for (q in 0 until 4) {
            val trees = treeBuckets[q]
            val rocks = rockBuckets[q]
            if (trees.isEmpty() && rocks.isEmpty()) continue
            var minX = Float.MAX_VALUE; var minY = Float.MAX_VALUE; var minZ = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE; var maxY = -Float.MAX_VALUE; var maxZ = -Float.MAX_VALUE
            for (t in trees) {
                val r = t.radius * 3.5f
                if (t.x - r < minX) minX = t.x - r
                if (t.y < minY) minY = t.y
                if (t.z - r < minZ) minZ = t.z - r
                if (t.x + r > maxX) maxX = t.x + r
                if (t.y + t.height > maxY) maxY = t.y + t.height
                if (t.z + r > maxZ) maxZ = t.z + r
            }
            for (r in rocks) {
                if (r.x - r.radius < minX) minX = r.x - r.radius
                if (r.y < minY) minY = r.y
                if (r.z - r.radius < minZ) minZ = r.z - r.radius
                if (r.x + r.radius > maxX) maxX = r.x + r.radius
                if (r.y + r.height > maxY) maxY = r.y + r.height
                if (r.z + r.radius > maxZ) maxZ = r.z + r.radius
            }
            val acc = MeshAccumulator((trees.size * 520 + rocks.size * 340).coerceAtLeast(1024))
            appendFoliageProps(acc, map, trees, rocks)
            val cx = (minX + maxX) * 0.5f
            val cy = (minY + maxY) * 0.5f
            val cz = (minZ + maxZ) * 0.5f
            val dx = maxX - cx; val dy = maxY - cy; val dz = maxZ - cz
            val radius = kotlin.math.sqrt(dx * dx + dy * dy + dz * dz) + 2f
            chunks.add(WorldChunkMesh(acc.buildGlMesh(), cx, cy, cz, radius))
        }
        return chunks
    }

    private fun appendFoliageProps(
        acc: MeshAccumulator,
        map: WorldMap,
        trees: List<com.example.engine.TreeProp>,
        rocks: List<com.example.engine.RockProp>
    ) {
        val fc = map.config.treeFoliageColor
        for (t in trees) {
            // Tapered bark trunk + root flare
            acc.addCylinder(t.x, t.y - 0.3f, t.z, t.radius * 0.62f, t.radius * 0.28f, t.height * 0.52f, 6, 0.34f, 0.22f, 0.12f)
            if (map.mapId == BattleMapId.EMERALD_ATOLL) {
                acc.addCylinder(t.x, t.y + t.height * 0.38f, t.z, t.radius * 3.5f, 0.28f, t.height * 0.30f, 7, fc[0], fc[1], fc[2], capped = false)
                acc.addCylinder(t.x, t.y + t.height * 0.55f, t.z, t.radius * 2.6f, 0.14f, t.height * 0.26f, 7, fc[0] * 1.16f, fc[1] * 1.16f, fc[2] * 1.1f, capped = false)
                acc.addCylinder(t.x + t.radius * 0.55f, t.y + t.height * 0.48f, t.z - t.radius * 0.35f, t.radius * 1.9f, 0.18f, t.height * 0.22f, 6, fc[0] * 0.94f, fc[1] * 1.05f, fc[2] * 0.95f, capped = false)
            } else {
                acc.addCylinder(t.x, t.y + t.height * 0.28f, t.z, t.radius * 3.2f, 0.18f, t.height * 0.38f, 6, fc[0], fc[1], fc[2], capped = false)
                acc.addCylinder(t.x, t.y + t.height * 0.52f, t.z, t.radius * 2.5f, 0.12f, t.height * 0.34f, 6, fc[0] * 1.09f, fc[1] * 1.09f, fc[2] * 1.09f, capped = false)
                val tipR = if (map.mapId == BattleMapId.FROSTBITE_PEAKS) 0.88f else fc[0] * 1.20f
                val tipG = if (map.mapId == BattleMapId.FROSTBITE_PEAKS) 0.92f else fc[1] * 1.20f
                val tipB = if (map.mapId == BattleMapId.FROSTBITE_PEAKS) 0.98f else fc[2] * 1.20f
                acc.addCylinder(t.x, t.y + t.height * 0.72f, t.z, t.radius * 1.6f, 0.04f, t.height * 0.28f, 6, tipR, tipG, tipB, capped = false)
            }
        }
        val rc = map.config.rockColor
        for (r in rocks) {
            acc.addCylinder(r.x, r.y - 0.3f, r.z, r.radius, r.radius * 0.60f, r.height, 7, rc[0], rc[1], rc[2])
            acc.addCylinder(r.x + r.radius * 0.42f, r.y - 0.3f, r.z - r.radius * 0.22f, r.radius * 0.58f, r.radius * 0.26f, r.height * 0.68f, 6, rc[0] * 0.9f, rc[1] * 0.9f, rc[2] * 0.9f)
        }
    }

    fun buildWaterPlaneMesh(map: WorldMap): GlMesh {
        val acc = MeshAccumulator(64)
        val s = map.halfSize + 190f
        val y = map.config.waterLevel
        val wc = map.config.waterColor
        acc.addQuad(-s, y, -s, -s, y, s, s, y, s, s, y, -s, 0f, 1f, 0f, wc[0], wc[1], wc[2])
        return acc.buildGlMesh()
    }

    fun buildUnitCube(r: Float = 1f, g: Float = 1f, b: Float = 1f): GlMesh {
        val acc = MeshAccumulator(512)
        acc.addBox(-0.5f, -0.5f, -0.5f, 0.5f, 0.5f, 0.5f, r, g, b)
        return acc.buildGlMesh()
    }

    // ---- ARTICULATED REALISTIC HUMAN CHARACTER MESHES ----

    /**
     * Sculpted human cranium, jawline, chin, cheekbones, brow ridge, ears & nose bridge (tinted to operator skinToneRgb).
     */
    fun buildHumanHeadSkinMesh(): GlMesh {
        val acc = MeshAccumulator(4096)
        // Anatomical neck & sculpted head profile (14 segments, smooth normals)
        acc.addSmoothLathe(
            cx = 0f,
            cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.100f, 0.064f, 0.062f, oz = 0.018f, r = 0.85f, g = 0.82f, b = 0.82f),
                MeshAccumulator.LatheRing(-0.045f, 0.056f, 0.055f, oz = 0.012f, r = 0.90f, g = 0.87f, b = 0.86f),
                MeshAccumulator.LatheRing(0.002f, 0.058f, 0.066f, oz = 0.004f, r = 0.92f, g = 0.89f, b = 0.88f),
                MeshAccumulator.LatheRing(0.025f, 0.080f, 0.098f, oz = -0.018f, r = 0.97f, g = 0.94f, b = 0.93f), // Chin & jaw line
                MeshAccumulator.LatheRing(0.068f, 0.104f, 0.114f, oz = -0.010f, r = 1.00f, g = 0.96f, b = 0.95f), // Lower cheeks
                MeshAccumulator.LatheRing(0.118f, 0.116f, 0.122f, oz = -0.004f, r = 1.00f, g = 0.97f, b = 0.96f), // Cheekbones
                MeshAccumulator.LatheRing(0.165f, 0.114f, 0.123f, oz = 0.002f, r = 0.98f, g = 0.96f, b = 0.96f),  // Brow & temples
                MeshAccumulator.LatheRing(0.218f, 0.108f, 0.118f, oz = 0.010f, r = 0.97f, g = 0.96f, b = 0.96f),  // Forehead
                MeshAccumulator.LatheRing(0.258f, 0.082f, 0.090f, oz = 0.016f, r = 0.95f, g = 0.94f, b = 0.94f),
                MeshAccumulator.LatheRing(0.278f, 0.032f, 0.036f, oz = 0.018f, r = 0.94f, g = 0.93f, b = 0.93f)
            ),
            segments = 14
        )
        // Sculpted brow ridge over eye sockets
        acc.addOrientedLimb(-0.072f, 0.165f, -0.114f, 0f, 0.169f, -0.124f, 0.014f, 0.016f, 8, 0.97f, 0.94f, 0.93f)
        acc.addOrientedLimb(0.072f, 0.165f, -0.114f, 0f, 0.169f, -0.124f, 0.014f, 0.016f, 8, 0.97f, 0.94f, 0.93f)
        // Sculpted nose bridge, tip & nasal wings facing -Z
        acc.addOrientedLimb(0f, 0.156f, -0.116f, 0f, 0.098f, -0.140f, 0.011f, 0.014f, 8, 1.0f, 0.95f, 0.94f)
        acc.addOrientedLimb(-0.013f, 0.095f, -0.126f, 0.013f, 0.095f, -0.126f, 0.010f, 0.010f, 6, 0.96f, 0.90f, 0.89f)
        // Cheekbone & chin contours
        acc.addOrientedLimb(-0.074f, 0.112f, -0.098f, -0.044f, 0.114f, -0.114f, 0.016f, 0.018f, 7, 1.0f, 0.95f, 0.94f)
        acc.addOrientedLimb(0.074f, 0.112f, -0.098f, 0.044f, 0.114f, -0.114f, 0.016f, 0.018f, 7, 1.0f, 0.95f, 0.94f)
        // Contoured outer ears (helix & lobe)
        acc.addOrientedLimb(-0.118f, 0.100f, 0.014f, -0.124f, 0.168f, 0.024f, 0.015f, 0.019f, 7, 0.93f, 0.87f, 0.86f)
        acc.addOrientedLimb(0.118f, 0.100f, 0.014f, 0.124f, 0.168f, 0.024f, 0.015f, 0.019f, 7, 0.93f, 0.87f, 0.86f)
        return acc.buildGlMesh()
    }

    /**
     * Crisp curved eye sclera, dark pupils, specular eye highlights, arched 3D eyebrows, and sculpted lips.
     */
    fun buildHumanEyesAndFeaturesMesh(): GlMesh {
        val acc = MeshAccumulator(1024)
        // Left & right eye sclera (slight outward curvature)
        acc.addQuad(-0.068f, 0.136f, -0.118f, -0.047f, 0.135f, -0.124f, -0.047f, 0.155f, -0.124f, -0.068f, 0.153f, -0.118f, -0.2f, 0f, -0.98f, 0.96f, 0.96f, 0.98f)
        acc.addQuad(-0.047f, 0.135f, -0.124f, -0.025f, 0.136f, -0.118f, -0.025f, 0.153f, -0.118f, -0.047f, 0.155f, -0.124f, 0.2f, 0f, -0.98f, 0.96f, 0.96f, 0.98f)

        acc.addQuad(0.025f, 0.136f, -0.118f, 0.047f, 0.135f, -0.124f, 0.047f, 0.155f, -0.124f, 0.025f, 0.153f, -0.118f, -0.2f, 0f, -0.98f, 0.96f, 0.96f, 0.98f)
        acc.addQuad(0.047f, 0.135f, -0.124f, 0.068f, 0.136f, -0.118f, 0.068f, 0.153f, -0.118f, 0.047f, 0.155f, -0.124f, 0.2f, 0f, -0.98f, 0.96f, 0.96f, 0.98f)

        // Upper lash / eye frame line
        acc.addOrientedLimb(-0.070f, 0.153f, -0.119f, -0.024f, 0.154f, -0.119f, 0.0032f, 0.0032f, 5, 0.10f, 0.08f, 0.08f)
        acc.addOrientedLimb(0.024f, 0.154f, -0.119f, 0.070f, 0.153f, -0.119f, 0.0032f, 0.0032f, 5, 0.10f, 0.08f, 0.08f)

        // Pupils + crisp white catchlight highlights layered right in front of iris plane
        acc.addQuad(-0.051f, 0.140f, -0.1268f, -0.042f, 0.140f, -0.1268f, -0.042f, 0.150f, -0.1268f, -0.051f, 0.150f, -0.1268f, 0f, 0f, -1f, 0.05f, 0.05f, 0.07f)
        acc.addQuad(0.042f, 0.140f, -0.1268f, 0.051f, 0.140f, -0.1268f, 0.051f, 0.150f, -0.1268f, 0.042f, 0.150f, -0.1268f, 0f, 0f, -1f, 0.05f, 0.05f, 0.07f)
        acc.addQuad(-0.053f, 0.148f, -0.1274f, -0.049f, 0.148f, -0.1274f, -0.049f, 0.152f, -0.1274f, -0.053f, 0.152f, -0.1274f, 0f, 0f, -1f, 0.98f, 0.99f, 1.0f)
        acc.addQuad(0.040f, 0.148f, -0.1274f, 0.044f, 0.148f, -0.1274f, 0.044f, 0.152f, -0.1274f, 0.040f, 0.152f, -0.1274f, 0f, 0f, -1f, 0.98f, 0.99f, 1.0f)

        // Arched 3D eyebrows
        acc.addOrientedLimb(-0.072f, 0.165f, -0.121f, -0.046f, 0.174f, -0.126f, 0.0048f, 0.0055f, 5, 0.14f, 0.10f, 0.08f)
        acc.addOrientedLimb(-0.046f, 0.174f, -0.126f, -0.022f, 0.168f, -0.124f, 0.0055f, 0.0040f, 5, 0.14f, 0.10f, 0.08f)
        acc.addOrientedLimb(0.022f, 0.168f, -0.124f, 0.046f, 0.174f, -0.126f, 0.0040f, 0.0055f, 5, 0.14f, 0.10f, 0.08f)
        acc.addOrientedLimb(0.046f, 0.174f, -0.126f, 0.072f, 0.165f, -0.121f, 0.0055f, 0.0048f, 5, 0.14f, 0.10f, 0.08f)

        // Sculpted upper & lower lips
        acc.addOrientedLimb(-0.026f, 0.056f, -0.116f, 0f, 0.059f, -0.122f, 0.0042f, 0.0058f, 6, 0.48f, 0.28f, 0.27f)
        acc.addOrientedLimb(0f, 0.059f, -0.122f, 0.026f, 0.056f, -0.116f, 0.0058f, 0.0042f, 6, 0.48f, 0.28f, 0.27f)
        acc.addOrientedLimb(-0.022f, 0.046f, -0.115f, 0.022f, 0.046f, -0.115f, 0.0055f, 0.0055f, 6, 0.56f, 0.34f, 0.32f)
        return acc.buildGlMesh()
    }

    /**
     * Separate eye irises (tinted per operator eyeColorRgb).
     */
    fun buildHumanIrisMesh(): GlMesh {
        val acc = MeshAccumulator(256)
        acc.addQuad(-0.056f, 0.137f, -0.1258f, -0.037f, 0.137f, -0.1258f, -0.037f, 0.153f, -0.1258f, -0.056f, 0.153f, -0.1258f, 0f, 0f, -1f, 1f, 1f, 1f)
        acc.addQuad(0.037f, 0.137f, -0.1258f, 0.056f, 0.137f, -0.1258f, 0.056f, 0.153f, -0.1258f, 0.037f, 0.153f, -0.1258f, 0f, 0f, -1f, 1f, 1f, 1f)
        return acc.buildGlMesh()
    }

    /**
     * Animated upper eyelids (scaled vertically around eye top in CharacterRigAssets for blinking & focused aim/hit expressions).
     */
    fun buildHumanEyelidsMesh(): GlMesh {
        val acc = MeshAccumulator(256)
        // Unit height [0 .. -0.022] extending down from y=0 so scaling Y blinks smoothly down over eyes
        acc.addBox(-0.070f, -0.022f, -0.129f, -0.023f, 0.0f, -0.116f, 0.94f, 0.90f, 0.89f)
        acc.addBox(0.023f, -0.022f, -0.129f, 0.070f, 0.0f, -0.116f, 0.94f, 0.90f, 0.89f)
        return acc.buildGlMesh()
    }

    /**
     * 6 distinct sculpted 3D hairstyles (smooth cap + layered strands, bangs & sideburns).
     */
    fun buildHairStyleMesh(style: HairStyle): GlMesh {
        val acc = MeshAccumulator(2400)
        // Smooth sculpted cranial hair cap
        acc.addSmoothLathe(
            cx = 0f,
            cz = 0.012f,
            rings = listOf(
                MeshAccumulator.LatheRing(0.155f, 0.122f, 0.128f, oz = 0.008f, r = 0.86f, g = 0.86f, b = 0.86f),
                MeshAccumulator.LatheRing(0.205f, 0.125f, 0.132f, oz = 0.004f, r = 0.94f, g = 0.94f, b = 0.94f),
                MeshAccumulator.LatheRing(0.248f, 0.114f, 0.122f, oz = 0.004f, r = 1.00f, g = 1.00f, b = 1.00f),
                MeshAccumulator.LatheRing(0.282f, 0.068f, 0.074f, oz = 0.008f, r = 1.00f, g = 1.00f, b = 1.00f)
            ),
            segments = 14
        )
        // Natural sideburns framing temples
        acc.addOrientedLimb(-0.116f, 0.185f, -0.025f, -0.114f, 0.115f, -0.015f, 0.016f, 0.008f, 6, 0.88f, 0.88f, 0.88f)
        acc.addOrientedLimb(0.116f, 0.185f, -0.025f, 0.114f, 0.115f, -0.015f, 0.016f, 0.008f, 6, 0.88f, 0.88f, 0.88f)

        when (style) {
            HairStyle.TACTICAL_CROP -> {
                acc.addOrientedLimb(-0.088f, 0.215f, -0.105f, 0.088f, 0.222f, -0.105f, 0.024f, 0.022f, 7, 0.96f, 0.96f, 0.96f)
                acc.addOrientedLimb(-0.055f, 0.258f, -0.065f, 0.055f, 0.264f, -0.065f, 0.032f, 0.028f, 7, 1.0f, 1.0f, 1.0f)
            }
            HairStyle.NINJA_SPIKE -> {
                // Multi-layered swept spiky locks
                acc.addOrientedLimb(0f, 0.255f, 0.0f, 0f, 0.405f, 0.035f, 0.044f, 0.006f, 7, 1f, 1f, 1f)
                acc.addOrientedLimb(-0.065f, 0.235f, -0.01f, -0.115f, 0.365f, 0.025f, 0.036f, 0.006f, 6, 0.95f, 0.95f, 0.95f)
                acc.addOrientedLimb(0.065f, 0.235f, -0.01f, 0.115f, 0.365f, 0.025f, 0.036f, 0.006f, 6, 0.95f, 0.95f, 0.95f)
                acc.addOrientedLimb(-0.042f, 0.215f, -0.10f, -0.065f, 0.165f, -0.145f, 0.026f, 0.005f, 6, 0.98f, 0.98f, 0.98f)
                acc.addOrientedLimb(0.042f, 0.215f, -0.10f, 0.065f, 0.165f, -0.145f, 0.026f, 0.005f, 6, 0.98f, 0.98f, 0.98f)
                acc.addOrientedLimb(0f, 0.220f, -0.11f, -0.010f, 0.150f, -0.152f, 0.024f, 0.005f, 6, 1.0f, 1.0f, 1.0f)
                acc.addOrientedLimb(0f, 0.190f, 0.115f, 0f, 0.295f, 0.210f, 0.048f, 0.008f, 6, 0.88f, 0.88f, 0.88f)
            }
            HairStyle.LONG_FLOW -> {
                // Sculpted side locks & swept bangs (back hair tail animated separately for cloth-like motion)
                acc.addOrientedLimb(-0.116f, 0.21f, -0.02f, -0.128f, 0.01f, 0.04f, 0.028f, 0.018f, 7, 0.92f, 0.92f, 0.92f)
                acc.addOrientedLimb(0.116f, 0.21f, -0.02f, 0.128f, 0.01f, 0.04f, 0.028f, 0.018f, 7, 0.92f, 0.92f, 0.92f)
                acc.addOrientedLimb(-0.088f, 0.23f, -0.09f, -0.105f, 0.11f, -0.115f, 0.024f, 0.010f, 6, 0.98f, 0.98f, 0.98f)
                acc.addOrientedLimb(0.030f, 0.235f, -0.10f, 0.095f, 0.135f, -0.115f, 0.024f, 0.010f, 6, 0.98f, 0.98f, 0.98f)
            }
            HairStyle.CYBER_UNDERCUT -> {
                acc.addOrientedLimb(0.02f, 0.245f, -0.09f, 0.055f, 0.305f, 0.08f, 0.068f, 0.052f, 8, 1.0f, 1.0f, 1.0f)
                acc.addOrientedLimb(-0.04f, 0.225f, -0.115f, 0.075f, 0.275f, -0.125f, 0.032f, 0.018f, 7, 0.96f, 0.96f, 0.96f)
            }
            HairStyle.MOHAWK_CREST -> {
                for (i in 0..4) {
                    val tz = -0.11f + i * 0.06f
                    val ty = 0.37f - i * 0.012f
                    acc.addOrientedLimb(0f, 0.24f, tz, 0f, ty, tz + 0.025f, 0.034f, 0.008f, 6, 1.0f, 1.0f, 1.0f)
                }
            }
            HairStyle.SAMURAI_TOP_KNOT -> {
                acc.addSmoothLathe(
                    cx = 0f,
                    cz = 0.045f,
                    rings = listOf(
                        MeshAccumulator.LatheRing(0.260f, 0.044f, 0.044f, r = 0.92f, g = 0.72f, b = 0.22f),
                        MeshAccumulator.LatheRing(0.285f, 0.052f, 0.052f, r = 0.95f, g = 0.95f, b = 0.95f),
                        MeshAccumulator.LatheRing(0.345f, 0.042f, 0.052f, oz = 0.02f, r = 1.0f, g = 1.0f, b = 1.0f),
                        MeshAccumulator.LatheRing(0.365f, 0.014f, 0.018f, oz = 0.04f, r = 0.95f, g = 0.95f, b = 0.95f)
                    ),
                    segments = 10
                )
                acc.addOrientedLimb(0f, 0.315f, 0.075f, 0f, 0.275f, 0.185f, 0.024f, 0.007f, 6, 0.90f, 0.90f, 0.90f)
            }
        }
        return acc.buildGlMesh()
    }

    /**
     * Flowing long-hair back cascade (drawn as an articulated child transform at nape of neck for wind/sprint motion).
     */
    fun buildLongHairTailMesh(): GlMesh {
        val acc = MeshAccumulator(640)
        acc.addSmoothLathe(
            cx = 0f,
            cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.24f, 0.055f, 0.018f, oz = 0.02f, r = 0.84f, g = 0.84f, b = 0.84f),
                MeshAccumulator.LatheRing(-0.12f, 0.095f, 0.032f, oz = 0.01f, r = 0.92f, g = 0.92f, b = 0.92f),
                MeshAccumulator.LatheRing(0.0f, 0.105f, 0.040f, r = 0.98f, g = 0.98f, b = 0.98f)
            ),
            segments = 10
        )
        return acc.buildGlMesh()
    }

    /**
     * Distinct customizable headgear meshes (Helmet, Beret, Mask+Goggles, NVG, Samurai Kabuto, Stealth Hood).
     */
    fun buildHeadgearMesh(style: HeadgearStyle): GlMesh? {
        if (style == HeadgearStyle.NONE) return null
        val acc = MeshAccumulator(1800)
        when (style) {
            HeadgearStyle.NONE -> Unit
            HeadgearStyle.TACTICAL_HELMET -> {
                acc.addSmoothLathe(
                    cx = 0f, cz = 0.01f,
                    rings = listOf(
                        MeshAccumulator.LatheRing(0.162f, 0.138f, 0.148f, r = 0.95f, g = 0.95f, b = 0.95f),
                        MeshAccumulator.LatheRing(0.220f, 0.136f, 0.146f, r = 1.00f, g = 1.00f, b = 1.00f),
                        MeshAccumulator.LatheRing(0.268f, 0.114f, 0.122f, r = 0.98f, g = 0.98f, b = 0.98f),
                        MeshAccumulator.LatheRing(0.296f, 0.058f, 0.062f, r = 0.92f, g = 0.92f, b = 0.92f)
                    ),
                    segments = 14
                )
                acc.addBox(-0.105f, 0.175f, -0.152f, 0.105f, 0.198f, -0.11f, 0.32f, 0.35f, 0.40f)
                acc.addBox(-0.148f, 0.10f, -0.03f, -0.124f, 0.175f, 0.05f, 0.24f, 0.26f, 0.30f)
                acc.addBox(0.124f, 0.10f, -0.03f, 0.148f, 0.175f, 0.05f, 0.24f, 0.26f, 0.30f)
            }
            HeadgearStyle.SPEC_OPS_BERET -> {
                acc.addSmoothLathe(
                    cx = 0.02f, cz = 0.01f,
                    rings = listOf(
                        MeshAccumulator.LatheRing(0.195f, 0.128f, 0.136f, r = 0.25f, g = 0.25f, b = 0.28f),
                        MeshAccumulator.LatheRing(0.215f, 0.134f, 0.142f, r = 0.88f, g = 0.18f, b = 0.18f),
                        MeshAccumulator.LatheRing(0.258f, 0.144f, 0.148f, ox = 0.015f, r = 0.92f, g = 0.20f, b = 0.20f),
                        MeshAccumulator.LatheRing(0.278f, 0.088f, 0.092f, ox = 0.015f, r = 0.86f, g = 0.18f, b = 0.18f)
                    ),
                    segments = 14
                )
                acc.addBox(-0.042f, 0.215f, -0.142f, 0.008f, 0.252f, -0.122f, 0.96f, 0.78f, 0.22f)
                acc.addBox(-0.140f, 0.105f, -0.02f, -0.120f, 0.165f, 0.04f, 0.22f, 0.24f, 0.28f)
            }
            HeadgearStyle.PHANTOM_MASK -> {
                acc.addTaperedBox(0f, -0.005f, -0.088f, 0.082f, 0.045f, 0.102f, 0.055f, 0.105f, 0.20f, 0.22f, 0.26f)
                acc.addBox(-0.096f, 0.128f, -0.146f, 0.096f, 0.170f, -0.112f, 0.12f, 0.78f, 0.96f)
                acc.addBox(-0.122f, 0.138f, -0.115f, 0.122f, 0.162f, 0.11f, 0.18f, 0.20f, 0.24f)
            }
            HeadgearStyle.NVG_VISOR -> {
                acc.addSmoothLathe(
                    cx = 0f, cz = 0.01f,
                    rings = listOf(
                        MeshAccumulator.LatheRing(0.165f, 0.140f, 0.150f, r = 0.92f, g = 0.92f, b = 0.95f),
                        MeshAccumulator.LatheRing(0.245f, 0.132f, 0.142f, r = 0.98f, g = 0.98f, b = 1.00f),
                        MeshAccumulator.LatheRing(0.295f, 0.062f, 0.068f, r = 0.90f, g = 0.90f, b = 0.94f)
                    ),
                    segments = 14
                )
                acc.addBox(-0.045f, 0.19f, -0.172f, 0.045f, 0.235f, -0.122f, 0.22f, 0.24f, 0.28f)
                acc.addOrientedLimb(-0.052f, 0.19f, -0.145f, -0.052f, 0.185f, -0.225f, 0.025f, 0.024f, 8, 0.16f, 0.18f, 0.22f)
                acc.addOrientedLimb(0.052f, 0.19f, -0.145f, 0.052f, 0.185f, -0.225f, 0.025f, 0.024f, 8, 0.16f, 0.18f, 0.22f)
                acc.addBox(-0.068f, 0.168f, -0.230f, -0.036f, 0.202f, -0.221f, 0.10f, 0.96f, 0.60f)
                acc.addBox(0.036f, 0.168f, -0.230f, 0.068f, 0.202f, -0.221f, 0.10f, 0.96f, 0.60f)
            }
            HeadgearStyle.SAMURAI_CREST -> {
                acc.addSmoothLathe(
                    cx = 0f, cz = 0.01f,
                    rings = listOf(
                        MeshAccumulator.LatheRing(0.165f, 0.144f, 0.154f, r = 0.96f, g = 0.96f, b = 0.96f),
                        MeshAccumulator.LatheRing(0.240f, 0.132f, 0.142f, r = 1.00f, g = 1.00f, b = 1.00f),
                        MeshAccumulator.LatheRing(0.295f, 0.060f, 0.066f, r = 0.94f, g = 0.94f, b = 0.94f)
                    ),
                    segments = 14
                )
                acc.addBox(-0.162f, 0.055f, 0.02f, 0.162f, 0.165f, 0.162f, 0.30f, 0.30f, 0.34f)
                acc.addOrientedLimb(-0.025f, 0.215f, -0.148f, -0.115f, 0.375f, -0.162f, 0.018f, 0.005f, 6, 0.98f, 0.78f, 0.18f)
                acc.addOrientedLimb(0.025f, 0.215f, -0.148f, 0.115f, 0.375f, -0.162f, 0.018f, 0.005f, 6, 0.98f, 0.78f, 0.18f)
                acc.addBox(-0.035f, 0.21f, -0.158f, 0.035f, 0.252f, -0.136f, 0.98f, 0.78f, 0.18f)
            }
            HeadgearStyle.SHADOW_HOOD -> {
                acc.addSmoothLathe(
                    cx = 0f, cz = 0.022f,
                    rings = listOf(
                        MeshAccumulator.LatheRing(0.125f, 0.146f, 0.158f, r = 0.88f, g = 0.88f, b = 0.92f),
                        MeshAccumulator.LatheRing(0.220f, 0.140f, 0.154f, r = 0.94f, g = 0.94f, b = 0.96f),
                        MeshAccumulator.LatheRing(0.285f, 0.105f, 0.122f, oz = 0.015f, r = 0.96f, g = 0.96f, b = 0.98f),
                        MeshAccumulator.LatheRing(0.320f, 0.038f, 0.052f, oz = 0.035f, r = 0.90f, g = 0.90f, b = 0.94f)
                    ),
                    segments = 14
                )
                acc.addBox(-0.136f, 0.015f, -0.09f, -0.11f, 0.215f, 0.06f, 0.84f, 0.84f, 0.88f)
                acc.addBox(0.11f, 0.015f, -0.09f, 0.136f, 0.215f, 0.06f, 0.84f, 0.84f, 0.88f)
            }
        }
        return acc.buildGlMesh()
    }

    /**
     * Smooth anatomical torso core + 5 distinct military/tactical layered outfit silhouettes.
     */
    fun buildOutfitTorsoMesh(style: OutfitStyle): GlMesh {
        val acc = MeshAccumulator(3200)
        // Sculpted human upper-body torso silhouette (waist -> ribcage -> broad chest -> collarbones)
        val waistR = if (style == OutfitStyle.SHINOBI_CLOAK) 0.158f else 0.172f
        val chestR = if (style == OutfitStyle.ROYAL_SAMURAI_ARMOR || style == OutfitStyle.CYBER_EXOSUIT) 0.232f else 0.218f
        acc.addSmoothLathe(
            cx = 0f,
            cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.24f, waistR, 0.108f, r = 0.88f, g = 0.88f, b = 0.90f),
                MeshAccumulator.LatheRing(-0.10f, waistR + 0.016f, 0.116f, r = 0.92f, g = 0.92f, b = 0.94f),
                MeshAccumulator.LatheRing(0.06f, chestR - 0.008f, 0.134f, oz = -0.006f, r = 0.98f, g = 0.98f, b = 1.0f),
                MeshAccumulator.LatheRing(0.18f, chestR, 0.130f, r = 1.0f, g = 1.0f, b = 1.0f),
                MeshAccumulator.LatheRing(0.25f, 0.135f, 0.096f, oz = 0.008f, r = 0.86f, g = 0.86f, b = 0.88f)
            ),
            segments = 14
        )

        when (style) {
            OutfitStyle.TACTICAL_JACKET -> {
                // High tactical jacket collar + ballistic plate carrier + 3 mag pouches + zipper
                acc.addSmoothLathe(
                    cx = 0f, cz = 0.005f,
                    rings = listOf(
                        MeshAccumulator.LatheRing(0.22f, 0.125f, 0.105f, r = 0.82f, g = 0.82f, b = 0.84f),
                        MeshAccumulator.LatheRing(0.29f, 0.118f, 0.098f, r = 0.88f, g = 0.88f, b = 0.90f)
                    ),
                    segments = 12, capTop = false
                )
                acc.addBox(-0.175f, -0.12f, -0.148f, 0.175f, 0.20f, 0.142f, 0.56f, 0.58f, 0.62f)
                acc.addBox(-0.140f, -0.11f, -0.172f, -0.056f, 0.02f, -0.144f, 0.42f, 0.44f, 0.47f)
                acc.addBox(-0.040f, -0.11f, -0.172f, 0.040f, 0.02f, -0.144f, 0.42f, 0.44f, 0.47f)
                acc.addBox(0.056f, -0.11f, -0.172f, 0.140f, 0.02f, -0.144f, 0.42f, 0.44f, 0.47f)
            }
            OutfitStyle.SHINOBI_CLOAK -> {
                acc.addSmoothLathe(
                    cx = 0f, cz = 0f,
                    rings = listOf(
                        MeshAccumulator.LatheRing(0.21f, 0.130f, 0.118f, r = 0.72f, g = 0.72f, b = 0.76f),
                        MeshAccumulator.LatheRing(0.30f, 0.138f, 0.124f, r = 0.78f, g = 0.78f, b = 0.82f)
                    ),
                    segments = 12, capTop = false
                )
                acc.addBox(-0.155f, -0.18f, -0.134f, 0.155f, -0.08f, 0.134f, 0.42f, 0.42f, 0.46f)
                acc.addOrientedLimb(-0.14f, 0.20f, -0.12f, 0.06f, -0.14f, -0.13f, 0.022f, 0.022f, 6, 0.28f, 0.30f, 0.34f)
                acc.addOrientedLimb(0.14f, 0.20f, -0.12f, -0.06f, -0.14f, -0.13f, 0.022f, 0.022f, 6, 0.28f, 0.30f, 0.34f)
            }
            OutfitStyle.CYBER_EXOSUIT -> {
                acc.addBox(-0.185f, 0.02f, -0.152f, 0.185f, 0.21f, 0.148f, 0.55f, 0.58f, 0.64f)
                acc.addBox(-0.052f, 0.06f, -0.164f, 0.052f, 0.155f, -0.144f, 0.15f, 0.92f, 1.0f)
                acc.addBox(-0.038f, -0.16f, 0.138f, 0.038f, 0.21f, 0.162f, 0.15f, 0.85f, 0.98f)
            }
            OutfitStyle.DESERT_PONCHO -> {
                acc.addSmoothLathe(
                    cx = 0f, cz = 0f,
                    rings = listOf(
                        MeshAccumulator.LatheRing(0.01f, 0.270f, 0.165f, r = 0.80f, g = 0.76f, b = 0.70f),
                        MeshAccumulator.LatheRing(0.14f, 0.258f, 0.158f, r = 0.86f, g = 0.82f, b = 0.76f),
                        MeshAccumulator.LatheRing(0.24f, 0.185f, 0.125f, r = 0.90f, g = 0.86f, b = 0.80f)
                    ),
                    segments = 14
                )
                acc.addOrientedLimb(-0.15f, 0.20f, -0.13f, 0.12f, -0.16f, -0.13f, 0.026f, 0.026f, 6, 0.36f, 0.26f, 0.18f)
            }
            OutfitStyle.ROYAL_SAMURAI_ARMOR -> {
                acc.addBox(-0.195f, -0.15f, -0.156f, 0.195f, 0.20f, 0.152f, 0.68f, 0.64f, 0.58f)
                acc.addBox(-0.285f, 0.14f, -0.115f, -0.175f, 0.25f, 0.115f, 0.88f, 0.72f, 0.22f)
                acc.addBox(0.175f, 0.14f, -0.115f, 0.285f, 0.25f, 0.115f, 0.88f, 0.72f, 0.22f)
                acc.addBox(-0.055f, 0.03f, -0.164f, 0.055f, 0.135f, -0.146f, 0.98f, 0.78f, 0.18f)
            }
        }
        return acc.buildGlMesh()
    }

    /**
     * Dedicated flowing cloth scarf/cape tail anchored at origin (y=0 upper back) for real-time cloth sway.
     */
    fun buildClothCapeMesh(): GlMesh {
        val acc = MeshAccumulator(640)
        acc.addSmoothLathe(
            cx = 0f,
            cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.46f, 0.135f, 0.014f, oz = 0.035f, r = 0.88f, g = 0.88f, b = 0.90f),
                MeshAccumulator.LatheRing(-0.22f, 0.105f, 0.016f, oz = 0.016f, r = 0.95f, g = 0.95f, b = 0.96f),
                MeshAccumulator.LatheRing(0.0f, 0.068f, 0.018f, oz = 0f, r = 1.0f, g = 1.0f, b = 1.0f)
            ),
            segments = 10
        )
        return acc.buildGlMesh()
    }

    /**
     * 4 distinct customizable backpacks (Field Pack, Twin Katanas, Cyber Thrusters, Recon Roll).
     */
    fun buildBackpackMesh(style: BackpackStyle): GlMesh? {
        if (style == BackpackStyle.NONE) return null
        val acc = MeshAccumulator(1200)
        when (style) {
            BackpackStyle.NONE -> Unit
            BackpackStyle.COMBAT_PACK -> {
                acc.addTaperedBox(0f, -0.18f, 0.20f, 0.142f, 0.072f, 0.152f, 0.082f, 0.38f, 0.46f, 0.48f, 0.42f)
                acc.addBox(-0.130f, 0.20f, 0.155f, 0.130f, 0.26f, 0.235f, 0.36f, 0.38f, 0.34f)
                acc.addOrientedLimb(0.115f, 0.22f, 0.22f, 0.115f, 0.46f, 0.23f, 0.008f, 0.005f, 6, 0.18f, 0.18f, 0.20f)
            }
            BackpackStyle.KATANA_SCABBARD -> {
                acc.addBox(-0.04f, -0.18f, 0.170f, 0.04f, 0.20f, 0.220f, 0.18f, 0.18f, 0.22f)
                // Smooth diagonal crossed scabbards + gold sword hilts & tsuba guards
                acc.addOrientedLimb(-0.18f, 0.34f, 0.195f, 0.16f, -0.22f, 0.195f, 0.018f, 0.015f, 8, 0.16f, 0.17f, 0.20f)
                acc.addOrientedLimb(0.18f, 0.34f, 0.215f, -0.16f, -0.22f, 0.215f, 0.018f, 0.015f, 8, 0.16f, 0.17f, 0.20f)
                acc.addOrientedLimb(-0.18f, 0.34f, 0.195f, -0.24f, 0.44f, 0.195f, 0.022f, 0.018f, 8, 0.94f, 0.74f, 0.20f)
                acc.addOrientedLimb(0.18f, 0.34f, 0.215f, 0.24f, 0.44f, 0.215f, 0.022f, 0.018f, 8, 0.94f, 0.74f, 0.20f)
            }
            BackpackStyle.JET_THRUSTER -> {
                acc.addBox(-0.145f, -0.08f, 0.155f, 0.145f, 0.18f, 0.235f, 0.24f, 0.26f, 0.32f)
                acc.addCylinder(-0.115f, -0.12f, 0.225f, 0.045f, 0.062f, 0.28f, 10, 0.22f, 0.25f, 0.30f)
                acc.addCylinder(0.115f, -0.12f, 0.225f, 0.045f, 0.062f, 0.28f, 10, 0.22f, 0.25f, 0.30f)
                acc.addBox(-0.14f, -0.15f, 0.205f, -0.09f, -0.11f, 0.255f, 0.12f, 0.92f, 1.0f)
                acc.addBox(0.09f, -0.15f, 0.205f, 0.14f, -0.11f, 0.255f, 0.12f, 0.92f, 1.0f)
            }
            BackpackStyle.SNIPER_GHILLIE_PACK -> {
                acc.addBox(-0.14f, -0.16f, 0.155f, 0.14f, 0.16f, 0.235f, 0.30f, 0.38f, 0.26f)
                acc.addOrientedLimb(-0.15f, 0.21f, 0.20f, 0.15f, 0.21f, 0.20f, 0.052f, 0.052f, 8, 0.24f, 0.32f, 0.22f)
                acc.addCylinder(-0.12f, -0.22f, 0.205f, 0.032f, 0.032f, 0.52f, 8, 0.22f, 0.24f, 0.26f)
            }
        }
        return acc.buildGlMesh()
    }

    /**
     * 4 distinct character accessories (Comms Mic, Scarf Collar, Tac Holster, Legend Crest).
     * Note: Battle Scarf tail is rendered separately via buildClothCapeMesh() for dynamic cloth physics sway.
     */
    fun buildAccessoryMesh(style: AccessoryStyle): GlMesh? {
        if (style == AccessoryStyle.NONE) return null
        val acc = MeshAccumulator(512)
        when (style) {
            AccessoryStyle.NONE -> Unit
            AccessoryStyle.SHOULDER_RADIO -> {
                acc.addBox(0.13f, 0.12f, -0.162f, 0.18f, 0.23f, -0.132f, 0.18f, 0.20f, 0.24f)
                acc.addOrientedLimb(0.155f, 0.23f, -0.147f, 0.155f, 0.36f, -0.147f, 0.008f, 0.005f, 6, 0.92f, 0.65f, 0.18f)
            }
            AccessoryStyle.CAPE_SCARF -> {
                // Smooth neck-wrapped scarf collar (flowing tail is animated separately in CharacterRigAssets)
                acc.addSmoothLathe(
                    cx = 0f, cz = 0.005f,
                    rings = listOf(
                        MeshAccumulator.LatheRing(0.185f, 0.142f, 0.134f, r = 0.80f, g = 0.80f, b = 0.82f),
                        MeshAccumulator.LatheRing(0.245f, 0.136f, 0.128f, r = 0.92f, g = 0.92f, b = 0.94f)
                    ),
                    segments = 12, capTop = false
                )
            }
            AccessoryStyle.KNEE_BLADE -> {
                acc.addBox(-0.18f, -0.02f, -0.172f, -0.13f, 0.14f, -0.142f, 0.24f, 0.26f, 0.30f)
                acc.addBox(0.13f, -0.12f, -0.172f, 0.175f, 0.02f, -0.142f, 0.85f, 0.24f, 0.18f)
            }
            AccessoryStyle.HALO_EMBLEM -> {
                acc.addOrientedLimb(-0.04f, 0.24f, 0.15f, -0.26f, 0.33f, 0.16f, 0.032f, 0.010f, 6, 0.98f, 0.78f, 0.18f)
                acc.addOrientedLimb(0.04f, 0.24f, 0.15f, 0.26f, 0.33f, 0.16f, 0.032f, 0.010f, 6, 0.98f, 0.78f, 0.18f)
                acc.addBox(-0.038f, 0.24f, 0.135f, 0.038f, 0.35f, 0.170f, 0.20f, 0.90f, 1.0f)
            }
        }
        return acc.buildGlMesh()
    }

    /**
     * Smooth anatomical pelvis, tactical utility belt, metallic buckle, and drop-leg holster.
     */
    fun buildPelvisBeltMesh(): GlMesh {
        val acc = MeshAccumulator(1200)
        acc.addSmoothLathe(
            cx = 0f, cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.105f, 0.168f, 0.108f, r = 0.92f, g = 0.92f, b = 0.92f),
                MeshAccumulator.LatheRing(0.015f, 0.182f, 0.118f, r = 1.0f, g = 1.0f, b = 1.0f),
                MeshAccumulator.LatheRing(0.092f, 0.174f, 0.112f, r = 0.96f, g = 0.96f, b = 0.96f)
            ),
            segments = 14
        )
        // Tactical utility belt + metallic buckle + side pouches
        acc.addSmoothLathe(
            cx = 0f, cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(0.032f, 0.188f, 0.124f, r = 0.22f, g = 0.20f, b = 0.18f),
                MeshAccumulator.LatheRing(0.095f, 0.186f, 0.122f, r = 0.25f, g = 0.23f, b = 0.20f)
            ),
            segments = 14
        )
        acc.addBox(-0.040f, 0.038f, -0.132f, 0.040f, 0.088f, -0.118f, 0.74f, 0.68f, 0.44f)
        acc.addBox(-0.212f, -0.02f, -0.055f, -0.178f, 0.075f, 0.055f, 0.28f, 0.28f, 0.26f)
        return acc.buildGlMesh()
    }

    /**
     * Smooth sculpted deltoid -> bicep -> elbow upper arm (origin at shoulder pivot y=0, elbow at y=-0.27).
     */
    fun buildUpperArmMesh(): GlMesh {
        val acc = MeshAccumulator(1024)
        acc.addSmoothLathe(
            cx = 0f, cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.272f, 0.052f, 0.052f, r = 0.94f, g = 0.94f, b = 0.95f),
                MeshAccumulator.LatheRing(-0.180f, 0.060f, 0.062f, r = 1.00f, g = 1.00f, b = 1.00f), // Bicep swell
                MeshAccumulator.LatheRing(-0.085f, 0.066f, 0.066f, r = 0.98f, g = 0.98f, b = 0.98f),
                MeshAccumulator.LatheRing(-0.015f, 0.076f, 0.074f, r = 0.86f, g = 0.86f, b = 0.88f), // Deltoid cap
                MeshAccumulator.LatheRing(0.028f, 0.052f, 0.052f, r = 0.82f, g = 0.82f, b = 0.84f)
            ),
            segments = 12
        )
        return acc.buildGlMesh()
    }

    /**
     * Smooth contoured forearm sleeve -> wrist cuff (origin at elbow y=0, wrist at y=-0.19).
     */
    fun buildForearmSleeveMesh(): GlMesh {
        val acc = MeshAccumulator(768)
        acc.addSmoothLathe(
            cx = 0f, cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.192f, 0.042f, 0.040f, r = 0.90f, g = 0.90f, b = 0.92f),
                MeshAccumulator.LatheRing(-0.115f, 0.050f, 0.048f, r = 0.98f, g = 0.98f, b = 0.98f), // Forearm muscle
                MeshAccumulator.LatheRing(-0.045f, 0.055f, 0.054f, r = 1.00f, g = 1.00f, b = 1.00f),
                MeshAccumulator.LatheRing(0.010f, 0.050f, 0.050f, r = 0.92f, g = 0.92f, b = 0.94f)
            ),
            segments = 10
        )
        return acc.buildGlMesh()
    }

    /**
     * Detailed anatomical hand + tactical glove with wrist cuff, contoured palm, knuckle armor, opposable thumb, and 4 articulated fingers!
     */
    fun buildGloveMesh(isLeftHand: Boolean = false): GlMesh {
        val acc = MeshAccumulator(1400)
        val thumbSign = if (isLeftHand) 1f else -1f
        // Wrist cuff
        acc.addSmoothLathe(
            cx = 0f, cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.205f, 0.044f, 0.036f, r = 0.72f, g = 0.72f, b = 0.76f),
                MeshAccumulator.LatheRing(-0.182f, 0.046f, 0.038f, r = 0.80f, g = 0.80f, b = 0.84f)
            ),
            segments = 10
        )
        // Contoured palm & metacarpals
        acc.addSmoothLathe(
            cx = 0f, cz = -0.004f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.256f, 0.038f, 0.020f, oz = -0.004f, r = 0.96f, g = 0.96f, b = 0.98f),
                MeshAccumulator.LatheRing(-0.228f, 0.042f, 0.024f, r = 0.98f, g = 0.98f, b = 1.00f),
                MeshAccumulator.LatheRing(-0.202f, 0.038f, 0.026f, r = 0.90f, g = 0.90f, b = 0.94f)
            ),
            segments = 10
        )
        // Armored knuckle guard strip
        acc.addOrientedLimb(-0.034f, -0.248f, -0.022f, 0.034f, -0.248f, -0.022f, 0.009f, 0.009f, 6, 0.45f, 0.47f, 0.52f)
        // Opposable thumb (2 phalanx segments curled forward/inward)
        val tBaseX = thumbSign * 0.034f
        val tMidX = thumbSign * 0.048f
        val tTipX = thumbSign * 0.036f
        acc.addOrientedLimb(tBaseX, -0.214f, -0.008f, tMidX, -0.240f, -0.028f, 0.012f, 0.010f, 6, 0.92f, 0.92f, 0.95f)
        acc.addOrientedLimb(tMidX, -0.240f, -0.028f, tTipX, -0.262f, -0.044f, 0.010f, 0.008f, 6, 0.86f, 0.86f, 0.90f)
        // 4 articulated fingers (Index, Middle, Ring, Pinky) curled slightly toward grip
        val fingerX = floatArrayOf(-0.027f, -0.009f, 0.009f, 0.027f)
        val fingerLen = floatArrayOf(0.032f, 0.036f, 0.033f, 0.026f)
        val fingerRad = floatArrayOf(0.0085f, 0.0090f, 0.0085f, 0.0075f)
        for (idx in 0..3) {
            val fx = fingerX[idx] * (if (isLeftHand) -1f else 1f)
            val l1 = fingerLen[idx] * 0.62f
            val l2 = fingerLen[idx] * 0.48f
            val r = fingerRad[idx]
            val yMid = -0.256f - l1
            val zMid = -0.012f
            val yTip = yMid - l2 * 0.72f
            val zTip = zMid - l2 * 0.76f
            acc.addOrientedLimb(fx, -0.254f, -0.004f, fx, yMid, zMid, r, r * 0.9f, 6, 0.90f, 0.90f, 0.94f)
            acc.addOrientedLimb(fx, yMid, zMid, fx, yTip, zTip, r * 0.9f, r * 0.75f, 6, 0.82f, 0.82f, 0.86f)
        }
        return acc.buildGlMesh()
    }

    /**
     * Smooth contoured quadriceps/hamstring thigh + molded tactical knee pad (origin at hip pivot y=0, knee at y=-0.39).
     */
    fun buildThighMesh(): GlMesh {
        val acc = MeshAccumulator(1024)
        acc.addSmoothLathe(
            cx = 0f, cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.392f, 0.068f, 0.068f, r = 0.92f, g = 0.92f, b = 0.94f),
                MeshAccumulator.LatheRing(-0.270f, 0.078f, 0.082f, r = 0.98f, g = 0.98f, b = 1.00f),
                MeshAccumulator.LatheRing(-0.140f, 0.090f, 0.094f, r = 1.00f, g = 1.00f, b = 1.00f),
                MeshAccumulator.LatheRing(-0.015f, 0.096f, 0.098f, r = 0.94f, g = 0.94f, b = 0.96f)
            ),
            segments = 12
        )
        // Rounded tactical kneecap guard
        acc.addSmoothLathe(
            cx = 0f, cz = -0.058f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.398f, 0.048f, 0.026f, r = 0.20f, g = 0.22f, b = 0.25f),
                MeshAccumulator.LatheRing(-0.350f, 0.056f, 0.032f, r = 0.24f, g = 0.26f, b = 0.30f),
                MeshAccumulator.LatheRing(-0.302f, 0.046f, 0.024f, r = 0.20f, g = 0.22f, b = 0.25f)
            ),
            segments = 10
        )
        return acc.buildGlMesh()
    }

    /**
     * Contoured calf muscle + ankle collar + rounded combat boot toe box, laces & lugged outsole (knee at y=0, sole at y=-0.425).
     */
    fun buildShinBootMesh(): GlMesh {
        val acc = MeshAccumulator(1500)
        // Contoured lower leg trousers + calf curve
        acc.addSmoothLathe(
            cx = 0f, cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.265f, 0.054f, 0.054f, r = 0.92f, g = 0.92f, b = 0.94f),
                MeshAccumulator.LatheRing(-0.145f, 0.068f, 0.074f, oz = 0.008f, r = 1.00f, g = 1.00f, b = 1.00f), // Calf muscle swell
                MeshAccumulator.LatheRing(-0.015f, 0.070f, 0.072f, r = 0.94f, g = 0.94f, b = 0.96f)
            ),
            segments = 12
        )
        // Leather combat boot upper collar & tongue
        acc.addSmoothLathe(
            cx = 0f, cz = 0f,
            rings = listOf(
                MeshAccumulator.LatheRing(-0.392f, 0.062f, 0.066f, r = 0.18f, g = 0.16f, b = 0.15f),
                MeshAccumulator.LatheRing(-0.320f, 0.061f, 0.064f, r = 0.21f, g = 0.19f, b = 0.17f),
                MeshAccumulator.LatheRing(-0.255f, 0.064f, 0.066f, r = 0.17f, g = 0.15f, b = 0.14f)
            ),
            segments = 12
        )
        // Rounded combat boot forefoot & toe cap
        acc.addOrientedLimb(0f, -0.378f, 0.015f, 0f, -0.382f, -0.145f, 0.062f, 0.052f, 10, 0.20f, 0.18f, 0.16f)
        // Rugged rubber outsole & heel lug
        acc.addBox(-0.064f, -0.425f, -0.184f, 0.064f, -0.400f, 0.072f, 0.08f, 0.08f, 0.09f)
        acc.addBox(-0.062f, -0.410f, -0.180f, 0.062f, -0.394f, 0.068f, 0.13f, 0.12f, 0.11f)
        return acc.buildGlMesh()
    }

    fun buildWeaponMesh(category: WeaponCategory): GlMesh {
        val acc = MeshAccumulator(1500)
        when (category) {
            WeaponCategory.SNIPER -> {
                acc.addBox(-0.042f, -0.045f, -0.42f, 0.042f, 0.058f, 0.28f, 1f, 1f, 1f) // Receiver & stock
                acc.addBox(-0.036f, -0.11f, 0.16f, 0.036f, 0.04f, 0.34f, 0.28f, 0.30f, 0.34f) // Heavy cheek stock
                acc.addBox(-0.022f, -0.005f, -0.96f, 0.022f, 0.032f, -0.42f, 0.55f, 0.57f, 0.62f) // Fluted barrel + brake
                acc.addBox(-0.032f, -0.015f, -1.04f, 0.032f, 0.042f, -0.94f, 0.30f, 0.32f, 0.35f) // Muzzle brake
                acc.addBox(-0.026f, 0.06f, -0.22f, 0.026f, 0.122f, 0.09f, 0.20f, 0.22f, 0.26f) // 8x Scope
                acc.addBox(-0.028f, -0.145f, -0.14f, 0.028f, -0.045f, -0.02f, 0.36f, 0.38f, 0.40f) // Mag
                acc.addBox(-0.025f, -0.125f, 0.04f, 0.025f, -0.04f, 0.11f, 0.24f, 0.25f, 0.28f) // Grip
            }
            WeaponCategory.ASSAULT_RIFLE -> {
                acc.addBox(-0.042f, -0.045f, -0.34f, 0.042f, 0.058f, 0.24f, 1f, 1f, 1f) // Upper/lower receiver
                acc.addBox(-0.035f, -0.08f, 0.18f, 0.035f, 0.045f, 0.34f, 0.30f, 0.32f, 0.35f) // Tactical stock
                acc.addBox(-0.034f, -0.025f, -0.46f, 0.034f, 0.045f, -0.24f, 0.52f, 0.54f, 0.58f) // Rail handguard
                acc.addBox(-0.020f, 0.0f, -0.68f, 0.020f, 0.035f, -0.46f, 0.42f, 0.44f, 0.48f) // Barrel + flash hider
                acc.addBox(-0.028f, -0.175f, -0.12f, 0.028f, -0.045f, -0.02f, 0.38f, 0.40f, 0.42f) // Mag
                acc.addBox(-0.024f, -0.135f, 0.02f, 0.024f, -0.04f, 0.09f, 0.24f, 0.25f, 0.28f) // Pistol grip
                acc.addBox(-0.020f, 0.058f, -0.09f, 0.020f, 0.102f, 0.05f, 0.22f, 0.24f, 0.28f) // Reflex optic
            }
            WeaponCategory.SHOTGUN -> {
                acc.addBox(-0.048f, -0.048f, -0.30f, 0.048f, 0.058f, 0.28f, 1f, 1f, 1f)
                acc.addBox(-0.028f, 0.005f, -0.66f, 0.028f, 0.044f, -0.30f, 0.48f, 0.50f, 0.54f)
                acc.addBox(-0.024f, -0.035f, -0.62f, 0.024f, 0.0f, -0.30f, 0.35f, 0.37f, 0.40f) // Underbarrel tube
                acc.addBox(-0.036f, -0.075f, -0.40f, 0.036f, -0.025f, -0.16f, 0.46f, 0.32f, 0.20f) // Pump grip
            }
            WeaponCategory.SMG -> {
                acc.addBox(-0.038f, -0.048f, -0.24f, 0.038f, 0.052f, 0.18f, 1f, 1f, 1f)
                acc.addBox(-0.022f, 0.0f, -0.44f, 0.022f, 0.034f, -0.24f, 0.45f, 0.47f, 0.50f) // Suppressor shroud
                acc.addBox(-0.024f, -0.195f, -0.06f, 0.024f, -0.048f, 0.02f, 0.38f, 0.40f, 0.42f) // Extended mag
                acc.addBox(-0.022f, -0.125f, 0.03f, 0.022f, -0.045f, 0.09f, 0.24f, 0.25f, 0.28f)
            }
            WeaponCategory.PISTOL -> {
                acc.addBox(-0.028f, 0.0f, -0.17f, 0.028f, 0.058f, 0.08f, 1f, 1f, 1f)
                acc.addBox(-0.024f, -0.105f, 0.01f, 0.024f, 0.0f, 0.08f, 0.35f, 0.37f, 0.40f)
            }
            WeaponCategory.GRENADE -> {
                acc.addCylinder(0f, -0.08f, 0f, 0.08f, 0.07f, 0.16f, 7, 0.25f, 0.55f, 0.24f)
            }
        }
        return acc.buildGlMesh()
    }

    fun buildOpenCylinder(segments: Int = 36): GlMesh {
        val acc = MeshAccumulator(segments * 60)
        acc.addCylinder(0f, 0f, 0f, 1f, 1f, 1f, segments, 1f, 1f, 1f, capped = false)
        return acc.buildGlMesh()
    }

    fun buildParachuteCanopy(): GlMesh {
        val acc = MeshAccumulator(2048)
        val segs = 12
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / segs) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val col = if (i % 2 == 0) 1.0f else 0.72f
            acc.addTri(0f, 0.65f, 0f, c0 * 1.55f, 0f, s0 * 1.55f, c1 * 1.55f, 0f, s1 * 1.55f, 0f, 1f, 0f, col, col, col)
        }
        return acc.buildGlMesh()
    }

    fun buildSkyQuad(): GlMesh {
        val coords = floatArrayOf(-1f, -1f, 1f, -1f, 1f, 1f, -1f, -1f, 1f, 1f, -1f, 1f)
        val bb = ByteBuffer.allocateDirect(coords.size * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(coords).position(0)
        val vao = IntArray(1)
        val vbo = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(1, vbo, 0)
        GLES30.glBindVertexArray(vao[0])
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vbo[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, coords.size * 4, fb, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 2 * 4, 0)
        GLES30.glBindVertexArray(0)
        return GlMesh(vao[0], vbo[0], 6)
    }

    fun buildInstancedGrassMesh(maxInstances: Int): InstancedMesh {
        val verts = floatArrayOf(
            -0.22f, 0f, 0f, 0.55f, 0.78f, 0.45f,
            0.22f, 0f, 0f, 0.55f, 0.78f, 0.45f,
            0.0f, 0.85f, 0.04f, 0.92f, 1.0f, 0.72f,
            -0.11f, 0f, -0.19f, 0.50f, 0.74f, 0.42f,
            0.11f, 0f, 0.19f, 0.50f, 0.74f, 0.42f,
            -0.05f, 0.78f, 0.02f, 0.88f, 0.98f, 0.68f,
            -0.11f, 0f, 0.19f, 0.52f, 0.76f, 0.44f,
            0.11f, 0f, -0.19f, 0.52f, 0.76f, 0.44f,
            0.05f, 0.72f, -0.03f, 0.86f, 0.95f, 0.66f
        )

        val vao = IntArray(1)
        val vboGeom = IntArray(1)
        val vboInst = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(1, vboGeom, 0)
        GLES30.glGenBuffers(1, vboInst, 0)

        GLES30.glBindVertexArray(vao[0])
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboGeom[0])
        val fb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        fb.put(verts).position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.size * 4, fb, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 6 * 4, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, 6 * 4, 3 * 4)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboInst[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, maxInstances * 4 * 4, null, GLES30.GL_DYNAMIC_DRAW)
        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 4, GLES30.GL_FLOAT, false, 4 * 4, 0)
        GLES30.glVertexAttribDivisor(3, 1)

        GLES30.glBindVertexArray(0)
        return InstancedMesh(vao[0], vboGeom[0], intArrayOf(vboInst[0]), 9, maxInstances)
    }

    fun buildInstancedParticleMesh(maxInstances: Int): InstancedMesh {
        val verts = floatArrayOf(
            -0.5f, -0.5f, 0f, 0f, 0f,
            0.5f, -0.5f, 0f, 1f, 0f,
            0.5f, 0.5f, 0f, 1f, 1f,
            -0.5f, -0.5f, 0f, 0f, 0f,
            0.5f, 0.5f, 0f, 1f, 1f,
            -0.5f, 0.5f, 0f, 0f, 1f
        )
        return buildDualInstancedQuad(verts, maxInstances)
    }

    fun buildInstancedShadowMesh(maxInstances: Int): InstancedMesh {
        val verts = floatArrayOf(
            -0.5f, 0f, -0.5f, 0f, 0f,
            -0.5f, 0f, 0.5f, 0f, 1f,
            0.5f, 0f, 0.5f, 1f, 1f,
            -0.5f, 0f, -0.5f, 0f, 0f,
            0.5f, 0f, 0.5f, 1f, 1f,
            0.5f, 0f, -0.5f, 1f, 0f
        )
        val vao = IntArray(1)
        val vboGeom = IntArray(1)
        val vboInst = IntArray(1)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(1, vboGeom, 0)
        GLES30.glGenBuffers(1, vboInst, 0)

        GLES30.glBindVertexArray(vao[0])
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboGeom[0])
        val fb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        fb.put(verts).position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.size * 4, fb, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 5 * 4, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 5 * 4, 3 * 4)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboInst[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, maxInstances * 4 * 4, null, GLES30.GL_DYNAMIC_DRAW)
        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 4, GLES30.GL_FLOAT, false, 4 * 4, 0)
        GLES30.glVertexAttribDivisor(3, 1)

        GLES30.glBindVertexArray(0)
        return InstancedMesh(vao[0], vboGeom[0], intArrayOf(vboInst[0]), 6, maxInstances)
    }

    private fun buildDualInstancedQuad(verts: FloatArray, maxInstances: Int): InstancedMesh {
        val vao = IntArray(1)
        val vboGeom = IntArray(1)
        val vboInst = IntArray(2)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(1, vboGeom, 0)
        GLES30.glGenBuffers(2, vboInst, 0)

        GLES30.glBindVertexArray(vao[0])
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboGeom[0])
        val fb = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        fb.put(verts).position(0)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.size * 4, fb, GLES30.GL_STATIC_DRAW)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 5 * 4, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 5 * 4, 3 * 4)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboInst[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, maxInstances * 4 * 4, null, GLES30.GL_DYNAMIC_DRAW)
        GLES30.glEnableVertexAttribArray(3)
        GLES30.glVertexAttribPointer(3, 4, GLES30.GL_FLOAT, false, 4 * 4, 0)
        GLES30.glVertexAttribDivisor(3, 1)

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboInst[1])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, maxInstances * 4 * 4, null, GLES30.GL_DYNAMIC_DRAW)
        GLES30.glEnableVertexAttribArray(4)
        GLES30.glVertexAttribPointer(4, 4, GLES30.GL_FLOAT, false, 4 * 4, 0)
        GLES30.glVertexAttribDivisor(4, 1)

        GLES30.glBindVertexArray(0)
        return InstancedMesh(vao[0], vboGeom[0], vboInst, 6, maxInstances)
    }
}
