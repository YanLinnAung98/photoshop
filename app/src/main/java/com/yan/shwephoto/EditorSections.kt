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

import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.unit.Dp

// EditorState + section composables extracted from EditorScreen so no single
// method approaches the JVM 64KB bytecode limit. Same package, same code,
// same behaviour — sections receive the state holder and use with(state) so
// every original name resolves exactly as it did inside EditorScreen.

/**
 * All editor state + logic, extracted from EditorScreen (v0.4.1 refactor):
 * the single EditorScreen composable exceeded the JVM 64KB method limit
 * (MethodTooLargeException in Actions run #8). Fields are snapshot state
 * delegates, so reads in section composables still recompose exactly as
 * before. Behaviour is unchanged; only the code location moved.
 */
class EditorState(initialDoc: Document) {
    lateinit var context: Context
    lateinit var scope: CoroutineScope
    var settings: AppSettings = AppSettings()
    var onSettingsChange: (AppSettings) -> Unit = {}
    var onBack: () -> Unit = {}
    var addImageLauncher: ActivityResultLauncher<String>? = null

    var doc by mutableStateOf(initialDoc)
    /** Pixel invalidation: composite + autosave. Structure/selection changes
     *  use the counters below so they never trigger a recomposite. */
    var version by mutableIntStateOf(0)
    var structureVersion by mutableIntStateOf(0)
    var selectionVersion by mutableIntStateOf(0)
    val history = History()
    var tool by mutableStateOf(Tool.BRUSH)
    var panel by mutableStateOf(Panel.LAYERS)
    var zoom by mutableFloatStateOf(1f)
    var pan by mutableStateOf(Offset.Zero)
    var canvasSize by mutableStateOf(IntSize.Zero)

    var fgColor by mutableStateOf(Color.Black)
    var bgColor by mutableStateOf(Color.White)
    var pickerTarget by mutableIntStateOf(0) // 1=FG, 2=BG
    var message by mutableStateOf<String?>(null)
    var busy by mutableStateOf<String?>(null)
    var panelHeightDp by mutableFloatStateOf(300f)
    var brushCursor by mutableStateOf<Offset?>(null)
    var snapGuideX by mutableStateOf(false)
    var snapGuideY by mutableStateOf(false)
    var strokeActive by mutableStateOf(false)
    // Active-stroke overlay: brush paints here (no full recomposite per move),
    // committed into the target layer/mask on stroke end.
    var overlayBitmap by mutableStateOf<Bitmap?>(null)
    var overlayVersion by mutableIntStateOf(0)
    var overlayAlpha by mutableFloatStateOf(1f)
    var overlayErase by mutableStateOf(false)
    var overlayTarget by mutableStateOf<Layer?>(null)
    var overlayIsMask by mutableStateOf(false)
    val lastPreviewBump = longArrayOf(0L)
    var brushSize by mutableFloatStateOf(45f)
    var brushHardness by mutableFloatStateOf(80f)
    var brushOpacity by mutableFloatStateOf(100f)
    var brushFlow by mutableFloatStateOf(100f)
    var gradientToTransparent by mutableStateOf(true)

    var selection by mutableStateOf<RectF?>(null)
    var cropRect by mutableStateOf<RectF?>(null)
    var cropRatio by mutableStateOf<Float?>(null) // w/h

    var showTextDialog by mutableStateOf(false)
    var showExportDialog by mutableStateOf(false)
    var renameTarget by mutableStateOf<Layer?>(null)
    var showFxDialog by mutableStateOf(false)
    var showMaskDialog by mutableStateOf(false)

    // Phase 2/3 state
    var selMask by mutableStateOf<SelectionMask?>(null)
    var selVersion by mutableIntStateOf(0)
    var selectMode by mutableStateOf(SelectMode.LASSO)
    var tolerance by mutableFloatStateOf(32f)
    var featherAmt by mutableFloatStateOf(0f)
    var healing by mutableStateOf(false)
    var cloneSource by mutableStateOf<Offset?>(null)
    var cloneSetSource by mutableStateOf(false)
    var shapeKind by mutableStateOf(ShapeKind.RECT)
    var shapeRect by mutableStateOf<RectF?>(null)
    var warpBulge by mutableFloatStateOf(0f)
    var warpTwist by mutableFloatStateOf(0f)
    var liquifySize by mutableFloatStateOf(120f)
    var liquifyStrength by mutableFloatStateOf(60f)
    var maskEdit by mutableStateOf(false)
    var maskPaintWhite by mutableStateOf(false)
    var channelView by mutableIntStateOf(0)
    var recentColors by mutableStateOf(listOf<Color>())
    var bgMode by mutableStateOf(BgMode.REMOVE)
    var bgTolerance by mutableFloatStateOf(36f)
    var bgFeather by mutableFloatStateOf(2f)
    var bgOriginal by mutableStateOf<Bitmap?>(null)
    var lassoPoints by mutableStateOf(listOf<Pair<Float, Float>>())
    // v0.4.0: collapsible chrome, preview mode, tool upgrades
    var toolBarVisible by mutableStateOf(true)
    var dockVisible by mutableStateOf(true)
    var previewMode by mutableStateOf(false)
    var autoSelect by mutableStateOf(true)
    var brushSmoothing by mutableFloatStateOf(35f)
    // Pending Transform session (Apply keeps, Cancel restores these values)
    var transformOrig by mutableStateOf<FloatArray?>(null)
    var transformLayerId by mutableStateOf<String?>(null)
    var transformHistoryPushed by mutableStateOf(false)

