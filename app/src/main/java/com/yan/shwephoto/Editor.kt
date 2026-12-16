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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
    var doc by remember { mutableStateOf(initialDoc) }
    var version by remember { mutableIntStateOf(0) }
    val history = remember { History() }
    var tool by remember { mutableStateOf(Tool.BRUSH) }
    var panel by remember { mutableStateOf(Panel.LAYERS) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    var fgColor by remember { mutableStateOf(Color.White) }
    var bgColor by remember { mutableStateOf(Color.Black) }
    var pickerTarget by remember { mutableIntStateOf(0) } // 1=FG, 2=BG
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    var panelHeightDp by remember { mutableFloatStateOf(292f) }
    var brushCursor by remember { mutableStateOf<Offset?>(null) }
    var snapGuideX by remember { mutableStateOf(false) }
    var snapGuideY by remember { mutableStateOf(false) }
    var strokeActive by remember { mutableStateOf(false) }
    // Active-stroke overlay: brush paints here (no full recomposite per move),
    // committed into the target layer/mask on stroke end.
    var overlayBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var overlayVersion by remember { mutableIntStateOf(0) }
    var overlayAlpha by remember { mutableFloatStateOf(1f) }
    var overlayErase by remember { mutableStateOf(false) }
    var overlayTarget by remember { mutableStateOf<Layer?>(null) }
    var overlayIsMask by remember { mutableStateOf(false) }
    val lastPreviewBump = remember { longArrayOf(0L) }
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
    var showFxDialog by remember { mutableStateOf(false) }
    var showMaskDialog by remember { mutableStateOf(false) }

    // Phase 2/3 state
    var selMask by remember { mutableStateOf<SelectionMask?>(null) }
    var selVersion by remember { mutableIntStateOf(0) }
    var selectMode by remember { mutableStateOf(SelectMode.LASSO) }
    var tolerance by remember { mutableFloatStateOf(32f) }
    var featherAmt by remember { mutableFloatStateOf(0f) }
    var healing by remember { mutableStateOf(false) }
    var cloneSource by remember { mutableStateOf<Offset?>(null) }
    var cloneSetSource by remember { mutableStateOf(false) }
    var shapeKind by remember { mutableStateOf(ShapeKind.RECT) }
    var shapeRect by remember { mutableStateOf<RectF?>(null) }
    var warpBulge by remember { mutableFloatStateOf(0f) }
    var warpTwist by remember { mutableFloatStateOf(0f) }
    var liquifySize by remember { mutableFloatStateOf(120f) }
    var liquifyStrength by remember { mutableFloatStateOf(60f) }
    var maskEdit by remember { mutableStateOf(false) }
    var maskPaintWhite by remember { mutableStateOf(false) }
    var channelView by remember { mutableIntStateOf(0) }
    var recentColors by remember { mutableStateOf(listOf<Color>()) }
    var bgMode by remember { mutableStateOf(BgMode.REMOVE) }
    var bgTolerance by remember { mutableFloatStateOf(36f) }
    var bgFeather by remember { mutableFloatStateOf(2f) }
    var bgOriginal by remember { mutableStateOf<Bitmap?>(null) }
    var lassoPoints by remember { mutableStateOf(listOf<Pair<Float, Float>>()) }
    // v0.4.0: collapsible chrome, preview mode, tool upgrades
    var toolBarVisible by remember { mutableStateOf(true) }
    var dockVisible by remember { mutableStateOf(true) }
    var previewMode by remember { mutableStateOf(false) }
    var autoSelect by remember { mutableStateOf(true) }
    var brushSmoothing by remember { mutableFloatStateOf(35f) }
    // Pending Transform session (Apply keeps, Cancel restores these values)
    var transformOrig by remember { mutableStateOf<FloatArray?>(null) }
    var transformLayerId by remember { mutableStateOf<String?>(null) }
    var transformHistoryPushed by remember { mutableStateOf(false) }

    fun setFg(c: Color) {
        fgColor = c
        recentColors = (listOf(c) + recentColors.filter { it != c }).take(8)
    }
    fun setBg(c: Color) {
        bgColor = c
        recentColors = (listOf(c) + recentColors.filter { it != c }).take(8)
    }
    fun bump() { version++ }
    /** Recomposite at most every [minIntervalMs] during a drag; caller bumps
     *  once more on gesture end so the final frame is always exact. */
    fun bumpThrottled(minIntervalMs: Long = 24L) {
        val now = System.currentTimeMillis()
        if (now - lastPreviewBump[0] >= minIntervalMs) {
            lastPreviewBump[0] = now
            version++
        }
    }
    /** In-app snackbar-style message (short, above the panel) instead of Toast. */
    fun toast(msg: String) { message = msg }

    /** Run a heavy op on Default with the busy indicator; always clears busy,
     *  even on failure, so the canvas can never stay blocked. */
    fun runBusy(label: String, block: suspend () -> Unit) {
        if (busy != null) return
        busy = label
        scope.launch {
            try { block() } catch (_: Exception) {
                toast("လုပ်ဆောင်မှု မအောင်မြင်ပါ")
            } catch (_: OutOfMemoryError) {
                toast("Memory မလုံလောက်ပါ — document သေးအောင် လုပ်ကြည့်ပါ")
            } finally { busy = null }
        }
    }

    fun beginOverlay(target: Layer, isMask: Boolean, erase: Boolean, alpha: Float) {
        var bmp = overlayBitmap
        if (bmp == null || bmp.width != doc.width || bmp.height != doc.height) {
            bmp = Bitmap.createBitmap(doc.width, doc.height, Bitmap.Config.ARGB_8888)
            overlayBitmap = bmp
        } else {
            bmp.eraseColor(0)
        }
        overlayTarget = target
        overlayIsMask = isMask
        overlayErase = erase
        overlayAlpha = alpha.coerceIn(0f, 1f)
        overlayVersion++
    }

    fun commitOverlay() {
        val bmp = overlayBitmap
        val target = overlayTarget
        if (bmp != null && target != null) {
            val dest = if (overlayIsMask) target.mask else target.bitmap
            if (dest != null) {
                val paint = AndroidPaint(AndroidPaint.FILTER_BITMAP_FLAG).apply {
                    this.alpha = (overlayAlpha * 255f).roundToInt().coerceIn(0, 255)
                    if (overlayErase) {
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
                    }
                }
                AndroidCanvas(dest).drawBitmap(bmp, -target.offsetX, -target.offsetY, paint)
            }
            bmp.eraseColor(0)
        }
        overlayTarget = null
        overlayVersion++
    }

    fun clearSelectionMask() {
        selMask = null; selection = null; lassoPoints = emptyList(); selVersion++
    }

    /** Central layer selection: switching layers cleanly exits the previous
     *  layer's mask-edit / clone-source / bg-refine / transform states, and
     *  commits any in-flight stroke overlay first. id=null deselects. */
    fun selectLayer(id: String?, announce: Boolean = false) {
        if (overlayTarget != null) commitOverlay()
        if (doc.selectedId != id) {
            maskEdit = false
            cloneSource = null
            cloneSetSource = false
            bgOriginal = null
            transformOrig = null
            transformLayerId = null
            transformHistoryPushed = false
        }
        doc.selectedId = id
        doc.validateSelection()
        if (announce) {
            val sel = doc.selected()
            toast(
                if (sel != null) "Layer ရွေးပြီးပါပြီ: ${sel.name}"
                else "Layer ရွေးဖြုတ်ပြီးပါပြီ — Layers မှာ နှိပ်ပြီး ပြန်ရွေးနိုင်ပါတယ်"
            )
        }
        bump()
    }

    fun deselectLayer() = selectLayer(null, announce = true)

    /** Why the current tool cannot act on the selected layer, or null if OK.
     *  Shown as a clear Burmese hint instead of silently doing nothing. */
    fun rasterTargetProblem(): String? {
        val sel = doc.selected()
            ?: return "Layer ရွေးမထားပါ — Layers panel မှာ layer တစ်ခု အရင်ရွေးပါ"
        if (sel.locked) return "\"${sel.name}\" က lock ချထားပါတယ် — lock ခလုတ် နှိပ်ပြီး ဖွင့်ပါ"
        return when (sel.type) {
            LayerType.TEXT, LayerType.SHAPE, LayerType.ADJUSTMENT, LayerType.GROUP ->
                "\"${sel.name}\" (${sel.typeLabel()}) ပေါ် တိုက်ရိုက် ဆေးဆွဲလို့ မရပါ — " +
                    "Paint layer အသစ် (+) ထည့်ပြီး အဲဒီပေါ် ဆွဲပါ"
            else -> if (sel.bitmap == null) "ဒီ layer မှာ ပုံ မရှိပါ" else null
        }
    }

    fun applyFeatherToSelection() {
        val m = selMask
        if (m != null && featherAmt > 0f && busy == null) {
            val amount = featherAmt.roundToInt()
            runBusy("Feather…") {
                withContext(Dispatchers.Default) { m.feather(amount) }
                selVersion++
                toast("Feather $amount px အသုံးချပြီးပါပြီ")
            }
        }
    }

    // Display-resolution preview composite; full resolution is rendered only
    // on export / PSD / share.
    val composite = remember(version, doc.id, doc.width, doc.height) {
        try { doc.compositePreview(1024) } catch (_: OutOfMemoryError) {
            Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        }
    }
    LaunchedEffect(message) {
        if (message != null) {
            delay(2300)
            message = null
        }
    }
    val displayBitmap = remember(composite, channelView) {
        if (channelView == 0) composite else channelPreview(composite, channelView)
    }
    val checkerTile = remember {
        Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888).apply {
            val c = AndroidCanvas(this)
            val paint = AndroidPaint()
            paint.color = AndroidColor.rgb(58, 58, 58)
            c.drawRect(0f, 0f, 20f, 20f, paint)
            paint.color = AndroidColor.rgb(42, 42, 42)
            c.drawRect(0f, 0f, 10f, 10f, paint)
            c.drawRect(10f, 10f, 20f, 20f, paint)
        }
    }
    val selectionEdges = remember(selVersion, selMask) {
        selMask?.edgePoints(step = max(4, doc.width / 260)) ?: emptyList()
    }

    // Autosave draft: long debounce, paused during strokes so it never janks
    // painting; snapshot is copied first, file writing happens on IO.
    LaunchedEffect(version, strokeActive) {
        if (version == 0 || strokeActive) return@LaunchedEffect
        delay(3500)
        val snapshot = doc.deepCopy()
        withContext(Dispatchers.IO) { saveProject(context, snapshot) }
    }
    // Save when leaving the editor (back / process death path) so Recent
    // Files always holds the latest state.
    val latestDoc by rememberUpdatedState(doc)
    DisposableEffect(Unit) {
        onDispose {
            val snapshot = latestDoc.deepCopy()
            // Fresh scope: the composition scope is already being cancelled.
            CoroutineScope(Dispatchers.IO).launch { saveProject(context, snapshot) }
        }
    }
    // Switching tools mid-stroke: commit the overlay, drop half-drawn lasso.
    LaunchedEffect(tool) {
        if (overlayTarget != null) { commitOverlay(); bump() }
        if (tool != Tool.LASSO) lassoPoints = emptyList()
        if (tool != Tool.TRANSFORM && transformOrig != null) {
            // Leaving Transform applies it (Cancel only while in the tool).
            transformOrig = null; transformLayerId = null
            transformHistoryPushed = false
        }
        brushCursor = null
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
                    doc.layers.add(layer)
                    selectLayer(layer.id)
                }
            }
        }
    }

    /** Raster layer the brush/eraser/gradient may paint on, or null.
     *  Never silently creates/selects a different layer (that confused
     *  selection in v0.3); callers show rasterTargetProblem() as a hint. */
    fun ensurePaintLayer(): Layer? {
        if (rasterTargetProblem() != null) return null
        return doc.selected()
    }

    fun clearStaleSelection() {
        val m = selMask
        if (m != null && (m.width != doc.width || m.height != doc.height)) {
            clearSelectionMask()
        }
        if (overlayTarget != null) commitOverlay()
        doc.validateSelection()
    }
    /** After undo/redo/history-jump/canvas-transform the marching-ants
     *  selection no longer matches the document: clear it, exit edit modes. */
    fun afterDocReplaced() {
        clearSelectionMask()
        cropRect = null
        maskEdit = false
        cloneSource = null; cloneSetSource = false
        bgOriginal = null
        transformOrig = null; transformLayerId = null; transformHistoryPushed = false
        if (overlayTarget != null) commitOverlay()
        doc.validateSelection()
        bump()
    }
    fun doUndo() {
        if (busy != null) { toast("လုပ်ဆောင်နေဆဲပါ — ပြီးမှ Undo လုပ်ပါ"); return }
        val prev = history.undo(doc)
        if (prev != null) {
            doc = prev; afterDocReplaced()
        } else toast("Undo လုပ်စရာ မရှိတော့ပါ")
    }
    fun doRedo() {
        if (busy != null) { toast("လုပ်ဆောင်နေဆဲပါ — ပြီးမှ Redo လုပ်ပါ"); return }
        val next = history.redo(doc)
        if (next != null) {
            doc = next; afterDocReplaced()
        } else toast("Redo လုပ်စရာ မရှိတော့ပါ")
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


    // --- selection actions (shared by options bar + floating action bar) ----
    fun selectionProblem(): String? {
        if (selMask == null || selMask!!.isEmpty())
            return "အရင် selection လုပ်ပါ (Marquee / Lasso / Wand)"
        return rasterTargetProblem()
    }
    fun fillSelection() {
        val problem = selectionProblem()
        val sel = doc.selected(); val m = selMask
        if (problem == null && sel?.bitmap != null && m != null) {
            history.push(doc, "Fill selection")
            val color = fgColor.toArgb()
            runBusy("Fill…") {
                withContext(Dispatchers.Default) {
                    selectionFill(sel, m, color, delete = false)
                }
                bump()
            }
        } else toast(problem ?: "Selection + raster layer လိုပါတယ်")
    }
    fun deleteSelectionPixels() {
        val problem = selectionProblem()
        val sel = doc.selected(); val m = selMask
        if (problem == null && sel?.bitmap != null && m != null) {
            history.push(doc, "Delete selection")
            runBusy("Delete…") {
                withContext(Dispatchers.Default) {
                    selectionFill(sel, m, 0, delete = true)
                }
                bump()
            }
        } else toast(problem ?: "Selection + raster layer လိုပါတယ်")
    }
    fun copySelectionToLayer() {
        val sel = doc.selected(); val m = selMask
        if (sel != null && m != null && !m.isEmpty()) {
            runBusy("Copy selection…") {
                val newLayer = withContext(Dispatchers.Default) {
                    selectionToLayer(doc, sel, m)
                }
                if (newLayer != null) {
                    history.push(doc, "Copy selection to layer")
                    val idx = doc.layers.indexOf(sel)
                    doc.layers.add((idx + 1).coerceIn(0, doc.layers.size), newLayer)
                    selectLayer(newLayer.id)
                    toast("Selection ကို layer အသစ် လုပ်ပြီးပါပြီ")
                } else toast("Raster layer ရွေးထားဖို့ လိုပါတယ်")
            }
        } else toast("Selection အရင် လုပ်ပါ")
    }
    fun invertSelection() {
        val m = selMask ?: SelectionMask(doc.width, doc.height).also { selMask = it }
        m.invert(); selVersion++
    }
    fun applyCropNow() {
        val r = cropRect
        if (r != null && r.width() >= 16 && r.height() >= 16) {
            history.push(doc, "Crop")
            runBusy("Crop…") {
                withContext(Dispatchers.Default) { applyCrop(doc, r) }
                cropRect = null
                clearSelectionMask()
                zoom = 1f; pan = Offset.Zero
                doc.validateSelection()
                bump()
            }
        } else toast("Crop ဧရိယာ အရင် ဆွဲရွေးပါ")
    }

    // --- pending Transform session -------------------------------------------
    fun beginTransformIfNeeded(sel: Layer) {
        if (transformLayerId != sel.id || transformOrig == null) {
            transformLayerId = sel.id
            transformOrig = floatArrayOf(
                sel.offsetX, sel.offsetY, sel.rotation, sel.scaleX, sel.scaleY
            )
            transformHistoryPushed = false
        }
        if (!transformHistoryPushed) {
            history.push(doc, "Transform layer")
            transformHistoryPushed = true
        }
    }
    fun applyTransformSession() {
        transformOrig = null; transformLayerId = null; transformHistoryPushed = false
        toast("Transform အတည်ပြုပြီးပါပြီ")
        bump()
    }
    fun cancelTransformSession() {
        val sel = doc.selected()
        val orig = transformOrig
        if (sel != null && orig != null && transformLayerId == sel.id) {
            sel.offsetX = orig[0]; sel.offsetY = orig[1]
            sel.rotation = orig[2]; sel.scaleX = orig[3]; sel.scaleY = orig[4]
            if (transformHistoryPushed) history.discardLastUndo()
            toast("Transform ပယ်ဖျက်ပြီး မူလအတိုင်း ပြန်ထားပြီးပါပြီ")
        } else toast("ပယ်ဖျက်စရာ Transform မရှိပါ")
        transformOrig = null; transformLayerId = null; transformHistoryPushed = false
        bump()
    }
    fun resetTransformSession() {
        val sel = doc.selected()
        if (sel == null) { toast("Layer ရွေးမထားပါ — Layers မှာ အရင်ရွေးပါ"); return }
        beginTransformIfNeeded(sel)
        sel.rotation = 0f; sel.scaleX = 1f; sel.scaleY = 1f
        bump()
    }

    /** Topmost visible layer whose content is under [docPos] (Move auto-select). */
    fun topLayerAt(docPos: Offset): Layer? {
        for (layer in doc.layers.asReversed()) {
            if (!layer.visible) continue
            if (layer.type == LayerType.GROUP || layer.type == LayerType.ADJUSTMENT) continue
            val group = doc.groupOf(layer)
            if (group != null && !group.visible) continue
            val b = layer.bounds(doc.width, doc.height)
            if (!b.contains(docPos.x, docPos.y)) continue
            val bmp = layer.bitmap
            if (bmp != null && layer.type != LayerType.TEXT && layer.type != LayerType.SHAPE) {
                // Sample alpha (rotation ignored for hit-test; bounds already checked)
                val lx = ((docPos.x - b.left) / b.width().coerceAtLeast(1f) * bmp.width)
                    .roundToInt().coerceIn(0, bmp.width - 1)
                val ly = ((docPos.y - b.top) / b.height().coerceAtLeast(1f) * bmp.height)
                    .roundToInt().coerceIn(0, bmp.height - 1)
                try {
                    if (AndroidColor.alpha(bmp.getPixel(lx, ly)) < 16) continue
                } catch (_: Exception) { }
            }
            return layer
        }
        return null
    }

    fun nudgeSelected(dx: Float, dy: Float) {
        val sel = doc.selected()
        if (sel == null) { toast("Layer ရွေးမထားပါ — Layers မှာ အရင်ရွေးပါ"); return }
        if (sel.locked) { toast("\"${sel.name}\" lock ချထားပါတယ်"); return }
        history.push(doc, "Nudge layer")
        sel.offsetX += dx; sel.offsetY += dy
        doc.layers.forEach { other ->
            if (other.id != sel.id && !other.locked &&
                ((sel.linked && other.linked) ||
                    (sel.type == LayerType.GROUP && other.groupId == sel.id))
            ) {
                other.offsetX += dx; other.offsetY += dy
            }
        }
        bump()
    }

    val density = LocalDensity.current.density
    val toolBarWidth by animateDpAsState(
        if (toolBarVisible) 46.dp else 0.dp, label = "toolBarWidth"
    )
    val dockWidth by animateDpAsState(
        if (dockVisible) 44.dp else 0.dp, label = "dockWidth"
    )

    BackHandler(enabled = previewMode) { previewMode = false }
    BackHandler(enabled = !previewMode) {
        when {
            busy != null -> toast("လုပ်ဆောင်နေဆဲပါ — ပြီးမှ ထွက်ပါ")
            maskEdit -> { maskEdit = false; toast("Mask Edit ပိတ်ပြီးပါပြီ") }
            selMask?.isEmpty() == false -> clearSelectionMask()
            cropRect != null -> cropRect = null
            else -> {
                val snapshot = doc.deepCopy()
                scope.launch(Dispatchers.IO) { saveProject(context, snapshot) }
                onBack()
            }
        }
    }

    if (previewMode) {
        PreviewScreen(
            doc = doc, version = version, checkerTile = checkerTile,
            onExit = { previewMode = false }
        )
        return
    }

    Column(
        Modifier.fillMaxSize().background(PsPanel)
            .statusBarsPadding().navigationBarsPadding().background(PsBg)
    ) {
        // ---- Top bar --------------------------------------------------------
        Row(
            Modifier.fillMaxWidth().background(PsPanel)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(40.dp).clickable {
                    val snapshot = doc.deepCopy()
                    scope.launch(Dispatchers.IO) { saveProject(context, snapshot) }
                    onBack()
                },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.ArrowBack, "Back", tint = PsMuted,
                    modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(2.dp))
            Box(
                Modifier.size(24.dp).clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF001E36)).border(1.dp, PsBlue, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) { Text("S", color = PsBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(doc.name, color = Color(0xFFEEEEEE), fontSize = 13.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, softWrap = false)
                Text("${doc.width} × ${doc.height} · RGB/8", color = PsMuted,
                    fontSize = 10.sp, maxLines = 1, softWrap = false)
            }
            Box(
                Modifier.size(40.dp)
                    .clickable(enabled = history.canUndo && busy == null) { doUndo() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.Undo, "Undo",
                    tint = if (history.canUndo && busy == null) PsText else Color(0xFF4D4D4D),
                    modifier = Modifier.size(20.dp))
            }
            Box(
                Modifier.size(40.dp)
                    .clickable(enabled = history.canRedo && busy == null) { doRedo() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.Redo, "Redo",
                    tint = if (history.canRedo && busy == null) PsText else Color(0xFF4D4D4D),
                    modifier = Modifier.size(20.dp))
            }
            Box(
                Modifier.size(40.dp).clickable { previewMode = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Fullscreen, "Preview only", tint = PsText,
                    modifier = Modifier.size(21.dp))
            }
            Spacer(Modifier.width(2.dp))
            Box(
                Modifier.clip(RoundedCornerShape(5.dp)).background(PsBlue)
                    .clickable {
                        if (doc.layers.none { it.visible && it.type != LayerType.GROUP }) {
                            toast("Export လုပ်ဖို့ visible layer လိုပါတယ်")
                        } else showExportDialog = true
                    }
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) { Text("Export", color = Color(0xFF06121D), fontWeight = FontWeight.Bold, fontSize = 12.sp) }
            Spacer(Modifier.width(4.dp))
        }

        // ---- Options bar ----------------------------------------------------
        OptionsBar(
            tool = tool, fgColor = fgColor, onFgColor = { setFg(it) },
            bgColor = bgColor, onOpenColorPicker = { pickerTarget = 1 },
            textSize = doc.selected()?.takeIf { it.type == LayerType.TEXT }?.textSize ?: 96f,
            hasTextLayer = doc.selected()?.type == LayerType.TEXT,
            onTextSizeStart = { history.push(doc, "Text size") },
            onTextSize = { v ->
                doc.selected()?.takeIf { it.type == LayerType.TEXT }?.let {
                    it.textSize = v; bumpThrottled(16)
                }
            },
            brushSize = brushSize, onBrushSize = { brushSize = it },
            brushHardness = brushHardness, onBrushHardness = { brushHardness = it },
            brushOpacity = brushOpacity, onBrushOpacity = { brushOpacity = it },
            brushFlow = brushFlow, onBrushFlow = { brushFlow = it },
            brushSmoothing = brushSmoothing, onBrushSmoothing = { brushSmoothing = it },
            autoSelect = autoSelect, onAutoSelect = { autoSelect = it },
            onNudge = { dx, dy -> nudgeSelected(dx, dy) },
            zoom = zoom,
            onZoomIn = { zoom = (zoom * 1.25f).coerceAtMost(8f) },
            onZoomOut = { zoom = (zoom / 1.25f).coerceAtLeast(0.1f) },
            onZoomFit = { zoom = 1f; pan = Offset.Zero },
            onZoom100 = {
                val fit = fitScale()
                if (fit > 0f) zoom = (1f / fit).coerceIn(0.1f, 8f)
                pan = Offset.Zero
            },
            selection = selMask?.bounds() ?: selection,
            onFillSelection = { fillSelection() },
            onDeleteSelection = { deleteSelectionPixels() },
            cropRatio = cropRatio, onCropRatio = { cropRatio = it },
            hasCrop = cropRect != null,
            onApplyCrop = { applyCropNow() },
            onCancelCrop = { cropRect = null; toast("Crop ပယ်ဖျက်ပြီးပါပြီ") },
            gradientToTransparent = gradientToTransparent,
            onGradientToTransparent = { gradientToTransparent = it },
            onApplyGradient = {
                val layer = ensurePaintLayer()
                if (layer?.bitmap != null) {
                    history.push(doc, "Gradient")
                    applyGradient(
                        layer, fgColor.toArgb(),
                        if (gradientToTransparent) null else bgColor.toArgb()
                    )
                    bump()
                } else toast(rasterTargetProblem() ?: "Raster layer ရွေးထားဖို့ လိုပါတယ်")
            },
            onEditText = {
                if (doc.selected()?.type == LayerType.TEXT) showTextDialog = true
                else toast("Text layer ရွေးပါ၊ ဒါမှမဟုတ် Canvas ပေါ် နှိပ်ပြီး စာသား အသစ် ထည့်ပါ")
            },
            settings = settings, onSettingsChange = onSettingsChange,
            selectMode = selectMode, onSelectMode = { selectMode = it },
            tolerance = tolerance, onTolerance = { tolerance = it },
            featherAmt = featherAmt, onFeather = { featherAmt = it },
            onApplyFeather = { applyFeatherToSelection() },
            hasSelection = selMask?.isEmpty() == false,
            onInvertSelection = { invertSelection() },
            onSelectAll = {
                val m = SelectionMask(doc.width, doc.height).apply { selectAll() }
                selMask = m; selection = RectF(0f, 0f, doc.width.toFloat(), doc.height.toFloat())
                selVersion++
            },
            onClearSelection = { clearSelectionMask() },
            onCopySelection = { copySelectionToLayer() },
            healing = healing, onHealing = { healing = it },
            cloneSetSource = cloneSetSource, onCloneSetSource = { cloneSetSource = it },
            hasCloneSource = cloneSource != null,
            shapeKind = shapeKind, onShapeKind = { shapeKind = it },
            warpBulge = warpBulge, onWarpBulge = { warpBulge = it },
            warpTwist = warpTwist, onWarpTwist = { warpTwist = it },
            onApplyWarp = {
                val problem = rasterTargetProblem()
                val sel = doc.selected()
                if (problem == null && sel?.bitmap != null) {
                    history.push(doc, "Warp")
                    val src = sel.bitmap!!
                    val bulge = warpBulge; val twist = warpTwist
                    runBusy("Warp…") {
                        sel.bitmap = withContext(Dispatchers.Default) {
                            warpBitmap(src, bulge, twist)
                        }
                        warpBulge = 0f; warpTwist = 0f
                        bump()
                        toast("Warp အသုံးချပြီးပါပြီ")
                    }
                } else toast(problem ?: "Raster layer ရွေးထားဖို့ လိုပါတယ်")
            },
            onResetWarp = {
                warpBulge = 0f; warpTwist = 0f
                toast("Warp slider တွေ reset လုပ်ပြီးပါပြီ")
            },
            liquifySize = liquifySize, onLiquifySize = { liquifySize = it },
            liquifyStrength = liquifyStrength, onLiquifyStrength = { liquifyStrength = it },
            maskEdit = maskEdit, maskPaintWhite = maskPaintWhite,
            onMaskPaintWhite = { maskPaintWhite = it },
            recentColors = recentColors,
            bgMode = bgMode, onBgMode = { bgMode = it },
            bgTolerance = bgTolerance, onBgTolerance = { bgTolerance = it },
            bgFeather = bgFeather, onBgFeather = { bgFeather = it },
            onRotateLayer = { deg ->
                val sel = doc.selected()
                if (sel == null) toast("Layer ရွေးမထားပါ — Layers မှာ အရင်ရွေးပါ")
                else { beginTransformIfNeeded(sel); sel.rotation += deg; bump() }
            },
            onScaleLayer = { f ->
                val sel = doc.selected()
                if (sel == null) toast("Layer ရွေးမထားပါ — Layers မှာ အရင်ရွေးပါ")
                else {
                    beginTransformIfNeeded(sel)
                    sel.scaleX = (sel.scaleX * f).let {
                        if (it >= 0) it.coerceIn(0.05f, 8f) else it.coerceIn(-8f, -0.05f)
                    }
                    sel.scaleY = (sel.scaleY * f).let {
                        if (it >= 0) it.coerceIn(0.05f, 8f) else it.coerceIn(-8f, -0.05f)
                    }
                    bump()
                }
            },
            onFlipLayer = { horizontal ->
                val sel = doc.selected()
                if (sel == null) toast("Layer ရွေးမထားပါ — Layers မှာ အရင်ရွေးပါ")
                else {
                    beginTransformIfNeeded(sel)
                    if (horizontal) sel.scaleX = -sel.scaleX else sel.scaleY = -sel.scaleY
                    bump()
                }
            },
            onApplyTransform = { applyTransformSession() },
            onCancelTransform = { cancelTransformSession() },
            onResetTransform = { resetTransformSession() }
        )

        // ---- Workspace ------------------------------------------------------
        Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
        Row(Modifier.fillMaxSize()) {
            // Left tool bar (opaque, canvas can never draw over it).
            // Collapsible: width animates to 0, canvas takes the full width.
            Box(
                Modifier.width(toolBarWidth).fillMaxHeight()
                    .background(Color(0xFF2E2E2E)).clipToBounds()
            ) {
            Column(
                Modifier.width(46.dp).fillMaxHeight().background(Color(0xFF2E2E2E))
            ) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState())
                ) {
                    Tool.entries.forEach { t ->
                        val active = tool == t
                        Box(
                            Modifier.fillMaxWidth().height(44.dp)
                                .background(if (active) Color(0xFF454545) else Color.Transparent)
                                .combinedClickable(
                                    onClick = { tool = t },
                                    onLongClick = { tool = t; toast(t.label) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (active) Box(
                                Modifier.align(Alignment.CenterStart).width(3.dp).fillMaxHeight()
                                    .background(PsBlue)
                            )
                            Icon(t.icon, t.label,
                                tint = if (active) Color.White else Color(0xFFCFCFCF),
                                modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(PsLine))
                // Foreground / background swatches (Photoshop style)
                Box(
                    Modifier.fillMaxWidth().height(58.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.size(26.dp).offset(x = 7.dp, y = 7.dp)
                            .clip(RoundedCornerShape(3.dp)).background(bgColor)
                            .border(1.dp, Color(0xFF888888), RoundedCornerShape(3.dp))
                            .clickable { pickerTarget = 2 }
                    )
                    Box(
                        Modifier.size(26.dp).offset(x = (-7).dp, y = (-7).dp)
                            .clip(RoundedCornerShape(3.dp)).background(fgColor)
                            .border(1.dp, Color(0xFF888888), RoundedCornerShape(3.dp))
                            .clickable { pickerTarget = 1 }
                    )
                    Icon(
                        Icons.Filled.SwapHoriz, "Swap FG/BG", tint = PsMuted,
                        modifier = Modifier.align(Alignment.TopEnd).size(16.dp)
                            .clickable {
                                val old = fgColor; fgColor = bgColor; bgColor = old
                            }
                    )
                }
            }
            }

            // Canvas stage — strictly clipped to its bounds so artwork can
            // never paint over the tool bar / dock when zoomed or panned.
            Box(
                Modifier.weight(1f).fillMaxHeight().background(PsStage).clipToBounds()
                    .onSizeChanged { canvasSize = it }
            ) {
                Canvas(
                    Modifier.fillMaxSize().clipToBounds().pointerInput(tool, doc.id) {
                        awaitPointerEventScope {
                            while (true) {
                                val downEvent = awaitPointerEvent()
                                val firstDown = downEvent.changes
                                    .firstOrNull { it.pressed } ?: continue
                                // A gesture that starts with 2+ fingers is pinch-only.
                                var pinching = downEvent.changes.count { it.pressed } >= 2
                                val startPos = firstDown.position
                                var lastPos = startPos
                                var lastDoc = toDoc(startPos)
                                val startDoc = lastDoc
                                var moved = 0f
                                val downTime = System.currentTimeMillis()
                                var smoothDoc: Offset? = null
                                var hintShown = false
                                var autoSelectDone = false
                                var strokeStarted = false
                                var strokeSnapshot: Bitmap? = null
                                var compositeSnapshot: Bitmap? = null
                                var lastSnapshotRefresh = 0L
                                // Pinch state (captured when the 2nd finger lands)
                                var pinchInitDist = 0f
                                var pinchInitZoom = zoom
                                var pinchInitPan = pan
                                var pinchInitCentroid = Offset.Zero
                                strokeActive = true
                                if (tool == Tool.BRUSH || tool == Tool.ERASER ||
                                    tool == Tool.CLONE || tool == Tool.WARP ||
                                    tool == Tool.BGREMOVE || tool == Tool.EYEDROPPER
                                ) brushCursor = startPos

                                fun isTopVisible(layer: Layer): Boolean =
                                    doc.layers.lastOrNull {
                                        it.visible && it.type != LayerType.GROUP
                                    }?.id == layer.id

                                fun moveLinkedOthers(sel: Layer, dx: Float, dy: Float) {
                                    doc.layers.forEach { other ->
                                        if (other.id != sel.id && !other.locked &&
                                            ((sel.linked && other.linked) ||
                                                (sel.type == LayerType.GROUP && other.groupId == sel.id))
                                        ) {
                                            other.offsetX += dx
                                            other.offsetY += dy
                                        }
                                    }
                                }

                                fun beginStrokeIfNeeded() {
                                    if (strokeStarted) return
                                    val problem = when (tool) {
                                        Tool.BRUSH, Tool.ERASER -> when {
                                            maskEdit && doc.selected()?.mask != null -> null
                                            maskEdit ->
                                                "Mask Edit ဖွင့်ထားပေမယ့် ဒီ layer မှာ mask မရှိပါ — " +
                                                    "Mask Edit ပိတ်ပါ၊ ဒါမှမဟုတ် mask ထည့်ပါ"
                                            else -> rasterTargetProblem()
                                        }
                                        Tool.CLONE -> when {
                                            rasterTargetProblem() != null ->
                                                rasterTargetProblem()
                                            !cloneSetSource && cloneSource == null ->
                                                "အရင် Set Source နှိပ်ပြီး source point ရွေးပါ"
                                            else -> null
                                        }
                                        Tool.BGREMOVE -> when {
                                            rasterTargetProblem() != null ->
                                                rasterTargetProblem()
                                            bgMode == BgMode.REMOVE ->
                                                "နောက်ခံကို တစ်ချက်နှိပ်ပါ (ဆွဲရမှာ မဟုတ်ပါ)"
                                            else -> null
                                        }
                                        Tool.WARP -> rasterTargetProblem()
                                        else -> null
                                    }
                                    if (problem != null) {
                                        if (!hintShown) { hintShown = true; toast(problem) }
                                        return
                                    }
                                    strokeStarted = true
                                    when (tool) {
                                        Tool.BRUSH -> history.push(doc, if (maskEdit) "Paint mask" else "Brush")
                                        Tool.ERASER -> history.push(doc, "Eraser")
                                        Tool.MOVE -> history.push(doc, "Move layer")
                                        Tool.CLONE -> history.push(doc, if (healing) "Healing brush" else "Clone stamp")
                                        Tool.WARP -> history.push(doc, "Liquify")
                                        Tool.BGREMOVE -> history.push(doc, "Background refine")
                                        else -> {}
                                    }
                                    val sel = doc.selected()
                                    strokeSnapshot = sel?.bitmap
                                        ?.copy(Bitmap.Config.ARGB_8888, true)
                                    if (tool == Tool.LASSO && selectMode == SelectMode.QUICK) {
                                        compositeSnapshot = doc.composite()
                                        if (selMask == null || selMask!!.width != doc.width ||
                                            selMask!!.height != doc.height
                                        ) {
                                            selMask = SelectionMask(doc.width, doc.height)
                                        }
                                    }
                                    if (tool == Tool.BGREMOVE && bgOriginal == null) {
                                        bgOriginal = sel?.bitmap
                                            ?.copy(Bitmap.Config.ARGB_8888, true)
                                    }
                                    // Brush/eraser/mask paint into the overlay when
                                    // the target is the top layer: zero recomposite
                                    // per move, commit on stroke end.
                                    if (tool == Tool.BRUSH || tool == Tool.ERASER) {
                                        if (maskEdit && sel?.mask != null) {
                                            beginOverlay(
                                                sel, isMask = true, erase = false,
                                                alpha = brushOpacity / 100f
                                            )
                                        } else {
                                            val layer = ensurePaintLayer()
                                            if (layer != null && isTopVisible(layer)) {
                                                beginOverlay(
                                                    layer, isMask = false,
                                                    erase = tool == Tool.ERASER,
                                                    alpha = brushOpacity * brushFlow / 10000f
                                                )
                                            }
                                        }
                                    }
                                }

                                var up = false
                                while (!up) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) { up = true; break }
                                    if (pressed.size >= 2) {
                                        // Two fingers: pinch zoom/pan ONLY. The tool
                                        // never receives these moves.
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
                                                .coerceIn(0.1f, 8f)
                                            pan = pinchInitPan + (centroid - pinchInitCentroid)
                                        }
                                        pressed.forEach { it.consume() }
                                        continue
                                    }
                                    // After a pinch, ignore the remaining finger
                                    // until everything lifts (no zoom/move drift).
                                    if (pinching) {
                                        pressed.forEach { it.consume() }
                                        continue
                                    }
                                    val change = pressed[0]
                                    val pos = change.position
                                    val docPos = toDoc(pos)
                                    moved += hypot(pos.x - lastPos.x, pos.y - lastPos.y)
                                    if (brushCursor != null) brushCursor = pos
                                    when (tool) {
                                        Tool.HAND -> pan += pos - lastPos

                                        Tool.EYEDROPPER -> {
                                            brushCursor = pos
                                            val nowMs = System.currentTimeMillis()
                                            if (nowMs - lastSnapshotRefresh > 80L &&
                                                docPos.x >= 0f && docPos.y >= 0f &&
                                                docPos.x < doc.width && docPos.y < doc.height
                                            ) {
                                                lastSnapshotRefresh = nowMs
                                                val fresh = doc.compositePreview(512)
                                                val fx = (docPos.x / doc.width * fresh.width)
                                                    .roundToInt().coerceIn(0, fresh.width - 1)
                                                val fy = (docPos.y / doc.height * fresh.height)
                                                    .roundToInt().coerceIn(0, fresh.height - 1)
                                                setFg(Color(fresh.getPixel(fx, fy)))
                                            }
                                        }
                                        Tool.MOVE -> {
                                            if (moved > 2f) {
                                                if (autoSelect && !autoSelectDone) {
                                                    autoSelectDone = true
                                                    val hit = topLayerAt(startDoc)
                                                    if (hit != null &&
                                                        hit.id != doc.selectedId
                                                    ) {
                                                        selectLayer(hit.id, announce = true)
                                                    }
                                                }
                                                val sel = doc.selected()
                                                if (sel != null && !sel.locked) {
                                                    beginStrokeIfNeeded()
                                                    val dx = docPos.x - lastDoc.x
                                                    val dy = docPos.y - lastDoc.y
                                                    sel.offsetX += dx
                                                    sel.offsetY += dy
                                                    moveLinkedOthers(sel, dx, dy)
                                                    val b = sel.bounds(doc.width, doc.height)
                                                    val snap = 14f / scale().coerceAtLeast(0.05f)
                                                    snapGuideX = abs(b.centerX() - doc.width / 2f) < snap
                                                    snapGuideY = abs(b.centerY() - doc.height / 2f) < snap
                                                    if (snapGuideX) {
                                                        val adj = doc.width / 2f - b.centerX()
                                                        sel.offsetX += adj
                                                        moveLinkedOthers(sel, adj, 0f)
                                                    }
                                                    if (snapGuideY) {
                                                        val adj = doc.height / 2f - b.centerY()
                                                        sel.offsetY += adj
                                                        moveLinkedOthers(sel, 0f, adj)
                                                    }
                                                    bumpThrottled(16)
                                                } else if (!hintShown && moved > 2f) {
                                                    hintShown = true
                                                    toast(
                                                        if (sel == null)
                                                            "Layer ရွေးမထားပါ — Layers မှာ ရွေးပါ၊ " +
                                                                "ဒါမှမဟုတ် Auto-select ဖွင့်ပြီး layer ကို နှိပ်ပါ"
                                                        else
                                                            "\"${sel.name}\" lock ချထားပါတယ် — " +
                                                                "lock ခလုတ် နှိပ်ပြီး ဖွင့်ပါ"
                                                    )
                                                }
                                            }
                                        }
                                        Tool.BRUSH, Tool.ERASER -> {
                                            if (moved > 1f) {
                                                beginStrokeIfNeeded()
                                                val pressure = if (change.type ==
                                                    androidx.compose.ui.input.pointer.PointerType.Stylus
                                                ) change.pressure.coerceIn(0.05f, 1f) else 1f
                                                val sel = doc.selected()
                                                // Interpolated points (incl. historical
                                                // samples) for a smooth, gap-free stroke.
                                                val rawPoints = change.historical
                                                    .map { toDoc(it.position) } + docPos
                                                var smoothPrev = smoothDoc ?: lastDoc
                                                val follow = 1f - brushSmoothing / 100f * 0.8f
                                                val points = rawPoints.map { pt ->
                                                    smoothPrev = Offset(
                                                        smoothPrev.x + (pt.x - smoothPrev.x) * follow,
                                                        smoothPrev.y + (pt.y - smoothPrev.y) * follow
                                                    )
                                                    smoothPrev
                                                }
                                                var prev = smoothDoc ?: lastDoc
                                                smoothDoc = smoothPrev
                                                if (overlayTarget != null && overlayBitmap != null) {
                                                    val overlayLayer = Layer(
                                                        name = "overlay", type = LayerType.PAINT,
                                                        bitmap = overlayBitmap
                                                    )
                                                    val color = when {
                                                        overlayIsMask ->
                                                            if (maskPaintWhite) AndroidColor.WHITE
                                                            else AndroidColor.BLACK
                                                        overlayErase -> AndroidColor.WHITE
                                                        else -> fgColor.toArgb()
                                                    }
                                                    for (pt in points) {
                                                        drawStrokeSegment(
                                                            overlayLayer, prev, pt,
                                                            brushSize * pressure, brushHardness,
                                                            100f, color, erase = false
                                                        )
                                                        prev = pt
                                                    }
                                                    overlayVersion++
                                                } else if (maskEdit && sel?.mask != null) {
                                                    val maskLayer = Layer(
                                                        name = "mask", type = LayerType.PAINT,
                                                        bitmap = sel.mask,
                                                        offsetX = sel.offsetX, offsetY = sel.offsetY
                                                    )
                                                    for (pt in points) {
                                                        drawStrokeSegment(
                                                            maskLayer, prev, pt,
                                                            brushSize * pressure, brushHardness,
                                                            brushOpacity * pressure,
                                                            if (maskPaintWhite) AndroidColor.WHITE
                                                            else AndroidColor.BLACK,
                                                            erase = false
                                                        )
                                                        prev = pt
                                                    }
                                                    bumpThrottled(24)
                                                } else {
                                                    val layer = ensurePaintLayer()
                                                    if (layer?.bitmap != null) {
                                                        for (pt in points) {
                                                            drawStrokeSegment(
                                                                layer, prev, pt,
                                                                brushSize * pressure, brushHardness,
                                                                brushOpacity * brushFlow / 100f * pressure,
                                                                fgColor.toArgb(), tool == Tool.ERASER
                                                            )
                                                            prev = pt
                                                        }
                                                        bumpThrottled(24)
                                                    }
                                                }
                                            }
                                        }
                                        Tool.LASSO -> {
                                            when (selectMode) {
                                                SelectMode.LASSO -> {
                                                    lassoPoints = lassoPoints + (docPos.x to docPos.y)
                                                }
                                                SelectMode.QUICK -> {
                                                    beginStrokeIfNeeded()
                                                    val snap = compositeSnapshot
                                                    val m = selMask
                                                    if (snap != null && m != null) {
                                                        quickSelectAdd(
                                                            m, snap, 0f, 0f,
                                                            docPos.x, docPos.y,
                                                            brushSize / 2f,
                                                            tolerance.roundToInt()
                                                        )
                                                        selVersion++
                                                    }
                                                }
                                                SelectMode.WAND -> {}
                                            }
                                        }
                                        Tool.CLONE -> {
                                            val src = cloneSource
                                            val sel = doc.selected()
                                            if (!cloneSetSource && src != null &&
                                                sel?.bitmap != null && !sel.locked && moved > 1f
                                            ) {
                                                beginStrokeIfNeeded()
                                                val snap = strokeSnapshot
                                                if (snap != null) {
                                                    cloneSegment(
                                                        sel, snap,
                                                        lastDoc.x to lastDoc.y, docPos.x to docPos.y,
                                                        startDoc.x - src.x,
                                                        startDoc.y - src.y,
                                                        brushSize, brushOpacity, healing
                                                    )
                                                    bumpThrottled(24)
                                                }
                                            }
                                        }
                                        Tool.WARP -> {
                                            val sel = doc.selected()
                                            if (sel?.bitmap != null && !sel.locked && moved > 1f) {
                                                beginStrokeIfNeeded()
                                                val snap = strokeSnapshot
                                                if (snap != null) {
                                                    liquifySegment(
                                                        sel, snap,
                                                        lastDoc.x to lastDoc.y, docPos.x to docPos.y,
                                                        liquifySize, liquifyStrength / 100f
                                                    )
                                                    val now = System.currentTimeMillis()
                                                    if (now - lastSnapshotRefresh > 90L) {
                                                        lastSnapshotRefresh = now
                                                        strokeSnapshot = sel.bitmap!!
                                                            .copy(Bitmap.Config.ARGB_8888, true)
                                                    }
                                                    bumpThrottled(24)
                                                }
                                            }
                                        }
                                        Tool.SHAPE -> {
                                            shapeRect = RectF(
                                                min(startDoc.x, docPos.x), min(startDoc.y, docPos.y),
                                                max(startDoc.x, docPos.x), max(startDoc.y, docPos.y)
                                            )
                                        }
                                        Tool.BGREMOVE -> {
                                            val sel = doc.selected()
                                            if (bgMode != BgMode.REMOVE && sel?.bitmap != null &&
                                                !sel.locked && moved > 1f
                                            ) {
                                                beginStrokeIfNeeded()
                                                refineSegment(
                                                    sel, bgOriginal,
                                                    lastDoc.x to lastDoc.y, docPos.x to docPos.y,
                                                    brushSize, restore = bgMode == BgMode.RESTORE
                                                )
                                                bumpThrottled(24)
                                            }
                                        }
                                        Tool.MARQUEE -> {
                                            selection = RectF(
                                                min(startDoc.x, docPos.x), min(startDoc.y, docPos.y),
                                                max(startDoc.x, docPos.x), max(startDoc.y, docPos.y)
                                            )
                                        }
                                        Tool.CROP -> {
                                            var r = RectF(
                                                min(startDoc.x, docPos.x), min(startDoc.y, docPos.y),
                                                max(startDoc.x, docPos.x), max(startDoc.y, docPos.y)
                                            )
                                            cropRatio?.let { ratio ->
                                                val h = r.width() / ratio
                                                r = RectF(r.left, r.top, r.right, r.top + h)
                                            }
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

                                // Gesture end: commit overlay / final exact frame.
                                brushCursor = null
                                snapGuideX = false; snapGuideY = false
                                if (overlayTarget != null) {
                                    commitOverlay()
                                    bump()
                                } else if (strokeStarted) {
                                    bump()
                                }
                                strokeActive = false

                                // Drag finalise
                                if (!pinching && moved >= 12f) {
                                    when (tool) {
                                        Tool.MARQUEE -> {
                                            selection?.let { r ->
                                                val m = SelectionMask(doc.width, doc.height)
                                                m.setRect(r)
                                                selMask = m; selVersion++
                                            }
                                        }
                                        Tool.LASSO -> {
                                            if (selectMode == SelectMode.LASSO &&
                                                lassoPoints.size >= 3
                                            ) {
                                                val m = SelectionMask(doc.width, doc.height)
                                                m.setPolygon(lassoPoints)
                                                selMask = m; selVersion++
                                            }
                                            lassoPoints = emptyList()
                                        }
                                        Tool.SHAPE -> {
                                            val raw = shapeRect
                                            val r = raw?.let {
                                                RectF(
                                                    it.left.coerceIn(0f, doc.width.toFloat()),
                                                    it.top.coerceIn(0f, doc.height.toFloat()),
                                                    it.right.coerceIn(0f, doc.width.toFloat()),
                                                    it.bottom.coerceIn(0f, doc.height.toFloat())
                                                )
                                            }
                                            if (r != null && r.width() > 8 && r.height() > 8) {
                                                history.push(doc, "Add shape layer")
                                                val layer = Layer(
                                                    name = shapeKind.label + " ${doc.layers.size + 1}",
                                                    type = LayerType.SHAPE,
                                                    offsetX = r.left, offsetY = r.top,
                                                    shapeKind = shapeKind,
                                                    shapeColor = fgColor.toArgb(),
                                                    shapeW = r.width(), shapeH = r.height()
                                                )
                                                doc.layers.add(layer)
                                                selectLayer(layer.id, announce = true)
                                            }
                                            shapeRect = null
                                        }
                                        else -> {}
                                    }
                                }

                                // Tap handling (only when no stroke happened)
                                if (!pinching && !strokeStarted && moved < 12f) {
                                    val docPos = toDoc(startPos)
                                    val outsideDoc = docPos.x < 0f || docPos.y < 0f ||
                                        docPos.x >= doc.width || docPos.y >= doc.height
                                    if (outsideDoc && tool != Tool.HAND && tool != Tool.ZOOM) {
                                        // Tap empty stage outside the document = unselect.
                                        if (doc.selected() != null) deselectLayer()
                                        else toast("Layer ရွေးမထားပါ — Layers မှာ နှိပ်ပြီး ရွေးပါ")
                                    } else when (tool) {
                                        Tool.MOVE -> {
                                            if (autoSelect) {
                                                val hit = topLayerAt(docPos)
                                                if (hit != null) {
                                                    selectLayer(hit.id, announce = true)
                                                } else if (doc.selected() != null) {
                                                    deselectLayer()
                                                } else {
                                                    toast("ဒီနေရာမှာ layer မရှိပါ")
                                                }
                                            } else if (doc.selected() == null) {
                                                toast("Layer ရွေးမထားပါ — Layers မှာ ရွေးပါ")
                                            }
                                        }
                                        Tool.EYEDROPPER -> {
                                            val fresh = doc.compositePreview(1024)
                                            val fx = (docPos.x / doc.width * fresh.width)
                                                .roundToInt().coerceIn(0, fresh.width - 1)
                                            val fy = (docPos.y / doc.height * fresh.height)
                                                .roundToInt().coerceIn(0, fresh.height - 1)
                                            val picked = Color(fresh.getPixel(fx, fy))
                                            setFg(picked)
                                            toast("အရောင် ယူပြီးပါပြီ: #%06X"
                                                .format(picked.toArgb() and 0xFFFFFF))
                                        }
                                        Tool.ZOOM -> {
                                            // Tap = zoom in centred on the tap;
                                            // long-press = zoom out.
                                            val longPress =
                                                System.currentTimeMillis() - downTime > 450L
                                            val factor = if (longPress) 1f / 1.3f else 1.3f
                                            zoom = (zoom * factor).coerceIn(0.1f, 8f)
                                            val newOrigin = origin()
                                            pan += startPos - Offset(
                                                newOrigin.x + docPos.x * scale(),
                                                newOrigin.y + docPos.y * scale()
                                            )
                                        }
                                        Tool.TYPE -> {
                                            // Tap an existing text layer to edit it;
                                            // tap elsewhere to create a new one.
                                            val hit = doc.layers.asReversed().firstOrNull {
                                                it.type == LayerType.TEXT && it.visible &&
                                                    it.bounds(doc.width, doc.height)
                                                        .contains(docPos.x, docPos.y)
                                            }
                                            if (hit != null) {
                                                selectLayer(hit.id)
                                            } else {
                                                history.push(doc, "Add text layer")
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
                                                selectLayer(layer.id)
                                            }
                                            showTextDialog = true
                                        }
                                        Tool.BRUSH, Tool.ERASER -> {
                                            val sel = doc.selected()
                                            if (maskEdit && sel?.mask != null) {
                                                history.push(doc, "Paint mask")
                                                val maskLayer = Layer(
                                                    name = "mask", type = LayerType.PAINT,
                                                    bitmap = sel.mask,
                                                    offsetX = sel.offsetX, offsetY = sel.offsetY
                                                )
                                                drawStrokeSegment(
                                                    maskLayer, docPos, docPos, brushSize,
                                                    brushHardness, brushOpacity,
                                                    if (maskPaintWhite) AndroidColor.WHITE
                                                    else AndroidColor.BLACK,
                                                    erase = false
                                                )
                                                bump()
                                            } else {
                                                val layer = ensurePaintLayer()
                                                if (layer?.bitmap != null) {
                                                    history.push(doc, "Brush")
                                                    drawStrokeSegment(
                                                        layer, docPos, docPos, brushSize,
                                                        brushHardness, brushOpacity * brushFlow / 100f,
                                                        fgColor.toArgb(), tool == Tool.ERASER
                                                    )
                                                    bump()
                                                } else toast(
                                                    rasterTargetProblem()
                                                        ?: "Raster layer ရွေးထားဖို့ လိုပါတယ်"
                                                )
                                            }
                                        }
                                        Tool.LASSO -> {
                                            if (selectMode == SelectMode.WAND) {
                                                val tol = tolerance.roundToInt()
                                                runBusy("Magic Wand…") {
                                                    val m = withContext(Dispatchers.Default) {
                                                        val snap = doc.composite()
                                                        magicWand(
                                                            snap, 0f, 0f, doc.width, doc.height,
                                                            docPos.x.roundToInt(),
                                                            docPos.y.roundToInt(), tol
                                                        )
                                                    }
                                                    if (m != null && !m.isEmpty()) {
                                                        selMask = m; selVersion++
                                                        toast("Magic Wand selection ရပြီးပါပြီ")
                                                    } else toast("Selection မရပါ — tolerance တိုးကြည့်ပါ")
                                                }
                                            }
                                        }
                                        Tool.CLONE -> {
                                            val problem = rasterTargetProblem()
                                            when {
                                                problem != null -> toast(problem)
                                                cloneSetSource -> {
                                                    cloneSource = docPos
                                                    cloneSetSource = false
                                                    toast("Clone source ရွေးပြီးပါပြီ — အခု ဆွဲပါ")
                                                }
                                                cloneSource == null ->
                                                    toast("အရင် Set Source နှိပ်ပြီး source point ရွေးပါ")
                                                else -> toast("ဆွဲပြီး clone/heal လုပ်ပါ")
                                            }
                                        }
                                        Tool.BGREMOVE -> {
                                            val sel = doc.selected()
                                            val problem = rasterTargetProblem()
                                            if (bgMode == BgMode.REMOVE && problem == null &&
                                                sel?.bitmap != null
                                            ) {
                                                if (bgOriginal == null) {
                                                    bgOriginal = sel.bitmap!!
                                                        .copy(Bitmap.Config.ARGB_8888, true)
                                                }
                                                history.push(doc, "Remove background")
                                                val tol = bgTolerance.roundToInt()
                                                val fea = bgFeather.roundToInt()
                                                runBusy("Background remover…") {
                                                    val ok = withContext(Dispatchers.Default) {
                                                        removeBackgroundAt(
                                                            sel, docPos.x, docPos.y, tol, fea
                                                        )
                                                    }
                                                    if (ok) {
                                                        bump()
                                                        toast("နောက်ခံ ဖြတ်ပြီးပါပြီ — Erase/Restore နဲ့ အစွန်းပြင်နိုင်ပါတယ်")
                                                    } else toast("နောက်ခံ ဖြတ်မရပါ — layer/tolerance စစ်ပါ")
                                                }
                                            } else if (bgMode == BgMode.REMOVE) {
                                                toast(problem ?: "Raster layer ရွေးထားဖို့ လိုပါတယ်")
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
                    // Checkerboard (transparency) via cached tile shader —
                    // one rect instead of thousands per frame.
                    val overlay = if (overlayTarget != null) overlayBitmap else null
                    val overlayDrawVersion = overlayVersion
                    if (overlay != null) {
                        drawContext.canvas.saveLayer(
                            Rect(o.x, o.y, o.x + docWpx, o.y + docHpx), ComposePaint()
                        )
                    }
                    drawContext.canvas.nativeCanvas.apply {
                        val paint = AndroidPaint().apply {
                            shader = android.graphics.BitmapShader(
                                checkerTile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT
                            )
                        }
                        save()
                        translate(o.x, o.y)
                        drawRect(0f, 0f, docWpx, docHpx, paint)
                        restore()
                    }
                    drawImage(
                        displayBitmap.asImageBitmap(),
                        dstOffset = IntOffset(o.x.roundToInt(), o.y.roundToInt()),
                        dstSize = IntSize(docWpx.roundToInt().coerceAtLeast(1), docHpx.roundToInt().coerceAtLeast(1))
                    )
                    if (overlay != null) {
                        drawImage(
                            overlay.asImageBitmap(),
                            dstOffset = IntOffset(o.x.roundToInt(), o.y.roundToInt()),
                            dstSize = IntSize(
                                docWpx.roundToInt().coerceAtLeast(1),
                                docHpx.roundToInt().coerceAtLeast(1)
                            ),
                            alpha = if (overlayIsMask) 0.55f else overlayAlpha,
                            blendMode = if (overlayErase) ComposeBlendMode.DstOut
                            else ComposeBlendMode.SrcOver
                        )
                        drawContext.canvas.restore()
                    }
                    // Document edge
                    drawRect(
                        Color(0xFF4A4A4A), Offset(o.x, o.y), Size(docWpx, docHpx),
                        style = Stroke(1f)
                    )
                    // Grid
                    if (settings.grid) {
                        val step = max(10f, doc.width / 12f) * s
                        var gx = o.x + step
                        while (gx < o.x + docWpx) {
                            drawLine(Color(0x33FFFFFF), Offset(gx, o.y), Offset(gx, o.y + docHpx), 1f)
                            gx += step
                        }
                        var gy = o.y + step
                        while (gy < o.y + docHpx) {
                            drawLine(Color(0x33FFFFFF), Offset(o.x, gy), Offset(o.x + docWpx, gy), 1f)
                            gy += step
                        }
                    }
                    // Guides (centre)
                    if (settings.guides) {
                        drawLine(Color(0x6600E5FF), Offset(o.x + docWpx / 2, o.y), Offset(o.x + docWpx / 2, o.y + docHpx), 1f)
                        drawLine(Color(0x66FF4FA3), Offset(o.x, o.y + docHpx / 2), Offset(o.x + docWpx, o.y + docHpx / 2), 1f)
                    }
                    // Snap-to-centre guides flash while moving a layer
                    if (snapGuideX) {
                        drawLine(Color(0xFFFF4FA3), Offset(o.x + docWpx / 2, 0f),
                            Offset(o.x + docWpx / 2, size.height), 1.2f)
                    }
                    if (snapGuideY) {
                        drawLine(Color(0xFFFF4FA3), Offset(0f, o.y + docHpx / 2),
                            Offset(size.width, o.y + docHpx / 2), 1.2f)
                    }
                    // Brush cursor ring
                    brushCursor?.let { cursor ->
                        val radius = when (tool) {
                            Tool.WARP -> liquifySize * s / 2f
                            else -> brushSize * s / 2f
                        }
                        drawCircle(Color(0xAAFFFFFF), radius, cursor, style = Stroke(1.2f))
                        drawCircle(Color(0xAA000000), radius + 1.2f, cursor, style = Stroke(0.8f))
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
                    // Selection marching-ants outline
                    if (selectionEdges.isNotEmpty()) {
                        selectionEdges.forEach { (ex, ey) ->
                            drawRect(
                                Color.White,
                                Offset(o.x + ex * s - 1f, o.y + ey * s - 1f),
                                Size(2.5f, 2.5f)
                            )
                        }
                    }
                    // Lasso path in progress
                    if (lassoPoints.size > 1) {
                        for (i in 1 until lassoPoints.size) {
                            val a = lassoPoints[i - 1]; val b = lassoPoints[i]
                            drawLine(
                                Color.White,
                                Offset(o.x + a.first * s, o.y + a.second * s),
                                Offset(o.x + b.first * s, o.y + b.second * s), 1.5f
                            )
                        }
                    }
                    shapeRect?.let { r ->
                        drawRect(
                            PsBlue,
                            topLeft = Offset(o.x + r.left * s, o.y + r.top * s),
                            size = Size(r.width() * s, r.height() * s),
                            style = Stroke(1.5f)
                        )
                    }
                    cloneSource?.let { src ->
                        if (tool == Tool.CLONE) {
                            val cx = o.x + src.x * s; val cy = o.y + src.y * s
                            drawCircle(PsBlue, 9f, Offset(cx, cy), style = Stroke(1.5f))
                            drawLine(PsBlue, Offset(cx - 12f, cy), Offset(cx + 12f, cy), 1.5f)
                            drawLine(PsBlue, Offset(cx, cy - 12f), Offset(cx, cy + 12f), 1.5f)
                        }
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

            // Right panel dock (opaque, 40dp touch targets), collapsible too.
            Box(
                Modifier.width(dockWidth).fillMaxHeight()
                    .background(Color(0xFF2E2E2E)).clipToBounds()
            ) {
            Column(
                Modifier.width(44.dp).fillMaxHeight().background(Color(0xFF2E2E2E))
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                listOf(
                    Panel.LAYERS to Icons.Filled.Layers,
                    Panel.ADJUST to Icons.Filled.Tune,
                    Panel.PROPERTIES to Icons.Filled.Info,
                    Panel.HISTORY to Icons.Filled.History
                ).forEach { (p, icon) ->
                    Box(
                        Modifier.size(40.dp)
                            .background(
                                if (panel == p) Color(0xFF454545) else Color.Transparent,
                                RoundedCornerShape(6.dp)
                            )
                            .combinedClickable(
                                onClick = {
                                    panel = p
                                    if (panelHeightDp < 100f) panelHeightDp = 292f
                                },
                                onLongClick = {
                                    toast(
                                        when (p) {
                                            Panel.LAYERS -> "Layers panel"
                                            Panel.ADJUST -> "Adjustments panel"
                                            Panel.PROPERTIES -> "Properties panel"
                                            Panel.HISTORY -> "History panel"
                                        }
                                    )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(icon, p.name,
                            tint = if (panel == p) PsBlue else PsMuted,
                            modifier = Modifier.size(21.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
            }
        }
        // Collapse/expand handles on the canvas edges (tap or swipe).
        Box(
            Modifier.align(Alignment.CenterStart).width(22.dp).height(76.dp)
                .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .background(Color(0xE6333333))
                .border(1.dp, PsLine, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .pointerInput(toolBarVisible) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            if (total < -24f) toolBarVisible = false
                            else if (total > 24f) toolBarVisible = true
                        }
                    ) { change, dragAmount ->
                        total += dragAmount
                        change.consume()
                    }
                }
                .clickable { toolBarVisible = !toolBarVisible },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (toolBarVisible) Icons.Filled.ChevronLeft else Icons.Filled.ChevronRight,
                if (toolBarVisible) "Hide tool bar" else "Show tool bar",
                tint = PsBlue, modifier = Modifier.size(18.dp)
            )
        }
        Box(
            Modifier.align(Alignment.CenterEnd).width(22.dp).height(76.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                .background(Color(0xE6333333))
                .border(1.dp, PsLine, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                .pointerInput(dockVisible) {
                    var total = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { total = 0f },
                        onDragEnd = {
                            if (total > 24f) dockVisible = false
                            else if (total < -24f) dockVisible = true
                        }
                    ) { change, dragAmount ->
                        total += dragAmount
                        change.consume()
                    }
                }
                .clickable { dockVisible = !dockVisible },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (dockVisible) Icons.Filled.ChevronRight else Icons.Filled.ChevronLeft,
                if (dockVisible) "Hide panel dock" else "Show panel dock",
                tint = PsBlue, modifier = Modifier.size(18.dp)
            )
        }
        // Selection status chip
        if (selMask?.isEmpty() == false) {
            Row(
                Modifier.align(Alignment.TopStart)
                    .padding(start = if (toolBarVisible) 54.dp else 30.dp, top = 8.dp)
                    .clip(RoundedCornerShape(14.dp)).background(Color(0xE62B2B2B))
                    .border(1.dp, PsLine, RoundedCornerShape(14.dp))
                    .padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Selection active", color = PsText, fontSize = 10.sp, maxLines = 1)
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(PsSelected)
                        .clickable { selMask = null; selection = null; selVersion++ }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) { Text("Deselect", color = Color.White, fontSize = 10.sp) }
            }
        }
        if (maskEdit) {
            Row(
                Modifier.align(Alignment.TopEnd)
                    .padding(end = if (dockVisible) 52.dp else 30.dp, top = 8.dp)
                    .clip(RoundedCornerShape(14.dp)).background(Color(0xE62B2B2B))
                    .border(1.dp, PsBlue, RoundedCornerShape(14.dp))
                    .padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Mask Edit", color = PsBlue, fontSize = 10.sp, maxLines = 1)
                Box(
                    Modifier.clip(RoundedCornerShape(10.dp)).background(PsPanel2)
                        .clickable { maskEdit = false }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) { Text("Done", color = PsText, fontSize = 10.sp) }
            }
        }

        // Selected-layer chip: always shows what is selected + how to unselect.
        Row(
            Modifier.align(Alignment.BottomStart)
                .padding(start = if (toolBarVisible) 54.dp else 30.dp, bottom = 8.dp)
                .clip(RoundedCornerShape(14.dp)).background(Color(0xE62B2B2B))
                .border(1.dp, if (doc.selected() != null) PsBlue else PsLine,
                    RoundedCornerShape(14.dp))
                .clickable {
                    panel = Panel.LAYERS
                    if (panelHeightDp < 100f) panelHeightDp = 292f
                }
                .padding(start = 10.dp, end = 4.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                doc.selected()?.let { "✓ ${it.name}" }
                    ?: "Layer ရွေးမထားပါ — နှိပ်ပြီး ရွေးပါ",
                color = if (doc.selected() != null) Color.White else PsMuted,
                fontSize = 10.sp, maxLines = 1, softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 170.dp)
            )
            if (doc.selected() != null) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(PsSelected)
                        .clickable { deselectLayer() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Close, "Deselect layer", tint = Color.White,
                        modifier = Modifier.size(15.dp))
                }
            }
        }
        // Floating selection action bar
        if (selMask?.isEmpty() == false) {
            Row(
                Modifier.align(Alignment.BottomCenter)
                    .padding(start = 30.dp, end = 30.dp, bottom = 52.dp)
                    .clip(RoundedCornerShape(18.dp)).background(Color(0xF02B2B2B))
                    .border(1.dp, PsLine, RoundedCornerShape(18.dp))
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PsChip("Fill") { fillSelection() }
                PsChip("Delete") { deleteSelectionPixels() }
                PsChip("Copy to Layer") { copySelectionToLayer() }
                PsChip("Invert") { invertSelection() }
                PsChip("Deselect", active = true) { clearSelectionMask() }
            }
        }
        // Floating Crop Apply/Cancel bar
        if (tool == Tool.CROP && cropRect != null) {
            Row(
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = 52.dp)
                    .clip(RoundedCornerShape(18.dp)).background(Color(0xF02B2B2B))
                    .border(1.dp, PsBlue, RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PsChip("✓ Apply Crop", active = true) { applyCropNow() }
                PsChip("✕ Cancel") { cropRect = null }
            }
        }
        // Floating Transform Apply/Cancel bar
        if (tool == Tool.TRANSFORM && transformOrig != null) {
            Row(
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = 52.dp)
                    .clip(RoundedCornerShape(18.dp)).background(Color(0xF02B2B2B))
                    .border(1.dp, PsBlue, RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PsChip("✓ Apply", active = true) { applyTransformSession() }
                PsChip("✕ Cancel") { cancelTransformSession() }
                PsChip("Reset") { resetTransformSession() }
            }
        }
        // Floating Warp Apply/Cancel bar
        if (tool == Tool.WARP && (warpBulge != 0f || warpTwist != 0f)) {
            Row(
                Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = 52.dp)
                    .clip(RoundedCornerShape(18.dp)).background(Color(0xF02B2B2B))
                    .border(1.dp, PsBlue, RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Warp preview slider", color = PsMuted, fontSize = 10.sp,
                    maxLines = 1, softWrap = false)
                PsChip("Reset") { warpBulge = 0f; warpTwist = 0f }
            }
        }
        // Busy indicator for heavy background operations
        busy?.let { label ->
            Box(
                Modifier.fillMaxSize().background(Color(0x40000000))
                    .clickable { /* consume touches while busy */ }
            )
            Row(
                Modifier.align(Alignment.Center)
                    .clip(RoundedCornerShape(8.dp)).background(Color(0xE62B2B2B))
                    .border(1.dp, PsLine, RoundedCornerShape(8.dp))
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    color = PsBlue, strokeWidth = 2.dp, modifier = Modifier.size(20.dp)
                )
                Text(label, color = PsText, fontSize = 12.sp)
            }
        }
        // Snackbar-style message, above the bottom panel
        message?.let { msg ->
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .padding(start = 30.dp, end = 30.dp, bottom = 104.dp)
                    .clip(RoundedCornerShape(8.dp)).background(Color(0xF2383838))
                    .border(1.dp, PsLine, RoundedCornerShape(8.dp))
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(msg, color = Color.White, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        }

        // ---- Bottom panel (drag handle: collapsed / half / full) ------------
        Column(
            Modifier.fillMaxWidth().height(panelHeightDp.dp).background(PsPanel)
                .clipToBounds()
        ) {
            Row(
                Modifier.fillMaxWidth().height(24.dp).background(PsPanel2)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                panelHeightDp = listOf(36f, 190f, 292f, 430f)
                                    .minByOrNull { kotlin.math.abs(it - panelHeightDp) }
                                    ?: 292f
                            }
                        ) { change, dragAmount ->
                            panelHeightDp = (panelHeightDp - dragAmount / density)
                                .coerceIn(36f, 460f)
                            change.consume()
                        }
                    }
                    .clickable {
                        panelHeightDp = when {
                            panelHeightDp < 100f -> 292f
                            panelHeightDp < 240f -> 292f
                            panelHeightDp < 360f -> 430f
                            else -> 190f
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    Modifier.width(44.dp).height(4.dp)
                        .clip(RoundedCornerShape(2.dp)).background(Color(0xFF777777))
                )
                if (panelHeightDp < 100f) {
                    Spacer(Modifier.width(10.dp))
                    Text(
                        when (panel) {
                            Panel.LAYERS -> "Layers"
                            Panel.ADJUST -> "Adjustments"
                            Panel.PROPERTIES -> "Properties"
                            Panel.HISTORY -> "History"
                        } + "  ▲",
                        color = PsMuted, fontSize = 11.sp
                    )
                }
            }
            if (panelHeightDp >= 100f) {
            Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) {
            when (panel) {
                Panel.LAYERS -> LayersPanel(
                    doc = doc, version = version,
                    onSelect = { selectLayer(it) },
                    onDeselect = { deselectLayer() },
                    onHint = { toast(it) },
                    onToggleEye = { layer -> layer.visible = !layer.visible; bump() },
                    onToggleLock = { layer -> layer.locked = !layer.locked; bump() },
                    onOpacity = { layer, v -> layer.opacity = v; bumpThrottled(16) },
                    onFill = { layer, v -> layer.fill = v; bumpThrottled(16) },
                    onBeforeOpacityFill = { history.push(doc, "Layer opacity/fill") },
                    onBlend = { layer, b -> history.push(doc); layer.blend = b; bump() },
                    onAddPaint = {
                        history.push(doc)
                        val layer = blankPaintLayer("Paint ${doc.layers.size + 1}", doc.width, doc.height)
                        doc.layers.add(layer); selectLayer(layer.id)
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
                        doc.layers.add(layer); selectLayer(layer.id)
                        showTextDialog = true
                    },
                    onDuplicate = {
                        val sel = doc.selected()
                        if (sel == null) toast("Layer ရွေးမထားပါ — Layers မှာ အရင်ရွေးပါ")
                        else if (sel.type == LayerType.GROUP) {
                            toast("Group ကို duplicate လုပ်လို့ မရပါ — layer တစ်ခုချင်း ရွေးပါ")
                        } else {
                            history.push(doc, "Duplicate layer")
                            val copy = sel.deepCopy().apply {
                                id = java.util.UUID.randomUUID().toString()
                                name = sel.name + " copy"
                                offsetX += 24f; offsetY += 24f; locked = false
                            }
                            val idx = doc.layers.indexOf(sel)
                            doc.layers.add((idx + 1).coerceIn(0, doc.layers.size), copy)
                            selectLayer(copy.id, announce = true)
                        }
                    },
                    onDelete = {
                        val sel = doc.selected()
                        when {
                            sel == null ->
                                toast("Layer ရွေးမထားပါ — ဖျက်မယ့် layer ကို အရင်ရွေးပါ")
                            doc.layers.size <= 1 ->
                                toast("နောက်ဆုံး layer ကို ဖျက်လို့ မရပါ")
                            else -> {
                                history.push(doc, "Delete layer")
                                val idx = doc.layers.indexOf(sel)
                                if (sel.type == LayerType.GROUP) {
                                    // Deleting a group ungroups its children.
                                    doc.layers.forEach {
                                        if (it.groupId == sel.id) it.groupId = null
                                    }
                                }
                                doc.layers.remove(sel)
                                if (maskEdit) maskEdit = false
                                val neighbour = doc.layers.getOrNull(
                                    idx.coerceAtMost(doc.layers.size - 1)
                                ) ?: doc.layers.lastOrNull()
                                selectLayer(neighbour?.id)
                                toast("\"${sel.name}\" ဖျက်ပြီးပါပြီ")
                            }
                        }
                    },
                    onMove = { layer, dir ->
                        val idx = doc.layers.indexOf(layer)
                        val target = idx + dir
                        if (idx >= 0 && target in doc.layers.indices) {
                            history.push(doc, "Reorder layer")
                            doc.layers.removeAt(idx)
                            doc.layers.add(target, layer)
                            bump()
                        } else toast(
                            if (dir > 0) "အပေါ်ဆုံး layer ဖြစ်နေပါပြီ"
                            else "အောက်ဆုံး layer ဖြစ်နေပါပြီ"
                        )
                    },
                    onRename = { renameTarget = it },
                    maskEdit = maskEdit,
                    onMaskTap = { layer ->
                        val wasSelected = doc.selectedId == layer.id
                        selectLayer(layer.id)
                        // Tapping another layer's mask selects it AND enters
                        // mask edit; tapping the same one toggles edit off.
                        maskEdit = if (wasSelected) !maskEdit else true
                        if (maskEdit) {
                            tool = Tool.BRUSH
                            toast("Mask Edit — အမည်း ဆေးရင် ဖျောက်၊ အဖြူ ဆေးရင် ပြန်ပြ")
                        } else toast("Mask Edit ပိတ်ပြီးပါပြီ")
                        bump()
                    },
                    onMaskButton = {
                        val sel = doc.selected()
                        when {
                            sel == null ->
                                toast("Layer ရွေးမထားပါ — Layers မှာ အရင်ရွေးပါ")
                            sel.type == LayerType.GROUP ||
                                sel.type == LayerType.ADJUSTMENT ->
                                toast("Group/Adjustment layer မှာ mask ထည့်လို့ မရပါ")
                            else -> showMaskDialog = true
                        }
                    },
                    onFxButton = {
                        val sel = doc.selected()
                        if (sel != null && sel.type != LayerType.GROUP &&
                            sel.type != LayerType.ADJUSTMENT
                        ) showFxDialog = true
                        else toast(
                            if (sel == null) "Layer ရွေးမထားပါ — Layers မှာ အရင်ရွေးပါ"
                            else "fx အတွက် သာမန် layer ရွေးပါ"
                        )
                    },
                    onAddAdjustment = {
                        history.push(doc, "Add adjustment layer")
                        val layer = Layer(
                            name = "Adjustment ${doc.layers.size + 1}",
                            type = LayerType.ADJUSTMENT
                        )
                        doc.layers.add(layer); selectLayer(layer.id)
                        panel = Panel.ADJUST
                        bump()
                        toast("Adjustment layer — အောက်က layer အားလုံးကို သက်ရောက်ပါတယ်")
                    },
                    onGroupButton = {
                        val sel = doc.selected()
                        when {
                            sel == null ->
                                toast("Layer ရွေးမထားပါ — group လုပ်မယ့် layer ရွေးပါ")
                            sel.type == LayerType.GROUP -> {
                                history.push(doc, "Ungroup layers")
                                doc.layers.forEach {
                                    if (it.groupId == sel.id) it.groupId = null
                                }
                                doc.layers.remove(sel)
                                selectLayer(doc.layers.lastOrNull()?.id)
                                toast("Group ဖြုတ်ပြီးပါပြီ")
                            }
                            sel.groupId != null ->
                                toast("ဒီ layer က group ထဲမှာ ရှိနေပါပြီ — " +
                                    "Group ကို ရွေးပြီး folder ခလုတ် နှိပ်ရင် ဖြုတ်နိုင်ပါတယ်")
                            else -> {
                                history.push(doc, "Group layers")
                                val group = Layer(
                                    name = "Group ${doc.layers.count { it.type == LayerType.GROUP } + 1}",
                                    type = LayerType.GROUP
                                )
                                val idx = doc.layers.indexOf(sel)
                                doc.layers.add(idx + 1, group)
                                sel.groupId = group.id
                                doc.layers.forEach { other ->
                                    if (other.id != sel.id && other.linked && sel.linked &&
                                        other.type != LayerType.GROUP && other.groupId == null
                                    ) other.groupId = group.id
                                }
                                selectLayer(group.id)
                                toast("Group လုပ်ပြီးပါပြီ (linked layer တွေပါ ပါပါတယ်)")
                            }
                        }
                    },
                    onLinkToggle = { layer ->
                        layer.linked = !layer.linked
                        bump()
                        toast(if (layer.linked) "Linked — Move မှာ အတူရွှေ့ပါမယ်" else "Link ဖြုတ်ပြီးပါပြီ")
                    },
                    onToggleGroup = { layer ->
                        layer.groupExpanded = !layer.groupExpanded
                        bump()
                    },
                    channelView = channelView,
                    onChannelView = { channelView = it },
                    hasSelection = selMask?.isEmpty() == false,
                    onSavePath = {
                        val m = selMask
                        if (m != null && !m.isEmpty()) {
                            history.push(doc, "Save path")
                            doc.paths.add(
                                SavedPath("Path ${doc.paths.size + 1}", m.toBitmap())
                            )
                            bump()
                            toast("Path သိမ်းပြီးပါပြီ")
                        } else toast("Selection အရင် လုပ်ပါ")
                    },
                    onLoadPath = { path ->
                        val m = path.mask
                        if (m != null) {
                            selMask = SelectionMask.fromBitmap(m, doc.width, doc.height)
                            selVersion++
                            toast("${path.name} ကို selection အဖြစ် တင်ပြီးပါပြီ")
                        }
                    },
                    onDeletePath = { path ->
                        history.push(doc, "Delete path")
                        doc.paths.remove(path)
                        bump()
                    }
                )
                Panel.ADJUST -> AdjustPanel(
                    doc = doc, composite = composite,
                    onChanged = { bump() },
                    onBeforeChange = { history.push(doc) },
                    onApplyCurves = { lut ->
                        val sel = doc.selected()
                        val problem = rasterTargetProblem()
                        if (problem == null && sel?.bitmap != null) {
                            history.push(doc, "Curves")
                            val bmp = sel.bitmap!!
                            runBusy("Curves…") {
                                withContext(Dispatchers.Default) { applyLut(bmp, lut) }
                                bump()
                                toast("Curves အသုံးချပြီးပါပြီ")
                            }
                        } else toast(problem ?: "Raster layer ရွေးထားဖို့ လိုပါတယ်")
                    }
                )
                Panel.PROPERTIES -> PropertiesPanel(
                    doc = doc, settings = settings, onSettingsChange = onSettingsChange,
                    onChanged = { clearStaleSelection(); bump() },
                    onBeforeChange = { history.push(doc) },
                    onRename = { renameTarget = it },
                    onCanvasTransformed = {
                        clearSelectionMask(); cropRect = null
                        zoom = 1f; pan = Offset.Zero
                        doc.validateSelection(); bump()
                    }
                )
                Panel.HISTORY -> Column(
                    Modifier.fillMaxSize().background(PsPanel).clipToBounds()
                        .padding(14.dp).verticalScroll(rememberScrollState())
                ) {
                    Text("History", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        PsButton("↶  Undo") { doUndo() }
                        PsButton("↷  Redo") { doRedo() }
                    }
                    Spacer(Modifier.height(12.dp))
                    val undoLabels = history.undoLabels
                    val redoLabels = history.redoLabels
                    if (undoLabels.isEmpty() && redoLabels.isEmpty()) {
                        Text("History မရှိသေးပါ", color = PsMuted, fontSize = 11.sp)
                    }
                    // Redo steps (future) on top, greyed
                    redoLabels.asReversed().forEachIndexed { i, label ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable {
                                    if (busy != null) {
                                        toast("လုပ်ဆောင်နေဆဲပါ — ပြီးမှ History ပြောင်းပါ")
                                    } else {
                                        val target = history.jumpForward(doc, i + 1)
                                        if (target != null) {
                                            doc = target; afterDocReplaced()
                                        }
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("○", color = Color(0xFF666666), fontSize = 11.sp)
                            Spacer(Modifier.width(9.dp))
                            Text(label, color = Color(0xFF888888), fontSize = 11.sp)
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().background(PsSelected)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("◉", color = PsBlue, fontSize = 11.sp)
                        Spacer(Modifier.width(9.dp))
                        Text("Current state", color = Color.White, fontSize = 11.sp,
                            fontWeight = FontWeight.Bold)
                    }
                    undoLabels.asReversed().forEachIndexed { i, label ->
                        Row(
                            Modifier.fillMaxWidth()
                                .clickable {
                                    if (busy != null) {
                                        toast("လုပ်ဆောင်နေဆဲပါ — ပြီးမှ History ပြောင်းပါ")
                                    } else {
                                        val target = history.jumpBack(doc, i + 1)
                                        if (target != null) {
                                            doc = target; afterDocReplaced()
                                        }
                                    }
                                }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text("●", color = PsMuted, fontSize = 10.sp)
                            Spacer(Modifier.width(9.dp))
                            Text(label, color = PsText, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Document: ${doc.name}", color = PsText, fontSize = 11.sp)
                    Text("Size: ${doc.width} × ${doc.height} px · RGB/8", color = PsMuted, fontSize = 11.sp)
                    Text("Layers: ${doc.layers.size} · Paths: ${doc.paths.size}",
                        color = PsMuted, fontSize = 11.sp)
                    Text("Memory: ${formatBytes(docMemoryBytes(doc))}", color = PsMuted, fontSize = 11.sp)
                }
            }
            }
            }
        }

        // ---- Status bar -----------------------------------------------------
        Row(
            Modifier.fillMaxWidth().background(PsPanel2)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                Modifier.clip(RoundedCornerShape(4.dp)).background(Color(0xFF242424))
                    .border(1.dp, PsLine, RoundedCornerShape(4.dp))
                    .clickable { zoom = 1f; pan = Offset.Zero }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("${(zoom * 100).roundToInt()}%", color = Color.White,
                    fontSize = 11.sp, maxLines = 1, softWrap = false)
            }
            PsChip("Fit") { zoom = 1f; pan = Offset.Zero }
            PsChip("100%") {
                val fit = fitScale()
                if (fit > 0f) zoom = (1f / fit).coerceIn(0.1f, 8f)
                pan = Offset.Zero
            }
            Text(
                "${doc.width} × ${doc.height} px · RGB/8",
                color = PsMuted, fontSize = 10.sp, maxLines = 1, softWrap = false,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            Text(formatBytes(docMemoryBytes(doc)), color = PsMuted, fontSize = 10.sp,
                maxLines = 1, softWrap = false)
        }
    }

    // ---- Dialogs ------------------------------------------------------------
    // Close dialogs whose target layer disappeared (delete/undo) — via
    // effects, never by writing state during composition.
    LaunchedEffect(showTextDialog, doc.selectedId, version) {
        if (showTextDialog && doc.selected()?.type != LayerType.TEXT) {
            showTextDialog = false
        }
    }
    LaunchedEffect(showFxDialog, doc.selectedId, version) {
        if (showFxDialog && doc.selected() == null) showFxDialog = false
    }
    LaunchedEffect(showMaskDialog, doc.selectedId, version) {
        if (showMaskDialog && doc.selected() == null) showMaskDialog = false
    }
    LaunchedEffect(renameTarget, version) {
        val target = renameTarget
        if (target != null && doc.layers.none { it.id == target.id }) {
            renameTarget = null
        }
    }
    if (showTextDialog) {
        val sel = doc.selected()
        if (sel != null && sel.type == LayerType.TEXT) {
            TextLayerDialog(
                layer = sel,
                onDismiss = { showTextDialog = false },
                onBeforeApply = { history.push(doc) },
                onApply = { bump(); showTextDialog = false }
            )
        }
    }

    renameTarget?.let { layer ->
        var name by remember(layer.id) { mutableStateOf(layer.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = PsPanel, shape = RoundedCornerShape(10.dp),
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
            doc = doc, settings = settings,
            onSettingsChange = onSettingsChange,
            onDismiss = { showExportDialog = false },
            onMessage = { toast(it) }
        )
    }

    if (pickerTarget != 0) {
        ColorPickerDialog(
            title = if (pickerTarget == 1) "Foreground Colour" else "Background Colour",
            initial = if (pickerTarget == 1) fgColor else bgColor,
            recentColors = recentColors,
            onDismiss = { pickerTarget = 0 },
            onPick = { c ->
                if (pickerTarget == 1) setFg(c) else setBg(c)
                pickerTarget = 0
            }
        )
    }

    if (showFxDialog) {
        val sel = doc.selected()
        if (sel != null) {
            FxDialog(
                layer = sel,
                onDismiss = { showFxDialog = false },
                onBeforeApply = { history.push(doc, "Layer effects") },
                onApply = { bump(); showFxDialog = false }
            )
        }
    }

    if (showMaskDialog) {
        val sel = doc.selected()
        if (sel != null) {
            MaskDialog(
                layer = sel, maskEdit = maskEdit,
                onDismiss = { showMaskDialog = false },
                onAdd = {
                    history.push(doc, "Add layer mask")
                    val mw = sel.bitmap?.width ?: doc.width
                    val mh = sel.bitmap?.height ?: doc.height
                    sel.mask = Bitmap.createBitmap(mw, mh, Bitmap.Config.ARGB_8888).apply {
                        AndroidCanvas(this).drawColor(AndroidColor.WHITE)
                    }
                    sel.maskEnabled = true
                    maskEdit = true
                    tool = Tool.BRUSH
                    bump()
                    showMaskDialog = false
                    toast("Mask ထည့်ပြီးပါပြီ — Brush အမည်း ဆေးရင် ဖျောက်ပါမယ်")
                },
                onDelete = {
                    history.push(doc, "Delete layer mask")
                    sel.mask = null
                    maskEdit = false
                    bump()
                    showMaskDialog = false
                },
                onApplyMask = {
                    val m = sel.mask
                    if (m != null) {
                        history.push(doc, "Apply layer mask")
                        if (sel.bitmap != null) {
                            val c = AndroidCanvas(sel.bitmap!!)
                            val p = AndroidPaint().apply {
                                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                            }
                            c.drawBitmap(m, 0f, 0f, p)
                        }
                        sel.mask = null
                        maskEdit = false
                        bump()
                        toast("Mask အပြီးသတ် အသုံးချပြီးပါပြီ")
                    }
                    showMaskDialog = false
                },
                onToggleEnabled = {
                    sel.maskEnabled = !sel.maskEnabled
                    bump()
                },
                onToggleEdit = {
                    maskEdit = !maskEdit
                    if (maskEdit) tool = Tool.BRUSH
                    showMaskDialog = false
                }
            )
        }
    }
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
        modifier.height(36.dp).pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    val downEvent = awaitPointerEvent()
                    val down = downEvent.changes.firstOrNull { it.pressed } ?: continue
                    currentOnStart()
                    fun update(x: Float) {
                        val r = currentRange
                        val f = (x / size.width.toFloat()).coerceIn(0f, 1f)
                        currentOnChange(r.start + f * (r.endInclusive - r.start))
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
            Modifier.width(54.dp).clip(RoundedCornerShape(3.dp)).background(Color(0xFF242424))
                .border(1.dp, Color(0xFF4A4A4A), RoundedCornerShape(3.dp))
                .padding(vertical = 5.dp),
            contentAlignment = Alignment.Center
        ) { Text(display, color = Color.White, fontSize = 11.sp, maxLines = 1, softWrap = false) }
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
