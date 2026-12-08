package com.example.renderer

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Interleaved vertex buffer helper: [px, py, pz, nx, ny, nz, u, v] = 8 floats per vertex.
 */
class Mesh(vertices: FloatArray) {
    val vertexCount: Int = vertices.size / 8
    val buffer: FloatBuffer = ByteBuffer
        .allocateDirect(vertices.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(vertices)
            position(0)
        }

    fun bindAndDraw(
        posHandle: Int,
        normalHandle: Int,
        texHandle: Int
    ) {
        val stride = 8 * 4
        buffer.position(0)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(posHandle)

        buffer.position(3)
        GLES20.glVertexAttribPointer(normalHandle, 3, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(normalHandle)

        buffer.position(6)
        GLES20.glVertexAttribPointer(texHandle, 2, GLES20.GL_FLOAT, false, stride, buffer)
        GLES20.glEnableVertexAttribArray(texHandle)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }
}

object CityMeshes {

    /**
     * Horizontal ground quad centered at X=0, Y=0, spanning [-0.5..0.5] in X and [-0.5..0.5] in Z.
     */
    fun createGroundQuad(uRepeat: Float = 1f, vRepeat: Float = 1f): Mesh {
        val v = floatArrayOf(
            // Tri 1
            -0.5f, 0f, -0.5f, 0f, 1f, 0f, 0f, vRepeat,
            -0.5f, 0f,  0.5f, 0f, 1f, 0f, 0f, 0f,
             0.5f, 0f,  0.5f, 0f, 1f, 0f, uRepeat, 0f,
            // Tri 2
            -0.5f, 0f, -0.5f, 0f, 1f, 0f, 0f, vRepeat,
             0.5f, 0f,  0.5f, 0f, 1f, 0f, uRepeat, 0f,
             0.5f, 0f, -0.5f, 0f, 1f, 0f, uRepeat, vRepeat
        )
        return Mesh(v)
    }

    /**
     * Vertical quad in XY plane centered at origin, facing +Z.
     */
    fun createVerticalQuad(uRepeat: Float = 1f, vRepeat: Float = 1f): Mesh {
        val v = floatArrayOf(
            -0.5f, -0.5f, 0f, 0f, 0f, 1f, 0f, vRepeat,
             0.5f, -0.5f, 0f, 0f, 0f, 1f, uRepeat, vRepeat,
             0.5f,  0.5f, 0f, 0f, 0f, 1f, uRepeat, 0f,

            -0.5f, -0.5f, 0f, 0f, 0f, 1f, 0f, vRepeat,
             0.5f,  0.5f, 0f, 0f, 0f, 1f, uRepeat, 0f,
            -0.5f,  0.5f, 0f, 0f, 0f, 1f, 0f, 0f
        )
        return Mesh(v)
    }

    /**
     * Unit box spanning [-0.5..0.5] in X, Y, Z with clean outward normals and tileable face UVs.
     */
    fun createBox(uSide: Float = 1f, vSide: Float = 1f): Mesh {
        val list = ArrayList<Float>(36 * 8)

        fun addQuad(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float,
            dx: Float, dy: Float, dz: Float,
            nx: Float, ny: Float, nz: Float,
            uMax: Float, vMax: Float
        ) {
            // a -> b -> c, a -> c -> d
            fun push(x: Float, y: Float, z: Float, u: Float, v: Float) {
                list.add(x); list.add(y); list.add(z)
                list.add(nx); list.add(ny); list.add(nz)
                list.add(u); list.add(v)
            }
            push(ax, ay, az, 0f, vMax)
            push(bx, by, bz, uMax, vMax)
            push(cx, cy, cz, uMax, 0f)
            push(ax, ay, az, 0f, vMax)
            push(cx, cy, cz, uMax, 0f)
            push(dx, dy, dz, 0f, 0f)
        }

        // Front (+Z)
        addQuad(-0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0f, 0f, 1f, uSide, vSide)
        // Back (-Z)
        addQuad(0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0f, 0f, -1f, uSide, vSide)
        // Left (-X)
        addQuad(-0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, -0.5f, -1f, 0f, 0f, uSide, vSide)
        // Right (+X)
        addQuad(0.5f, -0.5f, 0.5f, 0.5f, -0.5f, -0.5f, 0.5f, 0.5f, -0.5f, 0.5f, 0.5f, 0.5f, 1f, 0f, 0f, uSide, vSide)
        // Top (+Y)
        addQuad(-0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0f, 1f, 0f, 1f, 1f)
        // Bottom (-Y)
        addQuad(-0.5f, -0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f, 0f, -1f, 0f, 1f, 1f)

        return Mesh(list.toFloatArray())
    }

