package com.yan.shwephoto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

// ---------------------------------------------------------------------------
// Selection mask (document resolution, one byte per pixel: 0 or 255)
// ---------------------------------------------------------------------------

class SelectionMask(val width: Int, val height: Int) {
    val data = ByteArray(width * height)

    // Cached queries: isEmpty()/bounds() were full-document scans called on
    // every recomposition — now computed once per mutation.
    private var cachedEmpty: Boolean? = true
    private var cachedBounds: RectF? = null
    private var boundsDirty = true

    fun markDirty() { cachedEmpty = null; boundsDirty = true }

    fun isEmpty(): Boolean {
        cachedEmpty?.let { return it }
        val empty = data.all { it == 0.toByte() }
        cachedEmpty = empty
        return empty
    }

    fun clear() { data.fill(0); cachedEmpty = true; boundsDirty = true }

    fun selectAll() { data.fill(255.toByte()); cachedEmpty = false; boundsDirty = true }

    fun invert() {
        for (i in data.indices) data[i] = if (data[i] == 0.toByte()) 255.toByte() else 0
        markDirty()
    }

    fun setRect(r: RectF) {
        clear()
        val x0 = max(0, r.left.roundToInt()); val y0 = max(0, r.top.roundToInt())
        val x1 = min(width, r.right.roundToInt()); val y1 = min(height, r.bottom.roundToInt())
        for (y in y0 until y1) for (x in x0 until x1) data[y * width + x] = 255.toByte()
        markDirty()
    }

    fun setPolygon(points: List<Pair<Float, Float>>) {
        clear()
        if (points.size < 3) return
        val minY = max(0, points.minOf { it.second }.roundToInt())
        val maxY = min(height - 1, points.maxOf { it.second }.roundToInt())
        for (y in minY..maxY) {
            val nodes = mutableListOf<Float>()
            var j = points.size - 1
            for (i in points.indices) {
                val (xi, yi) = points[i]
                val (xj, yj) = points[j]
                if ((yi < y && yj >= y) || (yj < y && yi >= y)) {
                    nodes.add(xi + (y - yi) / (yj - yi) * (xj - xi))
                }
                j = i
            }
            nodes.sort()
            var k = 0
            while (k + 1 < nodes.size) {
                val x0 = max(0, nodes[k].roundToInt())
                val x1 = min(width - 1, nodes[k + 1].roundToInt())
                for (x in x0..x1) data[y * width + x] = 255.toByte()
                k += 2
            }
        }
        markDirty()
    }

    /** Feather = box blur of the mask, radius in px. */
    fun feather(radius: Int) {
        if (radius <= 0) return
        val r = radius.coerceAtMost(40)
        val tmp = ByteArray(data.size)
        // Horizontal pass
        for (y in 0 until height) {
            var sum = 0
            for (x in -r..r) sum += data[y * width + x.coerceIn(0, width - 1)].toInt() and 0xFF
            for (x in 0 until width) {
                tmp[y * width + x] = (sum / (2 * r + 1)).toByte()
                val outX = (x - r).coerceIn(0, width - 1)
                val inX = (x + r + 1).coerceIn(0, width - 1)
                sum += (data[y * width + inX].toInt() and 0xFF) - (data[y * width + outX].toInt() and 0xFF)
            }
        }
        // Vertical pass
        for (x in 0 until width) {
            var sum = 0
            for (y in -r..r) sum += tmp[y.coerceIn(0, height - 1) * width + x].toInt() and 0xFF
            for (y in 0 until height) {
                data[y * width + x] = (sum / (2 * r + 1)).toByte()
                val outY = (y - r).coerceIn(0, height - 1)
                val inY = (y + r + 1).coerceIn(0, height - 1)
                sum += (tmp[inY * width + x].toInt() and 0xFF) - (tmp[outY * width + x].toInt() and 0xFF)
            }
        }
        markDirty()
    }

