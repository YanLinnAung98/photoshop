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
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode as ComposeBlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint as ComposePaint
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

const val APP_VERSION = "v0.6.0"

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
    var guides: Boolean = false,
    var grid: Boolean = false,
    var exportPng: Boolean = true,
    var exportQuality: Int = 92
)

enum class Tool(val label: String, val icon: ImageVector) {
    MOVE("Move", Icons.Filled.OpenWith),
    MARQUEE("Marquee", Icons.Filled.CropFree),
    LASSO("Lasso / Wand", Icons.Filled.Gesture),
    CROP("Crop", Icons.Filled.Crop),
    EYEDROPPER("Eyedropper", Icons.Filled.Colorize),
    BRUSH("Brush", Icons.Filled.Brush),
    CLONE("Clone Stamp", Icons.Filled.ContentCopy),
    ERASER("Eraser", Icons.Filled.Backspace),
    GRADIENT("Gradient", Icons.Filled.Gradient),
    TYPE("Type", Icons.Filled.TextFields),
    SHAPE("Shape", Icons.Filled.CropSquare),
    TRANSFORM("Transform", Icons.Filled.Transform),
    WARP("Warp / Liquify", Icons.Filled.Waves),
    BGREMOVE("Background Remover", Icons.Filled.AutoFixHigh),
    HAND("Hand", Icons.Filled.PanTool),
    ZOOM("Zoom", Icons.Filled.ZoomIn)
}

enum class SelectMode { LASSO, WAND, QUICK }
enum class BgMode { REMOVE, ERASE, RESTORE }

enum class Panel { LAYERS, ADJUST, PROPERTIES, HISTORY }

val Palette = listOf(
    Color.White, Color.Black, Color(0xFFF4EAD2), Color(0xFFD9A441),
    Color(0xFFE4572E), Color(0xFFC1272D), Color(0xFF2E7D5B), Color(0xFF2EC4A6),
    Color(0xFF31A8FF), Color(0xFF1D4E89), Color(0xFF7A4A63), Color(0xFF8A8A8A)
)

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun EditorScreen(
    initialDoc: Document,
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { EditorState(initialDoc) }
    state.context = context
    state.scope = scope
    state.settings = settings
    state.onSettingsChange = onSettingsChange
    state.onBack = onBack

    LaunchedEffect(state.message) {
        if (state.message != null) {
            delay(2300)
            state.message = null
        }
    }
    // Autosave draft: long debounce, paused during strokes so it never janks
    // painting; snapshot is copied first, file writing happens on IO.
    LaunchedEffect(state.version, state.strokeActive) {
        if (state.version == 0 || state.strokeActive) return@LaunchedEffect
        delay(3500)
        val live = state.doc
        withContext(Dispatchers.IO) { saveProject(context, live.deepCopy()) }
    }
    // Save when leaving the editor (back / process death path) so Recent
    // Files always holds the latest state.
    val latestDoc by rememberUpdatedState(state.doc)
    DisposableEffect(Unit) {
        onDispose {
            val live = latestDoc
            // Fresh scope: the composition scope is already being cancelled.
            CoroutineScope(Dispatchers.IO).launch { saveProject(context, live.deepCopy()) }
        }
    }
    // Switching tools mid-stroke: commit the overlay, drop half-drawn lasso.
    LaunchedEffect(state.tool) {
        with(state) {
            if (overlayTarget != null) { commitOverlay(); bump() }
            if (tool != Tool.LASSO) lassoPoints = emptyList()
            if (tool != Tool.TRANSFORM && transformOrig != null) {
                // Leaving Transform applies it (Cancel only while in the tool).
                transformOrig = null; transformLayerId = null
                transformHistoryPushed = false
            }
            brushCursor = null
            // Tool switch cancels the gesture coroutine: never leave
            // strokeActive/guides/transient shapes stuck on.
            strokeActive = false
            snapGuideX = false; snapGuideY = false
            shapeRect = null
        }
    }

    val addImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        with(state) {
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodeImage(context, uri) }
                if (bmp == null) {
                    toast("ပုံဖွင့်လို့ မရပါ")
                } else {
                    history.push(doc, "Add image layer")
                    // Fit the whole image inside the canvas, centred.
                    val scale = min(
                        1f,
                        min(doc.width.toFloat() / bmp.width, doc.height.toFloat() / bmp.height)
                    )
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
                    doc.insertAboveSelected(layer)
                    selectLayer(layer.id)
                }
            }
        }
        }
    }
    state.addImageLauncher = addImageLauncher

    // v0.5.0: fixed bar widths, instant toggle. Animated widths + swipe
    // collapse could leave the workspace blank / jumping (Yan video).

    BackHandler(enabled = state.previewMode) { state.previewMode = false }
    BackHandler(enabled = !state.previewMode) {
        with(state) {
            when {
                busy != null -> toast("လုပ်ဆောင်နေဆဲပါ — ပြီးမှ ထွက်ပါ")
                maskEdit -> { maskEdit = false; toast("Mask Edit ပိတ်ပြီးပါပြီ") }
                selMask?.isEmpty() == false -> clearSelectionMask()
                cropRect != null -> cropRect = null
                else -> {
                    val live = doc
                    scope.launch(Dispatchers.IO) { saveProject(context, live.deepCopy()) }
                    onBack()
                }
            }
        }
    }

    if (state.previewMode) {
        PreviewScreen(
            doc = state.doc, version = state.version, checkerTile = state.checkerTile,
            onExit = { state.previewMode = false }
        )
        return
    }

    Column(
        Modifier.fillMaxSize().background(PsPanel)
            .statusBarsPadding().navigationBarsPadding().background(PsBg)
    ) {
        EditorTopBarSection(state)
        EditorOptionsSection(state)
        EditorWorkspaceSection(state)
        EditorBottomPanelSection(state)
        EditorStatusBarSection(state)
    }

    EditorDialogsSection(state)
}

