package com.yan.shwephoto

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Working documents are capped so a 12MP+ photo cannot OOM the editor. */
const val MAX_DOC_DIMENSION = 2048

enum class LayerType { IMAGE, PAINT, TEXT, SHAPE, ADJUSTMENT, GROUP }

enum class ShapeKind(val label: String) {
    RECT("Rectangle"), ROUND_RECT("Rounded Rect"), ELLIPSE("Ellipse"),
    LINE("Line"), STAR("Star")
}

/** Layer effects (fx). Sizes in document px. */
data class LayerEffects(
    var shadow: Boolean = false, var shadowSize: Float = 18f,
    var shadowOpacity: Int = 60, var shadowColor: Int = Color.BLACK,
    var stroke: Boolean = false, var strokeSize: Float = 6f,
    var strokeColor: Int = Color.WHITE,
    var glow: Boolean = false, var glowSize: Float = 24f,
    var glowOpacity: Int = 70, var glowColor: Int = Color.rgb(49, 168, 255)
) {
    fun anyOn() = shadow || stroke || glow
    fun copyAll() = copy()
    fun toJson() = JSONObject().apply {
        put("shadow", shadow); put("shadowSize", shadowSize.toDouble())
        put("shadowOpacity", shadowOpacity); put("shadowColor", shadowColor)
        put("stroke", stroke); put("strokeSize", strokeSize.toDouble())
        put("strokeColor", strokeColor)
        put("glow", glow); put("glowSize", glowSize.toDouble())
        put("glowOpacity", glowOpacity); put("glowColor", glowColor)
    }
    companion object {
        fun fromJson(o: JSONObject?) = if (o == null) LayerEffects() else LayerEffects(
            o.optBoolean("shadow"), o.optDouble("shadowSize", 18.0).toFloat(),
            o.optInt("shadowOpacity", 60), o.optInt("shadowColor", Color.BLACK),
            o.optBoolean("stroke"), o.optDouble("strokeSize", 6.0).toFloat(),
            o.optInt("strokeColor", Color.WHITE),
            o.optBoolean("glow"), o.optDouble("glowSize", 24.0).toFloat(),
            o.optInt("glowOpacity", 70), o.optInt("glowColor", Color.rgb(49, 168, 255))
        )
    }
}

/** A named saved selection (Paths panel). Mask is a grayscale bitmap, doc-sized. */
class SavedPath(var name: String, var mask: Bitmap?) {
    fun deepCopy() = SavedPath(name, mask?.copy(Bitmap.Config.ARGB_8888, true))
}

enum class Blend(val label: String, val mode: PorterDuff.Mode?) {
    NORMAL("Normal", null),
    MULTIPLY("Multiply", PorterDuff.Mode.MULTIPLY),
    SCREEN("Screen", PorterDuff.Mode.SCREEN),
    OVERLAY("Overlay", PorterDuff.Mode.OVERLAY),
    // PorterDuff has no soft-light; OVERLAY is the pre-API-29 fallback,
    // composite() uses the real BlendMode.SOFT_LIGHT on API 29+.
    SOFT_LIGHT("Soft Light", PorterDuff.Mode.OVERLAY),
    DARKEN("Darken", PorterDuff.Mode.DARKEN),
    LIGHTEN("Lighten", PorterDuff.Mode.LIGHTEN)
}

/** Non-destructive per-layer adjustment parameters, -100..100 unless noted. */
data class Adjustments(
    var exposure: Float = 0f,     // -100..100
    var contrast: Float = 0f,
    var saturation: Float = 0f,
    var temperature: Float = 0f,  // warm + / cool -
    var highlights: Float = 0f,
    var shadows: Float = 0f
) {
    fun copyAll() = copy()

    fun isIdentity() = exposure == 0f && contrast == 0f && saturation == 0f &&
        temperature == 0f && highlights == 0f && shadows == 0f

    fun toColorMatrix(): ColorMatrix {
        // Brightness from exposure + shadows/highlights approximation.
        val bright = exposure * 1.2f + shadows * 0.45f + highlights * 0.35f
        val c = 1f + contrast / 100f * 0.9f + highlights / 100f * 0.12f - shadows / 100f * 0.08f
        val t = (1f - c) * 127.5f + bright
        val warm = temperature * 0.55f
        val m = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t + warm,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t - warm,
                0f, 0f, 0f, 1f, 0f
            )
        )
        val sat = ColorMatrix()
        sat.setSaturation((1f + saturation / 100f).coerceIn(0f, 3f))
        m.postConcat(sat)
        return m
    }

    fun toJson() = JSONObject().apply {
        put("exposure", exposure.toDouble()); put("contrast", contrast.toDouble())
        put("saturation", saturation.toDouble()); put("temperature", temperature.toDouble())
        put("highlights", highlights.toDouble()); put("shadows", shadows.toDouble())
    }

    companion object {
        fun fromJson(o: JSONObject?) = if (o == null) Adjustments() else Adjustments(
            o.optDouble("exposure", 0.0).toFloat(), o.optDouble("contrast", 0.0).toFloat(),
            o.optDouble("saturation", 0.0).toFloat(), o.optDouble("temperature", 0.0).toFloat(),
            o.optDouble("highlights", 0.0).toFloat(), o.optDouble("shadows", 0.0).toFloat()
        )
    }
}

