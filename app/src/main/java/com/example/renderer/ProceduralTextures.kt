package com.example.renderer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.random.Random

object ProceduralTextures {

    data class TextureSet(
        val mainRoadTex: Int,
        val oncomingRoadTex: Int,
        val sidewalkTex: Int,
        val medianTex: Int,
        val buildings: IntArray,
        val fenceTex: Int,
        val haloTex: Int,
        val whiteTex: Int
    )

    fun createAll(): TextureSet {
        return TextureSet(
            mainRoadTex = uploadBitmap(createMainRoadBitmap(), repeat = true),
            oncomingRoadTex = uploadBitmap(createOncomingRoadBitmap(), repeat = true),
            sidewalkTex = uploadBitmap(createSidewalkBitmap(), repeat = true),
            medianTex = uploadBitmap(createMedianBitmap(), repeat = true),
            buildings = intArrayOf(
                uploadBitmap(createClassicStoneFacade(), repeat = true),
                uploadBitmap(createGlassTowerFacade(), repeat = true),
                uploadBitmap(createBrickApartmentFacade(), repeat = true),
                uploadBitmap(createModernPlazaFacade(), repeat = true)
            ),
            fenceTex = uploadBitmap(createIronFenceBitmap(), repeat = true),
            haloTex = uploadBitmap(createRadialHaloBitmap(), repeat = false),
            whiteTex = uploadBitmap(createWhiteBitmap(), repeat = false)
        )
    }

