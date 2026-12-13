package com.example.gl

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Generates compact, mobile-friendly procedural textures with mipmaps.
 * Uses RGB565 (16-bit per pixel) for opaque detail maps to halve VRAM & bandwidth on low-end GPUs.
 */
object TextureGenerator {

    fun createGroundDetailTexture(size: Int): Int {
        val pixels = ShortArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val u = x.toFloat() / size
                val v = y.toFloat() / size
                val grain = hash2D(x, y) * 0.24f
                val pebble = hash2D(x / 2, y / 2) * 0.14f
                val blade = sin(u * 37.7f + v * 19.3f) * 0.09f + sin(v * 50.2f - u * 12.6f) * 0.07f
                val lum = (0.86f + grain + pebble + blade).coerceIn(0.56f, 1.18f)
                val r = (lum * 218f).toInt().coerceIn(0, 255)
                val g = (lum * 224f).toInt().coerceIn(0, 255)
                val b = (lum * 208f).toInt().coerceIn(0, 255)
                pixels[y * size + x] = packRgb565(r, g, b)
            }
        }
        return uploadRgb565Texture(pixels, size)
    }

    fun createStructureMaterialTexture(size: Int): Int {
        val pixels = ShortArray(size * size)
        for (y in 0 until size) {
            for (x in 0 until size) {
                val row = (y * 8) / size
                val brickOffset = if (row % 2 == 0) 0 else size / 8
                val bx = (x + brickOffset) % (size / 4)
                val by = y % (size / 8)
                val seam = (bx <= 1 || by <= 1)
                val noise = hash2D(x, y) * 0.14f + hash2D(x / 3, y / 3) * 0.08f
                val base = if (seam) 0.70f else (0.95f + noise)
                val c = (base * 226f).toInt().coerceIn(0, 255)
                pixels[y * size + x] = packRgb565(c, c, (c * 1.01f).toInt().coerceAtMost(255))
            }
        }
        return uploadRgb565Texture(pixels, size)
    }

    fun createSoftRadialShadowTexture(size: Int = 64): Int {
        val bytes = ByteArray(size * size * 4)
        val half = size * 0.5f
        for (y in 0 until size) {
            for (x in 0 until size) {
                val dx = (x + 0.5f - half) / half
                val dy = (y + 0.5f - half) / half
                val d = sqrt(dx * dx + dy * dy).coerceIn(0f, 1f)
                val alpha = ((1f - d) * (1f - d) * 165f).toInt().coerceIn(0, 255)
                val idx = (y * size + x) * 4
                bytes[idx] = 10
                bytes[idx + 1] = 14
                bytes[idx + 2] = 20
                bytes[idx + 3] = alpha.toByte()
            }
        }
        return uploadRgbaTexture(bytes, size)
    }

    private fun packRgb565(r: Int, g: Int, b: Int): Short {
        val r5 = (r shr 3) and 0x1F
        val g6 = (g shr 2) and 0x3F
        val b5 = (b shr 3) and 0x1F
        return ((r5 shl 11) or (g6 shl 5) or b5).toShort()
    }

    private fun hash2D(x: Int, y: Int): Float {
        var n = x * 374761393 + y * 668265263
        n = (n xor (n shr 13)) * 1274126177
        return ((n xor (n shr 16)) and 0xFF) / 255f - 0.5f
    }

    private fun uploadRgb565Texture(pixels: ShortArray, size: Int): Int {
        val texIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texIds[0])
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)

        val buf = ByteBuffer.allocateDirect(pixels.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        buf.put(pixels).position(0)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGB565,
            size, size, 0, GLES30.GL_RGB, GLES30.GL_UNSIGNED_SHORT_5_6_5, buf
        )
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        return texIds[0]
    }

    private fun uploadRgbaTexture(bytes: ByteArray, size: Int): Int {
        val texIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texIds[0])
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)

        val buf = ByteBuffer.allocateDirect(bytes.size).order(ByteOrder.nativeOrder())
        buf.put(bytes).position(0)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA,
            size, size, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, buf
        )
        return texIds[0]
    }
}