class Layer(
    var id: String = UUID.randomUUID().toString(),
    var name: String,
    var type: LayerType,
    var bitmap: Bitmap? = null,
    var offsetX: Float = 0f,
    var offsetY: Float = 0f,
    var visible: Boolean = true,
    var locked: Boolean = false,
    var opacity: Int = 100,   // 0..100
    var fill: Int = 100,      // 0..100
    var blend: Blend = Blend.NORMAL,
    var adj: Adjustments = Adjustments(),
    // Text layers
    var text: String = "",
    var textSize: Float = 96f,
    var textColor: Int = Color.WHITE,
    var bold: Boolean = false,
    var serif: Boolean = true,
    var textAlign: Int = 0,        // 0=left, 1=centre, 2=right
    var lineSpacing: Float = 1.25f,
    // Phase 2: mask / transform / effects / shape / group / link
    var mask: Bitmap? = null,
    var maskEnabled: Boolean = true,
    var rotation: Float = 0f,
    var scaleX: Float = 1f,
    var scaleY: Float = 1f,
    var effects: LayerEffects = LayerEffects(),
    var shapeKind: ShapeKind = ShapeKind.RECT,
    var shapeColor: Int = Color.rgb(49, 168, 255),
    var shapeW: Float = 300f,
    var shapeH: Float = 200f,
    var groupId: String? = null,
    var groupExpanded: Boolean = true,
    var linked: Boolean = false
) {
    fun deepCopy(): Layer = Layer(
        id, name, type,
        bitmap?.copy(Bitmap.Config.ARGB_8888, true),
        offsetX, offsetY, visible, locked, opacity, fill, blend, adj.copyAll(),
        text, textSize, textColor, bold, serif, textAlign, lineSpacing,
        mask?.copy(Bitmap.Config.ARGB_8888, true), maskEnabled,
        rotation, scaleX, scaleY, effects.copyAll(),
        shapeKind, shapeColor, shapeW, shapeH, groupId, groupExpanded, linked
    )

    fun typeLabel(): String = when (type) {
        LayerType.IMAGE -> "Image layer"
        LayerType.PAINT -> "Paint layer"
        LayerType.TEXT -> "Type layer"
        LayerType.SHAPE -> "Shape layer"
        LayerType.ADJUSTMENT -> "Adjustment layer"
        LayerType.GROUP -> "Group"
    }

    /** Bounds in document coordinates (normalised, scale-aware). */
    fun bounds(docW: Int, docH: Int): RectF {
        val base = when (type) {
            LayerType.TEXT -> {
                val p = textPaint()
                val lines = text.ifEmpty { "Text" }.split("\n")
                val w = lines.maxOfOrNull { p.measureText(it) } ?: 10f
                val h = textSize * lineSpacing.coerceIn(0.8f, 2.5f) * lines.size
                RectF(offsetX, offsetY, offsetX + max(w, 10f), offsetY + h)
            }
            LayerType.SHAPE -> RectF(offsetX, offsetY, offsetX + shapeW, offsetY + shapeH)
            LayerType.ADJUSTMENT, LayerType.GROUP ->
                RectF(0f, 0f, docW.toFloat(), docH.toFloat())
            else -> {
                val b = bitmap
                if (b == null) RectF(offsetX, offsetY, offsetX + docW, offsetY + docH)
                else RectF(offsetX, offsetY, offsetX + b.width, offsetY + b.height)
            }
        }
        if (type == LayerType.ADJUSTMENT || type == LayerType.GROUP) return base
        if (scaleX == 1f && scaleY == 1f) return base
        val cx = base.centerX(); val cy = base.centerY()
        val w = base.width() * scaleX; val h = base.height() * scaleY
        return RectF(
            min(cx - w / 2f, cx + w / 2f), min(cy - h / 2f, cy + h / 2f),
            max(cx - w / 2f, cx + w / 2f), max(cy - h / 2f, cy + h / 2f)
        )
    }

    fun textPaint(): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = this@Layer.textSize
        typeface = when {
            serif && bold -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
            serif -> Typeface.SERIF
            bold -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            else -> Typeface.SANS_SERIF
        }
    }
}