    fun bounds(): RectF? {
        if (!boundsDirty) return cachedBounds
        var x0 = width; var y0 = height; var x1 = -1; var y1 = -1
        for (y in 0 until height) for (x in 0 until width) {
            if ((data[y * width + x].toInt() and 0xFF) > 127) {
                if (x < x0) x0 = x; if (y < y0) y0 = y
                if (x > x1) x1 = x; if (y > y1) y1 = y
            }
        }
        cachedBounds = if (x1 < 0) null
            else RectF(x0.toFloat(), y0.toFloat(), x1 + 1f, y1 + 1f)
        boundsDirty = false
        return cachedBounds
    }

    /** Edge points for marching-ants style outline (sampled). */
    fun edgePoints(step: Int = 3): List<Pair<Float, Float>> {
        val pts = mutableListOf<Pair<Float, Float>>()
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val v = data[y * width + x].toInt() and 0xFF
                if (v > 127) {
                    val left = if (x > 0) data[y * width + x - 1].toInt() and 0xFF else 0
                    val up = if (y > 0) data[(y - 1) * width + x].toInt() and 0xFF else 0
                    val right = if (x < width - 1) data[y * width + x + 1].toInt() and 0xFF else 0
                    val down = if (y < height - 1) data[(y + 1) * width + x].toInt() and 0xFF else 0
                    if (left <= 127 || up <= 127 || right <= 127 || down <= 127) {
                        pts.add(x.toFloat() to y.toFloat())
                    }
                }
                x += step
            }
            y += step
        }
        return pts
    }

    fun toBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        for (i in pixels.indices) {
            val v = data[i].toInt() and 0xFF
            pixels[i] = Color.argb(255, v, v, v)
        }
        bmp.setPixels(pixels, 0, width, 0, 0, width, height)
        return bmp
    }

    /** Alpha-encoded mask for DST_IN compositing (selection constraint,
     *  copy-to-layer). toBitmap() is opaque greyscale for path storage and
     *  must NOT be used with DST_IN — it would keep everything. */
    fun toAlphaBitmap(): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        for (i in pixels.indices) {
            val v = data[i].toInt() and 0xFF
            pixels[i] = Color.argb(v, 255, 255, 255)
        }
        bmp.setPixels(pixels, 0, width, 0, 0, width, height)
        return bmp
    }

    companion object {
        fun fromBitmap(bmp: Bitmap, w: Int, h: Int): SelectionMask {
            val m = SelectionMask(w, h)
            val scaled = if (bmp.width == w && bmp.height == h) bmp
                else Bitmap.createScaledBitmap(bmp, w, h, true)
            val pixels = IntArray(w * h)
            scaled.getPixels(pixels, 0, w, 0, 0, w, h)
            for (i in pixels.indices) m.data[i] = Color.red(pixels[i]).toByte()
            m.markDirty()
            return m
        }
    }
}

private fun colourDistance(a: Int, b: Int): Int {
    val dr = Color.red(a) - Color.red(b)
    val dg = Color.green(a) - Color.green(b)
    val db = Color.blue(a) - Color.blue(b)
    val da = Color.alpha(a) - Color.alpha(b)
    return max(max(abs(dr), abs(dg)), max(abs(db), abs(da)))
}

/**
 * Magic Wand: iterative flood fill from (sx, sy) on [bmp] (document coords,
 * bitmap assumed aligned to document origin via offset). Returns mask or null.
 */
