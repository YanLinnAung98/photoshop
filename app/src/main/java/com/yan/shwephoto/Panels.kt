package com.yan.shwephoto

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Options bar (changes per tool, numeric fields like Photoshop)
// ---------------------------------------------------------------------------

// Layer/mask/path thumbnail cache (v0.6.0): thumbnails regenerate only when
// that layer's pixels actually change (cheap 5x5 sample hash), never on
// every global version bump. Bounded so 30+ layers cannot grow it forever.
private val thumbCache = LinkedHashMap<String, Pair<Int, androidx.compose.ui.graphics.ImageBitmap>>()

fun thumbSampleHash(bmp: Bitmap?): Int {
    if (bmp == null || bmp.isRecycled) return 0
    var h = bmp.width * 31 + bmp.height
    for (i in 0..4) for (j in 0..4) {
        val x = (bmp.width - 1) * i / 4
        val y = (bmp.height - 1) * j / 4
        h = h * 31 + bmp.getPixel(x, y)
    }
    return h
}

fun layerThumb(key: String, bmp: Bitmap): androidx.compose.ui.graphics.ImageBitmap {
    val hash = thumbSampleHash(bmp)
    thumbCache[key]?.let { if (it.first == hash) return it.second }
    val thumb = if (bmp.width > 96 || bmp.height > 96) {
        val scale = 96f / max(bmp.width, bmp.height)
        Bitmap.createScaledBitmap(
            bmp,
            max(1, (bmp.width * scale).roundToInt()),
            max(1, (bmp.height * scale).roundToInt()),
            true
        )
    } else bmp
    val image = thumb.asImageBitmap()
    if (thumbCache.size > 96) thumbCache.remove(thumbCache.keys.first())
    thumbCache[key] = hash to image
    return image
}