class Document(
    var id: String = UUID.randomUUID().toString(),
    var name: String,
    var width: Int,
    var height: Int,
    /** Bottom layer first, top layer last (Photoshop panel shows reversed). */
    val layers: MutableList<Layer> = mutableListOf(),
    var selectedId: String? = null,
    val paths: MutableList<SavedPath> = mutableListOf()
) {
    /** Exact selection only: null means nothing is selected (deselected).
     *  The old fallback to the last layer made unselect impossible and made
     *  tools silently act on a layer that did not look selected. */
    fun selected(): Layer? = layers.firstOrNull { it.id == selectedId }

    /** Drop a stale selectedId (deleted layer / old project) to deselected. */
    fun validateSelection() {
        if (selectedId != null && layers.none { it.id == selectedId }) selectedId = null
    }

    fun deepCopy(): Document = Document(
        id, name, width, height,
        layers.map { it.deepCopy() }.toMutableList(), selectedId,
        paths.map { it.deepCopy() }.toMutableList()
    )

    fun groupOf(layer: Layer): Layer? =
        layer.groupId?.let { gid -> layers.firstOrNull { it.id == gid && it.type == LayerType.GROUP } }

    fun childrenOf(group: Layer): List<Layer> =
        if (group.type == LayerType.GROUP) layers.filter { it.groupId == group.id }
        else emptyList()

    /** Index span a layer occupies for reordering. A group block is its
     *  children (below it in list order) plus the group row itself, so the
     *  whole block always travels together and children can never be
     *  stranded away from their group header. */
    fun blockRange(layer: Layer): IntRange {
        val idx = layers.indexOf(layer)
        if (idx < 0) return IntRange.EMPTY
        if (layer.type != LayerType.GROUP) return idx..idx
        val childIdx = childrenOf(layer).map { layers.indexOf(it) }.filter { it >= 0 }
        return (childIdx.minOrNull() ?: idx)..idx
    }

    /** Bounds that are correct for groups too (union of children), unlike
     *  [Layer.bounds] which has no document reference. */
    fun boundsOf(layer: Layer): RectF {
        if (layer.type != LayerType.GROUP) return layer.bounds(width, height)
        val kids = childrenOf(layer)
        if (kids.isEmpty()) return RectF(0f, 0f, width.toFloat(), height.toFloat())
        val out = RectF(kids.first().bounds(width, height))
        kids.drop(1).forEach { out.union(it.bounds(width, height)) }
        return out
    }

    /** Insert a new layer directly above the selected one (Photoshop
     *  convention), inheriting its group; top of stack if none selected. */
    fun insertAboveSelected(layer: Layer) {
        val sel = selected()
        if (sel == null) { layers.add(layer); return }
        if (sel.type != LayerType.GROUP) layer.groupId = sel.groupId
        val at = (blockRange(sel).last + 1).coerceIn(0, layers.size)
        layers.add(at, layer)
    }

    /** Move a layer (and its linked partners / group children) by a delta.
     *  Locked partners stay put. Caller checks the layer itself is unlocked. */
    fun moveLayerBy(layer: Layer, dx: Float, dy: Float) {
        layer.offsetX += dx; layer.offsetY += dy
        layers.forEach { other ->
            if (other.id != layer.id && !other.locked &&
                ((layer.linked && other.linked) ||
                    (layer.type == LayerType.GROUP && other.groupId == layer.id))
            ) {
                other.offsetX += dx; other.offsetY += dy
            }
        }
    }

    /** After a reorder, make [layer]'s group membership match where it now
     *  sits: inside a group's block span = member, outside = not. The group
     *  header itself never becomes a child. */
    fun normalizeGroupMembership(layer: Layer) {
        if (layer.type == LayerType.GROUP) { layer.groupId = null; return }
        val idx = layers.indexOf(layer)
        if (idx < 0) return
        val host = layers.firstOrNull { g ->
            g.type == LayerType.GROUP && g.id != layer.id && run {
                val others = childrenOf(g).filter { it.id != layer.id }
                if (others.isEmpty()) false else {
                    val lo = others.minOf { layers.indexOf(it) }
                    val hi = layers.indexOf(g)
                    idx in lo..hi
                }
            }
        }
        layer.groupId = host?.id
    }

    /** Swap [dragged] with its panel neighbour [neighbour] (block-aware):
     *  dragging a group swaps the whole block; dragging past a group header
     *  swaps past the whole block; dragging a child past a sibling swaps
     *  singly and membership is re-derived from the new position, so a
     *  child dragged out of its group leaves it and a layer dragged in
     *  among children joins it. Returns false if nothing moved. */
    fun swapWithNeighbour(dragged: Layer, neighbour: Layer): Boolean {
        if (dragged.id == neighbour.id) return false
        val dRange = blockRange(dragged)
        val nRange = blockRange(neighbour)
        if (dRange.isEmpty() || nRange.isEmpty()) return false
        if (dRange.first <= nRange.last && nRange.first <= dRange.last) {
            // Overlapping spans: only possible for a child vs its own group
            // header — that is the child leaving the group upward, or a
            // layer above dropping in. Handle as a single-layer move to just
            // past the header.
            if (neighbour.type == LayerType.GROUP && dragged.groupId == neighbour.id) {
                layers.remove(dragged)
                layers.add(layers.indexOf(neighbour) + 1, dragged)
                dragged.groupId = null
                return true
            }
            return false
        }
        val dBlock = layers.subList(dRange.first, dRange.last + 1).toList()
        val nBlock = layers.subList(nRange.first, nRange.last + 1).toList()
        val lo = min(dRange.first, nRange.first)
        val hi = max(dRange.last, nRange.last)
        // Anything between the two blocks (shouldn't happen for panel
        // neighbours, but keep it intact if it does).
        val between = if (hi - lo + 1 > dBlock.size + nBlock.size)
            layers.subList(lo, hi + 1).filter { it !in dBlock && it !in nBlock }
        else emptyList()
        // The two blocks trade places; anything between them stays put.
        val rebuilt = if (dRange.first < nRange.first)
            nBlock + between + dBlock else dBlock + between + nBlock
        layers.subList(lo, hi + 1).clear()
        layers.addAll(lo, rebuilt)
        normalizeGroupMembership(dragged)
        return true
    }

    /** Flatten visible layers honouring order, opacity, fill, blend, adjustments,
     *  masks, effects, transforms, groups and adjustment layers.
     *  [scale] < 1 renders a display-resolution preview (much cheaper while
     *  editing); scale = 1 is the full-resolution export composite. */
    fun composite(scale: Float = 1f): Bitmap {
        val s = scale.coerceIn(0.05f, 1f)
        val outW = max(1, (width * s).roundToInt())
        val outH = max(1, (height * s).roundToInt())
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.scale(s, s)
        for (layer in layers) {
            if (!layer.visible) continue
            if (layer.type == LayerType.GROUP) continue
            val group = groupOf(layer)
            if (group != null && !group.visible) continue
            val groupAlpha = (group?.opacity?.coerceIn(0, 100) ?: 100) / 100f
            val alpha = (layer.opacity.coerceIn(0, 100) * layer.fill.coerceIn(0, 100) / 100f *
                groupAlpha * 255f / 100f).roundToInt().coerceIn(0, 255)
            if (alpha == 0) continue

            if (layer.type == LayerType.ADJUSTMENT) {
                if (layer.adj.isIdentity()) continue
                // Re-draw everything below through this layer's colour matrix.
                val below = out.copy(Bitmap.Config.ARGB_8888, false)
                val p = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                    this.alpha = alpha
                    colorFilter = ColorMatrixColorFilter(layer.adj.toColorMatrix())
                }
                // [below] is already preview-sized: draw it unscaled.
                canvas.save()
                canvas.scale(1f / s, 1f / s)
                if (layer.maskEnabled && layer.mask != null) {
                    val masked = below.copy(Bitmap.Config.ARGB_8888, true)
                    val mc = Canvas(masked)
                    mc.scale(s, s)
                    val mp = Paint().apply {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                    }
                    mc.drawBitmap(layer.mask!!, layer.offsetX, layer.offsetY, mp)
                    canvas.drawBitmap(masked, 0f, 0f, p)
                    masked.recycle()
                } else {
                    canvas.drawBitmap(below, 0f, 0f, p)
                }
                canvas.restore()
                below.recycle()
                continue
            }

            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                this.alpha = alpha
                if (!layer.adj.isIdentity()) {
                    colorFilter = ColorMatrixColorFilter(layer.adj.toColorMatrix())
                }
                if (layer.blend == Blend.SOFT_LIGHT && Build.VERSION.SDK_INT >= 29) {
                    blendMode = BlendMode.SOFT_LIGHT
                } else {
                    layer.blend.mode?.let { xfermode = PorterDuffXfermode(it) }
                }
            }
            val needsTemp = (layer.maskEnabled && layer.mask != null) || layer.effects.anyOn() ||
                layer.rotation != 0f || layer.scaleX != 1f || layer.scaleY != 1f
            if (!needsTemp) {
                drawLayerContent(canvas, layer, paint, alpha)
            } else {
                val temp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                val tc = Canvas(temp)
                tc.scale(s, s)
                val b = layer.bounds(width, height)
                tc.save()
                tc.translate(b.centerX(), b.centerY())
                tc.rotate(layer.rotation)
                tc.scale(layer.scaleX, layer.scaleY)
                tc.translate(-b.centerX(), -b.centerY())
                drawLayerContent(tc, layer, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG), 255)
                tc.restore()
                if (layer.maskEnabled) layer.mask?.let { m ->
                    val mp = Paint().apply {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                    }
                    tc.drawBitmap(m, layer.offsetX, layer.offsetY, mp)
                }
                // [temp] is preview-sized: effects + final draw happen unscaled,
                // with effect sizes scaled to preview pixels.
                canvas.save()
                canvas.scale(1f / s, 1f / s)
                drawEffects(canvas, temp, layer, s)
                canvas.drawBitmap(temp, 0f, 0f, paint)
                canvas.restore()
                temp.recycle()
            }
        }
        return out
    }

    /** Display-resolution preview composite (longest side <= [maxDim]). */
    fun compositePreview(maxDim: Int = 1024): Bitmap {
        val longest = max(width, height)
        return if (longest <= maxDim) composite(1f)
        else composite(maxDim.toFloat() / longest)
    }

    private fun drawLayerContent(canvas: Canvas, layer: Layer, paint: Paint, alpha: Int) {
        when (layer.type) {
            LayerType.TEXT -> {
                val tp = layer.textPaint().apply {
                    this.alpha = alpha
                    colorFilter = paint.colorFilter
                    xfermode = paint.xfermode
                    if (Build.VERSION.SDK_INT >= 29) blendMode = paint.blendMode
                }
                val lines = layer.text.split("\n")
                val maxW = lines.maxOfOrNull { tp.measureText(it) } ?: 0f
                var y = layer.offsetY + layer.textSize
                for (line in lines) {
                    val lineW = tp.measureText(line)
                    val x = layer.offsetX + when (layer.textAlign) {
                        1 -> (maxW - lineW) / 2f
                        2 -> maxW - lineW
                        else -> 0f
                    }
                    canvas.drawText(line, x, y, tp)
                    y += layer.textSize * layer.lineSpacing.coerceIn(0.8f, 2.5f)
                }
            }
            LayerType.SHAPE -> drawShape(canvas, layer, paint)
            else -> layer.bitmap?.let { canvas.drawBitmap(it, layer.offsetX, layer.offsetY, paint) }
        }
    }

    private fun drawEffects(canvas: Canvas, content: Bitmap, layer: Layer, fxScale: Float = 1f) {
        val fx = layer.effects
        fun silhouette(color: Int, a: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            alpha = a
            colorFilter = android.graphics.PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
        }
        if (fx.glow) {
            val p = silhouette(fx.glowColor, (fx.glowOpacity * 2.55f).roundToInt().coerceIn(0, 255))
            p.maskFilter = android.graphics.BlurMaskFilter(
                max(1f, fx.glowSize * fxScale), android.graphics.BlurMaskFilter.Blur.NORMAL
            )
            canvas.drawBitmap(content, 0f, 0f, p)
        }
        if (fx.shadow) {
            val p = silhouette(fx.shadowColor, (fx.shadowOpacity * 2.55f).roundToInt().coerceIn(0, 255))
            p.maskFilter = android.graphics.BlurMaskFilter(
                max(1f, fx.shadowSize * 0.6f * fxScale), android.graphics.BlurMaskFilter.Blur.NORMAL
            )
            val off = fx.shadowSize * 0.55f * fxScale
            canvas.drawBitmap(content, off, off, p)
        }
        if (fx.stroke) {
            val p = silhouette(fx.strokeColor, 255)
            val r = max(1f, fx.strokeSize * fxScale)
            var a = 0.0
            while (a < Math.PI * 2) {
                canvas.drawBitmap(
                    content,
                    (Math.cos(a) * r).toFloat(), (Math.sin(a) * r).toFloat(), p
                )
                a += Math.PI / 8
            }
        }
    }

}