fun magicWand(
    bmp: Bitmap, offsetX: Float, offsetY: Float,
    docW: Int, docH: Int, sx: Int, sy: Int, tolerance: Int
): SelectionMask? {
    val bx = sx - offsetX.roundToInt(); val by = sy - offsetY.roundToInt()
    if (bx !in 0 until bmp.width || by !in 0 until bmp.height) return null
    val w = bmp.width; val h = bmp.height
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
    val target = pixels[by * w + bx]
    val tol = tolerance.coerceIn(0, 255)
    val visited = BooleanArray(w * h)
    val stack = ArrayDeque<Int>()
    stack.addLast(by * w + bx)
    visited[by * w + bx] = true
    val mask = SelectionMask(docW, docH)
    while (stack.isNotEmpty()) {
        val idx = stack.removeLast()
        val x = idx % w; val y = idx / w
        val dx = x + offsetX.roundToInt(); val dy = y + offsetY.roundToInt()
        if (dx in 0 until docW && dy in 0 until docH) mask.data[dy * docW + dx] = 255.toByte()
        if (x > 0) { val n = idx - 1
            if (!visited[n] && colourDistance(pixels[n], target) <= tol) {
                visited[n] = true; stack.addLast(n) } }
        if (x < w - 1) { val n = idx + 1
            if (!visited[n] && colourDistance(pixels[n], target) <= tol) {
                visited[n] = true; stack.addLast(n) } }
        if (y > 0) { val n = idx - w
            if (!visited[n] && colourDistance(pixels[n], target) <= tol) {
                visited[n] = true; stack.addLast(n) } }
        if (y < h - 1) { val n = idx + w
            if (!visited[n] && colourDistance(pixels[n], target) <= tol) {
                visited[n] = true; stack.addLast(n) } }
    }
    mask.markDirty()
    return mask
}

/** Quick Select: add pixels near the brush disc whose colour is similar to centre. */
fun quickSelectAdd(
    mask: SelectionMask, bmp: Bitmap, offsetX: Float, offsetY: Float,
    cx: Float, cy: Float, radius: Float, tolerance: Int,
    docScale: Float = 1f
) {
    val bx = (cx - offsetX).roundToInt(); val by = (cy - offsetY).roundToInt()
    if (bx !in 0 until bmp.width || by !in 0 until bmp.height) return
    val target = bmp.getPixel(bx, by)
    val r = radius.roundToInt().coerceIn(2, 300)
    val x0 = max(0, bx - r); val x1 = min(bmp.width - 1, bx + r)
    val y0 = max(0, by - r); val y1 = min(bmp.height - 1, by + r)
    val rw = x1 - x0 + 1; val rh = y1 - y0 + 1
    if (rw <= 0 || rh <= 0) return
    val region = IntArray(rw * rh)
    bmp.getPixels(region, 0, rw, x0, y0, rw, rh)
    for (y in y0..y1) for (x in x0..x1) {
        val ddx = x - bx; val ddy = y - by
        if (ddx * ddx + ddy * ddy > r * r) continue
        if (colourDistance(region[(y - y0) * rw + (x - x0)], target) <= tolerance) {
            val dx0 = ((x + offsetX) * docScale).roundToInt()
            val dy0 = ((y + offsetY) * docScale).roundToInt()
            val block = max(1, docScale.roundToInt())
            for (yy in dy0 until dy0 + block) for (xx in dx0 until dx0 + block) {
                if (xx in 0 until mask.width && yy in 0 until mask.height) {
                    mask.data[yy * mask.width + xx] = 255.toByte()
                }
            }
        }
    }
    mask.markDirty()
}

/** Fill / delete / copy the selected area of a raster layer. */
fun selectionFill(layer: Layer, mask: SelectionMask, color: Int, delete: Boolean) {
    val bmp = layer.bitmap ?: return
    val ox = layer.offsetX.roundToInt(); val oy = layer.offsetY.roundToInt()
    val w = bmp.width; val h = bmp.height
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
    for (y in 0 until h) {
        val dy = y + oy
        if (dy !in 0 until mask.height) continue
        for (x in 0 until w) {
            val dx = x + ox
            if (dx !in 0 until mask.width) continue
            val m = mask.data[dy * mask.width + dx].toInt() and 0xFF
            if (m == 0) continue
            val i = y * w + x
            pixels[i] = if (delete) {
                val a = (Color.alpha(pixels[i]) * (255 - m) / 255)
                Color.argb(a, Color.red(pixels[i]), Color.green(pixels[i]), Color.blue(pixels[i]))
            } else blendPixel(pixels[i], color, m)
        }
    }
    bmp.setPixels(pixels, 0, w, 0, 0, w, h)
}