@Composable
fun PsButton(label: String, primary: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(5.dp))
            .background(if (primary) PsBlue else PsPanel2)
            .border(1.dp, if (primary) PsBlue else PsLine, RoundedCornerShape(5.dp))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        Text(label, color = if (primary) Color(0xFF06121D) else PsText,
            fontSize = 11.sp, lineHeight = 16.sp, maxLines = 1, softWrap = false,
            fontWeight = if (primary) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
fun PsChip(label: String, active: Boolean = false, onClick: () -> Unit = {}) {
    Box(
        Modifier.clip(RoundedCornerShape(4.dp))
            .background(if (active) PsSelected else Color(0xFF242424))
            .border(1.dp, if (active) PsBlue else Color(0xFF4A4A4A), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Text(label, color = if (active) Color.White else PsText, fontSize = 11.sp,
            lineHeight = 16.sp, maxLines = 1, softWrap = false)
    }
}

/**
 * Photoshop-style thin slider used everywhere: 3dp track, subtle blue fill,
 * small round thumb, generous 36dp touch height. [onStart] fires once when
 * the drag begins (history push), [onFinished] when it ends.
 */
@Composable
fun PsThinSlider(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    heightDp: Int = 36,
    onStart: () -> Unit = {},
    onFinished: () -> Unit = {},
    onChange: (Float) -> Unit
) {
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnStart by rememberUpdatedState(onStart)
    val currentOnFinished by rememberUpdatedState(onFinished)
    val currentRange by rememberUpdatedState(range)
    val fraction = if (range.endInclusive > range.start) {
        ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    } else 0f
    Canvas(
        modifier.height(heightDp.dp).pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val downEvent = awaitPointerEvent()
                    val down = downEvent.changes.firstOrNull { it.pressed } ?: continue
                    currentOnStart()
                    var lastSent = Float.NaN
                    fun update(x: Float) {
                        val r = currentRange
                        // Same inset math as the drawn thumb: touching the
                        // thumb centre must not jump the value.
                        val thumbR = 7.dp.toPx()
                        val usableW = (size.width - thumbR * 2).coerceAtLeast(1f)
                        val f = ((x - thumbR) / usableW).coerceIn(0f, 1f)
                        val v = r.start + f * (r.endInclusive - r.start)
                        if (v != lastSent) { lastSent = v; currentOnChange(v) }
                    }
                    update(down.position.x)
                    down.consume()
                    var up = false
                    while (!up) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            up = true
                        } else {
                            update(change.position.x)
                            change.consume()
                        }
                    }
                    currentOnFinished()
                }
            }
        }
    ) {
        val cy = size.height / 2f
        val trackH = 3.dp.toPx()
        val thumbR = 7.dp.toPx()
        val usableW = (size.width - thumbR * 2).coerceAtLeast(1f)
        val thumbX = thumbR + fraction * usableW
        // Track
        drawRoundRect(
            Color(0xFF4A4A4A),
            topLeft = Offset(thumbR, cy - trackH / 2f),
            size = Size(usableW, trackH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH / 2f)
        )
        // Fill
        if (fraction > 0f) {
            drawRoundRect(
                PsBlue.copy(alpha = 0.85f),
                topLeft = Offset(thumbR, cy - trackH / 2f),
                size = Size((thumbX - thumbR).coerceAtLeast(trackH), trackH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(trackH / 2f)
            )
        }
        // Thumb
        drawCircle(Color(0xFF2B2B2B), thumbR + 1.dp.toPx(), Offset(thumbX, cy))
        drawCircle(Color(0xFFE8E8E8), thumbR, Offset(thumbX, cy))
        drawCircle(Color(0xFF9A9A9A), thumbR, Offset(thumbX, cy), style = Stroke(1.dp.toPx()))
    }
}