/** Draw a shape layer's vector shape into a canvas. */
fun drawShape(canvas: Canvas, layer: Layer, basePaint: Paint) {
    val p = Paint(basePaint).apply {
        color = layer.shapeColor
        alpha = basePaint.alpha
        style = Paint.Style.FILL
        colorFilter = basePaint.colorFilter
    }
    val x = layer.offsetX; val y = layer.offsetY
    val w = max(2f, layer.shapeW); val h = max(2f, layer.shapeH)
    when (layer.shapeKind) {
        ShapeKind.RECT -> canvas.drawRect(x, y, x + w, y + h, p)
        ShapeKind.ROUND_RECT -> canvas.drawRoundRect(
            RectF(x, y, x + w, y + h), min(w, h) * 0.18f, min(w, h) * 0.18f, p
        )
        ShapeKind.ELLIPSE -> canvas.drawOval(RectF(x, y, x + w, y + h), p)
        ShapeKind.LINE -> {
            p.style = Paint.Style.STROKE
            p.strokeWidth = max(2f, min(w, h) * 0.06f)
            p.strokeCap = Paint.Cap.ROUND
            canvas.drawLine(x, y + h, x + w, y, p)
        }
        ShapeKind.STAR -> {
            val path = android.graphics.Path()
            val cx = x + w / 2f; val cy = y + h / 2f
            val outer = min(w, h) / 2f; val inner = outer * 0.45f
            for (i in 0 until 10) {
                val r = if (i % 2 == 0) outer else inner
                val ang = -Math.PI / 2 + i * Math.PI / 5
                val px = cx + (Math.cos(ang) * r).toFloat()
                val py = cy + (Math.sin(ang) * r).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            canvas.drawPath(path, p)
        }
    }
}

/** Bounded undo/redo over whole-document snapshots, with step labels.
 *  v0.6.0: one shared byte budget across undo+redo (redo was uncapped),
 *  per-entry byte counts cached so trimming never rescans the stacks. */
class History(private val limit: Int = 25) {
    private class Entry(val label: String, val doc: Document, val bytes: Long)
    private val undoStack = ArrayDeque<Entry>()
    private val redoStack = ArrayDeque<Entry>()
    val canUndo get() = undoStack.isNotEmpty()
    val canRedo get() = redoStack.isNotEmpty()
    val undoLabels: List<String> get() = undoStack.map { it.label }
    val redoLabels: List<String> get() = redoStack.map { it.label }

    private fun trim() {
        val byteCap = 96L * 1024 * 1024
        fun total() = undoStack.sumOf { it.bytes } + redoStack.sumOf { it.bytes }
        while (undoStack.size + redoStack.size > 1 &&
            (undoStack.size > limit || redoStack.size > limit || total() > byteCap)
        ) {
            // Evict the oldest entry from whichever stack is larger.
            if (undoStack.size >= redoStack.size && undoStack.size > 1) {
                undoStack.removeFirst()
            } else if (redoStack.isNotEmpty()) {
                redoStack.removeFirst()
            } else break
        }
    }

    /** Call BEFORE mutating the document. */
    fun push(doc: Document, label: String = "Edit") {
        val copy = doc.deepCopy()
        undoStack.addLast(Entry(label, copy, docMemoryBytes(copy)))
        redoStack.clear()
        trim()
    }

    fun undo(current: Document): Document? {
        if (undoStack.isEmpty()) return null
        val entry = undoStack.removeLast()
        val copy = current.deepCopy()
        redoStack.addLast(Entry(entry.label, copy, docMemoryBytes(copy)))
        trim()
        return entry.doc
    }

    fun redo(current: Document): Document? {
        if (redoStack.isEmpty()) return null
        val entry = redoStack.removeLast()
        val copy = current.deepCopy()
        undoStack.addLast(Entry(entry.label, copy, docMemoryBytes(copy)))
        trim()
        return entry.doc
    }

    /** Jump back [steps] undo entries at once (History panel). */
    fun jumpBack(current: Document, steps: Int): Document? {
        var doc = current
        repeat(steps.coerceAtLeast(1)) {
            doc = undo(doc) ?: return if (it == 0) null else doc
        }
        return doc
    }

    fun jumpForward(current: Document, steps: Int): Document? {
        var doc = current
        repeat(steps.coerceAtLeast(1)) {
            doc = redo(doc) ?: return if (it == 0) null else doc
        }
        return doc
    }

    fun clear() { undoStack.clear(); redoStack.clear() }

    /** Drop the newest undo entry (Transform Cancel restores values itself). */
    fun discardLastUndo() {
        if (undoStack.isNotEmpty()) undoStack.removeLast()
    }
}

/** Decode an image from a Uri with downsampling + EXIF rotation. Never throws OOM on huge photos. */
fun decodeImage(context: Context, uri: Uri, maxDim: Int = MAX_DOC_DIMENSION): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        var bmp = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null
        // EXIF rotation
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val exif = ExifInterface(input)
                val orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                )
                val degrees = when (orientation) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
                if (degrees != 0f) {
                    val matrix = android.graphics.Matrix().apply { postRotate(degrees) }
                    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
                    if (rotated !== bmp) bmp.recycle()
                    bmp = rotated
                }
            }
        } catch (_: Exception) { /* rotation is best-effort */ }
        // Final hard cap
        val longest = max(bmp.width, bmp.height)
        if (longest > maxDim) {
            val scale = maxDim.toFloat() / longest
            val scaled = Bitmap.createScaledBitmap(
                bmp, max(1, (bmp.width * scale).roundToInt()),
                max(1, (bmp.height * scale).roundToInt()), true
            )
            if (scaled !== bmp) bmp.recycle()
            bmp = scaled
        }
        if (bmp.config != Bitmap.Config.ARGB_8888 || !bmp.isMutable) {
            val copy = bmp.copy(Bitmap.Config.ARGB_8888, true)
            if (copy !== bmp) bmp.recycle()
            bmp = copy
        }
        bmp
    } catch (_: Exception) {
        null
    } catch (_: OutOfMemoryError) {
        null
    }
}