    // Display-resolution preview composite; full resolution is rendered only
    // on export / PSD / share. Cached on the same keys the old
    // remember(version, doc.id, doc.width, doc.height) used.
    private var compositeCache: Bitmap? = null
    private var compositeCacheVersion: Int = -1
    private var compositeCacheDocId: String? = null
    private var compositeCacheW: Int = -1
    private var compositeCacheH: Int = -1
    /** Smoothness safeguard: very large / many-layer documents preview at a
     *  lower resolution so drags stay fluid; export is always full-res.
     *  The status bar labels it when active (honest, not silent). */
    val previewMaxDim: Int
        get() = when {
            doc.layers.size > 40 -> 640
            doc.layers.size > 20 || max(doc.width, doc.height) > 1600 -> 768
            else -> 1024
        }
    val previewReduced: Boolean get() = previewMaxDim < 1024
    val composite: Bitmap
        get() {
            val cached = compositeCache
            if (cached != null && compositeCacheVersion == version &&
                compositeCacheDocId == doc.id && compositeCacheW == doc.width &&
                compositeCacheH == doc.height) return cached
            val fresh = try { doc.compositePreview(previewMaxDim) } catch (_: OutOfMemoryError) {
                Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
            }
            compositeCache = fresh
            compositeCacheVersion = version
            compositeCacheDocId = doc.id
            compositeCacheW = doc.width
            compositeCacheH = doc.height
            return fresh
        }
    // Cached Compose wrappers + draw objects: zero allocation per frame.
    private var imageBitmapCache: androidx.compose.ui.graphics.ImageBitmap? = null
    private var imageBitmapSource: Bitmap? = null
    fun imageBitmapOf(bmp: Bitmap): androidx.compose.ui.graphics.ImageBitmap {
        val cached = imageBitmapCache
        if (cached != null && imageBitmapSource === bmp) return cached
        val fresh = bmp.asImageBitmap()
        imageBitmapCache = fresh; imageBitmapSource = bmp
        return fresh
    }
    private var overlayImageCache: androidx.compose.ui.graphics.ImageBitmap? = null
    private var overlayImageSource: Bitmap? = null
    fun overlayImageOf(bmp: Bitmap): androidx.compose.ui.graphics.ImageBitmap {
        val cached = overlayImageCache
        if (cached != null && overlayImageSource === bmp) return cached
        val fresh = bmp.asImageBitmap()
        overlayImageCache = fresh; overlayImageSource = bmp
        return fresh
    }
    val checkerPaint: AndroidPaint by lazy {
        AndroidPaint().apply {
            shader = android.graphics.BitmapShader(
                checkerTile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT
            )
        }
    }
    val rulerPaint: AndroidPaint by lazy {
        AndroidPaint().apply { color = AndroidColor.rgb(140, 140, 140); textSize = 8f }
    }
    val dashEffect: androidx.compose.ui.graphics.PathEffect by lazy {
        androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(6f, 5f))
    }
    private var displayCache: Bitmap? = null
    private var displayCacheSource: Bitmap? = null
    private var displayCacheChannel: Int = -1
    val displayBitmap: Bitmap
        get() {
            val src = composite
            val cached = displayCache
            if (cached != null && displayCacheSource === src &&
                displayCacheChannel == channelView) return cached
            val fresh = if (channelView == 0) src else channelPreview(src, channelView)
            displayCache = fresh
            displayCacheSource = src
            displayCacheChannel = channelView
            return fresh
        }
    val checkerTile: Bitmap by lazy {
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
    private var edgesCache: List<Pair<Float, Float>> = emptyList()
    private var edgesCacheVersion: Int = -1
    private var edgesCacheMask: SelectionMask? = null
    private var edgesCacheWidth: Int = -1
    val selectionEdges: List<Pair<Float, Float>>
        get() {
            if (edgesCacheVersion == selVersion && edgesCacheMask === selMask &&
                edgesCacheWidth == doc.width) return edgesCache
            val fresh = selMask?.edgePoints(step = max(4, doc.width / 260)) ?: emptyList()
            edgesCache = fresh
            edgesCacheVersion = selVersion
            edgesCacheMask = selMask
            edgesCacheWidth = doc.width
            return fresh
        }

    fun setFg(c: Color) {
        fgColor = c
        recentColors = (listOf(c) + recentColors.filter { it != c }).take(8)
    }
    fun setBg(c: Color) {
        bgColor = c
        recentColors = (listOf(c) + recentColors.filter { it != c }).take(8)
    }
    fun bump() { version++ }
    /** Panel/structure-only change (select, lock, rename, expand): redraws
     *  panels + canvas bbox without recompositing pixels. */
    fun bumpStructure() { structureVersion++; selectionVersion++ }
    /** Recomposite at most every [minIntervalMs] during a drag; caller bumps
     *  once more on gesture end so the final frame is always exact. */
    fun bumpThrottled(minIntervalMs: Long = 24L) {
        val now = System.currentTimeMillis()
        if (now - lastPreviewBump[0] >= minIntervalMs) {
            lastPreviewBump[0] = now
            version++
        }
    }
    private var lastToastMsg: String? = null
    private var lastToastAt: Long = 0L
    /** Single-slot in-app message. Identical messages are deduped for 3s so
     *  repeated taps (e.g. on a locked layer) never spam/stack messages. */
    fun toast(msg: String) {
        val now = System.currentTimeMillis()
        if (msg == lastToastMsg && now - lastToastAt < 3000L) return
        lastToastMsg = msg; lastToastAt = now
        message = msg
    }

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
            // Active selection constrains painting (Photoshop behaviour):
            // mask the stroke to the selection before committing.
            val sel = selMask
            if (sel != null && !overlayIsMask && !sel.isEmpty()) {
                val mp = AndroidPaint().apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                }
                AndroidCanvas(bmp).drawBitmap(sel.toAlphaBitmap(), 0f, 0f, mp)
            }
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
        val changed = doc.selectedId != id
        doc.selectedId = id
        doc.validateSelection()
        if (announce) {
            val sel = doc.selected()
            toast(
                if (sel != null) "Layer ရွေးပြီးပါပြီ: ${sel.name}"
                else "Layer ရွေးဖြုတ်ပြီးပါပြီ — Layers မှာ နှိပ်ပြီး ပြန်ရွေးနိုင်ပါတယ်"
            )
        }
        if (changed) bumpStructure()
    }

    fun deselectLayer() = selectLayer(null, announce = true)

    /** Why the current tool cannot act on the selected layer, or null if OK.
     *  Shown as a clear Burmese hint instead of silently doing nothing. */
    fun rasterTargetProblem(): String? {
        val sel = doc.selected()
            ?: return "Layer ရွေးမထားပါ — Layers panel မှာ layer တစ်ခု အရင်ရွေးပါ"
        if (sel.locked) return "\"${sel.name}\" က lock ချထားပါတယ် — lock ခလုတ် နှိပ်ပြီး ဖွင့်ပါ"
        if (!sel.visible) return "\"${sel.name}\" က ဖျောက်ထားပါတယ် — eye ခလုတ် နှိပ်ပြီး ပြပါ"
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
        var lockedHit: Layer? = null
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
            // Prefer the topmost UNLOCKED layer; a locked hit (e.g. the
            // Background) is only returned if nothing unlocked is under the
            // finger, so auto-select stops nagging about locked layers.
            if (!layer.locked) return layer
            if (lockedHit == null) lockedHit = layer
        }
        return lockedHit
    }

    /** Layers in panel order (topmost first), collapsed children hidden. */
    fun visiblePanelLayers(): List<Layer> {
        val collapsed = doc.layers
            .filter { it.type == LayerType.GROUP && !it.groupExpanded }
            .map { it.id }.toSet()
        return doc.layers.asReversed()
            .filter { !(it.groupId != null && it.groupId in collapsed) }
    }

    /** One drag/Up/Down reorder step in panel direction (+1 = down a row,
     *  -1 = up a row). Block-aware via [Document.swapWithNeighbour]. */
    fun reorderStep(layer: Layer, panelDir: Int): Boolean {
        if (layer.locked) return false
        val visible = visiblePanelLayers()
        val cur = visible.indexOfFirst { it.id == layer.id }
        if (cur < 0) return false
        // A group dragging down first meets its own children in panel
        // order; skip them so the block swaps with the first layer below
        // the whole group instead of getting stuck on its first child.
        var nIdx = cur + panelDir
        while (layer.type == LayerType.GROUP &&
            visible.getOrNull(nIdx)?.groupId == layer.id
        ) nIdx += panelDir
        val neighbour = visible.getOrNull(nIdx) ?: return false
        val moved = doc.swapWithNeighbour(layer, neighbour)
        if (moved) bump()
        return moved
    }

    /** Why the selected layer cannot be moved on canvas, or null if it can. */
    fun moveProblem(sel: Layer?): String? = when {
        sel == null ->
            "Layer ရွေးမထားပါ — Layers မှာ ရွေးပါ၊ ဒါမှမဟုတ် Auto-select ဖွင့်ပြီး layer ကို နှိပ်ပါ"
        sel.locked -> "\"${sel.name}\" lock ချထားပါတယ် — lock ခလုတ် နှိပ်ပြီး ဖွင့်ပါ"
        !sel.visible -> "\"${sel.name}\" ဖျောက်ထားပါတယ် — eye ခလုတ် နှိပ်ပြီး ပြပါ"
        sel.type == LayerType.ADJUSTMENT && sel.mask == null ->
            "Adjustment layer က mask မရှိရင် ရွှေ့စရာ မရှိပါ — mask ထည့်ရင် mask ကို ရွှေ့နိုင်ပါတယ်"
        sel.type == LayerType.GROUP && doc.childrenOf(sel).isEmpty() ->
            "Group ထဲမှာ layer မရှိသေးပါ — ရွှေ့စရာ မရှိပါ"
        else -> null
    }

    fun centreSelectedLayer() {
        val sel = doc.selected()
        val problem = moveProblem(sel)
        if (sel == null || problem != null) {
            toast(problem ?: "Layer ရွေးမထားပါ — Layers မှာ အရင်ရွေးပါ"); return
        }
        history.push(doc, "Centre layer")
        val b = doc.boundsOf(sel)
        doc.moveLayerBy(
            sel,
            (doc.width - b.width()) / 2f - b.left,
            (doc.height - b.height()) / 2f - b.top
        )
        bump()
        toast("\"${sel.name}\" ကို canvas အလယ်မှာ ထားပြီးပါပြီ")
    }

    /** Recovery for a layer dragged (mostly) off-canvas: clamp it back in. */
    fun bringSelectedIntoCanvas() {
        val sel = doc.selected()
        val problem = moveProblem(sel)
        if (sel == null || problem != null) {
            toast(problem ?: "Layer ရွေးမထားပါ — Layers မှာ အရင်ရွေးပါ"); return
        }
        val b = doc.boundsOf(sel)
        val dx = when {
            b.right < 40f -> 40f - b.right
            b.left > doc.width - 40f -> (doc.width - 40f) - b.left
            else -> 0f
        }
        val dy = when {
            b.bottom < 40f -> 40f - b.bottom
            b.top > doc.height - 40f -> (doc.height - 40f) - b.top
            else -> 0f
        }
        if (dx == 0f && dy == 0f) {
            toast("\"${sel.name}\" က canvas ထဲမှာ ရှိနေပါပြီ"); return
        }
        history.push(doc, "Bring layer into canvas")
        doc.moveLayerBy(sel, dx, dy)
        bump()
        toast("\"${sel.name}\" ကို canvas ထဲ ပြန်သွင်းပြီးပါပြီ")
    }

    fun nudgeSelected(dx: Float, dy: Float) {
        val sel = doc.selected()
        val problem = moveProblem(sel)
        if (sel == null || problem != null) {
            toast(problem ?: "Layer ရွေးမထားပါ — Layers မှာ အရင်ရွေးပါ"); return
        }
        history.push(doc, "Nudge layer")
        doc.moveLayerBy(sel, dx, dy)
        bump()
    }
}