@Composable
fun PsSliderRow(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>,
    display: String, onFinished: () -> Unit = {}, onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = PsText, fontSize = 11.sp, maxLines = 1,
            modifier = Modifier.width(84.dp))
        PsThinSlider(value, range, Modifier.weight(1f), onFinished = onFinished) {
            onChange(it)
        }
        Box(
            Modifier.width(58.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF242424))
                .border(1.dp, Color(0xFF4A4A4A), RoundedCornerShape(3.dp))
                .padding(vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) { Text(display, color = Color.White, fontSize = 11.sp, maxLines = 1, softWrap = false) }
    }
}

// Reused stroke objects: no Paint/Canvas/Blur allocation per point.
// Main-thread only (gesture handler), so sharing is safe.
private val strokePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG)
private val strokeCanvas = AndroidCanvas()
private var strokeBlurKey: Int = -1
private var strokeBlur: android.graphics.BlurMaskFilter? = null

fun drawStrokeSegment(
    layer: Layer, fromDoc: Offset, toDoc: Offset,
    size: Float, hardness: Float, opacityPct: Float, color: Int, erase: Boolean
) {
    val bmp = layer.bitmap ?: return
    val canvas = strokeCanvas.apply { setBitmap(bmp) }
    val paint = strokePaint.apply {
        xfermode = null; maskFilter = null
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
            val key = (blur * 2).roundToInt()
            if (key != strokeBlurKey) {
                strokeBlurKey = key
                strokeBlur = android.graphics.BlurMaskFilter(
                    blur, android.graphics.BlurMaskFilter.Blur.NORMAL)
            }
            maskFilter = strokeBlur
        }
    }
    canvas.drawLine(
        fromDoc.x - layer.offsetX, fromDoc.y - layer.offsetY,
        toDoc.x - layer.offsetX, toDoc.y - layer.offsetY, paint
    )
}

fun applyGradient(layer: Layer, fg: Int, endColor: Int?) {
    val bmp = layer.bitmap ?: return
    val end = endColor
        ?: AndroidColor.argb(0, AndroidColor.red(fg), AndroidColor.green(fg), AndroidColor.blue(fg))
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
        layer.mask?.let { oldMask ->
            val croppedMask = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
            AndroidCanvas(croppedMask).apply {
                drawColor(AndroidColor.WHITE)
                drawBitmap(oldMask, layer.offsetX - r.left, layer.offsetY - r.top, null)
            }
            layer.mask = croppedMask
        }
        layer.offsetX = if (layer.type == LayerType.TEXT || layer.type == LayerType.SHAPE)
            layer.offsetX - r.left else 0f
        layer.offsetY = if (layer.type == LayerType.TEXT || layer.type == LayerType.SHAPE)
            layer.offsetY - r.top else 0f
    }
    // Saved paths are cropped with the document.
    for (path in doc.paths) {
        path.mask?.let { oldMask ->
            val cropped = Bitmap.createBitmap(cw, ch, Bitmap.Config.ARGB_8888)
            AndroidCanvas(cropped).drawBitmap(oldMask, -r.left, -r.top, null)
            path.mask = cropped
        }
    }
    doc.width = cw; doc.height = ch
}

/**
 * Preview-only mode: the final composite alone, full screen, all editor
 * chrome hidden. Pinch zoom + pan, single tap toggles the minimal floating
 * exit/zoom chip, double-tap toggles Fit / 100%. Back exits preview only
 * (handled by the caller's BackHandler).
 */