fun blankPaintLayer(name: String, w: Int, h: Int): Layer = Layer(
    name = name, type = LayerType.PAINT,
    bitmap = Bitmap.createBitmap(max(1, w), max(1, h), Bitmap.Config.ARGB_8888)
)

fun newBlankDocument(name: String, w: Int, h: Int): Document {
    val cw = w.coerceIn(16, MAX_DOC_DIMENSION)
    val ch = h.coerceIn(16, MAX_DOC_DIMENSION)
    val bg = Layer(
        name = "Background", type = LayerType.PAINT, locked = true,
        bitmap = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawColor(Color.WHITE)
        }
    )
    return Document(name = name, width = cw, height = ch, layers = mutableListOf(bg), selectedId = bg.id)
}

fun documentFromPhoto(name: String, bmp: Bitmap): Document {
    val layer = Layer(name = "Background", type = LayerType.IMAGE, bitmap = bmp, locked = true)
    return Document(
        name = name, width = bmp.width, height = bmp.height,
        layers = mutableListOf(layer), selectedId = layer.id
    )
}

/** Sampled RGB histogram (3 x 64 bins) from a bitmap. */
fun histogram(bmp: Bitmap): Array<IntArray> {
    val bins = Array(3) { IntArray(128) }
    val stepX = max(1, bmp.width / 128)
    val stepY = max(1, bmp.height / 128)
    var y = 0
    while (y < bmp.height) {
        var x = 0
        while (x < bmp.width) {
            val p = bmp.getPixel(x, y)
            if (Color.alpha(p) > 8) {
                bins[0][Color.red(p) / 2]++
                bins[1][Color.green(p) / 2]++
                bins[2][Color.blue(p) / 2]++
            }
            x += stepX
        }
        y += stepY
    }
    return bins
}

