package com.yan.shwephoto

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.LinearGradient
import android.graphics.Paint as AndroidPaint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.CropFree
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// Approved professional palette — neutral dark gray, blue accent only.
val PsBg = Color(0xFF232323)
val PsPanel = Color(0xFF2B2B2B)
val PsPanel2 = Color(0xFF333333)
val PsStage = Color(0xFF1A1A1A)
val PsBorder = Color(0xFF171717)
val PsLine = Color(0xFF3D3D3D)
val PsText = Color(0xFFD8D8D8)
val PsMuted = Color(0xFF9A9A9A)
val PsBlue = Color(0xFF31A8FF)
val PsSelected = Color(0xFF37506E)

data class AppSettings(
    var rulers: Boolean = true,
    var guides: Boolean = true,
    var grid: Boolean = false,
    var exportPng: Boolean = true,
    var exportQuality: Int = 92
)

enum class Tool(val label: String, val icon: ImageVector, val phase2: Boolean = false) {
    MOVE("Move", Icons.Filled.OpenWith),
    MARQUEE("Marquee", Icons.Filled.CropFree),
    LASSO("Lasso", Icons.Filled.Gesture, phase2 = true),
    CROP("Crop", Icons.Filled.Crop),
    EYEDROPPER("Eyedropper", Icons.Filled.Colorize),
    BRUSH("Brush", Icons.Filled.Brush),
    CLONE("Clone Stamp", Icons.Filled.ContentCopy, phase2 = true),
    ERASER("Eraser", Icons.Filled.Backspace),
    GRADIENT("Gradient", Icons.Filled.Gradient),
    TYPE("Type", Icons.Filled.TextFields),
    HAND("Hand", Icons.Filled.PanTool),
    ZOOM("Zoom", Icons.Filled.ZoomIn)
}

enum class Panel { LAYERS, ADJUST, PROPERTIES, HISTORY }

val Palette = listOf(
    Color.White, Color.Black, Color(0xFFF4EAD2), Color(0xFFD9A441),
    Color(0xFFE4572E), Color(0xFFC1272D), Color(0xFF2E7D5B), Color(0xFF2EC4A6),
    Color(0xFF31A8FF), Color(0xFF1D4E89), Color(0xFF7A4A63), Color(0xFF8A8A8A)
)