fun blendPixel(dst: Int, src: Int, alpha255: Int): Int {
    val t = alpha255 / 255f
    fun mix(a: Int, b: Int) = (a + (b - a) * t).roundToInt().coerceIn(0, 255)
    return Color.argb(
        mix(Color.alpha(dst), Color.alpha(src)),
        mix(Color.red(dst), Color.red(src)),
        mix(Color.green(dst), Color.green(src)),
        mix(Color.blue(dst), Color.blue(src))
    )
}

/** Copy selected pixels of a layer into a new layer bitmap (document-sized). */
fun selectionToLayer(doc: Document, layer: Layer, mask: SelectionMask): Layer? {
    val bmp = layer.bitmap ?: return null
    val out = Bitmap.createBitmap(doc.width, doc.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    canvas.drawBitmap(bmp, layer.offsetX, layer.offsetY, null)
    val mp = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
    canvas.drawBitmap(mask.toAlphaBitmap(), 0f, 0f, mp)
    return Layer(name = layer.name + " (selection)", type = LayerType.IMAGE, bitmap = out)
}

// ---------------------------------------------------------------------------
// Clone stamp / healing / liquify (stroke segment helpers)
// ---------------------------------------------------------------------------

/**
 * Clone/healing segment: paint a circular stamp from [source] (snapshot of the
 * layer or composite) at source position = dest + (srcAnchor - destAnchor).
 * Healing blends at lower alpha with a soft edge (approximation, labelled).
 */
fun cloneSegment(
    layer: Layer, source: Bitmap,
    fromDoc: Pair<Float, Float>, toDoc: Pair<Float, Float>,
    srcDeltaX: Float, srcDeltaY: Float,
    size: Float, opacityPct: Float, healing: Boolean
) {
    val bmp = layer.bitmap ?: return
    val canvas = Canvas(bmp)
    val steps = max(1, (sqrt(
        (toDoc.first - fromDoc.first) * (toDoc.first - fromDoc.first) +
            (toDoc.second - fromDoc.second) * (toDoc.second - fromDoc.second)
    ) / max(2f, size * 0.25f)).roundToInt())
    for (s in 0..steps) {
        val t = s.toFloat() / steps
        val cx = fromDoc.first + (toDoc.first - fromDoc.first) * t - layer.offsetX
        val cy = fromDoc.second + (toDoc.second - fromDoc.second) * t - layer.offsetY
        canvas.save()
        val clip = Path().apply {
            addCircle(cx, cy, size / 2f, Path.Direction.CW)
        }
        canvas.clipPath(clip)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
            alpha = ((if (healing) opacityPct * 0.55f else opacityPct)
                .coerceIn(0f, 100f) * 2.55f).roundToInt()
            if (healing) maskFilter = android.graphics.BlurMaskFilter(
                max(1f, size * 0.08f), android.graphics.BlurMaskFilter.Blur.NORMAL
            )
        }
        // srcDelta = destAnchor - sourceAnchor (doc coords = layer-local delta).
        canvas.drawBitmap(source, srcDeltaX, srcDeltaY, paint)
        canvas.restore()
    }
}

/** Liquify push: shift pixels inside a circular brush along the stroke delta. */
fun liquifySegment(
    layer: Layer, snapshot: Bitmap,
    fromDoc: Pair<Float, Float>, toDoc: Pair<Float, Float>, size: Float, strength: Float
) {
    val bmp = layer.bitmap ?: return
    val canvas = Canvas(bmp)
    val cx = toDoc.first - layer.offsetX
    val cy = toDoc.second - layer.offsetY
    val dx = (toDoc.first - fromDoc.first) * strength.coerceIn(0f, 1f)
    val dy = (toDoc.second - fromDoc.second) * strength.coerceIn(0f, 1f)
    if (abs(dx) < 0.1f && abs(dy) < 0.1f) return
    canvas.save()
    val clip = Path().apply { addCircle(cx, cy, size / 2f, Path.Direction.CW) }
    canvas.clipPath(clip)
    canvas.drawBitmap(snapshot, dx, dy, Paint(Paint.FILTER_BITMAP_FLAG))
    canvas.restore()
}