/** Apply a 256-entry tone LUT destructively to a bitmap (Curves apply). */
fun applyLut(bmp: Bitmap, lut: IntArray) {
    val w = bmp.width; val h = bmp.height
    val pixels = IntArray(w * h)
    bmp.getPixels(pixels, 0, w, 0, 0, w, h)
    for (i in pixels.indices) {
        val p = pixels[i]
        pixels[i] = Color.argb(
            Color.alpha(p), lut[Color.red(p)], lut[Color.green(p)], lut[Color.blue(p)]
        )
    }
    bmp.setPixels(pixels, 0, w, 0, 0, w, h)
}

/** Build a LUT from two control points (shadows point, highlights point), 0..1 space. */
fun curveLut(x1: Float, y1: Float, x2: Float, y2: Float): IntArray {
    val pts = listOf(0f to 0f, x1.coerceIn(0.02f, 0.48f) to y1.coerceIn(0f, 1f),
        x2.coerceIn(0.52f, 0.98f) to y2.coerceIn(0f, 1f), 1f to 1f)
    return IntArray(256) { i ->
        val x = i / 255f
        var out = x
        for (s in 0 until pts.size - 1) {
            val (ax, ay) = pts[s]; val (bx, by) = pts[s + 1]
            if (x in ax..bx) {
                val t = if (bx - ax < 0.0001f) 0f else (x - ax) / (bx - ax)
                // Smoothstep easing between control points
                val e = t * t * (3 - 2 * t)
                out = ay + (by - ay) * e
                break
            }
        }
        (out.coerceIn(0f, 1f) * 255).roundToInt()
    }
}

// ---------------------------------------------------------------------------
// Project save / load (app-private storage: JSON + layer PNGs)
// ---------------------------------------------------------------------------

data class ProjectMeta(val id: String, val name: String, val width: Int, val height: Int, val modified: Long, val thumbPath: String? = null)

fun projectsDir(context: Context): File = File(context.filesDir, "projects").apply { mkdirs() }

private fun writePngAtomic(bmp: Bitmap, target: File): Boolean {
    val tmp = File(target.parentFile, target.name + ".tmp")
    val ok = FileOutputStream(tmp).use {
        bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
    }
    if (!ok) { tmp.delete(); return false }
    if (!tmp.renameTo(target)) {
        tmp.copyTo(target, overwrite = true); tmp.delete()
    }
    return true
}

private val saveLock = Any()

/** Serialized + atomic-ish save: concurrent autosaves never interleave,
 *  each PNG is written to a temp file and renamed, compress failures are
 *  reported, stale layer files from shrunk documents are removed. */
fun saveProject(context: Context, doc: Document): Boolean =
    synchronized(saveLock) { saveProjectLocked(context, doc) }