@Composable
fun EditorScreen(
    initialDoc: Document,
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var doc by remember { mutableStateOf(initialDoc) }
    var version by remember { mutableIntStateOf(0) }
    val history = remember { History() }
    var tool by remember { mutableStateOf(Tool.BRUSH) }
    var panel by remember { mutableStateOf(Panel.LAYERS) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    var fgColor by remember { mutableStateOf(Color.White) }
    var brushSize by remember { mutableFloatStateOf(45f) }
    var brushHardness by remember { mutableFloatStateOf(80f) }
    var brushOpacity by remember { mutableFloatStateOf(100f) }
    var brushFlow by remember { mutableFloatStateOf(100f) }
    var gradientToTransparent by remember { mutableStateOf(true) }

    var selection by remember { mutableStateOf<RectF?>(null) }
    var cropRect by remember { mutableStateOf<RectF?>(null) }
    var cropRatio by remember { mutableStateOf<Float?>(null) } // w/h

    var showTextDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Layer?>(null) }

    fun bump() { version++ }
    fun toast(msg: String) = Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()

    val composite = remember(version, doc.id, doc.width, doc.height) {
        try { doc.composite() } catch (_: OutOfMemoryError) {
            Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        }
    }

    // Autosave draft (debounced, off main thread).
    LaunchedEffect(version) {
        if (version == 0) return@LaunchedEffect
        delay(1800)
        val snapshot = doc
        withContext(Dispatchers.IO) { saveProject(context, snapshot) }
    }

    val addImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodeImage(context, uri) }
                if (bmp == null) {
                    toast("ပုံဖွင့်လို့ မရပါ")
                } else {
                    history.push(doc)
                    // Scale to fit document width.
                    val scale = min(1f, doc.width.toFloat() / bmp.width)
                    val placed = if (scale < 1f) Bitmap.createScaledBitmap(
                        bmp, max(1, (bmp.width * scale).roundToInt()),
                        max(1, (bmp.height * scale).roundToInt()), true
                    ) else bmp
                    val layer = Layer(
                        name = "Image ${doc.layers.size + 1}", type = LayerType.IMAGE,
                        bitmap = placed,
                        offsetX = (doc.width - placed.width) / 2f,
                        offsetY = (doc.height - placed.height) / 2f
                    )
                    doc.layers.add(layer)
                    doc.selectedId = layer.id
                    bump()
                }
            }
        }
    }

    fun ensurePaintLayer(): Layer? {
        val sel = doc.selected()
        if (sel != null && sel.type != LayerType.TEXT && !sel.locked && sel.bitmap != null) return sel
        val layer = blankPaintLayer("Paint ${doc.layers.size + 1}", doc.width, doc.height)
        doc.layers.add(layer)
        doc.selectedId = layer.id
        return layer
    }

    fun doUndo() {
        val prev = history.undo(doc)
        if (prev != null) { doc = prev; bump() } else toast("Undo လုပ်စရာ မရှိတော့ပါ")
    }
    fun doRedo() {
        val next = history.redo(doc)
        if (next != null) { doc = next; bump() } else toast("Redo လုပ်စရာ မရှိတော့ပါ")
    }

    // --- coordinate transform -------------------------------------------------
    fun fitScale(): Float {
        if (canvasSize.width == 0 || canvasSize.height == 0) return 1f
        val availW = (canvasSize.width - 30).coerceAtLeast(50).toFloat()
        val availH = (canvasSize.height - 30).coerceAtLeast(50).toFloat()
        return min(availW / doc.width, availH / doc.height)
    }
    fun scale(): Float = fitScale() * zoom
    fun origin(): Offset {
        val s = scale()
        return Offset(
            15f + (canvasSize.width - 30 - doc.width * s) / 2f + pan.x,
            15f + (canvasSize.height - 30 - doc.height * s) / 2f + pan.y
        )
    }
    fun toDoc(p: Offset): Offset {
        val o = origin(); val s = scale()
        return Offset((p.x - o.x) / s, (p.y - o.y) / s)
    }

    Column(Modifier.fillMaxSize().background(PsBg)) {
        // ---- Top bar --------------------------------------------------------
        Row(
            Modifier.fillMaxWidth().background(PsPanel).padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.ArrowBack, "Back", tint = PsMuted,
                modifier = Modifier.size(20.dp).clickable {
                    scope.launch(Dispatchers.IO) { saveProject(context, doc) }
                    onBack()
                })
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(24.dp).clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF001E36)).border(1.dp, PsBlue, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) { Text("S", color = PsBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(doc.name, color = Color(0xFFEEEEEE), fontSize = 12.sp, maxLines = 1)
                Text("${doc.width} × ${doc.height} · RGB/8", color = PsMuted, fontSize = 9.sp)
            }
            Icon(Icons.AutoMirrored.Filled.Undo, "Undo",
                tint = if (history.canUndo) PsText else Color(0xFF555555),
                modifier = Modifier.size(20.dp).clickable { doUndo() })
            Spacer(Modifier.width(10.dp))
            Icon(Icons.AutoMirrored.Filled.Redo, "Redo",
                tint = if (history.canRedo) PsText else Color(0xFF555555),
                modifier = Modifier.size(20.dp).clickable { doRedo() })
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier.clip(RoundedCornerShape(5.dp)).background(PsBlue)
                    .clickable { showExportDialog = true }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) { Text("Export", color = Color(0xFF06121D), fontWeight = FontWeight.Bold, fontSize = 11.sp) }
        }

        // ---- Options bar ----------------------------------------------------
        OptionsBar(
            tool = tool, fgColor = fgColor, onFgColor = { fgColor = it },
            brushSize = brushSize, onBrushSize = { brushSize = it },
            brushHardness = brushHardness, onBrushHardness = { brushHardness = it },
            brushOpacity = brushOpacity, onBrushOpacity = { brushOpacity = it },
            brushFlow = brushFlow, onBrushFlow = { brushFlow = it },
            zoom = zoom,
            onZoomIn = { zoom = (zoom * 1.25f).coerceAtMost(8f) },
            onZoomOut = { zoom = (zoom / 1.25f).coerceAtLeast(0.1f) },
            onZoomFit = { zoom = 1f; pan = Offset.Zero },
            selection = selection,
            onFillSelection = {
                val sel = doc.selected(); val rect = selection
                if (sel?.bitmap != null && rect != null && !sel.locked) {
                    history.push(doc)
                    val c = AndroidCanvas(sel.bitmap!!)
                    val p = AndroidPaint().apply { color = fgColor.toArgb() }
                    c.drawRect(
                        rect.left - sel.offsetX, rect.top - sel.offsetY,
                        rect.right - sel.offsetX, rect.bottom - sel.offsetY, p
                    )
                    bump()
                } else toast("Raster layer ရွေးထားဖို့ လိုပါတယ်")
            },
            onDeleteSelection = {
                val sel = doc.selected(); val rect = selection
                if (sel?.bitmap != null && rect != null && !sel.locked) {
                    history.push(doc)
                    val c = AndroidCanvas(sel.bitmap!!)
                    val p = AndroidPaint().apply {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                    }
                    c.drawRect(
                        rect.left - sel.offsetX, rect.top - sel.offsetY,
                        rect.right - sel.offsetX, rect.bottom - sel.offsetY, p
                    )
                    bump()
                } else toast("Raster layer ရွေးထားဖို့ လိုပါတယ်")
            },
            cropRatio = cropRatio, onCropRatio = { cropRatio = it },
            hasCrop = cropRect != null,
            onApplyCrop = {
                val r = cropRect
                if (r != null && r.width() >= 16 && r.height() >= 16) {
                    history.push(doc)
                    applyCrop(doc, r)
                    cropRect = null; selection = null; zoom = 1f; pan = Offset.Zero
                    bump()
                } else toast("Crop ဧရိယာ အရင် ဆွဲရွေးပါ")
            },
            gradientToTransparent = gradientToTransparent,
            onGradientToTransparent = { gradientToTransparent = it },
            onApplyGradient = {
                history.push(doc)
                val layer = ensurePaintLayer()
                if (layer?.bitmap != null) {
                    applyGradient(layer, fgColor.toArgb(), gradientToTransparent)
                    bump()
                }
            },
            onEditText = {
                if (doc.selected()?.type == LayerType.TEXT) showTextDialog = true
                else toast("Canvas ပေါ် နှိပ်ပြီး စာသား ထည့်ပါ")
            },
            settings = settings, onSettingsChange = onSettingsChange
        )

        // ---- Workspace ------------------------------------------------------
        Row(Modifier.weight(1f).fillMaxWidth()) {
            // Left tool bar
            Column(
                Modifier.width(42.dp).fillMaxHeight().background(Color(0xFF2E2E2E))
                    .verticalScroll(rememberScrollState())
            ) {
                Tool.entries.forEach { t ->
                    val active = tool == t
                    Box(
                        Modifier.fillMaxWidth().height(38.dp)
                            .background(if (active) Color(0xFF454545) else Color.Transparent)
                            .clickable {
                                tool = t
                                if (t.phase2) toast("${t.label} — Phase 2 မှာ ပါလာပါမယ်")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (active) Box(
                            Modifier.align(Alignment.CenterStart).width(3.dp).fillMaxHeight()
                                .background(PsBlue)
                        )
                        Icon(t.icon, t.label,
                            tint = if (active) Color.White else if (t.phase2) Color(0xFF777777) else Color(0xFFCFCFCF),
                            modifier = Modifier.size(19.dp))
                    }
                }
            }

            // Canvas stage
            Box(
                Modifier.weight(1f).fillMaxHeight().background(PsStage)
                    .onSizeChanged { canvasSize = it }
            ) {
                Canvas(
                    Modifier.fillMaxSize().pointerInput(tool, doc.id) {
                        awaitPointerEventScope {
                            while (true) {
                                val down = awaitPointerEvent().changes
                                    .firstOrNull { it.pressed } ?: continue
                                val startPos = down.position
                                var lastPos = startPos
                                var lastDoc = toDoc(startPos)
                                var moved = 0f
                                var strokeStarted = false
                                var pinchDist = 0f
                                var pinching = false

                                fun beginStrokeIfNeeded() {
                                    if (!strokeStarted) {
                                        if (tool == Tool.BRUSH || tool == Tool.ERASER ||
                                            tool == Tool.MOVE
                                        ) history.push(doc)
                                        strokeStarted = true
                                    }
                                }

                                var up = false
                                while (!up) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) { up = true; break }
                                    if (pressed.size >= 2) {
                                        // Pinch zoom + two-finger pan
                                        val a = pressed[0].position; val b = pressed[1].position
                                        val dist = hypot(a.x - b.x, a.y - b.y)
                                        if (pinching && pinchDist > 0f) {
                                            zoom = (zoom * dist / pinchDist).coerceIn(0.1f, 8f)
                                        }
                                        pinchDist = dist; pinching = true
                                        pressed.forEach { it.consume() }
                                        continue
                                    }
                                    if (pinching) continue
                                    val change = pressed[0]
                                    val pos = change.position
                                    val docPos = toDoc(pos)
                                    moved += hypot(pos.x - lastPos.x, pos.y - lastPos.y)
                                    when (tool) {
                                        Tool.HAND -> pan += pos - lastPos
                                        Tool.MOVE -> {
                                            val sel = doc.selected()
                                            if (sel != null && !sel.locked && moved > 2f) {
                                                beginStrokeIfNeeded()
                                                sel.offsetX += docPos.x - lastDoc.x
                                                sel.offsetY += docPos.y - lastDoc.y
                                                bump()
                                            }
                                        }
                                        Tool.BRUSH, Tool.ERASER -> {
                                            if (moved > 1f) {
                                                beginStrokeIfNeeded()
                                                val layer = ensurePaintLayer()
                                                if (layer?.bitmap != null) {
                                                    drawStrokeSegment(
                                                        layer, lastDoc, docPos,
                                                        brushSize, brushHardness,
                                                        brushOpacity * brushFlow / 100f,
                                                        fgColor.toArgb(), tool == Tool.ERASER
                                                    )
                                                    bump()
                                                }
                                            }
                                        }
                                        Tool.MARQUEE -> {
                                            val a = toDoc(startPos)
                                            selection = RectF(
                                                min(a.x, docPos.x), min(a.y, docPos.y),
                                                max(a.x, docPos.x), max(a.y, docPos.y)
                                            )
                                        }
                                        Tool.CROP -> {
                                            val a = toDoc(startPos)
                                            var r = RectF(
                                                min(a.x, docPos.x), min(a.y, docPos.y),
                                                max(a.x, docPos.x), max(a.y, docPos.y)
                                            )
                                            cropRatio?.let { ratio ->
                                                val h = r.width() / ratio
                                                r = RectF(r.left, r.top, r.right, r.top + h)
                                            }
                                            // Clamp to document
                                            r.left = r.left.coerceIn(0f, doc.width.toFloat())
                                            r.top = r.top.coerceIn(0f, doc.height.toFloat())
                                            r.right = r.right.coerceIn(0f, doc.width.toFloat())
                                            r.bottom = r.bottom.coerceIn(0f, doc.height.toFloat())
                                            cropRect = r
                                        }
                                        else -> {}
                                    }
                                    lastPos = pos; lastDoc = docPos
                                    change.consume()
                                }

                                // Tap handling
                                if (!pinching && moved < 12f) {
                                    val docPos = toDoc(startPos)
                                    when (tool) {
                                        Tool.EYEDROPPER -> {
                                            val x = docPos.x.roundToInt()
                                            val y = docPos.y.roundToInt()
                                            // Fresh composite: the captured one may be stale.
                                            val fresh = doc.composite()
                                            if (x in 0 until fresh.width && y in 0 until fresh.height) {
                                                fgColor = Color(fresh.getPixel(x, y))
                                                toast("အရောင် ယူပြီးပါပြီ")
                                            }
                                        }
                                        Tool.ZOOM -> zoom = (zoom * 1.3f).coerceAtMost(8f)
                                        Tool.TYPE -> {
                                            val sel = doc.selected()
                                            if (sel?.type != LayerType.TEXT) {
                                                history.push(doc)
                                                val layer = Layer(
                                                    name = "Text ${doc.layers.size + 1}",
                                                    type = LayerType.TEXT,
                                                    offsetX = docPos.x.coerceIn(0f, doc.width.toFloat()),
                                                    offsetY = docPos.y.coerceIn(0f, doc.height.toFloat()),
                                                    text = "စာသား",
                                                    textSize = max(24f, doc.width / 14f),
                                                    textColor = fgColor.toArgb()
                                                )
                                                doc.layers.add(layer)
                                                doc.selectedId = layer.id
                                                bump()
                                            }
                                            showTextDialog = true
                                        }
                                        Tool.BRUSH, Tool.ERASER -> {
                                            // Single dot
                                            history.push(doc)
                                            val layer = ensurePaintLayer()
                                            if (layer?.bitmap != null) {
                                                drawStrokeSegment(
                                                    layer, docPos, docPos, brushSize,
                                                    brushHardness, brushOpacity * brushFlow / 100f,
                                                    fgColor.toArgb(), tool == Tool.ERASER
                                                )
                                                bump()
                                            }
                                        }
                                        else -> {}
                                    }
                                }
                            }
                        }
                    }
                ) {
                    val s = scale(); val o = origin()
                    val docWpx = doc.width * s; val docHpx = doc.height * s
                    // Checkerboard (transparency)
                    val cell = 10f
                    var cy = 0f
                    while (cy < docHpx) {
                        var cx = 0f
                        var row = (cy / cell).toInt()
                        while (cx < docWpx) {
                            val col = (cx / cell).toInt()
                            drawRect(
                                if ((row + col) % 2 == 0) Color(0xFF3A3A3A) else Color(0xFF2A2A2A),
                                topLeft = Offset(o.x + cx, o.y + cy),
                                size = Size(min(cell, docWpx - cx), min(cell, docHpx - cy))
                            )
                            cx += cell
                        }
                        cy += cell
                    }
                    drawImage(
                        composite.asImageBitmap(),
                        dstOffset = IntOffset(o.x.roundToInt(), o.y.roundToInt()),
                        dstSize = IntSize(docWpx.roundToInt().coerceAtLeast(1), docHpx.roundToInt().coerceAtLeast(1))
                    )
                    // Grid
                    if (settings.grid) {
                        val step = max(10f, doc.width / 12f) * s
                        var gx = o.x + step
                        while (gx < o.x + docWpx) {
                            drawLine(Color(0x55FFFFFF), Offset(gx, o.y), Offset(gx, o.y + docHpx), 1f)
                            gx += step
                        }
                        var gy = o.y + step
                        while (gy < o.y + docHpx) {
                            drawLine(Color(0x55FFFFFF), Offset(o.x, gy), Offset(o.x + docWpx, gy), 1f)
                            gy += step
                        }
                    }
                    // Guides (centre)
                    if (settings.guides) {
                        drawLine(Color(0xCC00E5FF), Offset(o.x + docWpx / 2, o.y), Offset(o.x + docWpx / 2, o.y + docHpx), 1f)
                        drawLine(Color(0xAAFF0080), Offset(o.x, o.y + docHpx / 2), Offset(o.x + docWpx, o.y + docHpx / 2), 1f)
                    }
                    // Selection / crop rect
                    val activeRect = if (tool == Tool.CROP) cropRect else selection
                    activeRect?.let { r ->
                        drawRect(
                            Color.White,
                            topLeft = Offset(o.x + r.left * s, o.y + r.top * s),
                            size = Size(r.width() * s, r.height() * s),
                            style = Stroke(1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f)))
                        )
                    }
                    // Selected layer bounding box + handles
                    doc.selected()?.let { sel ->
                        val b = sel.bounds(doc.width, doc.height)
                        val left = o.x + b.left * s; val top = o.y + b.top * s
                        val w = b.width() * s; val h = b.height() * s
                        drawRect(PsBlue, Offset(left, top), Size(w, h), style = Stroke(1.2f))
                        val handles = listOf(
                            Offset(left, top), Offset(left + w, top),
                            Offset(left, top + h), Offset(left + w, top + h),
                            Offset(left + w / 2, top), Offset(left + w / 2, top + h),
                            Offset(left, top + h / 2), Offset(left + w, top + h / 2)
                        )
                        handles.forEach { hp ->
                            drawRect(Color.White, Offset(hp.x - 3.5f, hp.y - 3.5f), Size(7f, 7f))
                            drawRect(PsBlue, Offset(hp.x - 3.5f, hp.y - 3.5f), Size(7f, 7f), style = Stroke(1f))
                        }
                    }
                    // Rulers
                    if (settings.rulers) {
                        drawRect(Color(0xFF2E2E2E), Offset(0f, 0f), Size(size.width, 15f))
                        drawRect(Color(0xFF2E2E2E), Offset(0f, 0f), Size(15f, size.height))
                        val paint = AndroidPaint().apply {
                            color = AndroidColor.rgb(140, 140, 140); textSize = 8f
                        }
                        val stepDoc = when {
                            doc.width > 1500 -> 480; doc.width > 800 -> 240; else -> 120
                        }
                        var v = 0
                        while (v <= doc.width) {
                            val x = o.x + v * s
                            if (x in 15f..size.width) {
                                drawLine(Color(0xFF666666), Offset(x, 10f), Offset(x, 15f), 1f)
                                drawContext.canvas.nativeCanvas.drawText(v.toString(), x + 2f, 9f, paint)
                            }
                            v += stepDoc
                        }
                        v = 0
                        while (v <= doc.height) {
                            val y = o.y + v * s
                            if (y in 15f..size.height) {
                                drawLine(Color(0xFF666666), Offset(10f, y), Offset(15f, y), 1f)
                                drawContext.canvas.nativeCanvas.drawText(v.toString(), 1f, y - 2f, paint)
                            }
                            v += stepDoc
                        }
                    }
                }
            }

            // Right panel dock
            Column(
                Modifier.width(38.dp).fillMaxHeight().background(Color(0xFF2E2E2E))
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                listOf(
                    Panel.LAYERS to Icons.Filled.Layers,
                    Panel.ADJUST to Icons.Filled.Tune,
                    Panel.PROPERTIES to Icons.Filled.Info,
                    Panel.HISTORY to Icons.Filled.History
                ).forEach { (p, icon) ->
                    Icon(icon, p.name,
                        tint = if (panel == p) PsBlue else PsMuted,
                        modifier = Modifier.size(20.dp).clickable { panel = p })
                }
            }
        }

        // ---- Bottom panel ---------------------------------------------------
        Box(Modifier.fillMaxWidth().height(292.dp).background(PsPanel)) {
            when (panel) {
                Panel.LAYERS -> LayersPanel(
                    doc = doc, version = version,
                    onSelect = { doc.selectedId = it; bump() },
                    onToggleEye = { layer -> layer.visible = !layer.visible; bump() },
                    onToggleLock = { layer -> layer.locked = !layer.locked; bump() },
                    onOpacity = { layer, v -> layer.opacity = v; bump() },
                    onFill = { layer, v -> layer.fill = v; bump() },
                    onBlend = { layer, b -> history.push(doc); layer.blend = b; bump() },
                    onAddPaint = {
                        history.push(doc)
                        val layer = blankPaintLayer("Paint ${doc.layers.size + 1}", doc.width, doc.height)
                        doc.layers.add(layer); doc.selectedId = layer.id; bump()
                    },
                    onAddImage = { addImageLauncher.launch("image/*") },
                    onAddText = {
                        history.push(doc)
                        val layer = Layer(
                            name = "Text ${doc.layers.size + 1}", type = LayerType.TEXT,
                            offsetX = doc.width * 0.15f, offsetY = doc.height * 0.4f,
                            text = "စာသား", textSize = max(24f, doc.width / 14f),
                            textColor = fgColor.toArgb()
                        )
                        doc.layers.add(layer); doc.selectedId = layer.id; bump()
                        showTextDialog = true
                    },
                    onDuplicate = {
                        doc.selected()?.let { sel ->
                            history.push(doc)
                            val copy = sel.deepCopy().apply {
                                id = java.util.UUID.randomUUID().toString()
                                name = sel.name + " copy"
                                offsetX += 24f; offsetY += 24f; locked = false
                            }
                            doc.layers.add(copy); doc.selectedId = copy.id; bump()
                        }
                    },
                    onDelete = {
                        val sel = doc.selected()
                        if (sel != null && doc.layers.size > 1) {
                            history.push(doc)
                            doc.layers.remove(sel)
                            doc.selectedId = doc.layers.lastOrNull()?.id
                            bump()
                        } else toast("နောက်ဆုံး layer ကို ဖျက်လို့ မရပါ")
                    },
                    onMove = { layer, dir ->
                        val idx = doc.layers.indexOf(layer)
                        val target = idx + dir
                        if (idx >= 0 && target in doc.layers.indices) {
                            history.push(doc)
                            doc.layers.removeAt(idx)
                            doc.layers.add(target, layer)
                            bump()
                        }
                    },
                    onRename = { renameTarget = it },
                    onMaskPhase2 = { toast("Layer Mask — Phase 2 မှာ ပါလာပါမယ်") }
                )
                Panel.ADJUST -> AdjustPanel(
                    doc = doc, composite = composite,
                    onChanged = { bump() },
                    onBeforeChange = { history.push(doc) },
                    onApplyCurves = { lut ->
                        val sel = doc.selected()
                        if (sel?.bitmap != null && !sel.locked) {
                            history.push(doc)
                            applyLut(sel.bitmap!!, lut)
                            bump()
                            toast("Curves အသုံးချပြီးပါပြီ")
                        } else toast("Raster layer ရွေးထားဖို့ လိုပါတယ်")
                    }
                )
                Panel.PROPERTIES -> PropertiesPanel(
                    doc = doc, settings = settings, onSettingsChange = onSettingsChange,
                    onChanged = { bump() },
                    onBeforeChange = { history.push(doc) },
                    onRename = { renameTarget = it }
                )
                Panel.HISTORY -> Column(
                    Modifier.fillMaxSize().padding(14.dp).verticalScroll(rememberScrollState())
                ) {
                    Text("History", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Undo / Redo အဆင့် ၂၅ ဆင့်ထိ သိမ်းထားပါတယ်။ Layer လုပ်ဆောင်ချက်၊ " +
                            "ဆေးဆွဲချက်၊ စာသား၊ crop အားလုံး ပြန်ဖျက်လို့ ရပါတယ်။",
                        color = PsMuted, fontSize = 11.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PsButton("↶  Undo") { doUndo() }
                        PsButton("↷  Redo") { doRedo() }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text("Document: ${doc.name}", color = PsText, fontSize = 11.sp)
                    Text("Size: ${doc.width} × ${doc.height} px · RGB/8", color = PsMuted, fontSize = 11.sp)
                    Text("Layers: ${doc.layers.size}", color = PsMuted, fontSize = 11.sp)
                    Text("Memory: ${formatBytes(docMemoryBytes(doc))}", color = PsMuted, fontSize = 11.sp)
                }
            }
        }

        // ---- Status bar -----------------------------------------------------
        Row(
            Modifier.fillMaxWidth().background(PsPanel2)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("${(zoom * 100).roundToInt()}%", color = PsMuted, fontSize = 10.sp)
            Text("${doc.width} × ${doc.height} px", color = PsMuted, fontSize = 10.sp)
            Text("RGB/8", color = PsMuted, fontSize = 10.sp)
            Spacer(Modifier.weight(1f))
            Text("Doc: ${formatBytes(docMemoryBytes(doc))}", color = PsMuted, fontSize = 10.sp)
        }
    }

    // ---- Dialogs ------------------------------------------------------------
    if (showTextDialog) {
        val sel = doc.selected()
        if (sel != null && sel.type == LayerType.TEXT) {
            TextLayerDialog(
                layer = sel,
                onDismiss = { showTextDialog = false },
                onBeforeApply = { history.push(doc) },
                onApply = { bump(); showTextDialog = false }
            )
        } else showTextDialog = false
    }

    renameTarget?.let { layer ->
        var name by remember(layer.id) { mutableStateOf(layer.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = PsPanel,
            title = { Text("Rename Layer", color = Color.White, fontSize = 15.sp) },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) { layer.name = name.trim(); bump() }
                    renameTarget = null
                }) { Text("OK", color = PsBlue) }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel", color = PsMuted) }
            }
        )
    }

    if (showExportDialog) {
        ExportDialog(
            doc = doc, composite = composite, settings = settings,
            onSettingsChange = onSettingsChange,
            onDismiss = { showExportDialog = false }
        )
    }
}