/** Warp a bitmap: bulge/pinch/twist around centre. amount -100..100. */
fun warpBitmap(src: Bitmap, bulge: Float, twist: Float): Bitmap {
    val w = src.width; val h = src.height
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val srcPx = IntArray(w * h)
    src.getPixels(srcPx, 0, w, 0, 0, w, h)
    val outPx = IntArray(w * h)
    val cx = w / 2f; val cy = h / 2f
    val maxR = sqrt(cx * cx + cy * cy)
    val b = bulge.coerceIn(-100f, 100f) / 100f
    val tw = twist.coerceIn(-100f, 100f) / 100f * 1.2f
    for (y in 0 until h) for (x in 0 until w) {
        val dx = x - cx; val dy = y - cy
        val r = sqrt(dx * dx + dy * dy)
        val rn = if (maxR > 0) r / maxR else 0f
        // Inverse mapping: bulge>0 magnifies centre.
        val scale = 1f - b * 0.55f * (1f - rn * rn)
        val ang = tw * (1f - rn) * (1f - rn)
        val ca = cos(ang); val sa = sin(ang)
        val sx = cx + (dx * ca - dy * sa) * scale
        val sy = cy + (dx * sa + dy * ca) * scale
        val ix = sx.roundToInt(); val iy = sy.roundToInt()
        outPx[y * w + x] = if (ix in 0 until w && iy in 0 until h) srcPx[iy * w + ix] else 0
    }
    out.setPixels(outPx, 0, w, 0, 0, w, h)
    return out
}