private fun saveProjectLocked(context: Context, doc: Document): Boolean {
    return try {
        val dir = File(projectsDir(context), doc.id).apply { mkdirs() }
        val layersJson = JSONArray()
        doc.layers.forEachIndexed { index, layer ->
            val o = JSONObject().apply {
                put("id", layer.id); put("name", layer.name); put("type", layer.type.name)
                put("offsetX", layer.offsetX.toDouble()); put("offsetY", layer.offsetY.toDouble())
                put("visible", layer.visible); put("locked", layer.locked)
                put("opacity", layer.opacity); put("fill", layer.fill)
                put("blend", layer.blend.name); put("adj", layer.adj.toJson())
                put("text", layer.text); put("textSize", layer.textSize.toDouble())
                put("textColor", layer.textColor); put("bold", layer.bold); put("serif", layer.serif)
                put("textAlign", layer.textAlign); put("lineSpacing", layer.lineSpacing.toDouble())
                put("maskEnabled", layer.maskEnabled)
                put("rotation", layer.rotation.toDouble())
                put("scaleX", layer.scaleX.toDouble()); put("scaleY", layer.scaleY.toDouble())
                put("effects", layer.effects.toJson())
                put("shapeKind", layer.shapeKind.name); put("shapeColor", layer.shapeColor)
                put("shapeW", layer.shapeW.toDouble()); put("shapeH", layer.shapeH.toDouble())
                put("groupId", layer.groupId ?: ""); put("groupExpanded", layer.groupExpanded)
                put("linked", layer.linked)
            }
            layer.mask?.let { m ->
                val f = File(dir, "mask_$index.png")
                if (!writePngAtomic(m, f)) return false
                o.put("maskFile", f.name)
            }
            layer.bitmap?.let { bmp ->
                val f = File(dir, "layer_$index.png")
                if (!writePngAtomic(bmp, f)) return false
                o.put("file", f.name)
            }
            layersJson.put(o)
        }
        val root = JSONObject().apply {
            put("version", 1)
            put("id", doc.id); put("name", doc.name)
            put("width", doc.width); put("height", doc.height)
            put("selectedId", doc.selectedId ?: "")
            put("modified", System.currentTimeMillis())
            put("layers", layersJson)
            val pathsJson = JSONArray()
            doc.paths.forEachIndexed { i, path ->
                val po = JSONObject().apply { put("name", path.name) }
                path.mask?.let { m ->
                    val f = File(dir, "path_$i.png")
                    if (!writePngAtomic(m, f)) return false
                    po.put("file", f.name)
                }
                pathsJson.put(po)
            }
            put("paths", pathsJson)
        }
        // Recent-files thumbnail (small preview composite, written on IO thread).
        try {
            val thumb = doc.compositePreview(240)
            FileOutputStream(File(dir, "thumb.png")).use {
                thumb.compress(Bitmap.CompressFormat.PNG, 90, it)
            }
            thumb.recycle()
        } catch (_: Exception) { /* thumbnail is optional */ }
        val tmp = File(dir, "project.json.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(File(dir, "project.json"))) {
            File(dir, "project.json").writeText(root.toString())
            tmp.delete()
        }
        // Remove stale layer/mask/path files beyond current counts.
        dir.listFiles()?.forEach { f ->
            val m = Regex("""(layer|mask|path)_(\d+)\.png""").matchEntire(f.name)
            if (m != null) {
                val idx = m.groupValues[2].toInt()
                val limit = if (m.groupValues[1] == "path") doc.paths.size
                    else doc.layers.size
                if (idx >= limit) f.delete()
            }
        }
        true
    } catch (_: Exception) {
        false
    }
}

fun listProjects(context: Context): List<ProjectMeta> {
    val dir = projectsDir(context)
    val result = mutableListOf<ProjectMeta>()
    dir.listFiles()?.forEach { sub ->
        try {
            val f = File(sub, "project.json")
            if (f.exists()) {
                val o = JSONObject(f.readText())
                result.add(
                    ProjectMeta(
                        o.optString("id", sub.name), o.optString("name", "Untitled"),
                        o.optInt("width"), o.optInt("height"), o.optLong("modified", f.lastModified()),
                        File(sub, "thumb.png").takeIf { it.exists() }?.absolutePath
                    )
                )
            }
        } catch (_: Exception) { /* skip corrupt project */ }
    }
    return result.sortedByDescending { it.modified }
}