@Composable
internal fun EditorTopBarSection(state: EditorState) {
    with(state) {
        // ---- Top bar --------------------------------------------------------
        Row(
            Modifier.fillMaxWidth().background(PsPanel)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(40.dp).clickable {
                    val live = doc
                    scope.launch(Dispatchers.IO) { saveProject(context, live.deepCopy()) }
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
            var viewMenu by remember { mutableStateOf(false) }
            Box {
                Box(
                    Modifier.size(40.dp).clickable { viewMenu = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Visibility, "View options", tint = PsText,
                        modifier = Modifier.size(20.dp))
                }
                DropdownMenu(expanded = viewMenu, onDismissRequest = { viewMenu = false }) {
                    DropdownMenuItem(
                        text = { Text((if (settings.rulers) "✓ " else "    ") + "Rulers", fontSize = 12.sp) },
                        onClick = { onSettingsChange(settings.copy(rulers = !settings.rulers)) }
                    )
                    DropdownMenuItem(
                        text = { Text((if (settings.guides) "✓ " else "    ") + "Guide lines", fontSize = 12.sp) },
                        onClick = { onSettingsChange(settings.copy(guides = !settings.guides)) }
                    )
                    DropdownMenuItem(
                        text = { Text((if (settings.grid) "✓ " else "    ") + "Grid", fontSize = 12.sp) },
                        onClick = { onSettingsChange(settings.copy(grid = !settings.grid)) }
                    )
                }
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
    }
}

@Composable
internal fun EditorOptionsSection(state: EditorState) {
    with(state) {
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
            onCentreLayer = { centreSelectedLayer() },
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
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EditorToolBarSection(state: EditorState) {
    with(state) {
            // Left tool bar (opaque, canvas can never draw over it).
            // Collapsible: width animates to 0, canvas takes the full width.
            Column(
                Modifier.width(44.dp).fillMaxHeight().background(Color(0xFF2E2E2E))
                    .clipToBounds()
            ) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState())
                ) {
                    Tool.entries.forEach { t ->
                        val active = tool == t
                        Box(
                            Modifier.fillMaxWidth().height(42.dp)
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
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
internal suspend fun PointerInputScope.handleCanvasGestures(state: EditorState) {
    with(state) {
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
                                var pinchIds: Set<androidx.compose.ui.input.pointer.PointerId> =
                                    emptySet()
                                strokeActive = true
                                if (tool == Tool.BRUSH || tool == Tool.ERASER ||
                                    tool == Tool.CLONE || tool == Tool.WARP ||
                                    tool == Tool.BGREMOVE || tool == Tool.EYEDROPPER
                                ) brushCursor = startPos

                                fun isTopVisible(layer: Layer): Boolean =
                                    doc.layers.lastOrNull {
                                        it.visible && it.type != LayerType.GROUP
                                    }?.id == layer.id

                                fun beginStrokeIfNeeded() {
                                    if (strokeStarted) return
                                    val problem = when (tool) {
                                        Tool.BRUSH, Tool.ERASER -> when {
                                            maskEdit && doc.selected()?.mask != null && doc.selected()?.locked != true -> null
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
                                    // Only Clone/Warp read the snapshot; copying it
                                    // for Brush/Move was a full-bitmap hitch at
                                    // every stroke start.
                                    if (tool == Tool.CLONE || tool == Tool.WARP) {
                                        strokeSnapshot = sel?.bitmap
                                            ?.copy(Bitmap.Config.ARGB_8888, true)
                                    }
                                    if (tool == Tool.LASSO && selectMode == SelectMode.QUICK) {
                                        // Reuse cached preview composite (no
                                        // full-res render on main at stroke start).
                                        compositeSnapshot = composite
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
                                        val ids = setOf(pressed[0].id, pressed[1].id)
                                        if (!pinching || pinchInitDist == 0f || ids != pinchIds) {
                                            // Recapture whenever the finger pair
                                            // changes: no zoom/pan jump on re-entry.
                                            pinching = true
                                            pinchIds = ids
                                            pinchInitDist = dist
                                            pinchInitZoom = zoom
                                            pinchInitPan = pan
                                            pinchInitCentroid = centroid
                                        } else if (pinchInitDist > 24f) {
                                            val newZoom = (pinchInitZoom * dist / pinchInitDist)
                                                .coerceIn(0.1f, 8f)
                                            // Anchor zoom at the pinch centroid so
                                            // art under the fingers stays put.
                                            val ratio = newZoom / pinchInitZoom
                                            zoom = newZoom
                                            pan = pinchInitCentroid +
                                                (pinchInitPan - pinchInitCentroid) * ratio +
                                                (centroid - pinchInitCentroid)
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
                                                val fresh = composite
                                                val fx = (docPos.x / doc.width * fresh.width)
                                                    .roundToInt().coerceIn(0, fresh.width - 1)
                                                val fy = (docPos.y / doc.height * fresh.height)
                                                    .roundToInt().coerceIn(0, fresh.height - 1)
                                                val px = fresh.getPixel(fx, fy)
                                                if (android.graphics.Color.alpha(px) > 8) {
                                                    setFg(Color(px or (0xFF shl 24)))
                                                }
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
                                                        selectLayer(hit.id)
                                                    }
                                                }
                                                val sel = doc.selected()
                                                val problem = moveProblem(sel)
                                                if (sel != null && problem == null) {
                                                    beginStrokeIfNeeded()
                                                    val dx = docPos.x - lastDoc.x
                                                    val dy = docPos.y - lastDoc.y
                                                    doc.moveLayerBy(sel, dx, dy)
                                                    var b = doc.boundsOf(sel)
                                                    val snap = 14f / scale().coerceAtLeast(0.05f)
                                                    snapGuideX = abs(b.centerX() - doc.width / 2f) < snap
                                                    snapGuideY = abs(b.centerY() - doc.height / 2f) < snap
                                                    if (snapGuideX) {
                                                        doc.moveLayerBy(
                                                            sel, doc.width / 2f - b.centerX(), 0f
                                                        )
                                                        b = doc.boundsOf(sel)
                                                    }
                                                    if (snapGuideY) {
                                                        doc.moveLayerBy(
                                                            sel, 0f, doc.height / 2f - b.centerY()
                                                        )
                                                        b = doc.boundsOf(sel)
                                                    }
                                                    // Partially off-canvas is fine,
                                                    // but never lose the layer:
                                                    // keep at least 40px visible.
                                                    val keep = 40f
                                                    val clampX = when {
                                                        b.right < keep -> keep - b.right
                                                        b.left > doc.width - keep ->
                                                            (doc.width - keep) - b.left
                                                        else -> 0f
                                                    }
                                                    val clampY = when {
                                                        b.bottom < keep -> keep - b.bottom
                                                        b.top > doc.height - keep ->
                                                            (doc.height - keep) - b.top
                                                        else -> 0f
                                                    }
                                                    if (clampX != 0f || clampY != 0f) {
                                                        doc.moveLayerBy(sel, clampX, clampY)
                                                    }
                                                    bumpThrottled(16)
                                                } else if (!hintShown && moved > 2f) {
                                                    hintShown = true
                                                    toast(problem ?: "Layer ရွေးမထားပါ")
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
                                                    val nx = docPos.x.coerceIn(0f, doc.width.toFloat())
                                                    val ny = docPos.y.coerceIn(0f, doc.height.toFloat())
                                                    val lastPt = lassoPoints.lastOrNull()
                                                    if (lastPt == null ||
                                                        hypot(nx - lastPt.first, ny - lastPt.second) >= 3f
                                                    ) lassoPoints = lassoPoints + (nx to ny)
                                                }
                                                SelectMode.QUICK -> {
                                                    beginStrokeIfNeeded()
                                                    val snap = compositeSnapshot
                                                    val m = selMask
                                                    if (snap != null && m != null) {
                                                        val qScale = snap.width.toFloat() / doc.width
                                                        quickSelectAdd(
                                                            m, snap, 0f, 0f,
                                                            docPos.x * qScale, docPos.y * qScale,
                                                            brushSize / 2f * qScale,
                                                            tolerance.roundToInt(),
                                                            docScale = 1f / qScale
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
                                                min(startDoc.x, docPos.x).coerceIn(0f, doc.width.toFloat()),
                                                min(startDoc.y, docPos.y).coerceIn(0f, doc.height.toFloat()),
                                                max(startDoc.x, docPos.x).coerceIn(0f, doc.width.toFloat()),
                                                max(startDoc.y, docPos.y).coerceIn(0f, doc.height.toFloat())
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
                                                min(startDoc.x, docPos.x).coerceIn(0f, doc.width.toFloat()),
                                                min(startDoc.y, docPos.y).coerceIn(0f, doc.height.toFloat()),
                                                max(startDoc.x, docPos.x).coerceIn(0f, doc.width.toFloat()),
                                                max(startDoc.y, docPos.y).coerceIn(0f, doc.height.toFloat())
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

                                // Pinch-interrupted drag: clear transient shapes
                                // so no ghost rect / stale lasso survives.
                                if (pinching) {
                                    lassoPoints = emptyList()
                                    shapeRect = null
                                    if (tool == Tool.MARQUEE) selection = null
                                }
                                // Drag finalise
                                if (!pinching) handleDragFinalise(moved)

                                // Tap handling (only when no stroke happened)
                                if (!pinching && !strokeStarted && moved < 12f) {
                                    handleCanvasTap(startPos, downTime)
                                }
                            }
                        }
    }
}


/** Drag-end finalisation extracted from the gesture loop (method-size split). */
internal fun EditorState.handleDragFinalise(moved: Float) {
                                if (moved >= 12f) {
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
                                                doc.insertAboveSelected(layer)
                                                selectLayer(layer.id, announce = true)
                                            }
                                            shapeRect = null
                                        }
                                        else -> {}
                                    }
                                }
}

/** Tap handling extracted from the gesture loop (method-size split). */
internal fun EditorState.handleCanvasTap(startPos: Offset, downTime: Long) {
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
                                                    selectLayer(hit.id)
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
                                                doc.insertAboveSelected(layer)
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

internal fun DrawScope.drawCanvasContent(state: EditorState) {
    with(state) {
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
                        save()
                        translate(o.x, o.y)
                        drawRect(0f, 0f, docWpx, docHpx, checkerPaint)
                        restore()
                    }
                    drawImage(
                        imageBitmapOf(displayBitmap),
                        dstOffset = IntOffset(o.x.roundToInt(), o.y.roundToInt()),
                        dstSize = IntSize(docWpx.roundToInt().coerceAtLeast(1), docHpx.roundToInt().coerceAtLeast(1))
                    )
                    if (overlay != null) {
                        drawImage(
                            overlayImageOf(overlay),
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
                            Color.Black,
                            topLeft = Offset(o.x + r.left * s, o.y + r.top * s),
                            size = Size(r.width() * s, r.height() * s),
                            style = Stroke(3f, pathEffect = dashEffect)
                        )
                        drawRect(
                            Color.White,
                            topLeft = Offset(o.x + r.left * s, o.y + r.top * s),
                            size = Size(r.width() * s, r.height() * s),
                            style = Stroke(1.5f, pathEffect = dashEffect)
                        )
                    }
                    // Selection marching-ants outline
                    if (selectionEdges.isNotEmpty()) {
                        // High-contrast marching ants: black underlay + white
                        // core, visible on white and dark artwork alike.
                        selectionEdges.forEach { (ex, ey) ->
                            drawRect(
                                Color.Black,
                                Offset(o.x + ex * s - 2f, o.y + ey * s - 2f),
                                Size(4.5f, 4.5f)
                            )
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
                            val ax = o.x + a.first.coerceIn(0f, doc.width.toFloat()) * s
                            val ay = o.y + a.second.coerceIn(0f, doc.height.toFloat()) * s
                            val bx = o.x + b.first.coerceIn(0f, doc.width.toFloat()) * s
                            val by = o.y + b.second.coerceIn(0f, doc.height.toFloat()) * s
                            drawLine(Color.Black, Offset(ax, ay), Offset(bx, by), 3f)
                            drawLine(Color.White, Offset(ax, ay), Offset(bx, by), 1.5f)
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
                    // Selected layer bounding box + handles (group = union
                    // of children; follows the layer while moving)
                    doc.selected()?.let { sel ->
                        val b = doc.boundsOf(sel)
                        val left = o.x + b.left * s; val top = o.y + b.top * s
                        val w = b.width() * s; val h = b.height() * s
                        drawRect(PsBlue, Offset(left, top), Size(w, h), style = Stroke(1.2f))
                        for (hi in 0 until 8) {
                            val hp = when (hi) {
                                0 -> Offset(left, top); 1 -> Offset(left + w, top)
                                2 -> Offset(left, top + h); 3 -> Offset(left + w, top + h)
                                4 -> Offset(left + w / 2, top); 5 -> Offset(left + w / 2, top + h)
                                6 -> Offset(left, top + h / 2); else -> Offset(left + w, top + h / 2)
                            }
                            drawRect(Color.White, Offset(hp.x - 3.5f, hp.y - 3.5f), Size(7f, 7f))
                            drawRect(PsBlue, Offset(hp.x - 3.5f, hp.y - 3.5f), Size(7f, 7f), style = Stroke(1f))
                        }
                    }
                    // Rulers
                    if (settings.rulers) {
                        drawRect(Color(0xFF2E2E2E), Offset(0f, 0f), Size(size.width, 15f))
                        drawRect(Color(0xFF2E2E2E), Offset(0f, 0f), Size(15f, size.height))
                        val paint = rulerPaint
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

@Composable
internal fun RowScope.CanvasStageSection(state: EditorState) {
    with(state) {
            // Canvas stage — strictly clipped to its bounds so artwork can
            // never paint over the tool bar / dock when zoomed or panned.
            Box(
                Modifier.weight(1f).fillMaxHeight().background(PsStage).clipToBounds()
                    .onSizeChanged { canvasSize = it }
            ) {
                Canvas(
                    Modifier.fillMaxSize().clipToBounds().pointerInput(tool, doc.id) {
                        handleCanvasGestures(state)
                    }
                ) {
                    drawCanvasContent(state)
                }
            }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun EditorDockSection(state: EditorState) {
    with(state) {
            // Right panel dock (opaque, 40dp touch targets), collapsible too.
            Column(
                Modifier.width(40.dp).fillMaxHeight().background(Color(0xFF2E2E2E))
                    .clipToBounds()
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
                        Modifier.size(36.dp)
                            .background(
                                if (panel == p) Color(0xFF454545) else Color.Transparent,
                                RoundedCornerShape(6.dp)
                            )
                            .combinedClickable(
                                onClick = {
                                    panel = p
                                    if (panelHeightDp < 100f) panelHeightDp = 300f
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

@Composable
internal fun BoxScope.EditorWorkspaceOverlaysSection(state: EditorState) {
    with(state) {
        // Collapse/expand handles: TAP only (swipe-collapse removed in
        // v0.5.0 — it fought with other gestures and could blank the
        // workspace). Small, at the canvas edges, clipped to the stage.
        Box(
            Modifier.align(Alignment.CenterStart).width(20.dp).height(64.dp)
                .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .background(Color(0xCC333333))
                .border(1.dp, PsLine, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                .clickable { toolBarVisible = !toolBarVisible },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (toolBarVisible) Icons.Filled.ChevronLeft else Icons.Filled.ChevronRight,
                if (toolBarVisible) "Hide tool bar" else "Show tool bar",
                tint = PsBlue, modifier = Modifier.size(16.dp)
            )
        }
        Box(
            Modifier.align(Alignment.CenterEnd).width(20.dp).height(64.dp)
                .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                .background(Color(0xCC333333))
                .border(1.dp, PsLine, RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                .clickable { dockVisible = !dockVisible },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (dockVisible) Icons.Filled.ChevronRight else Icons.Filled.ChevronLeft,
                if (dockVisible) "Hide panel dock" else "Show panel dock",
                tint = PsBlue, modifier = Modifier.size(16.dp)
            )
        }
        // Mask Edit indicator (only while editing a mask).
        if (maskEdit) {
            Row(
                Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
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
        // ONE floating action bar: selection actions (the only selection
        // Deselect in the workspace, labelled "Selection ✕").
        if (selMask?.isEmpty() == false) {
            Row(
                Modifier.align(Alignment.BottomCenter)
                    .padding(start = 24.dp, end = 24.dp, bottom = 10.dp)
                    .clip(RoundedCornerShape(18.dp)).background(Color(0xF02B2B2B))
                    .border(1.dp, PsLine, RoundedCornerShape(18.dp))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PsChip("Fill") { fillSelection() }
                PsChip("Delete") { deleteSelectionPixels() }
                PsChip("Copy") { copySelectionToLayer() }
                PsChip("Invert") { invertSelection() }
                PsChip("Selection ✕", active = true) { clearSelectionMask() }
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
        // Single-slot message (deduped in toast()), above the action bar.
        message?.let { msg ->
            Box(
                Modifier.align(Alignment.BottomCenter)
                    .padding(start = 24.dp, end = 24.dp, bottom = 62.dp)
                    .clip(RoundedCornerShape(8.dp)).background(Color(0xF2383838))
                    .border(1.dp, PsLine, RoundedCornerShape(8.dp))
                    .padding(horizontal = 14.dp, vertical = 9.dp)
            ) {
                Text(msg, color = Color.White, fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
    }
}

@Composable
internal fun ColumnScope.EditorWorkspaceSection(state: EditorState) {
        // ---- Workspace ------------------------------------------------------
        // Fixed-width bars shown/hidden instantly (no animated width, no
        // swipe-collapse): the workspace can never vanish or jump (v0.5.0).
        Box(Modifier.weight(1f).fillMaxWidth().background(PsStage).clipToBounds()) {
        Row(Modifier.fillMaxSize()) {
            if (state.toolBarVisible) EditorToolBarSection(state)
            CanvasStageSection(state)
            if (state.dockVisible) EditorDockSection(state)
        }
        EditorWorkspaceOverlaysSection(state)
        }
}

@Composable
internal fun EditorLayersPanelSection(state: EditorState) {
    with(state) {
                LayersPanel(
                    doc = doc, version = version + structureVersion + selectionVersion,
                    onSelect = { selectLayer(it) },
                    onDeselect = { deselectLayer() },
                    onHint = { toast(it) },
                    onToggleEye = { layer -> layer.visible = !layer.visible; bump() },
                    onToggleLock = { layer -> layer.locked = !layer.locked; bumpStructure() },
                    onOpacity = { layer, v -> layer.opacity = v; bumpThrottled(16) },
                    onFill = { layer, v -> layer.fill = v; bumpThrottled(16) },
                    onBeforeOpacityFill = { history.push(doc, "Layer opacity/fill") },
                    onOpacityFillFinished = { bump() },
                    onBlend = { layer, b -> history.push(doc); layer.blend = b; bump() },
                    onAddPaint = {
                        history.push(doc)
                        val layer = blankPaintLayer("Paint ${doc.layers.size + 1}", doc.width, doc.height)
                        doc.insertAboveSelected(layer); selectLayer(layer.id)
                    },
                    onAddImage = { addImageLauncher?.launch("image/*") },
                    onAddText = {
                        history.push(doc)
                        val layer = Layer(
                            name = "Text ${doc.layers.size + 1}", type = LayerType.TEXT,
                            offsetX = doc.width * 0.15f, offsetY = doc.height * 0.4f,
                            text = "စာသား", textSize = max(24f, doc.width / 14f),
                            textColor = fgColor.toArgb()
                        )
                        doc.insertAboveSelected(layer); selectLayer(layer.id)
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
                        // dir +1 = panel up, -1 = panel down. Same
                        // block-aware step as drag-reorder.
                        if (layer.locked) {
                            toast("\"${layer.name}\" lock ချထားပါတယ် — " +
                                "အစဉ်ပြောင်းဖို့ lock အရင်ဖွင့်ပါ")
                        } else {
                            history.push(doc, "Reorder layer")
                            if (!reorderStep(layer, -dir)) {
                                history.discardLastUndo()
                                toast(
                                    if (dir > 0) "အပေါ်ဆုံး layer ဖြစ်နေပါပြီ"
                                    else "အောက်ဆုံး layer ဖြစ်နေပါပြီ"
                                )
                            }
                        }
                    },
                    onReorderStart = { layer ->
                        if (layer.locked) false else {
                            // One history step for the whole drag.
                            history.push(doc, "Reorder layer")
                            true
                        }
                    },
                    onReorderStep = { layer, panelDir ->
                        reorderStep(layer, panelDir)
                    },
                    onReorderEnd = { movedAny ->
                        if (!movedAny) history.discardLastUndo() else bump()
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
                        doc.insertAboveSelected(layer); selectLayer(layer.id)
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
    }
}

@Composable
internal fun EditorBottomPanelSection(state: EditorState) {
    val density = LocalDensity.current.density
    with(state) {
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
                                panelHeightDp = listOf(36f, 220f, 300f, 400f)
                                    .minByOrNull { kotlin.math.abs(it - panelHeightDp) }
                                    ?: 300f
                            }
                        ) { change, dragAmount ->
                            panelHeightDp = (panelHeightDp - dragAmount / density)
                                .coerceIn(36f, 420f)
                            change.consume()
                        }
                    }
                    .clickable {
                        panelHeightDp = when {
                            panelHeightDp < 100f -> 300f
                            panelHeightDp < 260f -> 300f
                            panelHeightDp < 350f -> 400f
                            else -> 220f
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
                Panel.LAYERS -> EditorLayersPanelSection(state)
                Panel.ADJUST -> AdjustPanel(
                    doc = doc, composite = composite,
                    onChanged = { bumpThrottled(16) },
                    onFinished = { bump() },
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
                    },
                    onCentreLayer = { centreSelectedLayer() },
                    onBringIntoCanvas = { bringSelectedIntoCanvas() },
                    onMoveBy = { dx, dy -> nudgeSelected(dx, dy) }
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
    }
}

@Composable
internal fun EditorStatusBarSection(state: EditorState) {
    with(state) {
        // ---- Slim status line: zoom + Fit/100% + doc info, one row --------
        Row(
            Modifier.fillMaxWidth().height(28.dp).background(PsPanel2)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("${(zoom * 100).roundToInt()}%", color = Color.White, fontSize = 11.sp,
                maxLines = 1, softWrap = false,
                modifier = Modifier.clickable { zoom = 1f; pan = Offset.Zero }
                    .padding(vertical = 4.dp))
            Text("Fit", color = PsBlue, fontSize = 11.sp, maxLines = 1, softWrap = false,
                modifier = Modifier.clickable { zoom = 1f; pan = Offset.Zero }
                    .padding(vertical = 4.dp))
            Text("100%", color = PsBlue, fontSize = 11.sp, maxLines = 1, softWrap = false,
                modifier = Modifier.clickable {
                    val fit = fitScale()
                    if (fit > 0f) zoom = (1f / fit).coerceIn(0.1f, 8f)
                    pan = Offset.Zero
                }.padding(vertical = 4.dp))
            Text(
                "${doc.width} × ${doc.height} px · RGB/8",
                color = PsMuted, fontSize = 10.sp, maxLines = 1, softWrap = false,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
            )
            if (previewReduced) {
                Text("Preview ${previewMaxDim}px", color = PsMuted, fontSize = 10.sp,
                    maxLines = 1, softWrap = false)
            }
            Text(
                androidx.compose.runtime.remember(version, structureVersion, doc.id) {
                    formatBytes(docMemoryBytes(doc))
                },
                color = PsMuted, fontSize = 10.sp, maxLines = 1, softWrap = false
            )
        }
    }
}

@Composable
internal fun EditorDialogsSection(state: EditorState) {
    with(state) {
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
                    if (name.isNotBlank()) { layer.name = name.trim(); bumpStructure() }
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
}