/** Perspective distort: corner offsets (px) for TL, TR, BR, BL. */
fun perspectiveBitmap(src: Bitmap, tl: Float, tr: Float, br: Float, bl: Float): Bitmap {
    val w = src.width; val h = src.height
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val matrix = Matrix()
    val srcPts = floatArrayOf(0f, 0f, w.toFloat(), 0f, w.toFloat(), h.toFloat(), 0f, h.toFloat())
    val dstPts = floatArrayOf(
        tl, tl * 0.6f, w - tr, tr * 0.6f,
        w - br, h - br * 0.6f, bl, h - bl * 0.6f
    )
    if (matrix.setPolyToPoly(srcPts, 0, dstPts, 0, 4)) {
        Canvas(out).drawBitmap(src, matrix, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
    } else {
        Canvas(out).drawBitmap(src, 0f, 0f, null)
    }
    return out
}

// ---------------------------------------------------------------------------
// Background remover (offline colour/flood based — NOT AI segmentation)
// ---------------------------------------------------------------------------

/**
 * Remove background connected to the tapped point (flood by colour tolerance),
 * feather the edge. Works best on plain/contrasting backgrounds.
 * Returns true if anything was removed.
 */
fun removeBackgroundAt(
    layer: Layer, docX: Float, docY: Float, tolerance: Int, feather: Int
): Boolean {
    val bmp = layer.bitmap ?: return false
    val sx = (docX - layer.offsetX).roundToInt()
    val sy = (docY - layer.offsetY).roundToInt()
    if (sx !in 0 until bmp.width || sy !in 0 until bmp.height) return false
    val w = bmp.width; val h = bmp.height
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
    val target = pixels[sy * w + sx]
    val tol = tolerance.coerceIn(0, 255)
    val visited = BooleanArray(w * h)
    val stack = ArrayDeque<Int>()
    stack.addLast(sy * w + sx); visited[sy * w + sx] = true
    val remove = ByteArray(w * h)
    var count = 0
    while (stack.isNotEmpty()) {
        val idx = stack.removeLast()
        remove[idx] = 255.toByte(); count++
        val x = idx % w; val y = idx / w
        if (x > 0) { val n = idx - 1
            if (!visited[n] && colourDistance(pixels[n], target) <= tol) {
                visited[n] = true; stack.addLast(n) } }
        if (x < w - 1) { val n = idx + 1
            if (!visited[n] && colourDistance(pixels[n], target) <= tol) {
                visited[n] = true; stack.addLast(n) } }
        if (y > 0) { val n = idx - w
            if (!visited[n] && colourDistance(pixels[n], target) <= tol) {
                visited[n] = true; stack.addLast(n) } }
        if (y < h - 1) { val n = idx + w
            if (!visited[n] && colourDistance(pixels[n], target) <= tol) {
                visited[n] = true; stack.addLast(n) } }
    }
    if (count == 0) return false
    // Feather the removal mask then apply to alpha.
    val mask = SelectionMask(w, h)
    remove.copyInto(mask.data)
    if (feather > 0) mask.feather(feather)
    for (i in pixels.indices) {
        val m = mask.data[i].toInt() and 0xFF
        if (m == 0) continue
        val a = Color.alpha(pixels[i]) * (255 - m) / 255
        pixels[i] = Color.argb(a, Color.red(pixels[i]), Color.green(pixels[i]), Color.blue(pixels[i]))
    }
    bmp.setPixels(pixels, 0, w, 0, 0, w, h)
    return true
}

/** Edge-refine brush: erase (to transparent) or restore from [original]. */
fun refineSegment(
    layer: Layer, original: Bitmap?,
    fromDoc: Pair<Float, Float>, toDoc: Pair<Float, Float>,
    size: Float, restore: Boolean
) {
    val bmp = layer.bitmap ?: return
    val canvas = Canvas(bmp)
    if (restore && original != null) {
        canvas.save()
        val clip = Path().apply {
            addCircle(
                toDoc.first - layer.offsetX, toDoc.second - layer.offsetY,
                size / 2f, Path.Direction.CW
            )
        }
        canvas.clipPath(clip)
        // Clear then redraw original inside the circle.
        val clear = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
        canvas.drawRect(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat(), clear)
        canvas.drawBitmap(original, 0f, 0f, null)
        canvas.restore()
    } else {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = size.coerceAtLeast(1f)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        }
        canvas.drawLine(
            fromDoc.first - layer.offsetX, fromDoc.second - layer.offsetY,
            toDoc.first - layer.offsetX, toDoc.second - layer.offsetY, paint
        )
    }
}

// ---------------------------------------------------------------------------
// Channels preview / canvas transforms
// ---------------------------------------------------------------------------

/** channel: 0=RGB, 1=R, 2=G, 3=B (grayscale view of that channel). */
fun channelPreview(bmp: Bitmap, channel: Int): Bitmap {
    if (channel == 0) return bmp
    val out = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
    val m = when (channel) {
        1 -> floatArrayOf(1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
        2 -> floatArrayOf(0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
        else -> floatArrayOf(0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)
    }
    val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(ColorMatrix(m)) }
    Canvas(out).drawBitmap(bmp, 0f, 0f, paint)
    return out
}

/** Rotate whole canvas 90° clockwise / flip horizontal or vertical, all layers.
 *  Raster content is transformed in place; text/shape layers keep their
 *  vector form and are repositioned (rotation/scale sign adjusted). */
fun transformCanvas(doc: Document, mode: String) {
    val oldW = doc.width; val oldH = doc.height
    fun matrix(): Matrix = Matrix().apply {
        when (mode) {
            "rotate90" -> postRotate(90f)
            "flipH" -> postScale(-1f, 1f)
            "flipV" -> postScale(1f, -1f)
        }
    }
    for (layer in doc.layers) {
        val b = layer.bounds(oldW, oldH)
        val hasRaster = layer.bitmap != null || layer.mask != null
        layer.bitmap?.let { bmp ->
            layer.bitmap = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix(), true)
        }
        layer.mask?.let { m ->
            layer.mask = Bitmap.createBitmap(m, 0, 0, m.width, m.height, matrix(), true)
        }
        when (mode) {
            "rotate90" -> {
                if (hasRaster) {
                    layer.offsetX = oldH - b.bottom
                    layer.offsetY = b.left
                } else {
                    // Vector layer: rotate around its centre, move centre too.
                    val cx = b.centerX(); val cy = b.centerY()
                    layer.offsetX += (oldH - cy) - cx
                    layer.offsetY += cx - cy
                    layer.rotation += 90f
                }
            }
            "flipH" -> {
                layer.offsetX = oldW - b.right
                if (!hasRaster) layer.scaleX = -layer.scaleX
            }
            "flipV" -> {
                layer.offsetY = oldH - b.bottom
                if (!hasRaster) layer.scaleY = -layer.scaleY
            }
        }
    }
    // Saved paths follow the canvas too.
    for (path in doc.paths) {
        path.mask?.let { m ->
            path.mask = Bitmap.createBitmap(m, 0, 0, m.width, m.height, matrix(), true)
        }
    }
    if (mode == "rotate90") {
        doc.width = oldH; doc.height = oldW
    }
}

