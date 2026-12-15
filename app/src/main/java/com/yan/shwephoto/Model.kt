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

enum class LayerType { IMAGE, PAINT, TEXT }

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
    var serif: Boolean = true
) {
    fun deepCopy(): Layer = Layer(
        id, name, type,
        bitmap?.copy(Bitmap.Config.ARGB_8888, true),
        offsetX, offsetY, visible, locked, opacity, fill, blend, adj.copyAll(),
        text, textSize, textColor, bold, serif
    )

    fun typeLabel(): String = when (type) {
        LayerType.IMAGE -> "Image layer"
        LayerType.PAINT -> "Paint layer"
        LayerType.TEXT -> "Type layer"
    }

    /** Bounds in document coordinates. */
    fun bounds(docW: Int, docH: Int): RectF {
        return when (type) {
            LayerType.TEXT -> {
                val p = textPaint()
                val lines = text.ifEmpty { "Text" }.split("\n")
                val w = lines.maxOfOrNull { p.measureText(it) } ?: 10f
                val h = textSize * 1.25f * lines.size
                RectF(offsetX, offsetY, offsetX + max(w, 10f), offsetY + h)
            }
            else -> {
                val b = bitmap
                if (b == null) RectF(offsetX, offsetY, offsetX + docW, offsetY + docH)
                else RectF(offsetX, offsetY, offsetX + b.width, offsetY + b.height)
            }
        }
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
    var selectedId: String? = null
) {
    fun selected(): Layer? = layers.firstOrNull { it.id == selectedId } ?: layers.lastOrNull()

    fun deepCopy(): Document = Document(
        id, name, width, height,
        layers.map { it.deepCopy() }.toMutableList(), selectedId
    )

    /** Flatten visible layers honouring order, opacity, fill, blend, adjustments. */
    fun composite(): Bitmap {
        val out = Bitmap.createBitmap(max(1, width), max(1, height), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        for (layer in layers) {
            if (!layer.visible) continue
            val alpha = (layer.opacity.coerceIn(0, 100) * layer.fill.coerceIn(0, 100) / 100f * 255f / 100f)
                .roundToInt().coerceIn(0, 255)
            if (alpha == 0) continue
            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                this.alpha = alpha
                colorFilter = ColorMatrixColorFilter(layer.adj.toColorMatrix())
                if (layer.blend == Blend.SOFT_LIGHT && Build.VERSION.SDK_INT >= 29) {
                    blendMode = BlendMode.SOFT_LIGHT
                } else {
                    layer.blend.mode?.let { xfermode = PorterDuffXfermode(it) }
                }
            }
            when (layer.type) {
                LayerType.TEXT -> {
                    val tp = layer.textPaint().apply {
                        this.alpha = alpha
                        colorFilter = paint.colorFilter
                        xfermode = paint.xfermode
                        if (Build.VERSION.SDK_INT >= 29) blendMode = paint.blendMode
                    }
                    val lines = layer.text.split("\n")
                    var y = layer.offsetY + layer.textSize
                    for (line in lines) {
                        canvas.drawText(line, layer.offsetX, y, tp)
                        y += layer.textSize * 1.25f
                    }
                }
                else -> layer.bitmap?.let { canvas.drawBitmap(it, layer.offsetX, layer.offsetY, paint) }
            }
        }
        return out
    }
}

/** Bounded undo/redo over whole-document snapshots. */
class History(private val limit: Int = 25) {
    private val undoStack = ArrayDeque<Document>()
    private val redoStack = ArrayDeque<Document>()
    val canUndo get() = undoStack.isNotEmpty()
    val canRedo get() = redoStack.isNotEmpty()

    /** Call BEFORE mutating the document. */
    fun push(doc: Document) {
        undoStack.addLast(doc.deepCopy())
        // Cap by count AND bytes: full-bitmap snapshots of a 2048px document
        // are ~16MB per layer, so 25 of them could OOM a phone.
        val byteCap = 160L * 1024 * 1024
        while (undoStack.size > 1 &&
            (undoStack.size > limit || undoStack.sumOf { docMemoryBytes(it) } > byteCap)
        ) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo(current: Document): Document? {
        if (undoStack.isEmpty()) return null
        redoStack.addLast(current.deepCopy())
        return undoStack.removeLast()
    }

    fun redo(current: Document): Document? {
        if (redoStack.isEmpty()) return null
        undoStack.addLast(current.deepCopy())
        return redoStack.removeLast()
    }

    fun clear() { undoStack.clear(); redoStack.clear() }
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
    val bins = Array(3) { IntArray(64) }
    val stepX = max(1, bmp.width / 128)
    val stepY = max(1, bmp.height / 128)
    var y = 0
    while (y < bmp.height) {
        var x = 0
        while (x < bmp.width) {
            val p = bmp.getPixel(x, y)
            if (Color.alpha(p) > 8) {
                bins[0][Color.red(p) / 4]++
                bins[1][Color.green(p) / 4]++
                bins[2][Color.blue(p) / 4]++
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

data class ProjectMeta(val id: String, val name: String, val width: Int, val height: Int, val modified: Long)

fun projectsDir(context: Context): File = File(context.filesDir, "projects").apply { mkdirs() }

fun saveProject(context: Context, doc: Document): Boolean {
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
            }
            layer.bitmap?.let { bmp ->
                val f = File(dir, "layer_$index.png")
                FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                o.put("file", f.name)
            }
            layersJson.put(o)
        }
        val root = JSONObject().apply {
            put("id", doc.id); put("name", doc.name)
            put("width", doc.width); put("height", doc.height)
            put("selectedId", doc.selectedId ?: "")
            put("modified", System.currentTimeMillis())
            put("layers", layersJson)
        }
        File(dir, "project.json").writeText(root.toString())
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
                        o.optInt("width"), o.optInt("height"), o.optLong("modified", f.lastModified())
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
                    opacity = lo.optInt("opacity", 100),
                    fill = lo.optInt("fill", 100),
                    blend = try { Blend.valueOf(lo.optString("blend", "NORMAL")) } catch (_: Exception) { Blend.NORMAL },
                    adj = Adjustments.fromJson(lo.optJSONObject("adj")),
                    text = lo.optString("text", ""),
                    textSize = lo.optDouble("textSize", 96.0).toFloat(),
                    textColor = lo.optInt("textColor", Color.WHITE),
                    bold = lo.optBoolean("bold", false),
                    serif = lo.optBoolean("serif", true)
                )
            )
        }
        if (layers.isEmpty()) return null
        Document(
            id = o.optString("id", id), name = o.optString("name", "Untitled"),
            width = o.optInt("width", 1080).coerceIn(16, MAX_DOC_DIMENSION),
            height = o.optInt("height", 1080).coerceIn(16, MAX_DOC_DIMENSION),
            layers = layers,
            selectedId = o.optString("selectedId", "").ifEmpty { layers.last().id }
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
    doc.layers.sumOf { (it.bitmap?.byteCount ?: 0).toLong() } +
        doc.width.toLong() * doc.height * 4