    private fun uploadBitmap(bitmap: Bitmap, repeat: Boolean): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D,
            GLES20.GL_TEXTURE_MIN_FILTER,
            GLES20.GL_LINEAR_MIPMAP_LINEAR
        )
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bitmap.recycle()
        return texId
    }

    private fun createWhiteBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        return bmp
    }

    private fun createMainRoadBitmap(): Bitmap {
        val w = 512
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Base asphalt
        canvas.drawColor(Color.rgb(38, 40, 44))

        // Subtle tire wear tracks in the 3 lanes (center at 1/6, 3/6, 5/6 width)
        val laneCenters = floatArrayOf(w * 0.167f, w * 0.50f, w * 0.833f)
        for (cx in laneCenters) {
            paint.shader = LinearGradient(
                cx - 42f, 0f, cx + 42f, 0f,
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.argb(46, 16, 18, 22),
                    Color.argb(20, 44, 46, 52),
                    Color.argb(46, 16, 18, 22),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.25f, 0.5f, 0.75f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(cx - 42f, 0f, cx + 42f, h.toFloat(), paint)
        }
        paint.shader = null

        // Fine asphalt grain
        val rnd = Random(42)
        for (i in 0 until 14000) {
            val px = rnd.nextFloat() * w
            val py = rnd.nextFloat() * h
            val shade = if (rnd.nextBoolean()) rnd.nextInt(54, 72) else rnd.nextInt(22, 36)
            paint.color = Color.argb(120, shade, shade, shade + 2)
            canvas.drawRect(px, py, px + 2f, py + 2f, paint)
        }

        // Solid yellow edge line near median (left) and curb edge (right)
        paint.color = Color.rgb(225, 178, 48)
        canvas.drawRect(6f, 0f, 14f, h.toFloat(), paint)
        canvas.drawRect(w - 14f, 0f, w - 6f, h.toFloat(), paint)

        // Crisp dashed white lane dividers at 1/3 and 2/3
        paint.color = Color.rgb(232, 236, 240)
        val div1 = w / 3f
        val div2 = 2f * w / 3f
        for (seg in 0 until 2) {
            val y0 = seg * 256f + 24f
            val y1 = y0 + 132f
            canvas.drawRect(div1 - 5f, y0, div1 + 5f, y1, paint)
            canvas.drawRect(div2 - 5f, y0, div2 + 5f, y1, paint)
        }

        return bmp
    }

    private fun createOncomingRoadBitmap(): Bitmap {
        val w = 512
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint()

        canvas.drawColor(Color.rgb(36, 38, 42))
        val rnd = Random(108)
        for (i in 0 until 9000) {
            val px = rnd.nextFloat() * w
            val py = rnd.nextFloat() * h
            val shade = if (rnd.nextBoolean()) rnd.nextInt(50, 68) else rnd.nextInt(20, 34)
            paint.color = Color.argb(115, shade, shade, shade + 2)
            canvas.drawRect(px, py, px + 2f, py + 2f, paint)
        }

        // Yellow median border on right edge
        paint.color = Color.rgb(222, 174, 46)
        canvas.drawRect(w - 14f, 0f, w - 6f, h.toFloat(), paint)

        // Dashed divider in center
        paint.color = Color.rgb(228, 232, 236)
        val cx = w * 0.5f
        for (seg in 0 until 2) {
            val y0 = seg * 256f + 28f
            canvas.drawRect(cx - 5f, y0, cx + 5f, y0 + 128f, paint)
        }

        return bmp
    }

    private fun createSidewalkBitmap(): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint()

        canvas.drawColor(Color.rgb(122, 124, 128))
        val rnd = Random(7)
        for (i in 0 until 4000) {
            val px = rnd.nextFloat() * w
            val py = rnd.nextFloat() * h
            val s = rnd.nextInt(98, 145)
            paint.color = Color.argb(90, s, s, s)
            canvas.drawRect(px, py, px + 2f, py + 2f, paint)
        }

        // Paving slab seams
        paint.color = Color.rgb(74, 76, 82)
        paint.strokeWidth = 3f
        for (x in 0..w step 64) {
            canvas.drawLine(x.toFloat(), 0f, x.toFloat(), h.toFloat(), paint)
        }
        for (y in 0..h step 64) {
            canvas.drawLine(0f, y.toFloat(), w.toFloat(), y.toFloat(), paint)
        }

        // Granite curb highlight on edges
        paint.color = Color.rgb(154, 156, 160)
        canvas.drawRect(0f, 0f, 14f, h.toFloat(), paint)
        canvas.drawRect(w - 14f, 0f, w.toFloat(), h.toFloat(), paint)

        return bmp
    }

    private fun createMedianBitmap(): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint()

        // Concrete curb outer edges
        canvas.drawColor(Color.rgb(128, 126, 120))
        // Textured manicured median turf in middle
        paint.color = Color.rgb(66, 86, 54)
        canvas.drawRect(36f, 0f, w - 36f, h.toFloat(), paint)

        val rnd = Random(33)
        for (i in 0 until 3200) {
            val px = rnd.nextFloat() * (w - 76f) + 38f
            val py = rnd.nextFloat() * h
            paint.color = Color.argb(110, rnd.nextInt(48, 86), rnd.nextInt(72, 114), rnd.nextInt(38, 62))
            canvas.drawRect(px, py, px + 3f, py + 3f, paint)
        }

        // Curb bevel shadows
        paint.color = Color.rgb(88, 88, 92)
        canvas.drawRect(30f, 0f, 38f, h.toFloat(), paint)
        canvas.drawRect(w - 38f, 0f, w - 30f, h.toFloat(), paint)

        return bmp
    }

    private fun createIronFenceBitmap(): Bitmap {
        val w = 256
        val h = 128
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawColor(Color.TRANSPARENT)

        paint.color = Color.rgb(34, 38, 44)
        // Top & bottom rails
        canvas.drawRect(0f, 14f, w.toFloat(), 24f, paint)
        canvas.drawRect(0f, h - 22f, w.toFloat(), h - 10f, paint)

        // Vertical pickets
        for (x in 8 until w step 24) {
            canvas.drawRect(x.toFloat(), 6f, x + 6f, h.toFloat(), paint)
        }
        // Metallic top highlight
        paint.color = Color.rgb(82, 90, 100)
        canvas.drawRect(0f, 14f, w.toFloat(), 17f, paint)
        return bmp
    }

    private fun createClassicStoneFacade(): Bitmap {
        val w = 512
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rnd = Random(201)

        // Warm limestone facade
        canvas.drawColor(Color.rgb(176, 168, 152))

        // Stone block courses
        paint.color = Color.rgb(148, 140, 126)
        paint.strokeWidth = 2f
        for (y in 0 until h step 32) {
            canvas.drawLine(0f, y.toFloat(), w.toFloat(), y.toFloat(), paint)
        }

        // Ground floor dark retail arcade (bottom 22%)
        paint.color = Color.rgb(42, 40, 38)
        canvas.drawRect(0f, h * 0.78f, w.toFloat(), h.toFloat(), paint)
        for (col in 0 until 4) {
            val x0 = col * 128f + 14f
            val x1 = x0 + 100f
            paint.color = Color.rgb(195, 162, 102)
            canvas.drawRect(x0, h * 0.82f, x1, h * 0.96f, paint)
            paint.color = Color.rgb(32, 34, 38)
            canvas.drawRect(x0 + 6f, h * 0.84f, x1 - 6f, h * 0.96f, paint)
        }

        // 4 upper floors x 6 windows
        val cols = 6
        val rows = 4
        val colW = w / cols.toFloat()
        val rowH = (h * 0.74f) / rows
        for (r in 0 until rows) {
            val yTop = r * rowH + 14f
            // Cornice ledge
            paint.color = Color.rgb(142, 134, 118)
            canvas.drawRect(0f, r * rowH, w.toFloat(), r * rowH + 6f, paint)

            for (c in 0 until cols) {
                val x0 = c * colW + 14f
                val x1 = (c + 1) * colW - 14f
                val y1 = yTop + rowH - 22f

                // Window stone frame
                paint.color = Color.rgb(122, 116, 104)
                canvas.drawRect(x0 - 4f, yTop - 4f, x1 + 4f, y1 + 4f, paint)

                // Glass (some warmly lit, most sky-tinted dark)
                val lit = rnd.nextFloat() < 0.28f
                paint.color = if (lit) {
                    Color.rgb(235, 198, 128)
                } else {
                    Color.rgb(48, 62, 74)
                }
                canvas.drawRect(x0, yTop, x1, y1, paint)

                // Mullions
                paint.color = Color.rgb(92, 88, 80)
                canvas.drawRect((x0 + x1) * 0.5f - 1.5f, yTop, (x0 + x1) * 0.5f + 1.5f, y1, paint)
                canvas.drawRect(x0, (yTop + y1) * 0.5f - 1.5f, x1, (yTop + y1) * 0.5f + 1.5f, paint)
            }
        }
        return bmp
    }

    private fun createGlassTowerFacade(): Bitmap {
        val w = 512
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint()
        val rnd = Random(305)

        // Dark anodized steel backdrop
        canvas.drawColor(Color.rgb(34, 44, 56))

        val cols = 8
        val rows = 8
        val cw = w / cols.toFloat()
        val rh = h / rows.toFloat()

        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val x0 = c * cw + 4f
                val y0 = r * rh + 6f
                val x1 = (c + 1) * cw - 4f
                val y1 = (r + 1) * rh - 6f

                val lit = rnd.nextFloat() < 0.34f
                paint.shader = if (lit) {
                    LinearGradient(
                        x0, y0, x1, y1,
                        Color.rgb(220, 206, 165),
                        Color.rgb(148, 138, 108),
                        Shader.TileMode.CLAMP
                    )
                } else {
                    LinearGradient(
                        x0, y0, x1, y1,
                        Color.rgb(58, 86, 112),
                        Color.rgb(28, 42, 58),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(x0, y0, x1, y1, paint)
            }
        }
        paint.shader = null
        return bmp
    }

    private fun createBrickApartmentFacade(): Bitmap {
        val w = 512
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint()
        val rnd = Random(409)

        canvas.drawColor(Color.rgb(118, 72, 58))

        // Subtle brick variation
        for (i in 0 until 2400) {
            val px = rnd.nextFloat() * w
            val py = rnd.nextFloat() * h
            val r = rnd.nextInt(96, 138)
            val g = rnd.nextInt(58, 86)
            val b = rnd.nextInt(46, 68)
            paint.color = Color.rgb(r, g, b)
            canvas.drawRect(px, py, px + 14f, py + 7f, paint)
        }

        // Ground storefront
        paint.color = Color.rgb(34, 34, 38)
        canvas.drawRect(0f, h * 0.80f, w.toFloat(), h.toFloat(), paint)
        paint.color = Color.rgb(176, 68, 42)
        canvas.drawRect(0f, h * 0.77f, w.toFloat(), h * 0.81f, paint)

        // Windows
        val cols = 5
        val rows = 4
        val cw = w / cols.toFloat()
        val rh = (h * 0.75f) / rows
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val x0 = c * cw + 18f
                val y0 = r * rh + 16f
                val x1 = (c + 1) * cw - 18f
                val y1 = (r + 1) * rh - 18f

                // White/stone lintel
                paint.color = Color.rgb(195, 188, 174)
                canvas.drawRect(x0 - 3f, y0 - 7f, x1 + 3f, y0, paint)

                val lit = rnd.nextFloat() < 0.30f
                paint.color = if (lit) Color.rgb(245, 206, 126) else Color.rgb(36, 44, 54)
                canvas.drawRect(x0, y0, x1, y1, paint)
            }
        }
        return bmp
    }

    private fun createModernPlazaFacade(): Bitmap {
        val w = 512
        val h = 512
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint()
        val rnd = Random(512)

        canvas.drawColor(Color.rgb(92, 98, 106))

        // Horizontal concrete bands & recessed ribbon windows
        val rows = 6
        val rh = h / rows.toFloat()
        for (r in 0 until rows) {
            val bandTop = r * rh
            paint.color = Color.rgb(132, 138, 146)
            canvas.drawRect(0f, bandTop, w.toFloat(), bandTop + rh * 0.34f, paint)

            val winTop = bandTop + rh * 0.34f
            val winBot = bandTop + rh - 4f
            for (c in 0 until 8) {
                val x0 = c * (w / 8f) + 3f
                val x1 = (c + 1) * (w / 8f) - 3f
                val lit = rnd.nextFloat() < 0.32f
                paint.color = if (lit) Color.rgb(225, 204, 152) else Color.rgb(36, 48, 60)
                canvas.drawRect(x0, winTop, x1, winBot, paint)
            }
        }
        return bmp
    }

    private fun createRadialHaloBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val c = size / 2f
        paint.shader = RadialGradient(
            c, c, c,
            intArrayOf(
                Color.argb(255, 255, 255, 255),
                Color.argb(145, 255, 240, 210),
                Color.argb(0, 255, 230, 180)
            ),
            floatArrayOf(0f, 0.35f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(c, c, c, paint)
        return bmp
    }
}