/** Resize image (scale document + layers) or canvas (keep layer size, anchor top-left). */
fun resizeDocument(doc: Document, newW: Int, newH: Int, scaleContent: Boolean) {
    val w = newW.coerceIn(16, MAX_DOC_DIMENSION)
    val h = newH.coerceIn(16, MAX_DOC_DIMENSION)
    val sx = w.toFloat() / doc.width
    val sy = h.toFloat() / doc.height
    if (scaleContent) {
        for (layer in doc.layers) {
            layer.bitmap?.let { bmp ->
                layer.bitmap = Bitmap.createScaledBitmap(
                    bmp, max(1, (bmp.width * sx).roundToInt()),
                    max(1, (bmp.height * sy).roundToInt()), true
                )
            }
            layer.mask?.let { m ->
                layer.mask = Bitmap.createScaledBitmap(
                    m, max(1, (m.width * sx).roundToInt()),
                    max(1, (m.height * sy).roundToInt()), true
                )
            }
            layer.offsetX *= sx; layer.offsetY *= sy
            layer.textSize *= sx
            layer.shapeW *= sx; layer.shapeH *= sy
        }
        for (path in doc.paths) {
            path.mask?.let { m ->
                path.mask = Bitmap.createScaledBitmap(
                    m, max(1, (m.width * sx).roundToInt()),
                    max(1, (m.height * sy).roundToInt()), true
                )
            }
        }
    } else {
        // Canvas resize: re-frame saved paths to the new canvas size.
        for (path in doc.paths) {
            path.mask?.let { m ->
                val framed = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                Canvas(framed).drawBitmap(m, 0f, 0f, null)
                path.mask = framed
            }
        }
    }
    doc.width = w; doc.height = h
}

// ---------------------------------------------------------------------------
// Templates (real layered documents)
// ---------------------------------------------------------------------------