@Composable
fun SmallChip(label: String, active: Boolean = false, onClick: () -> Unit = {}) {
    Box(
        Modifier.clip(RoundedCornerShape(4.dp))
            .background(if (active) PsSelected else Color(0xFF242424))
            .border(1.dp, if (active) PsBlue else Color(0xFF4A4A4A), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 7.dp)
    ) {
        Text(label, color = if (active) Color.White else PsText, fontSize = 11.sp,
            lineHeight = 15.sp, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun OptRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        content = content
    )
}

/**
 * v0.5.0 options bar: NO horizontal scroll. One tidy row of essentials per
 * tool; secondary controls live behind a "More" toggle (second row).
 * Rulers/Guides/Grid moved to the top-bar View (eye) menu; colour swatch
 * rows removed (FG/BG swatches + Colour picker already exist).
 */
@Composable
fun OptionsBar(
    tool: Tool,
    fgColor: Color, onFgColor: (Color) -> Unit,
    brushSize: Float, onBrushSize: (Float) -> Unit,
    brushHardness: Float, onBrushHardness: (Float) -> Unit,
    brushOpacity: Float, onBrushOpacity: (Float) -> Unit,
    brushFlow: Float, onBrushFlow: (Float) -> Unit,
    zoom: Float, onZoomIn: () -> Unit, onZoomOut: () -> Unit, onZoomFit: () -> Unit,
    selection: RectF?, onFillSelection: () -> Unit, onDeleteSelection: () -> Unit,
    cropRatio: Float?, onCropRatio: (Float?) -> Unit, hasCrop: Boolean, onApplyCrop: () -> Unit,
    gradientToTransparent: Boolean, onGradientToTransparent: (Boolean) -> Unit,
    onApplyGradient: () -> Unit,
    onEditText: () -> Unit,
    settings: AppSettings, onSettingsChange: (AppSettings) -> Unit,
    selectMode: SelectMode = SelectMode.LASSO, onSelectMode: (SelectMode) -> Unit = {},
    tolerance: Float = 32f, onTolerance: (Float) -> Unit = {},
    featherAmt: Float = 0f, onFeather: (Float) -> Unit = {},
    onApplyFeather: () -> Unit = {},
    hasSelection: Boolean = false,
    onInvertSelection: () -> Unit = {}, onSelectAll: () -> Unit = {},
    onClearSelection: () -> Unit = {}, onCopySelection: () -> Unit = {},
    healing: Boolean = false, onHealing: (Boolean) -> Unit = {},
    cloneSetSource: Boolean = false, onCloneSetSource: (Boolean) -> Unit = {},
    hasCloneSource: Boolean = false,
    shapeKind: ShapeKind = ShapeKind.RECT, onShapeKind: (ShapeKind) -> Unit = {},
    warpBulge: Float = 0f, onWarpBulge: (Float) -> Unit = {},
    warpTwist: Float = 0f, onWarpTwist: (Float) -> Unit = {},
    onApplyWarp: () -> Unit = {},
    liquifySize: Float = 120f, onLiquifySize: (Float) -> Unit = {},
    liquifyStrength: Float = 60f, onLiquifyStrength: (Float) -> Unit = {},
    maskEdit: Boolean = false, maskPaintWhite: Boolean = false,
    onMaskPaintWhite: (Boolean) -> Unit = {},
    recentColors: List<Color> = emptyList(),
    bgMode: BgMode = BgMode.REMOVE, onBgMode: (BgMode) -> Unit = {},
    bgTolerance: Float = 36f, onBgTolerance: (Float) -> Unit = {},
    bgFeather: Float = 2f, onBgFeather: (Float) -> Unit = {},
    onRotateLayer: (Float) -> Unit = {}, onScaleLayer: (Float) -> Unit = {},
    onFlipLayer: (Boolean) -> Unit = {},
    bgColor: Color = Color.White,
    onOpenColorPicker: () -> Unit = {},
    textSize: Float = 96f, hasTextLayer: Boolean = false,
    onTextSizeStart: () -> Unit = {}, onTextSize: (Float) -> Unit = {},
    autoSelect: Boolean = true, onAutoSelect: (Boolean) -> Unit = {},
    onNudge: (Float, Float) -> Unit = { _, _ -> },
    onCentreLayer: () -> Unit = {},
    brushSmoothing: Float = 35f, onBrushSmoothing: (Float) -> Unit = {},
    onZoom100: () -> Unit = {},
    onCancelCrop: () -> Unit = {},
    onApplyTransform: () -> Unit = {}, onCancelTransform: () -> Unit = {},
    onResetTransform: () -> Unit = {},
    onResetWarp: () -> Unit = {}
) {
    var more by remember(tool) { mutableStateOf(false) }
    var presetMenu by remember { mutableStateOf(false) }
    val toolName = when (tool) {
        Tool.LASSO -> when (selectMode) {
            SelectMode.LASSO -> "Lasso"
            SelectMode.WAND -> "Wand"
            SelectMode.QUICK -> "Quick"
        }
        Tool.BGREMOVE -> "BG Remove"
        Tool.CLONE -> "Clone"
        Tool.EYEDROPPER -> "Picker"
        else -> tool.label
    }
    Column(Modifier.fillMaxWidth().background(PsPanel2).clipToBounds()) {
        OptRow {
            Text(toolName, color = Color.White, fontSize = 12.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
            when (tool) {
                Tool.BRUSH, Tool.ERASER -> {
                    if (maskEdit) {
                        SmallChip("Hide", active = !maskPaintWhite) { onMaskPaintWhite(false) }
                        SmallChip("Reveal", active = maskPaintWhite) { onMaskPaintWhite(true) }
                    }
                    MiniSlider("Size", brushSize, 1f..300f,
                        "${brushSize.roundToInt()}", Modifier.weight(1f), onBrushSize)
                    MiniSlider("Opacity", brushOpacity, 1f..100f,
                        "${brushOpacity.roundToInt()}%", Modifier.weight(1f), onBrushOpacity)
                }
                Tool.MOVE -> {
                    SmallChip("Auto-select", active = autoSelect) { onAutoSelect(!autoSelect) }
                    SmallChip("Centre") { onCentreLayer() }
                    SmallChip("←") { onNudge(-1f, 0f) }
                    SmallChip("→") { onNudge(1f, 0f) }
                    SmallChip("↑") { onNudge(0f, -1f) }
                    SmallChip("↓") { onNudge(0f, 1f) }
                }
                Tool.MARQUEE -> {
                    Text(
                        if (hasSelection) selection?.let {
                            "${it.width().roundToInt()} × ${it.height().roundToInt()} px"
                        } ?: "Selected" else "ဧရိယာ ဆွဲရွေးပါ",
                        color = PsMuted, fontSize = 11.sp, lineHeight = 15.sp,
                        maxLines = 1, modifier = Modifier.weight(1f)
                    )
                    SmallChip("Select All") { onSelectAll() }
                }
                Tool.LASSO -> {
                    SmallChip("Lasso", active = selectMode == SelectMode.LASSO) {
                        onSelectMode(SelectMode.LASSO)
                    }
                    SmallChip("Wand", active = selectMode == SelectMode.WAND) {
                        onSelectMode(SelectMode.WAND)
                    }
                    SmallChip("Quick", active = selectMode == SelectMode.QUICK) {
                        onSelectMode(SelectMode.QUICK)
                    }
                    if (selectMode != SelectMode.LASSO) {
                        MiniSlider("Tolerance", tolerance, 0f..120f,
                            "${tolerance.roundToInt()}", Modifier.weight(1f), onTolerance)
                    }
                }
                Tool.CLONE -> {
                    SmallChip("Clone", active = !healing) { onHealing(false) }
                    SmallChip("Healing", active = healing) { onHealing(true) }
                    SmallChip(
                        if (hasCloneSource) "Source ✓" else "Set Source",
                        active = cloneSetSource
                    ) { onCloneSetSource(!cloneSetSource) }
                    MiniSlider("Size", brushSize, 5f..300f,
                        "${brushSize.roundToInt()}", Modifier.weight(1f), onBrushSize)
                }
                Tool.SHAPE -> {
                    ShapeKind.entries.forEach { k ->
                        SmallChip(
                            when (k) {
                                ShapeKind.RECT -> "Rect"
                                ShapeKind.ROUND_RECT -> "Round"
                                ShapeKind.ELLIPSE -> "Ellipse"
                                ShapeKind.LINE -> "Line"
                                ShapeKind.STAR -> "Star"
                            },
                            active = shapeKind == k
                        ) { onShapeKind(k) }
                    }
                }
                Tool.TRANSFORM -> {
                    SmallChip("⟲ 15°") { onRotateLayer(-15f) }
                    SmallChip("⟳ 15°") { onRotateLayer(15f) }
                    SmallChip("Scale −") { onScaleLayer(0.9f) }
                    SmallChip("Scale +") { onScaleLayer(1.1f) }
                }
                Tool.WARP -> {
                    MiniSlider("Bulge", warpBulge, -100f..100f,
                        "${warpBulge.roundToInt()}", Modifier.weight(1f), onWarpBulge)
                    MiniSlider("Twist", warpTwist, -100f..100f,
                        "${warpTwist.roundToInt()}", Modifier.weight(1f), onWarpTwist)
                    SmallChip("✓ Apply", active = true) { onApplyWarp() }
                }
                Tool.BGREMOVE -> {
                    SmallChip("Remove", active = bgMode == BgMode.REMOVE) {
                        onBgMode(BgMode.REMOVE)
                    }
                    SmallChip("Erase", active = bgMode == BgMode.ERASE) {
                        onBgMode(BgMode.ERASE)
                    }
                    SmallChip("Restore", active = bgMode == BgMode.RESTORE) {
                        onBgMode(BgMode.RESTORE)
                    }
                    MiniSlider("Tolerance", bgTolerance, 0f..140f,
                        "${bgTolerance.roundToInt()}", Modifier.weight(1f), onBgTolerance)
                }
                Tool.CROP -> {
                    listOf<Pair<String, Float?>>(
                        "Free" to null, "1:1" to 1f, "4:5" to 0.8f,
                        "16:9" to 16f / 9f, "9:16" to 9f / 16f
                    ).forEach { (label, ratio) ->
                        SmallChip(label, active = cropRatio == ratio) { onCropRatio(ratio) }
                    }
                    if (hasCrop) {
                        SmallChip("✓ Apply", active = true) { onApplyCrop() }
                        SmallChip("✕") { onCancelCrop() }
                    }
                }
                Tool.EYEDROPPER -> {
                    Box(Modifier.size(22.dp).clip(RoundedCornerShape(4.dp))
                        .background(fgColor).border(1.dp, PsLine, RoundedCornerShape(4.dp)))
                    Text("#%06X".format(fgColor.toArgb() and 0xFFFFFF),
                        color = PsText, fontSize = 11.sp, maxLines = 1, softWrap = false)
                    Text("Canvas ဖိဆွဲပြီး အရောင်ယူပါ", color = PsMuted, fontSize = 11.sp,
                        lineHeight = 15.sp, maxLines = 1, modifier = Modifier.weight(1f))
                }
                Tool.GRADIENT -> {
                    SmallChip("→ Transparent", active = gradientToTransparent) {
                        onGradientToTransparent(true)
                    }
                    SmallChip("→ BG", active = !gradientToTransparent) {
                        onGradientToTransparent(false)
                    }
                    SmallChip("✓ Apply", active = true) { onApplyGradient() }
                }
                Tool.TYPE -> {
                    SmallChip("Edit Text", active = true) { onEditText() }
                    if (hasTextLayer) {
                        MiniSlider("Size", textSize, 12f..400f,
                            "${textSize.roundToInt()}", Modifier.weight(1f),
                            onChange = { onTextSize(it) },
                            onStart = onTextSizeStart)
                    } else {
                        Text("Canvas နှိပ်ပြီး စာသား ထည့်ပါ", color = PsMuted,
                            fontSize = 11.sp, lineHeight = 15.sp, maxLines = 1,
                            modifier = Modifier.weight(1f))
                    }
                }
                Tool.HAND -> Text("ဆွဲပြီး canvas ရွှေ့ပါ · pinch = zoom",
                    color = PsMuted, fontSize = 11.sp, lineHeight = 15.sp,
                    maxLines = 1, modifier = Modifier.weight(1f))
                Tool.ZOOM -> {
                    SmallChip("−") { onZoomOut() }
                    Text("${(zoom * 100).roundToInt()}%", color = Color.White,
                        fontSize = 11.sp, maxLines = 1, softWrap = false)
                    SmallChip("+") { onZoomIn() }
                    SmallChip("Fit") { onZoomFit() }
                    SmallChip("100%") { onZoom100() }
                }
            }
            val hasMore = tool in listOf(
                Tool.BRUSH, Tool.ERASER, Tool.MOVE, Tool.MARQUEE, Tool.LASSO,
                Tool.CLONE, Tool.TRANSFORM, Tool.WARP, Tool.BGREMOVE,
                Tool.SHAPE, Tool.GRADIENT, Tool.TYPE, Tool.CROP
            )
            if (hasMore) {
                SmallChip(if (more) "Less ▴" else "More ▾", active = more) { more = !more }
            }
        }
        if (more) {
            Box(Modifier.fillMaxWidth().height(1.dp).background(PsLine))
            OptRow {
                when (tool) {
                    Tool.BRUSH, Tool.ERASER -> {
                        MiniSlider("Hardness", brushHardness, 0f..100f,
                            "${brushHardness.roundToInt()}%", Modifier.weight(1f),
                            onBrushHardness)
                        MiniSlider("Flow", brushFlow, 1f..100f,
                            "${brushFlow.roundToInt()}%", Modifier.weight(1f), onBrushFlow)
                        MiniSlider("Smooth", brushSmoothing, 0f..90f,
                            "${brushSmoothing.roundToInt()}%", Modifier.weight(1f),
                            onBrushSmoothing)
                        Box {
                            SmallChip("Preset ▾") { presetMenu = true }
                            DropdownMenu(expanded = presetMenu,
                                onDismissRequest = { presetMenu = false }) {
                                DropdownMenuItem(text = { Text("Soft", fontSize = 12.sp) },
                                    onClick = {
                                        presetMenu = false
                                        onBrushHardness(20f); onBrushOpacity(70f)
                                    })
                                DropdownMenuItem(text = { Text("Hard", fontSize = 12.sp) },
                                    onClick = {
                                        presetMenu = false
                                        onBrushHardness(100f); onBrushOpacity(100f)
                                    })
                                DropdownMenuItem(text = { Text("Fine", fontSize = 12.sp) },
                                    onClick = {
                                        presetMenu = false
                                        onBrushSize(8f); onBrushHardness(90f)
                                    })
                                DropdownMenuItem(text = { Text("Big", fontSize = 12.sp) },
                                    onClick = {
                                        presetMenu = false
                                        onBrushSize(160f); onBrushHardness(40f)
                                    })
                            }
                        }
                        if (tool == Tool.BRUSH && !maskEdit) {
                            SmallChip("Colour") { onOpenColorPicker() }
                        }
                    }
                    Tool.MOVE -> {
                        Text("Nudge 10px", color = PsMuted, fontSize = 11.sp, maxLines = 1)
                        SmallChip("←←") { onNudge(-10f, 0f) }
                        SmallChip("→→") { onNudge(10f, 0f) }
                        SmallChip("↑↑") { onNudge(0f, -10f) }
                        SmallChip("↓↓") { onNudge(0f, 10f) }
                        Text(if (autoSelect) "ပုံနှိပ်ရင် layer ရွေးမယ်"
                             else "ရွေးထားတဲ့ layer ပဲ ရွှေ့မယ်",
                            color = PsMuted, fontSize = 11.sp, lineHeight = 15.sp,
                            maxLines = 1, modifier = Modifier.weight(1f))
                    }
                    Tool.MARQUEE, Tool.LASSO -> {
                        if (tool == Tool.LASSO && selectMode == SelectMode.QUICK) {
                            MiniSlider("Brush", brushSize, 10f..300f,
                                "${brushSize.roundToInt()}", Modifier.weight(1f), onBrushSize)
                        }
                        MiniSlider("Feather", featherAmt, 0f..40f,
                            "${featherAmt.roundToInt()}", Modifier.weight(1f), onFeather)
                        SmallChip("Apply Feather") { onApplyFeather() }
                        SmallChip("Select All") { onSelectAll() }
                    }
                    Tool.CLONE -> {
                        MiniSlider("Opacity", brushOpacity, 1f..100f,
                            "${brushOpacity.roundToInt()}%", Modifier.weight(1f),
                            onBrushOpacity)
                        Text(
                            if (cloneSetSource) "Canvas နှိပ်ပြီး source ရွေးပါ"
                            else if (!hasCloneSource) "အရင် Set Source နှိပ်ပါ"
                            else "ဆွဲပြီး clone/heal လုပ်ပါ",
                            color = PsMuted, fontSize = 11.sp, lineHeight = 15.sp,
                            maxLines = 1, modifier = Modifier.weight(1f)
                        )
                    }
                    Tool.TRANSFORM -> {
                        SmallChip("Flip H") { onFlipLayer(true) }
                        SmallChip("Flip V") { onFlipLayer(false) }
                        SmallChip("✓ Apply", active = true) { onApplyTransform() }
                        SmallChip("✕ Cancel") { onCancelTransform() }
                        SmallChip("Reset") { onResetTransform() }
                    }
                    Tool.WARP -> {
                        MiniSlider("Liquify", liquifySize, 20f..400f,
                            "${liquifySize.roundToInt()}", Modifier.weight(1f),
                            onLiquifySize)
                        MiniSlider("Strength", liquifyStrength, 5f..100f,
                            "${liquifyStrength.roundToInt()}%", Modifier.weight(1f),
                            onLiquifyStrength)
                        SmallChip("Reset") { onResetWarp() }
                    }
                    Tool.BGREMOVE -> {
                        MiniSlider("Feather", bgFeather, 0f..20f,
                            "${bgFeather.roundToInt()}", Modifier.weight(1f), onBgFeather)
                        MiniSlider("Brush", brushSize, 5f..300f,
                            "${brushSize.roundToInt()}", Modifier.weight(1f), onBrushSize)
                        Text("အရောင်အခြေခံ (AI မဟုတ်)", color = PsMuted,
                            fontSize = 11.sp, lineHeight = 15.sp, maxLines = 1)
                    }
                    Tool.SHAPE, Tool.GRADIENT, Tool.TYPE -> {
                        SmallChip("Colour…") { onOpenColorPicker() }
                        if (recentColors.isNotEmpty()) {
                            Text("Recent", color = PsMuted, fontSize = 10.sp, maxLines = 1)
                            recentColors.take(6).forEach { c ->
                                Box(Modifier.size(20.dp).clip(CircleShape).background(c)
                                    .border(1.dp, PsLine, CircleShape)
                                    .clickable { onFgColor(c) })
                            }
                        }
                        Spacer(Modifier.weight(1f))
                    }
                    Tool.CROP -> {
                        SmallChip("3:2", active = cropRatio == 1.5f) { onCropRatio(1.5f) }
                        Text("ဧရိယာ ဆွဲရွေးပြီးမှ ✓ Apply နှိပ်ပါ", color = PsMuted,
                            fontSize = 11.sp, lineHeight = 15.sp, maxLines = 1,
                            modifier = Modifier.weight(1f))
                    }
                    else -> Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Compact slider: label + value on one line, thin track below. The value
 * text sits clear of the track/thumb (no overlap, v0.5.0).
 */
@Composable
fun MiniSlider(
    label: String, value: Float, range: ClosedFloatingPointRange<Float>,
    display: String, modifier: Modifier = Modifier,
    onChange: (Float) -> Unit, onStart: () -> Unit = {},
    onFinished: () -> Unit = {}
) {
    Column(modifier) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, color = PsMuted, fontSize = 10.sp, maxLines = 1,
                softWrap = false, modifier = Modifier.weight(1f))
            Text(display, color = Color.White, fontSize = 10.sp, maxLines = 1,
                softWrap = false)
        }
        PsThinSlider(value, range, Modifier.fillMaxWidth(), heightDp = 30, onStart = onStart, onFinished = onFinished) {
            onChange(it)
        }
    }
}

@Composable
fun ColorSwatches(current: Color, onPick: (Color) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Palette.forEach { c ->
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(c)
                    .border(if (c == current) 2.dp else 1.dp,
                        if (c == current) PsBlue else PsLine, CircleShape)
                    .clickable { onPick(c) }
            )
        }
    }
}

/**
 * Shared colour picker: HSV sliders + hex + preview + swatches + recent.
 * Used by brush/FG/BG, text and fx colours.
 */
@Composable
fun ColorPickerDialog(
    title: String,
    initial: Color,
    recentColors: List<Color> = emptyList(),
    onDismiss: () -> Unit,
    onPick: (Color) -> Unit
) {
    val initialHsv = remember(initial) {
        FloatArray(3).also {
            android.graphics.Color.colorToHSV(initial.toArgb(), it)
        }
    }
    var hue by remember(initial) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(initial) { mutableFloatStateOf(initialHsv[1] * 100f) }
    var value by remember(initial) { mutableFloatStateOf(initialHsv[2] * 100f) }
    val picked = Color(
        android.graphics.Color.HSVToColor(
            floatArrayOf(hue, (sat / 100f).coerceIn(0f, 1f), (value / 100f).coerceIn(0f, 1f))
        )
    )
    var hex by remember(initial) {
        mutableStateOf("%06X".format(initial.toArgb() and 0xFFFFFF))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PsPanel, shape = RoundedCornerShape(10.dp),
        title = { Text(title, color = Color.White, fontSize = 15.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        Modifier.size(54.dp).clip(RoundedCornerShape(6.dp))
                            .background(picked)
                            .border(1.dp, PsLine, RoundedCornerShape(6.dp))
                    )
                    Column {
                        Text(
                            "#%06X".format(picked.toArgb() and 0xFFFFFF),
                            color = Color.White, fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "R ${(picked.red * 255).roundToInt()} · " +
                                "G ${(picked.green * 255).roundToInt()} · " +
                                "B ${(picked.blue * 255).roundToInt()}",
                            color = PsMuted, fontSize = 11.sp
                        )
                    }
                }
                PsSliderRow("Hue", hue, 0f..360f, "${hue.roundToInt()}°") { hue = it }
                PsSliderRow("Saturation", sat, 0f..100f, "${sat.roundToInt()}%") { sat = it }
                PsSliderRow("Brightness", value, 0f..100f, "${value.roundToInt()}%") { value = it }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Hex #", color = PsMuted, fontSize = 11.sp)
                    OutlinedTextField(
                        value = hex,
                        onValueChange = { input ->
                            hex = input.filter {
                                it.isDigit() || it in 'a'..'f' || it in 'A'..'F'
                            }.take(6).uppercase()
                            if (hex.length == 6) {
                                val parsed = hex.toIntOrNull(16)
                                if (parsed != null) {
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(
                                        android.graphics.Color.rgb(
                                            (parsed shr 16) and 0xFF,
                                            (parsed shr 8) and 0xFF,
                                            parsed and 0xFF
                                        ), hsv
                                    )
                                    hue = hsv[0]; sat = hsv[1] * 100f; value = hsv[2] * 100f
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.width(120.dp)
                    )
                    PsChip("Apply Hex") {
                        if (hex.length == 6) {
                            hex.toIntOrNull(16)?.let { parsed ->
                                onPick(
                                    Color(
                                        android.graphics.Color.rgb(
                                            (parsed shr 16) and 0xFF,
                                            (parsed shr 8) and 0xFF,
                                            parsed and 0xFF
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                ColorSwatches(picked) { c ->
                    val hsv = FloatArray(3)
                    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
                    hue = hsv[0]; sat = hsv[1] * 100f; value = hsv[2] * 100f
                }
                if (recentColors.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent", color = PsMuted, fontSize = 10.sp)
                        recentColors.forEach { c ->
                            Box(
                                Modifier.size(22.dp).clip(CircleShape).background(c)
                                    .border(1.dp, PsLine, CircleShape)
                                    .clickable {
                                        val hsv = FloatArray(3)
                                        android.graphics.Color.colorToHSV(c.toArgb(), hsv)
                                        hue = hsv[0]; sat = hsv[1] * 100f
                                        value = hsv[2] * 100f
                                    }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onPick(picked) }) {
                Text("OK", color = PsBlue, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = PsMuted) }
        }
    )
}

// ---------------------------------------------------------------------------
// Layers panel
// ---------------------------------------------------------------------------

@Composable
fun LayersPanel(
    doc: Document, version: Int,
    onSelect: (String) -> Unit,
    onToggleEye: (Layer) -> Unit,
    onToggleLock: (Layer) -> Unit,
    onOpacity: (Layer, Int) -> Unit,
    onFill: (Layer, Int) -> Unit,
    onBeforeOpacityFill: () -> Unit = {},
    onOpacityFillFinished: () -> Unit = {},
    onBlend: (Layer, Blend) -> Unit,
    onAddPaint: () -> Unit, onAddImage: () -> Unit, onAddText: () -> Unit,
    onDuplicate: () -> Unit, onDelete: () -> Unit,
    onMove: (Layer, Int) -> Unit,
    onRename: (Layer) -> Unit,
    onMaskPhase2: () -> Unit = {},
    // Phase 2
    maskEdit: Boolean = false,
    onMaskTap: (Layer) -> Unit = {},
    onMaskButton: () -> Unit = {},
    onFxButton: () -> Unit = {},
    onAddAdjustment: () -> Unit = {},
    onGroupButton: () -> Unit = {},
    onLinkToggle: (Layer) -> Unit = {},
    onToggleGroup: (Layer) -> Unit = {},
    channelView: Int = 0, onChannelView: (Int) -> Unit = {},
    onSavePath: () -> Unit = {},
    onLoadPath: (SavedPath) -> Unit = {},
    onDeletePath: (SavedPath) -> Unit = {},
    hasSelection: Boolean = false,
    onDeselect: () -> Unit = {},
    onHint: (String) -> Unit = {},
    // v0.5.1 drag-to-reorder: start returns false if the layer cannot be
    // dragged (locked); swap fires live as the finger crosses each row;
    // end reports whether the order actually changed (history handling).
    onReorderStart: (Layer) -> Boolean = { false },
    // One panel step: +1 = dragged down one row, -1 = up one row.
    // Returns false when already at the edge. The neighbour is resolved
    // fresh by the caller so live swaps never use a stale list.
    onReorderStep: (Layer, Int) -> Boolean = { _, _ -> false },
    onReorderEnd: (Boolean) -> Unit = {}
) {
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var blendMenu by remember { mutableStateOf(false) }
    var fillExpanded by remember { mutableStateOf(false) }
    var addMenu by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) } // 0 Layers, 1 Channels, 2 Paths
    val sel = doc.selected()
    Column(Modifier.fillMaxSize().background(PsPanel).clipToBounds()) {
        Row(
            Modifier.fillMaxWidth().height(38.dp).background(PsPanel)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            listOf("Layers", "Channels", "Paths").forEachIndexed { i, label ->
                Box(
                    Modifier.height(38.dp).clickable { tab = i },
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (tab == i) Color.White else PsMuted,
                        fontSize = 12.sp,
                        fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal)
                }
            }
            Spacer(Modifier.weight(1f))
            // Stable slot (no layout jump when selection clears): the one
            // layer-deselect button, labelled "Layer ✕" to distinguish it
            // from the selection bar's "Selection ✕".
            Box(
                Modifier.width(76.dp).height(28.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (sel != null) PsSelected else Color.Transparent)
                    .border(1.dp, if (sel != null) PsBlue else Color.Transparent,
                        RoundedCornerShape(10.dp))
                    .clickable(enabled = sel != null) { onDeselect() },
                contentAlignment = Alignment.Center
            ) {
                if (sel != null) Text("Layer ✕", color = Color.White, fontSize = 10.sp,
                    maxLines = 1, softWrap = false)
            }
            Spacer(Modifier.width(8.dp))
            Text("${doc.layers.size} layers", color = PsMuted, fontSize = 10.sp,
                maxLines = 1, softWrap = false)
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(PsBlue))

        if (tab == 1) {
            // Channels
            Column(Modifier.weight(1f).padding(12.dp)) {
                Text("Channel ကြည့်ရန် (preview သာ)", color = PsMuted, fontSize = 10.sp)
                Spacer(Modifier.height(10.dp))
                listOf("RGB (အရောင်စုံ)" to 0, "Red" to 1, "Green" to 2, "Blue" to 3)
                    .forEach { (label, ch) ->
                        Row(
                            Modifier.fillMaxWidth()
                                .background(if (channelView == ch) PsSelected else Color.Transparent)
                                .clickable { onChannelView(ch) }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(Modifier.size(width = 38.dp, height = 26.dp)
                                .background(when (ch) {
                                    1 -> Color(0xFF8B2E2E); 2 -> Color(0xFF2E7D5B)
                                    3 -> Color(0xFF2E4A8B); else -> Color(0xFF555555)
                                }).border(1.dp, Color(0xFF555555)))
                            Text(label, color = PsText, fontSize = 12.sp)
                            if (channelView == ch) Text("◉", color = PsBlue, fontSize = 13.sp)
                        }
                    }
            }
            return@Column
        }
        if (tab == 2) {
            // Paths
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    PsChip("Save Selection as Path", active = hasSelection) { onSavePath() }
                    if (!hasSelection) Text("အရင် selection လုပ်ပါ", color = PsMuted, fontSize = 10.sp)
                }
                Spacer(Modifier.height(10.dp))
                if (doc.paths.isEmpty()) {
                    Text("Path မရှိသေးပါ။ အရင် Lasso/Wand နဲ့ selection လုပ်ပြီး " +
                        "\"Save Selection as Path\" နှိပ်ပါ။",
                        color = PsMuted, fontSize = 11.sp, lineHeight = 17.sp)
                }
                doc.paths.forEach { path ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(Modifier.size(width = 38.dp, height = 26.dp)
                            .background(Color(0xFF242424)).border(1.dp, Color(0xFF555555))) {
                            path.mask?.let { m ->
                                Image(bitmap = remember(path.name, thumbSampleHash(m)) { layerThumb("path:" + path.name, m) },
                                    contentDescription = path.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize())
                            }
                        }
                        Text(path.name, color = PsText, fontSize = 12.sp,
                            modifier = Modifier.weight(1f))
                        PsChip("Load") { onLoadPath(path) }
                        Box(Modifier.size(40.dp).clickable { onDeletePath(path) },
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Delete, "Delete path",
                                tint = Color(0xFF888888), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            return@Column
        }

        // Blend + Opacity in ONE compact row; Fill behind the expand
        // chevron. Always present (disabled look when nothing selected) so
        // the panel never jumps when selection clears (v0.5.0).
        Column(
            Modifier.fillMaxWidth().background(PsPanel)
                .padding(horizontal = 10.dp, vertical = 2.dp)
        ) {
            Row(
                Modifier.height(38.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    SmallChip("${sel?.blend?.label ?: "Normal"} ▾") {
                        if (sel != null) blendMenu = true
                        else onHint("အရင် layer တစ်ခု ရွေးပါ")
                    }
                    DropdownMenu(expanded = blendMenu, onDismissRequest = { blendMenu = false }) {
                        Blend.entries.forEach { b ->
                            DropdownMenuItem(
                                text = { Text(b.label, fontSize = 12.sp) },
                                onClick = {
                                    blendMenu = false
                                    sel?.let { onBlend(it, b) }
                                }
                            )
                        }
                    }
                }
                Text("Opacity", color = if (sel != null) PsMuted else Color(0xFF666666),
                    fontSize = 11.sp, maxLines = 1, softWrap = false)
                PsThinSlider(
                    (sel?.opacity ?: 100).toFloat(), 0f..100f, Modifier.weight(1f),
                    heightDp = 30, onStart = { if (sel != null) onBeforeOpacityFill() },
                    onFinished = { onOpacityFillFinished() }
                ) { v -> sel?.let { onOpacity(it, v.roundToInt()) } }
                Box(Modifier.width(42.dp), contentAlignment = Alignment.CenterEnd) {
                    Text("${sel?.opacity ?: 100}%",
                        color = if (sel != null) Color.White else Color(0xFF666666),
                        fontSize = 11.sp, maxLines = 1, softWrap = false)
                }
                Box(
                    Modifier.size(32.dp).clickable { fillExpanded = !fillExpanded },
                    contentAlignment = Alignment.Center
                ) {
                    Text(if (fillExpanded) "▴" else "▾", color = PsBlue, fontSize = 14.sp)
                }
            }
            if (fillExpanded) {
                Row(
                    Modifier.height(38.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Spacer(Modifier.width(84.dp))
                    Text("Fill", color = if (sel != null) PsMuted else Color(0xFF666666),
                        fontSize = 11.sp, maxLines = 1, softWrap = false,
                        modifier = Modifier.width(42.dp))
                    PsThinSlider(
                        (sel?.fill ?: 100).toFloat(), 0f..100f, Modifier.weight(1f),
                        heightDp = 30, onStart = { if (sel != null) onBeforeOpacityFill() },
                    onFinished = { onOpacityFillFinished() }
                    ) { v -> sel?.let { onFill(it, v.roundToInt()) } }
                    Box(Modifier.width(42.dp), contentAlignment = Alignment.CenterEnd) {
                        Text("${sel?.fill ?: 100}%",
                            color = if (sel != null) Color.White else Color(0xFF666666),
                            fontSize = 11.sp, maxLines = 1, softWrap = false)
                    }
                    Spacer(Modifier.width(32.dp))
                }
            }
        }
        // Layer rows (top layer first, like Photoshop). LazyColumn with stable
        // keys + fixed row height + opaque rows: no ghost/overlap while scrolling.
        val collapsedGroups = doc.layers
            .filter { it.type == LayerType.GROUP && !it.groupExpanded }
            .map { it.id }.toSet()
        val visibleLayers = doc.layers.asReversed()
            .filter { !(it.groupId != null && it.groupId in collapsedGroups) }
        if (doc.layers.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().background(PsPanel)
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Layer မရှိသေးပါ", color = Color.White, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text("အောက်က + ခလုတ်နဲ့ Paint layer အသစ် ထည့်ပါ၊ " +
                    "ဒါမှမဟုတ် ပုံ/စာသား layer ထည့်ပါ။",
                    color = PsMuted, fontSize = 11.sp, lineHeight = 17.sp)
            }
        }
        else LazyColumn(Modifier.weight(1f).fillMaxWidth().background(PsPanel)) {
            itemsIndexed(visibleLayers, key = { _, it -> it.id }) { _, layer ->
                val isSel = layer.id == doc.selectedId
                val isDragging = draggingId == layer.id
                val indent = if (layer.groupId != null) 18.dp else 0.dp
                Row(
                    Modifier.fillMaxWidth().height(50.dp)
                        .zIndex(if (isDragging) 2f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetPx else 0f
                            shadowElevation = if (isDragging) 12f else 0f
                        }
                        .background(
                            when {
                                isDragging -> Color(0xFF2E4A63)
                                isSel -> PsSelected
                                else -> PsPanel
                            }
                        )
                        .border(
                            if (isDragging) 1.dp else 0.dp,
                            if (isDragging) PsBlue else Color.Transparent
                        )
                        .clickable { onSelect(layer.id) }
                        .padding(start = indent, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        Modifier.width(4.dp).fillMaxHeight()
                            .background(if (isSel) PsBlue else Color.Transparent)
                    )
                    Box(
                        Modifier.size(40.dp).clickable { onToggleEye(layer) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (layer.visible) Icons.Filled.Visibility
                            else Icons.Filled.VisibilityOff,
                            "Visibility",
                            tint = if (layer.visible) PsText else Color(0xFF666666),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    if (layer.type == LayerType.GROUP) {
                        Box(Modifier.size(40.dp).clickable { onToggleGroup(layer) },
                            contentAlignment = Alignment.Center) {
                            Text(if (layer.groupExpanded) "▼" else "▶",
                                color = PsMuted, fontSize = 12.sp)
                        }
                        Icon(Icons.Filled.Folder, "Group", tint = Color(0xFFD9A441),
                            modifier = Modifier.size(20.dp))
                    } else {
                        Box(
                            Modifier.size(width = 40.dp, height = 32.dp)
                                .background(Color(0xFF3A3A3A))
                                .border(1.dp, Color(0xFF555555))
                        ) {
                            // Transparency checkerboard behind the thumbnail
                            Canvas(Modifier.fillMaxSize()) {
                                val cell = 6.dp.toPx()
                                var yy = 0f
                                var rowIdx = 0
                                while (yy < size.height) {
                                    var xx = 0f
                                    var colIdx = 0
                                    while (xx < size.width) {
                                        if ((rowIdx + colIdx) % 2 == 0) {
                                            drawRect(
                                                Color(0xFF4A4A4A),
                                                Offset(xx, yy),
                                                androidx.compose.ui.geometry.Size(cell, cell)
                                            )
                                        }
                                        xx += cell; colIdx++
                                    }
                                    yy += cell; rowIdx++
                                }
                            }
                            when {
                                layer.type == LayerType.TEXT -> Text("T", color = Color.White,
                                    fontSize = 15.sp, fontFamily = FontFamily.Serif,
                                    modifier = Modifier.align(Alignment.Center))
                                layer.type == LayerType.SHAPE -> Box(
                                    Modifier.size(18.dp).align(Alignment.Center)
                                        .background(Color(layer.shapeColor))
                                )
                                layer.type == LayerType.ADJUSTMENT -> Text("◐", color = Color.White,
                                    fontSize = 16.sp, modifier = Modifier.align(Alignment.Center))
                                layer.bitmap != null -> Image(
                                    bitmap = remember(layer.id, thumbSampleHash(layer.bitmap)) {
                                        layerThumb(layer.id, layer.bitmap!!)
                                    },
                                    contentDescription = layer.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        // Mask thumbnail (real when mask exists)
                        if (layer.mask != null) {
                            Box(
                                Modifier.size(40.dp).clickable { onMaskTap(layer) },
                                contentAlignment = Alignment.Center
                            ) {
                            Box(
                                Modifier.size(width = 32.dp, height = 32.dp)
                                    .background(Color.White)
                                    .border(
                                        if (maskEdit && isSel) 2.dp else 1.dp,
                                        if (maskEdit && isSel) PsBlue else Color(0xFF555555)
                                    )
                            ) {
                                Image(
                                    bitmap = remember(layer.id, thumbSampleHash(layer.mask)) {
                                        layerThumb(layer.id + ":mask", layer.mask!!)
                                    },
                                    contentDescription = "Layer mask",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (!layer.maskEnabled) {
                                    Text("✕", color = Color(0xFFE4572E), fontSize = 14.sp,
                                        modifier = Modifier.align(Alignment.Center))
                                }
                            }
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        Text(layer.name, color = Color(0xFFE6E6E6), fontSize = 12.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                            maxLines = 1, softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(
                            layer.typeLabel() +
                                (if (layer.opacity < 100) " · ${layer.opacity}%" else "") +
                                (if (layer.mask != null) " · Mask" else ""),
                            color = PsMuted, fontSize = 9.sp
                        )
                    }
                    if (isSel) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(PsBlue)
                                .clickable { onDeselect() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("✓", color = Color.White, fontSize = 15.sp,
                                fontWeight = FontWeight.Bold)
                        }
                    }
                    if (layer.effects.anyOn())
                        Text("fx", color = PsBlue, fontSize = 10.sp, fontStyle = FontStyle.Italic)
                    if (layer.linked)
                        Icon(Icons.Filled.Link, "Linked", tint = PsBlue,
                            modifier = Modifier.size(14.dp))
                    Box(
                        Modifier.size(40.dp).clickable { onToggleLock(layer) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (layer.locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                            "Lock",
                            tint = if (layer.locked) PsBlue else Color(0xFF777777),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    // Drag handle (≡): press and drag vertically to reorder.
                    // The handle consumes the gesture so list scrolling only
                    // happens from the rest of the row. Locked layers cannot
                    // be dragged (dimmed handle + one deduped hint).
                    Box(
                        Modifier.size(width = 36.dp, height = 50.dp)
                            .pointerInput(layer.id, layer.locked) {
                                if (layer.locked) {
                                    detectVerticalDragGestures(
                                        onDragStart = {
                                            onHint("\"${layer.name}\" lock ချထားပါတယ် — " +
                                                "အစဉ်ပြောင်းဖို့ lock အရင်ဖွင့်ပါ")
                                        },
                                        onVerticalDrag = { change, _ -> change.consume() }
                                    )
                                } else {
                                    var movedAny = false
                                    var accum = 0f
                                    // Long-press then drag: a plain vertical
                                    // drag would fight LazyColumn scrolling.
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            if (onReorderStart(layer)) {
                                                draggingId = layer.id
                                                dragOffsetPx = 0f
                                                accum = 0f
                                                movedAny = false
                                                onSelect(layer.id)
                                            }
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            if (draggingId != layer.id) return@detectDragGesturesAfterLongPress
                                            accum += dragAmount.y
                                            val rowPx = 51.dp.toPx()
                                            // Live swap as the finger crosses
                                            // each row; other rows shift.
                                            while (accum > rowPx / 2f) {
                                                if (!onReorderStep(layer, +1)) {
                                                    accum = rowPx / 2f; break
                                                }
                                                movedAny = true
                                                accum -= rowPx
                                            }
                                            while (accum < -rowPx / 2f) {
                                                if (!onReorderStep(layer, -1)) {
                                                    accum = -rowPx / 2f; break
                                                }
                                                movedAny = true
                                                accum += rowPx
                                            }
                                            dragOffsetPx = accum
                                                .coerceIn(-rowPx, rowPx)
                                        },
                                        onDragEnd = {
                                            if (draggingId == layer.id) {
                                                draggingId = null
                                                dragOffsetPx = 0f
                                                onReorderEnd(movedAny)
                                            }
                                        },
                                        onDragCancel = {
                                            if (draggingId == layer.id) {
                                                draggingId = null
                                                dragOffsetPx = 0f
                                                onReorderEnd(movedAny)
                                            }
                                        }
                                    )
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.DragHandle, "Drag to reorder layer",
                            tint = when {
                                layer.locked -> Color(0xFF555555)
                                isDragging -> PsBlue
                                else -> Color(0xFF999999)
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF383838)))
            }
        }
        Text(
            "≡ ကို ဖိဆွဲပြီး layer အစဉ် ပြောင်းနိုင်ပါတယ်",
            color = Color(0xFF888888), fontSize = 9.sp, lineHeight = 13.sp,
            maxLines = 1, softWrap = false,
            modifier = Modifier.fillMaxWidth().background(PsPanel)
                .padding(horizontal = 12.dp, vertical = 3.dp)
        )
        // Footer: ONE row of icons (v0.5.0). Long-press any icon for its
        // name. Add-menu holds Paint/Image/Text/Adjustment layer creation.
        Box(Modifier.fillMaxWidth().height(1.dp).background(PsLine))
        Row(
            Modifier.fillMaxWidth().height(44.dp).background(PsPanel)
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                LayerFooterBtn("Add layer", onHint, {
                    Icon(Icons.Filled.Add, "Add layer", tint = PsBlue,
                        modifier = Modifier.size(21.dp))
                }) { addMenu = true }
                DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                    DropdownMenuItem(text = { Text("Paint layer", fontSize = 12.sp) },
                        onClick = { addMenu = false; onAddPaint() })
                    DropdownMenuItem(text = { Text("Image layer…", fontSize = 12.sp) },
                        onClick = { addMenu = false; onAddImage() })
                    DropdownMenuItem(text = { Text("Text layer", fontSize = 12.sp) },
                        onClick = { addMenu = false; onAddText() })
                    DropdownMenuItem(text = { Text("Adjustment layer", fontSize = 12.sp) },
                        onClick = { addMenu = false; onAddAdjustment() })
                }
            }
            LayerFooterBtn("Duplicate layer", onHint, {
                Icon(Icons.Filled.ContentCopy, "Duplicate layer",
                    tint = if (sel != null) PsText else Color(0xFF666666),
                    modifier = Modifier.size(18.dp))
            }) { if (sel != null) onDuplicate() else onHint("အရင် layer တစ်ခု ရွေးပါ") }
            LayerFooterBtn("Move layer up", onHint, {
                Icon(Icons.Filled.KeyboardArrowUp, "Move layer up",
                    tint = if (sel != null) PsText else Color(0xFF666666),
                    modifier = Modifier.size(21.dp))
            }) { if (sel != null) onMove(sel, +1) else onHint("အရင် layer တစ်ခု ရွေးပါ") }
            LayerFooterBtn("Move layer down", onHint, {
                Icon(Icons.Filled.KeyboardArrowDown, "Move layer down",
                    tint = if (sel != null) PsText else Color(0xFF666666),
                    modifier = Modifier.size(21.dp))
            }) { if (sel != null) onMove(sel, -1) else onHint("အရင် layer တစ်ခု ရွေးပါ") }
            LayerFooterBtn("Rename layer", onHint, {
                Icon(Icons.Filled.Edit, "Rename layer",
                    tint = if (sel != null) PsText else Color(0xFF666666),
                    modifier = Modifier.size(18.dp))
            }) { if (sel != null) onRename(sel) else onHint("အရင် layer တစ်ခု ရွေးပါ") }
            LayerFooterBtn("Link layer", onHint, {
                Icon(Icons.Filled.Link, "Link layer",
                    tint = if (sel?.linked == true) PsBlue else PsText,
                    modifier = Modifier.size(18.dp))
            }) {
                if (sel != null) onLinkToggle(sel)
                else onHint("အရင် layer တစ်ခု ရွေးပါ")
            }
            LayerFooterBtn("Layer effects (fx)", onHint, {
                Text("fx", color = if (sel?.effects?.anyOn() == true) PsBlue else PsText,
                    fontSize = 14.sp, fontStyle = FontStyle.Italic)
            }) { onFxButton() }
            LayerFooterBtn("Layer mask", onHint, {
                Box(Modifier.size(18.dp).border(1.dp, PsText),
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.size(8.dp).background(PsText, CircleShape))
                }
            }) { onMaskButton() }
            LayerFooterBtn("Group / ungroup", onHint, {
                Icon(Icons.Filled.Folder, "Group layers", tint = PsText,
                    modifier = Modifier.size(19.dp))
            }) { onGroupButton() }
            LayerFooterBtn("Delete layer", onHint, {
                Icon(Icons.Filled.Delete, "Delete layer",
                    tint = if (sel != null) PsText else Color(0xFF666666),
                    modifier = Modifier.size(19.dp))
            }) { onDelete() }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LayerFooterBtn(
    label: String,
    onHint: (String) -> Unit,
    content: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Box(
        Modifier.size(36.dp).combinedClickable(
            onClick = onClick,
            onLongClick = { onHint(label) }
        ),
        contentAlignment = Alignment.Center
    ) { content() }
}

// ---------------------------------------------------------------------------
// Adjustments panel: histogram + curves + sliders + film presets
// ---------------------------------------------------------------------------

@Composable
fun AdjustPanel(
    doc: Document, composite: Bitmap,
    onChanged: () -> Unit,
    onFinished: () -> Unit = {},
    onBeforeChange: () -> Unit,
    onApplyCurves: (IntArray) -> Unit
) {
    val sel = doc.selected()
    var curveX1 by remember { mutableFloatStateOf(0.25f) }
    var curveY1 by remember { mutableFloatStateOf(0.25f) }
    var curveX2 by remember { mutableFloatStateOf(0.75f) }
    var curveY2 by remember { mutableFloatStateOf(0.75f) }
    // Debounced histogram: recomputed shortly after slider drags settle,
    // never on every tick.
    var hist by remember { mutableStateOf(Array(3) { IntArray(128) }) }
    LaunchedEffect(composite) {
        delay(170)
        hist = withContext(kotlinx.coroutines.Dispatchers.Default) {
            histogram(composite)
        }
    }
    var adjHistoryPushed by remember(sel?.id) { mutableStateOf(false) }
    fun adjChange(apply: () -> Unit) {
        if (!adjHistoryPushed) { onBeforeChange(); adjHistoryPushed = true }
        apply(); onChanged()
    }

    Column(Modifier.fillMaxSize().background(PsPanel).clipToBounds()) {
        // Fixed opaque header — scrolling content can never bleed over it.
        Row(
            Modifier.fillMaxWidth().height(38.dp).background(PsPanel)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text("Adjustments", color = Color.White, fontSize = 12.sp,
                fontWeight = FontWeight.Bold)
            Text(sel?.name ?: "Layer ရွေးမထားပါ", color = PsMuted, fontSize = 11.sp,
                maxLines = 1, softWrap = false,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f))
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(PsBlue))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp)
        ) {
        Spacer(Modifier.height(8.dp))
        if (sel == null) {
            Text("Layer ရွေးမထားပါ။ Layers panel မှာ layer တစ်ခုကို နှိပ်ရွေးပြီးမှ " +
                "adjustment ချိန်ပါ။", color = PsMuted, fontSize = 11.sp, lineHeight = 17.sp)
            return@Column
        }
        if (sel.type == LayerType.GROUP) {
            Text("Group ကို တိုက်ရိုက် adjust လုပ်လို့ မရပါ။ Group ထဲက layer ကို " +
                "ရွေးပါ၊ ဒါမှမဟုတ် Adjustment Layer ထည့်ပါ။",
                color = PsMuted, fontSize = 11.sp, lineHeight = 17.sp)
            return@Column
        }
        Text("Layer: ${sel.name} · non-destructive", color = PsMuted, fontSize = 10.sp)
        Spacer(Modifier.height(6.dp))

        // Histogram + Curves graph
        Canvas(
            Modifier.fillMaxWidth().height(118.dp)
                .background(Color(0xFF242424)).border(1.dp, Color(0xFF3D3D3D))
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        val x = (change.position.x / size.width).coerceIn(0f, 1f)
                        val y = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                        if (abs(x - curveX1) + abs(y - curveY1) < abs(x - curveX2) + abs(y - curveY2)) {
                            curveX1 = x.coerceIn(0.02f, 0.48f); curveY1 = y
                        } else {
                            curveX2 = x.coerceIn(0.52f, 0.98f); curveY2 = y
                        }
                        change.consume()
                    }
                }
        ) {
            // Fine 128-bin histogram, log scale, muted channel colours.
            val maxBin = max(1, hist.maxOf { it.max() })
            val logMax = ln(1f + maxBin)
            val barW = size.width / 128f
            // Grid
            for (g in 1..3) {
                val gy = size.height * g / 4f
                drawLine(Color(0xFF383838), Offset(0f, gy), Offset(size.width, gy), 1f)
            }
            val colors = listOf(
                Color(0x66D95F5F), Color(0x665FA86B), Color(0x665F7FD9)
            )
            for (ch in 0..2) {
                for (i in 0 until 128) {
                    val v = hist[ch][i]
                    if (v == 0) continue
                    val h = ln(1f + v) / logMax * size.height * 0.94f
                    drawRect(
                        colors[ch], Offset(i * barW, size.height - h),
                        androidx.compose.ui.geometry.Size(max(1f, barW - 0.5f), h)
                    )
                }
            }
            // Diagonal + curve
            drawLine(Color(0xFF666666), Offset(0f, size.height), Offset(size.width, 0f), 1f)
            val lut = curveLut(curveX1, curveY1, curveX2, curveY2)
            val path = Path()
            for (i in 0..255 step 4) {
                val x = i / 255f * size.width
                val y = size.height - lut[i] / 255f * size.height
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path, PsBlue, style = Stroke(2f))
            listOf(curveX1 to curveY1, curveX2 to curveY2).forEach { (px, py) ->
                drawCircle(Color.White, 6f, Offset(px * size.width, (1 - py) * size.height))
                drawCircle(PsBlue, 6f, Offset(px * size.width, (1 - py) * size.height), style = Stroke(2f))
            }
        }
        Row(
            Modifier.padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Curves အစက်တွေ ဆွဲချိန်ပါ", color = PsMuted, fontSize = 10.sp)
            PsChip("Reset Curve") {
                curveX1 = 0.25f; curveY1 = 0.25f; curveX2 = 0.75f; curveY2 = 0.75f
            }
            PsChip("Apply Curves", active = true) {
                onApplyCurves(curveLut(curveX1, curveY1, curveX2, curveY2))
            }
        }

        val adj = sel.adj
        PsSliderRow("Exposure", adj.exposure, -100f..100f, "%+.0f".format(adj.exposure), onFinished = { adjHistoryPushed = false; onFinished() }) {
            adjChange { adj.exposure = it }
        }
        PsSliderRow("Contrast", adj.contrast, -100f..100f, "%+.0f".format(adj.contrast), onFinished = { adjHistoryPushed = false; onFinished() }) {
            adjChange { adj.contrast = it }
        }
        PsSliderRow("Highlights", adj.highlights, -100f..100f, "%+.0f".format(adj.highlights), onFinished = { adjHistoryPushed = false; onFinished() }) {
            adjChange { adj.highlights = it }
        }
        PsSliderRow("Shadows", adj.shadows, -100f..100f, "%+.0f".format(adj.shadows), onFinished = { adjHistoryPushed = false; onFinished() }) {
            adjChange { adj.shadows = it }
        }
        PsSliderRow("Saturation", adj.saturation, -100f..100f, "%+.0f".format(adj.saturation), onFinished = { adjHistoryPushed = false; onFinished() }) {
            adjChange { adj.saturation = it }
        }
        PsSliderRow("Temperature", adj.temperature, -100f..100f, "%+.0f".format(adj.temperature), onFinished = { adjHistoryPushed = false; onFinished() }) {
            adjChange { adj.temperature = it }
        }

        Spacer(Modifier.height(8.dp))
        Text("Film Presets", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            val presets = listOf(
                "Original" to Adjustments(),
                "Cinema" to Adjustments(contrast = 22f, saturation = -12f, temperature = 10f, shadows = -14f),
                "Warm Film" to Adjustments(exposure = 6f, contrast = 10f, saturation = 8f, temperature = 34f),
                "Cool Night" to Adjustments(exposure = -6f, contrast = 16f, saturation = -6f, temperature = -36f),
                "B&W" to Adjustments(contrast = 18f, saturation = -100f),
                "Vivid" to Adjustments(contrast = 14f, saturation = 42f, highlights = 10f),
                "Fade" to Adjustments(exposure = 12f, contrast = -26f, saturation = -18f, shadows = 30f)
            )
            presets.forEach { (name, preset) ->
                PsChip(name) {
                    onBeforeChange()
                    sel.adj = preset.copyAll()
                    onChanged()
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// Properties panel
// ---------------------------------------------------------------------------

@Composable
fun PropertiesPanel(
    doc: Document, settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onChanged: () -> Unit, onBeforeChange: () -> Unit,
    onRename: (Layer) -> Unit,
    onCanvasTransformed: () -> Unit = {},
    // v0.5.1: position actions go through the editor so group children /
    // linked layers move together and locked layers are guarded.
    onCentreLayer: () -> Unit = {},
    onBringIntoCanvas: () -> Unit = {},
    onMoveBy: (Float, Float) -> Unit = { _, _ -> }
) {
    val sel = doc.selected()
    Column(
        Modifier.fillMaxSize().background(PsPanel).clipToBounds()
            .verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)
    ) {
        Text("Properties", color = Color.White, fontSize = 12.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
        if (sel == null) {
            Spacer(Modifier.height(8.dp))
            Text("Layer ရွေးမထားပါ။ Layers panel မှာ layer တစ်ခုကို နှိပ်ရွေးရင် " +
                "သူ့ position / size / transform တွေ ဒီမှာ ပေါ်ပါမယ်။",
                color = PsMuted, fontSize = 11.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(14.dp))
            Text("Canvas / Image", color = Color.White, fontSize = 11.sp,
                fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                PsChip("Rotate 90°") {
                    onBeforeChange(); transformCanvas(doc, "rotate90"); onCanvasTransformed()
                }
                PsChip("Flip H") {
                    onBeforeChange(); transformCanvas(doc, "flipH"); onCanvasTransformed()
                }
                PsChip("Flip V") {
                    onBeforeChange(); transformCanvas(doc, "flipV"); onCanvasTransformed()
                }
            }
            return@Column
        }
        Spacer(Modifier.height(6.dp))
        Text("${sel.name} · ${sel.typeLabel()}", color = PsText, fontSize = 11.sp)
        Text(
            "Position X ${sel.offsetX.roundToInt()} · Y ${sel.offsetY.roundToInt()}" +
                (sel.bitmap?.let { " · ${it.width} × ${it.height} px" } ?: ""),
            color = PsMuted, fontSize = 10.sp
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PsChip("Rename") { onRename(sel) }
            PsChip(if (sel.locked) "Unlock" else "Lock", active = sel.locked) {
                sel.locked = !sel.locked; onChanged()
            }
            PsChip("Centre") { onCentreLayer() }
            PsChip("Canvas ထဲ ပြန်သွင်း") { onBringIntoCanvas() }
        }
        Spacer(Modifier.height(10.dp))
        Text("Nudge (10 px)", color = PsMuted, fontSize = 10.sp)
        Spacer(Modifier.height(5.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PsChip("←") { onMoveBy(-10f, 0f) }
            PsChip("→") { onMoveBy(10f, 0f) }
            PsChip("↑") { onMoveBy(0f, -10f) }
            PsChip("↓") { onMoveBy(0f, 10f) }
        }
        Spacer(Modifier.height(10.dp))
        Text("Scale Layer", color = PsMuted, fontSize = 10.sp)
        Spacer(Modifier.height(5.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            listOf(0.8f, 0.9f, 1.1f, 1.25f).forEach { f ->
                PsChip("${(f * 100).roundToInt()}%") {
                    onBeforeChange()
                    if (sel.type == LayerType.TEXT) {
                        sel.textSize = (sel.textSize * f).coerceIn(8f, 800f)
                    } else sel.bitmap?.let { bmp ->
                        val nw = max(8, (bmp.width * f).roundToInt())
                        val nh = max(8, (bmp.height * f).roundToInt())
                        if (nw <= MAX_DOC_DIMENSION && nh <= MAX_DOC_DIMENSION) {
                            sel.bitmap = Bitmap.createScaledBitmap(bmp, nw, nh, true)
                        }
                    }
                    onChanged()
                }
            }
            PsChip("Fit Width") {
                onBeforeChange()
                sel.bitmap?.let { bmp ->
                    val f = doc.width.toFloat() / bmp.width
                    sel.bitmap = Bitmap.createScaledBitmap(
                        bmp, doc.width, max(8, (bmp.height * f).roundToInt()), true
                    )
                    sel.offsetX = 0f
                }
                onChanged()
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("Transform (numeric)", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        var posX by remember(sel.id, sel.offsetX) { mutableStateOf(sel.offsetX.roundToInt().toString()) }
        var posY by remember(sel.id, sel.offsetY) { mutableStateOf(sel.offsetY.roundToInt().toString()) }
        var rot by remember(sel.id, sel.rotation) { mutableStateOf(sel.rotation.roundToInt().toString()) }
        var scl by remember(sel.id, sel.scaleX) { mutableStateOf((sel.scaleX * 100).roundToInt().toString()) }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(posX, { posX = it.filter { c -> c.isDigit() || c == '-' } },
                label = { Text("X px", fontSize = 9.sp) }, singleLine = true,
                modifier = Modifier.weight(1f))
            OutlinedTextField(posY, { posY = it.filter { c -> c.isDigit() || c == '-' } },
                label = { Text("Y px", fontSize = 9.sp) }, singleLine = true,
                modifier = Modifier.weight(1f))
            OutlinedTextField(rot, { rot = it.filter { c -> c.isDigit() || c == '-' } },
                label = { Text("Rotate °", fontSize = 9.sp) }, singleLine = true,
                modifier = Modifier.weight(1f))
            OutlinedTextField(scl, { scl = it.filter { c -> c.isDigit() } },
                label = { Text("Scale %", fontSize = 9.sp) }, singleLine = true,
                modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PsChip("Apply Transform", active = true) {
                onBeforeChange()
                // Position as a delta so group children / linked layers
                // follow instead of being left behind.
                val dx = (posX.toFloatOrNull() ?: sel.offsetX) - sel.offsetX
                val dy = (posY.toFloatOrNull() ?: sel.offsetY) - sel.offsetY
                if (dx != 0f || dy != 0f) doc.moveLayerBy(sel, dx, dy)
                rot.toFloatOrNull()?.let { sel.rotation = it }
                scl.toFloatOrNull()?.let {
                    val v = (it / 100f).coerceIn(0.05f, 8f)
                    sel.scaleX = v; sel.scaleY = v
                }
                onChanged()
            }
            PsChip("Reset") {
                onBeforeChange()
                sel.rotation = 0f; sel.scaleX = 1f; sel.scaleY = 1f
                onChanged()
            }
        }
        val bnd = doc.boundsOf(sel)
        Text("Size: ${bnd.width().roundToInt()} × ${bnd.height().roundToInt()} px · " +
            "Rotation ${sel.rotation.roundToInt()}° · Scale ${(sel.scaleX * 100).roundToInt()}%",
            color = PsMuted, fontSize = 10.sp)

        Spacer(Modifier.height(14.dp))
        Text("Perspective (corner inset px)", color = Color.White, fontSize = 11.sp,
            fontWeight = FontWeight.Bold)
        var persp by remember(sel.id) { mutableFloatStateOf(60f) }
        PsSliderRow("Corners", persp, 0f..400f, "${persp.roundToInt()}") { persp = it }
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PsChip("Apply Perspective", active = true) {
                val bmp = sel.bitmap
                if (bmp != null && !sel.locked) {
                    onBeforeChange()
                    sel.bitmap = perspectiveBitmap(bmp, persp, persp, persp, persp)
                    onChanged()
                }
            }
            PsChip("Trapezoid") {
                val bmp = sel.bitmap
                if (bmp != null && !sel.locked) {
                    onBeforeChange()
                    sel.bitmap = perspectiveBitmap(bmp, persp, persp, 0f, 0f)
                    onChanged()
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Canvas / Image", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        var showResize by remember { mutableStateOf(0) } // 1=image, 2=canvas
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PsChip("Rotate 90°") { onBeforeChange(); transformCanvas(doc, "rotate90"); onCanvasTransformed() }
            PsChip("Flip H") { onBeforeChange(); transformCanvas(doc, "flipH"); onCanvasTransformed() }
            PsChip("Flip V") { onBeforeChange(); transformCanvas(doc, "flipV"); onCanvasTransformed() }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PsChip("Image Size…") { showResize = 1 }
            PsChip("Canvas Size…") { showResize = 2 }
        }
        if (showResize != 0) {
            var rw by remember(doc.width) { mutableStateOf(doc.width.toString()) }
            var rh by remember(doc.height) { mutableStateOf(doc.height.toString()) }
            AlertDialog(
                onDismissRequest = { showResize = 0 },
                containerColor = PsPanel,
                title = { Text(if (showResize == 1) "Image Size" else "Canvas Size",
                    color = Color.White, fontSize = 15.sp) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(rw, { rw = it.filter { c -> c.isDigit() } },
                                label = { Text("Width px") }, singleLine = true,
                                modifier = Modifier.weight(1f))
                            OutlinedTextField(rh, { rh = it.filter { c -> c.isDigit() } },
                                label = { Text("Height px") }, singleLine = true,
                                modifier = Modifier.weight(1f))
                        }
                        Text(if (showResize == 1) "Layer အားလုံး အချိုးကျ ပြောင်းပါမယ်"
                             else "Canvas အရွယ်ပဲ ပြောင်းပါမယ် (layer အရွယ် မပြောင်း)",
                            color = PsMuted, fontSize = 10.sp)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        onBeforeChange()
                        resizeDocument(doc, rw.toIntOrNull() ?: doc.width,
                            rh.toIntOrNull() ?: doc.height, scaleContent = showResize == 1)
                        showResize = 0
                        onCanvasTransformed()
                    }) { Text("Apply", color = PsBlue, fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showResize = 0 }) { Text("Cancel", color = PsMuted) }
                }
            )
        }

        Spacer(Modifier.height(14.dp))
        Text("Workspace", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        SettingSwitch("Rulers", settings.rulers) {
            onSettingsChange(settings.copy(rulers = it))
        }
        SettingSwitch("Guide lines", settings.guides) {
            onSettingsChange(settings.copy(guides = it))
        }
        SettingSwitch("Grid", settings.grid) {
            onSettingsChange(settings.copy(grid = it))
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun SettingSwitch(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = PsText, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = value, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = PsBlue,
                uncheckedThumbColor = Color(0xFFAAAAAA), uncheckedTrackColor = Color(0xFF444444)
            )
        )
    }
}

// ---------------------------------------------------------------------------
// Dialogs
// ---------------------------------------------------------------------------

@Composable
fun TextLayerDialog(layer: Layer, onDismiss: () -> Unit, onBeforeApply: () -> Unit, onApply: () -> Unit) {
    var text by remember(layer.id) { mutableStateOf(layer.text) }
    var size by remember(layer.id) { mutableFloatStateOf(layer.textSize) }
    var color by remember(layer.id) { mutableStateOf(Color(layer.textColor)) }
    var bold by remember(layer.id) { mutableStateOf(layer.bold) }
    var serif by remember(layer.id) { mutableStateOf(layer.serif) }
    var align by remember(layer.id) { mutableStateOf(layer.textAlign) }
    var lineSpacing by remember(layer.id) { mutableFloatStateOf(layer.lineSpacing) }

    var showPicker by remember { mutableStateOf(false) }
    if (showPicker) {
        ColorPickerDialog(
            title = "Text Colour", initial = color,
            onDismiss = { showPicker = false },
            onPick = { color = it; showPicker = false }
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PsPanel, shape = RoundedCornerShape(10.dp),
        title = { Text("Type Layer", color = Color.White, fontSize = 15.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = text, onValueChange = { text = it },
                    label = { Text("စာသား") }, minLines = 1, maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text.ifEmpty { "စာသား" },
                    color = color, fontSize = 26.sp,
                    fontFamily = if (serif) FontFamily.Serif else FontFamily.SansSerif,
                    fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
                    textAlign = when (align) {
                        1 -> androidx.compose.ui.text.style.TextAlign.Center
                        2 -> androidx.compose.ui.text.style.TextAlign.End
                        else -> androidx.compose.ui.text.style.TextAlign.Start
                    },
                    lineHeight = (26f * lineSpacing).sp,
                    modifier = Modifier.fillMaxWidth()
                        .background(Color(0xFF1A1A1A)).padding(10.dp)
                )
                Spacer(Modifier.height(8.dp))
                PsSliderRow("Size", size, 12f..400f, "${size.roundToInt()} px") { size = it }
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColorSwatches(color) { color = it }
                    PsChip("Colour…") { showPicker = true }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    PsChip("Serif", active = serif) { serif = true }
                    PsChip("Sans", active = !serif) { serif = false }
                    PsChip("Bold", active = bold) { bold = !bold }
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text("Align", color = PsMuted, fontSize = 11.sp)
                    PsChip("Left", active = align == 0) { align = 0 }
                    PsChip("Centre", active = align == 1) { align = 1 }
                    PsChip("Right", active = align == 2) { align = 2 }
                }
                PsSliderRow("Line spacing", lineSpacing, 0.8f..2.5f,
                    "%.2f".format(lineSpacing)) { lineSpacing = it }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onBeforeApply()
                layer.text = text
                layer.textSize = size
                layer.textColor = color.toArgb()
                layer.bold = bold
                layer.serif = serif
                layer.textAlign = align
                layer.lineSpacing = lineSpacing
                if (layer.name.startsWith("Text")) {
                    layer.name = text.lines().firstOrNull()?.take(24)?.ifBlank { layer.name } ?: layer.name
                }
                onApply()
            }) { Text("Apply", color = PsBlue, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = PsMuted) }
        }
    )
}

@Composable
fun ExportDialog(
    doc: Document, settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit, onDismiss: () -> Unit,
    onMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var png by remember { mutableStateOf(settings.exportPng) }
    var quality by remember { mutableFloatStateOf(settings.exportQuality.toFloat()) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        containerColor = PsPanel, shape = RoundedCornerShape(10.dp),
        title = { Text("Export", color = Color.White, fontSize = 15.sp) },
        text = {
            Column {
                Text(
                    "${doc.name} · ${doc.width} × ${doc.height} px",
                    color = PsText, fontSize = 12.sp, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
                Text(
                    "Background ဖျောက်ထားရင် PNG က transparent ဖြစ်ပါမယ်။",
                    color = PsMuted, fontSize = 11.sp, lineHeight = 17.sp
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    PsChip("PNG (transparent)", active = png) { png = true }
                    PsChip("JPG", active = !png) { png = false }
                }
                // Reserved height: layout never jumps when Quality appears.
                Box(Modifier.fillMaxWidth().height(44.dp), contentAlignment = Alignment.CenterStart) {
                    if (!png) {
                        PsSliderRow("Quality", quality, 40f..100f, "${quality.roundToInt()}") { quality = it }
                    } else {
                        Text("PNG — lossless, quality မလိုပါ", color = PsMuted,
                            fontSize = 11.sp, lineHeight = 16.sp)
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PsButton(if (busy) "Saving…" else "Save to Gallery", primary = true) {
                        if (!busy) {
                            busy = true
                            onSettingsChange(settings.copy(exportPng = png, exportQuality = quality.roundToInt()))
                            scope.launch {
                                val name = withContext(Dispatchers.IO) {
                                    saveProject(context, doc)
                                    val full = doc.composite()
                                    val result = exportToGallery(
                                        context, full, doc.name, png, quality.roundToInt()
                                    )
                                    full.recycle()
                                    result
                                }
                                busy = false
                                onMessage(
                                    if (name != null) "Pictures/ShwePhotoPro ထဲ သိမ်းပြီးပါပြီ"
                                    else "သိမ်းလို့ မရပါ"
                                )
                                if (name != null) onDismiss()
                            }
                        }
                    }
                    PsButton("Share") {
                        if (!busy) { busy = true; scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                val full = doc.composite()
                                val f = writeShareFile(context, full, png, quality.roundToInt())
                                full.recycle()
                                f
                            }
                            if (file != null) {
                                try {
                                    val uri = FileProvider.getUriForFile(
                                        context, context.packageName + ".fileprovider", file
                                    )
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = if (png) "image/png" else "image/jpeg"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "Share image"))
                                } catch (_: Exception) {
                                    onMessage("Share လို့ မရပါ")
                                }
                            }
                            busy = false
                        } }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Batch Export", color = Color.White, fontSize = 11.sp,
                    fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    PsChip("PNG + JPG") {
                        if (!busy) { busy = true; scope.launch {
                            val names = withContext(Dispatchers.IO) {
                                val full = doc.composite()
                                val result = listOfNotNull(
                                    exportToGallery(context, full, doc.name, true, 100),
                                    exportToGallery(context, full, doc.name, false, quality.roundToInt())
                                )
                                full.recycle()
                                result
                            }
                            busy = false
                            onMessage(
                                if (names.size == 2) "PNG + JPG သိမ်းပြီးပါပြီ"
                                else "Batch export မအောင်မြင်ပါ"
                            )
                        } }
                    }
                    PsChip("Poster+Thumb+Square") {
                        if (!busy) { busy = true; scope.launch {
                            val sizes = listOf(1920 to 1080, 1280 to 720, 1080 to 1080)
                            var ok = 0
                            withContext(Dispatchers.IO) {
                                val full = doc.composite()
                                for ((tw, th) in sizes) {
                                    // Fit inside the target size (letterbox),
                                    // never stretch/distort the artwork.
                                    val fit = min(tw.toFloat() / full.width,
                                        th.toFloat() / full.height)
                                    val dw = max(1, (full.width * fit).roundToInt())
                                    val dh = max(1, (full.height * fit).roundToInt())
                                    val scaled = Bitmap.createBitmap(
                                        tw, th, Bitmap.Config.ARGB_8888)
                                    val sc = android.graphics.Canvas(scaled)
                                    if (!png) sc.drawColor(android.graphics.Color.BLACK)
                                    val inner = Bitmap.createScaledBitmap(full, dw, dh, true)
                                    sc.drawBitmap(inner, (tw - dw) / 2f, (th - dh) / 2f, null)
                                    inner.recycle()
                                    if (exportToGallery(context, scaled,
                                            doc.name + "-${tw}x$th", png, quality.roundToInt()) != null) ok++
                                    scaled.recycle()
                                }
                                full.recycle()
                            }
                            busy = false
                            onMessage("Batch: $ok / 3 ပုံ သိမ်းပြီးပါပြီ")
                        } }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    PsButton("Export PSD") {
                        if (!busy) { busy = true; scope.launch {
                            val path = withContext(Dispatchers.IO) {
                                saveProject(context, doc)
                                exportPsd(context, doc)
                            }
                            busy = false
                            onMessage(
                                if (path != null) "PSD သိမ်းပြီးပါပြီ: $path"
                                else "PSD export မအောင်မြင်ပါ"
                            )
                        } }
                    }
                    Text("Layer ပါ PSD (အခြေခံ)", color = PsMuted, fontSize = 10.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (!busy) onDismiss() }) {
                Text("Close", color = PsBlue)
            }
        }
    )
}

// ---------------------------------------------------------------------------
// Layer Effects (fx) dialog
// ---------------------------------------------------------------------------

@Composable
fun FxDialog(layer: Layer, onDismiss: () -> Unit, onBeforeApply: () -> Unit, onApply: () -> Unit) {
    val fx = layer.effects
    var shadow by remember(layer.id) { mutableStateOf(fx.shadow) }
    var shadowSize by remember(layer.id) { mutableFloatStateOf(fx.shadowSize) }
    var shadowOpacity by remember(layer.id) { mutableFloatStateOf(fx.shadowOpacity.toFloat()) }
    var stroke by remember(layer.id) { mutableStateOf(fx.stroke) }
    var strokeSize by remember(layer.id) { mutableFloatStateOf(fx.strokeSize) }
    var strokeColor by remember(layer.id) { mutableStateOf(Color(fx.strokeColor)) }
    var glow by remember(layer.id) { mutableStateOf(fx.glow) }
    var glowSize by remember(layer.id) { mutableFloatStateOf(fx.glowSize) }
    var glowOpacity by remember(layer.id) { mutableFloatStateOf(fx.glowOpacity.toFloat()) }
    var glowColor by remember(layer.id) { mutableStateOf(Color(fx.glowColor)) }

    var pickerFor by remember { mutableStateOf("") }
    if (pickerFor.isNotEmpty()) {
        ColorPickerDialog(
            title = if (pickerFor == "stroke") "Stroke Colour" else "Glow Colour",
            initial = if (pickerFor == "stroke") strokeColor else glowColor,
            onDismiss = { pickerFor = "" },
            onPick = { c ->
                if (pickerFor == "stroke") strokeColor = c else glowColor = c
                pickerFor = ""
            }
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PsPanel, shape = RoundedCornerShape(10.dp),
        title = { Text("Layer Effects — ${layer.name}", color = Color.White, fontSize = 14.sp) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                SettingSwitch("Drop Shadow", shadow) { shadow = it }
                if (shadow) {
                    PsSliderRow("Size", shadowSize, 1f..80f, "${shadowSize.roundToInt()} px") { shadowSize = it }
                    PsSliderRow("Opacity", shadowOpacity, 0f..100f, "${shadowOpacity.roundToInt()}%") { shadowOpacity = it }
                }
                SettingSwitch("Stroke", stroke) { stroke = it }
                if (stroke) {
                    PsSliderRow("Size", strokeSize, 1f..40f, "${strokeSize.roundToInt()} px") { strokeSize = it }
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorSwatches(strokeColor) { strokeColor = it }
                        PsChip("Colour…") { pickerFor = "stroke" }
                    }
                }
                SettingSwitch("Outer Glow", glow) { glow = it }
                if (glow) {
                    PsSliderRow("Size", glowSize, 1f..100f, "${glowSize.roundToInt()} px") { glowSize = it }
                    PsSliderRow("Opacity", glowOpacity, 0f..100f, "${glowOpacity.roundToInt()}%") { glowOpacity = it }
                    Row(verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ColorSwatches(glowColor) { glowColor = it }
                        PsChip("Colour…") { pickerFor = "glow" }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onBeforeApply()
                fx.shadow = shadow; fx.shadowSize = shadowSize
                fx.shadowOpacity = shadowOpacity.roundToInt()
                fx.stroke = stroke; fx.strokeSize = strokeSize
                fx.strokeColor = strokeColor.toArgb()
                fx.glow = glow; fx.glowSize = glowSize
                fx.glowOpacity = glowOpacity.roundToInt()
                fx.glowColor = glowColor.toArgb()
                onApply()
            }) { Text("Apply", color = PsBlue, fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = PsMuted) }
        }
    )
}

// ---------------------------------------------------------------------------
// Layer Mask dialog
// ---------------------------------------------------------------------------

@Composable
fun MaskDialog(
    layer: Layer, maskEdit: Boolean,
    onDismiss: () -> Unit,
    onAdd: () -> Unit, onDelete: () -> Unit, onApplyMask: () -> Unit,
    onToggleEnabled: () -> Unit, onToggleEdit: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PsPanel, shape = RoundedCornerShape(10.dp),
        title = { Text("Layer Mask — ${layer.name}", color = Color.White, fontSize = 14.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (layer.mask == null)
                        "Mask မရှိသေးပါ။ Add လုပ်ရင် အဖြူ mask ပေါ်လာပြီး Brush နဲ့ အမည်း ဆေးရင် " +
                            "အဲဒီနေရာ ဖျောက်သွားပါမယ် (မူရင်းပုံ မပျက်)။"
                    else "Mask ရှိပါတယ်။ Brush tool နဲ့ ဆေးပါ — အမည်း = ဖျောက်၊ အဖြူ = ပြန်ပြ။",
                    color = PsMuted, fontSize = 11.sp, lineHeight = 17.sp
                )
                if (layer.mask == null) {
                    PsButton("Add Layer Mask", primary = true) { onAdd() }
                } else {
                    PsButton(if (maskEdit) "Mask Edit ပိတ်မယ်" else "Mask Edit ဖွင့်မယ် (Brush)") { onToggleEdit() }
                    PsButton(if (layer.maskEnabled) "Mask Disable" else "Mask Enable") { onToggleEnabled() }
                    PsButton("Apply Mask (အပြီးသတ်)") { onApplyMask() }
                    PsButton("Delete Mask") { onDelete() }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = PsBlue) }
        }
    )
}
