package com.portre.studio

import android.graphics.*
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.SegmentationMask
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import java.util.concurrent.Executors
import kotlin.math.max

object PortraitProcessor {
    private val exec = Executors.newSingleThreadExecutor()
    private val segmenter = Segmentation.getClient(
        SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE).build()
    )

    fun process(src: Bitmap, done: (Bitmap) -> Unit) {
        exec.execute {
            val work = scaleDown(src, 3000)
            val small = scaleDown(work, 768)
            segmenter.process(InputImage.fromBitmap(small, 0))
                .addOnSuccessListener(exec) { m -> done(grade(render(work, m))) }
                .addOnFailureListener(exec) { done(grade(work)) }
        }
    }

    private fun scaleDown(b: Bitmap, maxSide: Int): Bitmap {
        val s = maxSide.toFloat() / max(b.width, b.height)
        if (s >= 1f) return b
        return Bitmap.createScaledBitmap(b, (b.width * s).toInt(), (b.height * s).toInt(), true)
    }

    private fun render(work: Bitmap, m: SegmentationMask): Bitmap {
        val w = work.width; val h = work.height
        val buf = m.buffer; buf.rewind()
        val px = IntArray(m.width * m.height)
        for (i in px.indices) {
            val c = buf.float.coerceIn(0f, 1f)
            val v = c * c * (3f - 2f * c)
            px[i] = ((v * 255f).toInt()) shl 24
        }
        val maskSmall = Bitmap.createBitmap(px, m.width, m.height, Bitmap.Config.ARGB_8888)
        val mask = Bitmap.createScaledBitmap(maskSmall, w, h, true)

        val bg = blurred(work, 6, 5)
        val subject = work.copy(Bitmap.Config.ARGB_8888, true)
        val sc = Canvas(subject)
        sc.drawBitmap(blurred(work, 2, 2), 0f, 0f, Paint().apply { alpha = 40 }) // yumuşak cilt
        sc.drawBitmap(mask, 0f, 0f, Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) })

        val out = bg.copy(Bitmap.Config.ARGB_8888, true)
        Canvas(out).drawBitmap(subject, 0f, 0f, null)
        return out
    }

    private fun grade(src: Bitmap): Bitmap {
        val w = src.width; val h = src.height
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val cm = ColorMatrix().apply { setSaturation(1.08f) }
        val k = 1.1f; val t = (1 - k) * 127.5f
        cm.postConcat(ColorMatrix(floatArrayOf(
            k * 1.02f, 0f, 0f, 0f, t,
            0f, k, 0f, 0f, t,
            0f, 0f, k * 0.97f, 0f, t,
            0f, 0f, 0f, 1f, 0f)))
        c.drawBitmap(src, 0f, 0f, Paint().apply { colorFilter = ColorMatrixColorFilter(cm) })
        val r = max(w, h) * 0.75f
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = RadialGradient(w / 2f, h / 2f, r, intArrayOf(0, 0x55000000),
                floatArrayOf(0.55f, 1f), Shader.TileMode.CLAMP)
        })
        return out
    }

    private fun blurred(b: Bitmap, div: Int, r: Int): Bitmap {
        val w = max(1, b.width / div); val h = max(1, b.height / div)
        val s = Bitmap.createScaledBitmap(b, w, h, true)
        var p = IntArray(w * h); s.getPixels(p, 0, w, 0, 0, w, h)
        repeat(2) { p = pass(p, w, h, r, true); p = pass(p, w, h, r, false) }
        val o = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        o.setPixels(p, 0, w, 0, 0, w, h)
        return Bitmap.createScaledBitmap(o, b.width, b.height, true)
    }

    private fun pass(p: IntArray, w: Int, h: Int, r: Int, horiz: Boolean): IntArray {
        val o = IntArray(p.size); val n = 2 * r + 1
        for (y in 0 until h) for (x in 0 until w) {
            var rr = 0; var gg = 0; var bb = 0
            for (k in -r..r) {
                val i = if (horiz) y * w + (x + k).coerceIn(0, w - 1) else (y + k).coerceIn(0, h - 1) * w + x
                val c = p[i]; rr += (c shr 16) and 255; gg += (c shr 8) and 255; bb += c and 255
            }
            o[y * w + x] = (255 shl 24) or ((rr / n) shl 16) or ((gg / n) shl 8) or (bb / n)
        }
        return o
    }
}