@Composable
fun PsButton(label: String, primary: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(5.dp))
            .background(if (primary) PsBlue else PsPanel2)
            .border(1.dp, if (primary) PsBlue else PsLine, RoundedCornerShape(5.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(label, color = if (primary) Color(0xFF06121D) else PsText,
            fontSize = 11.sp, fontWeight = if (primary) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
fun PsChip(label: String, active: Boolean = false, onClick: () -> Unit = {}) {
    Box(
        Modifier.clip(RoundedCornerShape(4.dp))
            .background(if (active) PsSelected else Color(0xFF242424))
            .border(1.dp, if (active) PsBlue else Color(0xFF4A4A4A), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) { Text(label, color = if (active) Color.White else PsText, fontSize = 10.sp) }
}

@Composable
fun PsSliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, display: String, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = PsText, fontSize = 11.sp, modifier = Modifier.width(86.dp))
        Slider(
            value = value, onValueChange = onChange, valueRange = range,
            modifier = Modifier.weight(1f).height(28.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFDDDDDD), activeTrackColor = PsBlue,
                inactiveTrackColor = Color(0xFF4A4A4A)
            )
        )
        Box(
            Modifier.width(52.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF242424))
                .border(1.dp, Color(0xFF4A4A4A), RoundedCornerShape(3.dp))
                .padding(vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) { Text(display, color = Color.White, fontSize = 10.sp) }
    }
}