fun templateDocument(kind: String): Document {
    fun shape(name: String, kind2: ShapeKind, color: Int, x: Float, y: Float, w: Float, h: Float) =
        Layer(name = name, type = LayerType.SHAPE, shapeKind = kind2, shapeColor = color,
            offsetX = x, offsetY = y, shapeW = w, shapeH = h)
    fun text(name: String, t: String, size: Float, color: Int, x: Float, y: Float, bold: Boolean = true) =
        Layer(name = name, type = LayerType.TEXT, text = t, textSize = size,
            textColor = color, offsetX = x, offsetY = y, bold = bold, serif = true)
    fun bg(w: Int, h: Int, top: Int, bottom: Int): Layer {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, 0f, h.toFloat(), top, bottom, android.graphics.Shader.TileMode.CLAMP
            )
        }
        Canvas(bmp).drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        return Layer(name = "Background", type = LayerType.IMAGE, bitmap = bmp, locked = true)
    }
    return when (kind) {
        "poster" -> Document(
            name = "Movie Poster Template", width = 1920, height = 1080,
            layers = mutableListOf(
                bg(1920, 1080, Color.rgb(49, 69, 110), Color.rgb(44, 42, 56)),
                shape("Gold Rule", ShapeKind.RECT, Color.rgb(217, 164, 65), 660f, 470f, 600f, 6f),
                text("Title", "ရုပ်ရှင်ခေါင်းစဉ်", 150f, Color.rgb(244, 234, 210), 560f, 300f),
                text("Subtitle", "A SHORT FILM", 44f, Color.rgb(232, 220, 192), 800f, 520f, bold = false),
                text("Credits", "ဒါရိုက်တာ · သရုပ်ဆောင်", 40f, Color.WHITE, 760f, 920f, bold = false)
            )
        ).apply { selectedId = layers[2].id }
        "thumbnail" -> Document(
            name = "Thumbnail Template", width = 1280, height = 720,
            layers = mutableListOf(
                bg(1280, 720, Color.rgb(29, 78, 137), Color.rgb(16, 24, 43)),
                shape("Accent Bar", ShapeKind.RECT, Color.rgb(228, 87, 46), 60f, 470f, 520f, 14f),
                text("Headline", "ခေါင်းစဉ်ကြီး", 120f, Color.WHITE, 60f, 300f),
                text("Sub", "အပိုင်း (၁)", 56f, Color.rgb(244, 234, 210), 64f, 510f, bold = false)
            )
        ).apply { selectedId = layers[2].id }
        "facebook" -> Document(
            name = "Facebook Post Template", width = 1080, height = 1080,
            layers = mutableListOf(
                bg(1080, 1080, Color.rgb(46, 125, 91), Color.rgb(18, 49, 38)),
                shape("Card", ShapeKind.ROUND_RECT, Color.WHITE, 90f, 300f, 900f, 480f),
                text("Headline", "ကြော်ငြာခေါင်းစဉ်", 84f, Color.rgb(24, 24, 24), 170f, 420f),
                text("Body", "အသေးစိတ် ဒီမှာ ရေးပါ", 48f, Color.rgb(70, 70, 70), 175f, 560f, bold = false)
            )
        ).apply { selectedId = layers[2].id }
        "shop" -> Document(
            name = "Shop Promo Template", width = 1080, height = 1080,
            layers = mutableListOf(
                bg(1080, 1080, Color.rgb(244, 234, 210), Color.rgb(217, 164, 65)),
                shape("Price Badge", ShapeKind.ELLIPSE, Color.rgb(193, 39, 45), 720f, 90f, 280f, 280f),
                text("Price", "50% OFF", 72f, Color.WHITE, 755f, 190f),
                text("Shop Name", "ဆိုင်အမည်", 100f, Color.rgb(24, 24, 24), 90f, 700f),
                text("Offer", "ယနေ့သာ အထူးလျှော့ဈေး", 52f, Color.rgb(90, 60, 20), 94f, 840f, bold = false)
            )
        ).apply { selectedId = layers[3].id }
        else -> Document( // idphoto
            name = "ID Photo Template", width = 1050, height = 1350,
            layers = mutableListOf(
                bg(1050, 1350, Color.rgb(70, 130, 200), Color.rgb(40, 90, 160)),
                shape("Frame", ShapeKind.RECT, Color.WHITE, 40f, 40f, 970f, 1270f),
                bg(910, 1190, Color.rgb(90, 150, 220), Color.rgb(60, 110, 180)).apply {
                    name = "Photo Area"; locked = false; offsetX = 70f; offsetY = 70f
                },
                text("Note", "ဓာတ်ပုံ ဒီမှာ ထည့်ပါ", 52f, Color.WHITE, 300f, 620f, bold = false)
            )
        ).apply { selectedId = layers[2].id }
    }
}