fun loadProject(context: Context, id: String): Document? {
    return try {
        val dir = File(projectsDir(context), id)
        val o = JSONObject(File(dir, "project.json").readText())
        val layers = mutableListOf<Layer>()
        val arr = o.optJSONArray("layers") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val lo = arr.getJSONObject(i)
            val fileName = lo.optString("file", "")
            val bmp = if (fileName.isNotEmpty()) {
                BitmapFactory.decodeFile(File(dir, fileName).absolutePath)
                    ?.let { if (it.isMutable && it.config == Bitmap.Config.ARGB_8888) it else it.copy(Bitmap.Config.ARGB_8888, true) }
            } else null
            layers.add(
                Layer(
                    id = lo.optString("id", UUID.randomUUID().toString()),
                    name = lo.optString("name", "Layer"),
                    type = try { LayerType.valueOf(lo.optString("type", "PAINT")) } catch (_: Exception) { LayerType.PAINT },
                    bitmap = bmp,
                    offsetX = lo.optDouble("offsetX", 0.0).toFloat(),
                    offsetY = lo.optDouble("offsetY", 0.0).toFloat(),
                    visible = lo.optBoolean("visible", true),
                    locked = lo.optBoolean("locked", false),
                    opacity = lo.optInt("opacity", 100).coerceIn(0, 100),
                    fill = lo.optInt("fill", 100).coerceIn(0, 100),
                    blend = try { Blend.valueOf(lo.optString("blend", "NORMAL")) } catch (_: Exception) { Blend.NORMAL },
                    adj = Adjustments.fromJson(lo.optJSONObject("adj")),
                    text = lo.optString("text", ""),
                    textSize = lo.optDouble("textSize", 96.0).toFloat().coerceIn(6f, 800f),
                    textColor = lo.optInt("textColor", Color.WHITE),
                    bold = lo.optBoolean("bold", false),
                    serif = lo.optBoolean("serif", true),
                    textAlign = lo.optInt("textAlign", 0).coerceIn(0, 2),
                    lineSpacing = lo.optDouble("lineSpacing", 1.25).toFloat().coerceIn(0.8f, 2.5f),
                    mask = lo.optString("maskFile", "").takeIf { it.isNotEmpty() }?.let { mf ->
                        BitmapFactory.decodeFile(File(dir, mf).absolutePath)
                            ?.let { if (it.isMutable && it.config == Bitmap.Config.ARGB_8888) it
                                    else it.copy(Bitmap.Config.ARGB_8888, true) }
                    },
                    maskEnabled = lo.optBoolean("maskEnabled", true),
                    rotation = lo.optDouble("rotation", 0.0).toFloat().coerceIn(-360f, 360f),
                    scaleX = lo.optDouble("scaleX", 1.0).toFloat().coerceIn(0.05f, 8f),
                    scaleY = lo.optDouble("scaleY", 1.0).toFloat().coerceIn(0.05f, 8f),
                    effects = LayerEffects.fromJson(lo.optJSONObject("effects")),
                    shapeKind = try { ShapeKind.valueOf(lo.optString("shapeKind", "RECT")) }
                                catch (_: Exception) { ShapeKind.RECT },
                    shapeColor = lo.optInt("shapeColor", Color.rgb(49, 168, 255)),
                    shapeW = lo.optDouble("shapeW", 300.0).toFloat().coerceIn(2f, 4096f),
                    shapeH = lo.optDouble("shapeH", 200.0).toFloat().coerceIn(2f, 4096f),
                    groupId = lo.optString("groupId", "").ifEmpty { null },
                    groupExpanded = lo.optBoolean("groupExpanded", true),
                    linked = lo.optBoolean("linked", false)
                )
            )
        }
        if (layers.isEmpty()) return null
        val paths = mutableListOf<SavedPath>()
        val parr = o.optJSONArray("paths")
        if (parr != null) for (i in 0 until parr.length()) {
            val po = parr.getJSONObject(i)
            val mf = po.optString("file", "")
            val m = if (mf.isNotEmpty()) BitmapFactory.decodeFile(File(dir, mf).absolutePath)
                ?.let { if (it.isMutable && it.config == Bitmap.Config.ARGB_8888) it
                        else it.copy(Bitmap.Config.ARGB_8888, true) } else null
            paths.add(SavedPath(po.optString("name", "Path ${i + 1}"), m))
        }
        Document(
            id = o.optString("id", id), name = o.optString("name", "Untitled"),
            width = o.optInt("width", 1080).coerceIn(16, MAX_DOC_DIMENSION),
            height = o.optInt("height", 1080).coerceIn(16, MAX_DOC_DIMENSION),
            layers = layers,
            selectedId = o.optString("selectedId", "")
                .takeIf { id -> layers.any { it.id == id } },
            paths = paths
        )
    } catch (_: Exception) {
        null
    }
}

fun deleteProject(context: Context, id: String) {
    try { File(projectsDir(context), id).deleteRecursively() } catch (_: Exception) { }
}

// ---------------------------------------------------------------------------
// Export
// ---------------------------------------------------------------------------

/** Save flattened image to Pictures/ShwePhotoPro via MediaStore. Returns display name or null. */
fun exportToGallery(context: Context, bmp: Bitmap, baseName: String, png: Boolean, quality: Int): String? {
    return try {
        val safe = baseName.ifBlank { "shwephoto" }.replace(Regex("[^A-Za-z0-9 _-]"), "").ifBlank { "shwephoto" }
        val fileName = "$safe-${System.currentTimeMillis() / 1000}.${if (png) "png" else "jpg"}"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, if (png) "image/png" else "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ShwePhotoPro")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return null
        context.contentResolver.openOutputStream(uri)?.use { out ->
            if (png) bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            else {
                // JPEG has no alpha: flatten onto white.
                val flat = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
                Canvas(flat).apply { drawColor(Color.WHITE); drawBitmap(bmp, 0f, 0f, null) }
                flat.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 100), out)
                flat.recycle()
            }
        } ?: return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        }
        fileName
    } catch (_: Exception) {
        null
    }
}

/** Write a shareable copy into cache/shared and return the file. */
fun writeShareFile(context: Context, bmp: Bitmap, png: Boolean, quality: Int): File? {
    return try {
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "shwephoto-share.${if (png) "png" else "jpg"}")
        FileOutputStream(file).use { out ->
            if (png) bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            else {
                val flat = Bitmap.createBitmap(bmp.width, bmp.height, Bitmap.Config.ARGB_8888)
                Canvas(flat).apply { drawColor(Color.WHITE); drawBitmap(bmp, 0f, 0f, null) }
                flat.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(40, 100), out)
                flat.recycle()
            }
        }
        file
    } catch (_: Exception) {
        null
    }
}

fun formatBytes(bytes: Long): String = when {
    bytes >= 1024 * 1024 -> String.format("%.1fM", bytes / (1024f * 1024f))
    bytes >= 1024 -> String.format("%.0fK", bytes / 1024f)
    else -> "${bytes}B"
}

fun docMemoryBytes(doc: Document): Long =
    doc.layers.sumOf {
        (it.bitmap?.byteCount ?: 0).toLong() + (it.mask?.byteCount ?: 0).toLong()
    } + doc.paths.sumOf { (it.mask?.byteCount ?: 0).toLong() } +
        doc.width.toLong() * doc.height * 4