    /**
     * Sloped automotive cabin / hood wedge for realistic vehicle silhouettes & player hood.
     * Spans [-0.5..0.5] in X and Z, Y from 0 to 1, with top face narrower and tapered.
     */
    fun createSlopedCabin(
        topWidthRatio: Float = 0.78f,
        frontSlope: Float = 0.24f,
        rearSlope: Float = 0.16f
    ): Mesh {
        val list = ArrayList<Float>(30 * 8)
        val hw = 0.5f
        val thw = 0.5f * topWidthRatio
        val zFront = -0.5f
        val zBack = 0.5f
        val tzFront = -0.5f + frontSlope
        val tzBack = 0.5f - rearSlope

        fun addTri(
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float
        ) {
            val ux = x2 - x1; val uy = y2 - y1; val uz = z2 - z1
            val vx = x3 - x1; val vy = y3 - y1; val vz = z3 - z1
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = kotlin.math.sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
            nx /= len; ny /= len; nz /= len

            fun push(x: Float, y: Float, z: Float, u: Float, v: Float) {
                list.add(x); list.add(y); list.add(z)
                list.add(nx); list.add(ny); list.add(nz)
                list.add(u); list.add(v)
            }
            push(x1, y1, z1, 0f, 1f)
            push(x2, y2, z2, 1f, 1f)
            push(x3, y3, z3, 0.5f, 0f)
        }

        fun addQuad(
            x1: Float, y1: Float, z1: Float,
            x2: Float, y2: Float, z2: Float,
            x3: Float, y3: Float, z3: Float,
            x4: Float, y4: Float, z4: Float
        ) {
            addTri(x1, y1, z1, x2, y2, z2, x3, y3, z3)
            addTri(x1, y1, z1, x3, y3, z3, x4, y4, z4)
        }

        // Front windshield (-Z)
        addQuad(-hw, 0f, zFront, hw, 0f, zFront, thw, 1f, tzFront, -thw, 1f, tzFront)
        // Rear window (+Z)
        addQuad(hw, 0f, zBack, -hw, 0f, zBack, -thw, 1f, tzBack, thw, 1f, tzBack)
        // Left side (-X)
        addQuad(-hw, 0f, zBack, -hw, 0f, zFront, -thw, 1f, tzFront, -thw, 1f, tzBack)
        // Right side (+X)
        addQuad(hw, 0f, zFront, hw, 0f, zBack, thw, 1f, tzBack, thw, 1f, tzFront)
        // Roof (+Y)
        addQuad(-thw, 1f, tzFront, thw, 1f, tzFront, thw, 1f, tzBack, -thw, 1f, tzBack)

        return Mesh(list.toFloatArray())
    }

    /**
     * 3D upward/forward arrow mesh for overhead GPS navigation indicator.
     */
    fun createNavArrowMesh(): Mesh {
        val list = ArrayList<Float>(18 * 8)
        fun push(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float) {
            list.add(x); list.add(y); list.add(z)
            list.add(nx); list.add(ny); list.add(nz)
            list.add(0.5f); list.add(0.5f)
        }
        fun addBoxPart(cx: Float, cy: Float, w: Float, h: Float, d: Float) {
            val x0 = cx - w / 2f; val x1 = cx + w / 2f
            val y0 = cy - h / 2f; val y1 = cy + h / 2f
            val z0 = -d / 2f; val z1 = d / 2f
            // Front
            push(x0, y0, z1, 0f, 0f, 1f); push(x1, y0, z1, 0f, 0f, 1f); push(x1, y1, z1, 0f, 0f, 1f)
            push(x0, y0, z1, 0f, 0f, 1f); push(x1, y1, z1, 0f, 0f, 1f); push(x0, y1, z1, 0f, 0f, 1f)
            // Back
            push(x1, y0, z0, 0f, 0f, -1f); push(x0, y0, z0, 0f, 0f, -1f); push(x0, y1, z0, 0f, 0f, -1f)
            push(x1, y0, z0, 0f, 0f, -1f); push(x0, y1, z0, 0f, 0f, -1f); push(x1, y1, z0, 0f, 0f, -1f)
            // Sides
            push(x0, y0, z0, -1f, 0f, 0f); push(x0, y0, z1, -1f, 0f, 0f); push(x0, y1, z1, -1f, 0f, 0f)
            push(x0, y0, z0, -1f, 0f, 0f); push(x0, y1, z1, -1f, 0f, 0f); push(x0, y1, z0, -1f, 0f, 0f)
            push(x1, y0, z1, 1f, 0f, 0f); push(x1, y0, z0, 1f, 0f, 0f); push(x1, y1, z0, 1f, 0f, 0f)
            push(x1, y0, z1, 1f, 0f, 0f); push(x1, y1, z0, 1f, 0f, 0f); push(x1, y1, z1, 1f, 0f, 0f)
        }
        // Shaft
        addBoxPart(0f, -0.35f, 0.42f, 0.85f, 0.18f)
        // Arrowhead (pointing UP like Dr. Driving green guidance arrow)
        val z0 = -0.10f; val z1 = 0.10f
        // Front face triangle
        push(-0.68f, 0.05f, z1, 0f, 0f, 1f)
        push(0.68f, 0.05f, z1, 0f, 0f, 1f)
        push(0f, 0.85f, z1, 0f, 0f, 1f)
        // Back face triangle
        push(0.68f, 0.05f, z0, 0f, 0f, -1f)
        push(-0.68f, 0.05f, z0, 0f, 0f, -1f)
        push(0f, 0.85f, z0, 0f, 0f, -1f)

        return Mesh(list.toFloatArray())
    }
}