fun drawStrokeSegment(
    layer: Layer, fromDoc: Offset, toDoc: Offset,
    size: Float, hardness: Float, opacityPct: Float, color: Int, erase: Boolean
) {
    val bmp = layer.bitmap ?: return
    val canvas = AndroidCanvas(bmp)
    val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.STROKE
        strokeCap = AndroidPaint.Cap.ROUND
        strokeJoin = AndroidPaint.Join.ROUND
        strokeWidth = size.coerceAtLeast(1f)
        if (erase) {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
            alpha = (opacityPct.coerceIn(0f, 100f) * 2.55f).roundToInt()
        } else {
            this.color = color
            alpha = (opacityPct.coerceIn(0f, 100f) * 2.55f).roundToInt()
        }
        if (hardness < 95f) {
            val blur = ((100f - hardness) / 100f * size * 0.35f).coerceAtLeast(0.5f)
            maskFilter = android.graphics.BlurMaskFilter(blur, android.graphics.BlurMaskFilter.Blur.NORMAL)
        }
    }
    canvas.drawLine(
        fromDoc.x - layer.offsetX, fromDoc.y - layer.offsetY,
        toDoc.x - layer.offsetX, toDoc.y - layer.offsetY, paint
    )
}

fun applyGradient(layer: Layer, fg: Int, toTransparent: Boolean) {
    val bmp = layer.bitmap ?: return
    val end = if (toTransparent) AndroidColor.argb(0, AndroidColor.red(fg), AndroidColor.green(fg), AndroidColor.blue(fg))
    else AndroidColor.BLACK
    val paint = AndroidPaint().apply {
        shader = LinearGradient(
            0f, 0f, bmp.width.toFloat(), bmp.height.toFloat(),
            fg, end, Shader.TileMode.CLAMP
        )
    }
    AndroidCanvas(bmp).drawRect(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat(), paint)
}

fun applyCrop(doc: Document, r: RectF) {
    val cw = r.width().roundToInt().coerceIn(16, MAX_DOC_DIMENSION)
    val ch = r.height().roundToInt().coerceIn(16, MAX_DOC_DIMENSION)
    for (layer in doc.layers) {
        layer.bitmap?.let { old ->
            val cropped = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
            AndroidCanvas(cropped).drawBitmap(
                old, layer.offsetX - r.left, layer.offsetY - r.top, null
            )
            layer.bitmap = cropped
        }
        layer.offsetX = if (layer.type == LayerType.TEXT) layer.offsetX - r.left else 0f
        layer.offsetY = if (layer.type == LayerType.TEXT) layer.offsetY - r.top else 0f
    }
    doc.width = cw; doc.height = ch
}