@Composable
fun PreviewScreen(
    doc: Document,
    version: Int,
    checkerTile: Bitmap,
    onExit: () -> Unit
) {
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var chrome by remember { mutableStateOf(true) }
    var checker by remember { mutableStateOf(true) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    // Full-resolution composite: exactly what Export produces.
    val image = remember(doc.id, version, doc.width, doc.height) {
        try { doc.composite() } catch (_: OutOfMemoryError) {
            doc.compositePreview(1024)
        }
    }
    fun fitScale(): Float {
        if (viewSize.width == 0 || viewSize.height == 0) return 1f
        return min(
            viewSize.width.toFloat() / doc.width,
            viewSize.height.toFloat() / doc.height
        )
    }
    Box(
        Modifier.fillMaxSize().background(Color(0xFF111111))
            .statusBarsPadding().navigationBarsPadding()
            .onSizeChanged { viewSize = it }
    ) {
        Canvas(
            Modifier.fillMaxSize().clipToBounds().pointerInput(Unit) {
                awaitPointerEventScope {
                    var lastTapTime = 0L
                    while (true) {
                        val downEvent = awaitPointerEvent()
                        val firstDown = downEvent.changes
                            .firstOrNull { it.pressed } ?: continue
                        var pinching = downEvent.changes.count { it.pressed } >= 2
                        var lastPos = firstDown.position
                        var moved = 0f
                        var pinchInitDist = 0f
                        var pinchInitZoom = zoom
                        var pinchInitPan = pan
                        var pinchInitCentroid = Offset.Zero
                        var up = false
                        while (!up) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.isEmpty()) { up = true; break }
                            if (pressed.size >= 2) {
                                val a = pressed[0].position
                                val b = pressed[1].position
                                val dist = hypot(a.x - b.x, a.y - b.y)
                                val centroid = Offset(
                                    (a.x + b.x) / 2f, (a.y + b.y) / 2f
                                )
                                if (!pinching || pinchInitDist == 0f) {
                                    pinching = true
                                    pinchInitDist = dist
                                    pinchInitZoom = zoom
                                    pinchInitPan = pan
                                    pinchInitCentroid = centroid
                                } else if (pinchInitDist > 0f) {
                                    zoom = (pinchInitZoom * dist / pinchInitDist)
                                        .coerceIn(0.25f, 16f)
                                    pan = pinchInitPan + (centroid - pinchInitCentroid)
                                }
                                pressed.forEach { it.consume() }
                                continue
                            }
                            if (pinching) {
                                pressed.forEach { it.consume() }
                                continue
                            }
                            val change = pressed[0]
                            val pos = change.position
                            moved += hypot(pos.x - lastPos.x, pos.y - lastPos.y)
                            if (moved > 6f) pan += pos - lastPos
                            lastPos = pos
                            change.consume()
                        }
                        if (!pinching && moved < 12f) {
                            val now = System.currentTimeMillis()
                            if (now - lastTapTime < 350L) {
                                // Double-tap: Fit <-> 100%
                                val fit = fitScale()
                                val hundred = if (fit > 0f) 1f / fit else 1f
                                if (abs(zoom - 1f) < 0.05f) {
                                    zoom = hundred.coerceIn(0.25f, 16f)
                                } else {
                                    zoom = 1f; pan = Offset.Zero
                                }
                                lastTapTime = 0L
                            } else {
                                chrome = !chrome
                                lastTapTime = now
                            }
                        }
                    }
                }
            }
        ) {
            val fit = min(size.width / doc.width, size.height / doc.height)
            val s = fit * zoom
            val w = doc.width * s
            val h = doc.height * s
            val left = (size.width - w) / 2f + pan.x
            val top = (size.height - h) / 2f + pan.y
            if (checker) {
                drawContext.canvas.nativeCanvas.apply {
                    val paint = AndroidPaint().apply {
                        shader = android.graphics.BitmapShader(
                            checkerTile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT
                        )
                    }
                    save()
                    translate(left, top)
                    drawRect(0f, 0f, w, h, paint)
                    restore()
                }
            }
            drawImage(
                image.asImageBitmap(),
                dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                dstSize = IntSize(
                    w.roundToInt().coerceAtLeast(1), h.roundToInt().coerceAtLeast(1)
                )
            )
            drawRect(
                Color(0xFF4A4A4A), Offset(left, top), Size(w, h),
                style = Stroke(1f)
            )
        }
        if (chrome) {
            Row(
                Modifier.align(Alignment.TopCenter).fillMaxWidth()
                    .background(Color(0xD92B2B2B))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    Modifier.size(42.dp).clip(CircleShape).background(PsPanel2)
                        .clickable { onExit() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, "Exit preview", tint = Color.White,
                        modifier = Modifier.size(20.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(doc.name, color = Color.White, fontSize = 13.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis, softWrap = false)
                    Text(
                        "Preview · ${doc.width} × ${doc.height} px · " +
                            "${(zoom * 100).roundToInt()}%",
                        color = PsMuted, fontSize = 10.sp, maxLines = 1,
                        softWrap = false
                    )
                }
                PsChip("Checker", active = checker) { checker = !checker }
                PsChip("Fit") { zoom = 1f; pan = Offset.Zero }
                PsChip("100%") {
                    val fit = fitScale()
                    if (fit > 0f) zoom = (1f / fit).coerceIn(0.25f, 16f)
                    pan = Offset.Zero
                }
            }
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = 14.dp)
                    .clip(RoundedCornerShape(14.dp)).background(Color(0xD92B2B2B))
                    .padding(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    "နှိပ် = ခလုတ် ဖျောက်/ပြ · နှစ်ချက်နှိပ် = Fit/100% · pinch = zoom",
                    color = PsText, fontSize = 10.sp, lineHeight = 15.sp
                )
            }
        }
    }
}
