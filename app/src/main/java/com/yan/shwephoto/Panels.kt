package com.yan.shwephoto

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.RectF
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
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
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------
// Options bar (changes per tool, numeric fields like Photoshop)
// ---------------------------------------------------------------------------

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
    // Phase 2/3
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
    onFlipLayer: (Boolean) -> Unit = {}
) {
    Row(
        Modifier.fillMaxWidth().background(PsPanel2)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(tool.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        if (maskEdit && (tool == Tool.BRUSH || tool == Tool.ERASER)) {
            PsChip("MASK EDIT", active = true)
            PsChip("Hide (black)", active = !maskPaintWhite) { onMaskPaintWhite(false) }
            PsChip("Reveal (white)", active = maskPaintWhite) { onMaskPaintWhite(true) }
        }
        when (tool) {
            Tool.BRUSH, Tool.ERASER -> {
                MiniSlider("Size", brushSize, 1f..300f, "${brushSize.roundToInt()} px", onBrushSize)
                MiniSlider("Hardness", brushHardness, 0f..100f, "${brushHardness.roundToInt()}%", onBrushHardness)
                MiniSlider("Opacity", brushOpacity, 1f..100f, "${brushOpacity.roundToInt()}%", onBrushOpacity)
                MiniSlider("Flow", brushFlow, 1f..100f, "${brushFlow.roundToInt()}%", onBrushFlow)
                // Brush presets
                PsChip("Soft") { onBrushHardness(20f); onBrushOpacity(70f) }
                PsChip("Hard") { onBrushHardness(100f); onBrushOpacity(100f) }
                PsChip("Fine") { onBrushSize(8f); onBrushHardness(90f) }
                PsChip("Big") { onBrushSize(160f); onBrushHardness(40f) }
                if (tool == Tool.BRUSH && !maskEdit) ColorSwatches(fgColor, onFgColor)
                if (recentColors.isNotEmpty() && tool == Tool.BRUSH) {
                    Text("Recent", color = PsMuted, fontSize = 9.sp)
                    recentColors.forEach { c ->
                        Box(Modifier.size(18.dp).clip(CircleShape).background(c)
                            .border(1.dp, PsLine, CircleShape).clickable { onFgColor(c) })
                    }
                }
            }
            Tool.MOVE -> Text("Layer ဆွဲရွှေ့ပါ · linked/group layer တွေ အတူရွှေ့ပါတယ်",
                color = PsMuted, fontSize = 10.sp)
            Tool.MARQUEE, Tool.LASSO -> {
                if (tool == Tool.LASSO) {
                    PsChip("Lasso", active = selectMode == SelectMode.LASSO) { onSelectMode(SelectMode.LASSO) }
                    PsChip("Magic Wand", active = selectMode == SelectMode.WAND) { onSelectMode(SelectMode.WAND) }
                    PsChip("Quick Select", active = selectMode == SelectMode.QUICK) { onSelectMode(SelectMode.QUICK) }
                    if (selectMode != SelectMode.LASSO) {
                        MiniSlider("Tolerance", tolerance, 0f..120f, "${tolerance.roundToInt()}", onTolerance)
                    }
                    if (selectMode == SelectMode.QUICK) {
                        MiniSlider("Brush", brushSize, 10f..300f, "${brushSize.roundToInt()} px", onBrushSize)
                    }
                }
                Text(
                    if (!hasSelection) "ဧရိယာ ရွေးပါ"
                    else selection?.let { "${it.width().roundToInt()} × ${it.height().roundToInt()} px" } ?: "Selected",
                    color = PsMuted, fontSize = 10.sp
                )
                PsChip("Fill") { onFillSelection() }
                PsChip("Delete") { onDeleteSelection() }
                PsChip("Copy to Layer") { onCopySelection() }
                PsChip("Invert") { onInvertSelection() }
                PsChip("All") { onSelectAll() }
                PsChip("None") { onClearSelection() }
                MiniSlider("Feather", featherAmt, 0f..40f, "${featherAmt.roundToInt()} px", onFeather)
                PsChip("Apply Feather") { onApplyFeather() }
                ColorSwatches(fgColor, onFgColor)
            }
            Tool.CLONE -> {
                PsChip("Clone", active = !healing) { onHealing(false) }
                PsChip("Healing", active = healing) { onHealing(true) }
                PsChip(if (hasCloneSource) "Source ✓ — ပြန်ရွေး" else "Set Source",
                    active = cloneSetSource) { onCloneSetSource(!cloneSetSource) }
                MiniSlider("Size", brushSize, 5f..300f, "${brushSize.roundToInt()} px", onBrushSize)
                MiniSlider("Opacity", brushOpacity, 1f..100f, "${brushOpacity.roundToInt()}%", onBrushOpacity)
                Text(
                    if (cloneSetSource) "Canvas နှိပ်ပြီး source point ရွေးပါ"
                    else if (!hasCloneSource) "အရင် Set Source နှိပ်ပြီး source ရွေးပါ"
                    else "ဆွဲပြီး clone/heal လုပ်ပါ",
                    color = PsMuted, fontSize = 10.sp
                )
            }
            Tool.SHAPE -> {
                ShapeKind.entries.forEach { k ->
                    PsChip(k.label, active = shapeKind == k) { onShapeKind(k) }
                }
                ColorSwatches(fgColor, onFgColor)
                Text("Canvas မှာ ဆွဲပြီး shape ထည့်ပါ", color = PsMuted, fontSize = 10.sp)
            }
            Tool.TRANSFORM -> {
                PsChip("⟲ 15°") { onRotateLayer(-15f) }
                PsChip("⟳ 15°") { onRotateLayer(15f) }
                PsChip("Scale −") { onScaleLayer(0.9f) }
                PsChip("Scale +") { onScaleLayer(1.1f) }
                PsChip("Flip H") { onFlipLayer(true) }
                PsChip("Flip V") { onFlipLayer(false) }
                Text("တိကျတဲ့ တန်ဖိုးတွေ Properties မှာ ချိန်နိုင်ပါတယ်",
                    color = PsMuted, fontSize = 10.sp)
            }
            Tool.WARP -> {
                MiniSlider("Bulge", warpBulge, -100f..100f, "${warpBulge.roundToInt()}", onWarpBulge)
                MiniSlider("Twist", warpTwist, -100f..100f, "${warpTwist.roundToInt()}", onWarpTwist)
                PsChip("Apply Warp", active = true) { onApplyWarp() }
                MiniSlider("Liquify Size", liquifySize, 20f..400f, "${liquifySize.roundToInt()} px", onLiquifySize)
                MiniSlider("Strength", liquifyStrength, 5f..100f, "${liquifyStrength.roundToInt()}%", onLiquifyStrength)
                Text("Canvas ဆွဲရင် Liquify push", color = PsMuted, fontSize = 10.sp)
            }
            Tool.BGREMOVE -> {
                PsChip("Remove BG", active = bgMode == BgMode.REMOVE) { onBgMode(BgMode.REMOVE) }
                PsChip("Erase Edge", active = bgMode == BgMode.ERASE) { onBgMode(BgMode.ERASE) }
                PsChip("Restore", active = bgMode == BgMode.RESTORE) { onBgMode(BgMode.RESTORE) }
                MiniSlider("Tolerance", bgTolerance, 0f..140f, "${bgTolerance.roundToInt()}", onBgTolerance)
                MiniSlider("Feather", bgFeather, 0f..20f, "${bgFeather.roundToInt()} px", onBgFeather)
                MiniSlider("Brush", brushSize, 5f..300f, "${brushSize.roundToInt()} px", onBrushSize)
                Text("နောက်ခံကို နှိပ်ပါ · အရောင်အခြေခံ (AI မဟုတ်) · နောက်ခံရိုးရှင်းရင် အကောင်းဆုံး",
                    color = PsMuted, fontSize = 10.sp)
            }
            Tool.CROP -> {
                listOf<Pair<String, Float?>>(
                    "Free" to null, "1:1" to 1f, "4:5" to 0.8f,
                    "16:9" to 16f / 9f, "9:16" to 9f / 16f, "3:2" to 1.5f
                ).forEach { (label, ratio) ->
                    PsChip(label, active = cropRatio == ratio) { onCropRatio(ratio) }
                }
                PsChip(if (hasCrop) "✓ Apply Crop" else "Apply Crop", active = hasCrop) { onApplyCrop() }
            }
            Tool.EYEDROPPER -> {
                Box(Modifier.size(22.dp).clip(RoundedCornerShape(4.dp)).background(fgColor)
                    .border(1.dp, PsLine, RoundedCornerShape(4.dp)))
                Text("#%06X".format(fgColor.toArgb() and 0xFFFFFF), color = PsText, fontSize = 11.sp)
                Text("Canvas ပေါ် နှိပ်ပြီး အရောင် ယူပါ", color = PsMuted, fontSize = 10.sp)
            }
            Tool.GRADIENT -> {
                ColorSwatches(fgColor, onFgColor)
                PsChip("→ Transparent", active = gradientToTransparent) { onGradientToTransparent(true) }
                PsChip("→ Black", active = !gradientToTransparent) { onGradientToTransparent(false) }
                PsChip("Apply Gradient", active = true) { onApplyGradient() }
            }
            Tool.TYPE -> {
                PsChip("Edit Text", active = true) { onEditText() }
                ColorSwatches(fgColor, onFgColor)
                Text("Canvas နှိပ်ရင် စာသား အသစ် ထည့်ပါမယ်", color = PsMuted, fontSize = 10.sp)
            }
            Tool.HAND -> Text("ဆွဲပြီး canvas ရွှေ့ပါ · လက်နှစ်ချောင်း pinch = zoom",
                color = PsMuted, fontSize = 10.sp)
            Tool.ZOOM -> {
                PsChip("−") { onZoomOut() }
                Text("${(zoom * 100).roundToInt()}%", color = Color.White, fontSize = 11.sp)
                PsChip("+") { onZoomIn() }
                PsChip("Fit") { onZoomFit() }
            }
        }
        Spacer(Modifier.width(6.dp))
        PsChip("Rulers", active = settings.rulers) {
            onSettingsChange(settings.copy(rulers = !settings.rulers))
        }
        PsChip("Guides", active = settings.guides) {
            onSettingsChange(settings.copy(guides = !settings.guides))
        }
        PsChip("Grid", active = settings.grid) {
            onSettingsChange(settings.copy(grid = !settings.grid))
        }
    }
}

@Composable
fun MiniSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, display: String, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = PsMuted, fontSize = 10.sp)
        Slider(
            value = value, onValueChange = onChange, valueRange = range,
            modifier = Modifier.width(84.dp).height(26.dp),
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFDDDDDD), activeTrackColor = PsBlue,
                inactiveTrackColor = Color(0xFF4A4A4A)
            )
        )
        Box(
            Modifier.clip(RoundedCornerShape(3.dp)).background(Color(0xFF242424))
                .border(1.dp, Color(0xFF4A4A4A), RoundedCornerShape(3.dp))
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) { Text(display, color = Color.White, fontSize = 10.sp) }
    }
}

@Composable
fun ColorSwatches(current: Color, onPick: (Color) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        Palette.forEach { c ->
            Box(
                Modifier.size(20.dp).clip(CircleShape).background(c)
                    .border(if (c == current) 2.dp else 1.dp,
                        if (c == current) PsBlue else PsLine, CircleShape)
                    .clickable { onPick(c) }
            )
        }
    }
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
    hasSelection: Boolean = false
) {
    var blendMenu by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(0) } // 0 Layers, 1 Channels, 2 Paths
    val sel = doc.selected()
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(start = 12.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            listOf("Layers", "Channels", "Paths").forEachIndexed { i, label ->
                Text(label, color = if (tab == i) Color.White else PsMuted, fontSize = 11.sp,
                    fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.clickable { tab = i }.padding(bottom = 5.dp))
            }
            Spacer(Modifier.weight(1f))
            Text("≡", color = PsMuted, fontSize = 13.sp, modifier = Modifier.padding(end = 12.dp))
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
                    Text("Path မရှိသေးပါ", color = PsMuted, fontSize = 11.sp)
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
                                Image(bitmap = remember(path, version) { m.asImageBitmap() },
                                    contentDescription = path.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize())
                            }
                        }
                        Text(path.name, color = PsText, fontSize = 12.sp,
                            modifier = Modifier.weight(1f))
                        PsChip("Load") { onLoadPath(path) }
                        Icon(Icons.Filled.Delete, "Delete path", tint = Color(0xFF888888),
                            modifier = Modifier.size(17.dp).clickable { onDeletePath(path) })
                    }
                }
            }
            return@Column
        }

        // Blend / Opacity / Fill row
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box {
                PsChip("${sel?.blend?.label ?: "Normal"} ▾") { blendMenu = true }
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
            Text("Opacity", color = PsMuted, fontSize = 10.sp)
            Slider(
                value = (sel?.opacity ?: 100).toFloat(),
                onValueChange = { v -> sel?.let { onOpacity(it, v.roundToInt()) } },
                valueRange = 0f..100f, modifier = Modifier.width(76.dp).height(26.dp),
                colors = SliderDefaults.colors(thumbColor = Color(0xFFDDDDDD),
                    activeTrackColor = PsBlue, inactiveTrackColor = Color(0xFF4A4A4A))
            )
            Text("${sel?.opacity ?: 100}%", color = Color.White, fontSize = 10.sp)
            Text("Fill", color = PsMuted, fontSize = 10.sp)
            Slider(
                value = (sel?.fill ?: 100).toFloat(),
                onValueChange = { v -> sel?.let { onFill(it, v.roundToInt()) } },
                valueRange = 0f..100f, modifier = Modifier.width(60.dp).height(26.dp),
                colors = SliderDefaults.colors(thumbColor = Color(0xFFDDDDDD),
                    activeTrackColor = PsBlue, inactiveTrackColor = Color(0xFF4A4A4A))
            )
            Text("${sel?.fill ?: 100}%", color = Color.White, fontSize = 10.sp)
        }
        // Layer rows (top layer first, like Photoshop)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
        ) {
            val collapsedGroups = doc.layers
                .filter { it.type == LayerType.GROUP && !it.groupExpanded }
                .map { it.id }.toSet()
            doc.layers.asReversed().forEach { layer ->
                if (layer.groupId != null && layer.groupId in collapsedGroups) return@forEach
                val isSel = layer.id == doc.selectedId
                val indent = if (layer.groupId != null) 18.dp else 0.dp
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (isSel) PsSelected else Color.Transparent)
                        .clickable { onSelect(layer.id) }
                        .padding(start = 10.dp + indent, end = 10.dp, top = 5.dp, bottom = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (layer.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        "Visibility",
                        tint = if (layer.visible) PsText else Color(0xFF666666),
                        modifier = Modifier.size(18.dp).clickable { onToggleEye(layer) }
                    )
                    if (layer.type == LayerType.GROUP) {
                        Text(if (layer.groupExpanded) "▼" else "▶", color = PsMuted, fontSize = 11.sp,
                            modifier = Modifier.clickable { onToggleGroup(layer) })
                        Icon(Icons.Filled.Folder, "Group", tint = Color(0xFFD9A441),
                            modifier = Modifier.size(20.dp))
                    } else {
                        Box(
                            Modifier.size(width = 38.dp, height = 29.dp)
                                .background(Color(0xFF3A3A3A))
                                .border(1.dp, Color(0xFF555555))
                        ) {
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
                                    bitmap = remember(layer.id, version) { layer.bitmap!!.asImageBitmap() },
                                    contentDescription = layer.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        // Mask thumbnail (real when mask exists)
                        if (layer.mask != null) {
                            Box(
                                Modifier.size(width = 29.dp, height = 29.dp)
                                    .background(Color.White)
                                    .border(
                                        if (maskEdit && isSel) 2.dp else 1.dp,
                                        if (maskEdit && isSel) PsBlue else Color(0xFF555555)
                                    )
                                    .clickable { onMaskTap(layer) }
                            ) {
                                Image(
                                    bitmap = remember(layer.id, version, layer.mask) {
                                        layer.mask!!.asImageBitmap()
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
                    Column(Modifier.weight(1f).clickable { onRename(layer) }) {
                        Text(layer.name, color = Color(0xFFE6E6E6), fontSize = 11.sp, maxLines = 1)
                        Text(
                            layer.typeLabel() +
                                if (layer.opacity < 100) " · ${layer.opacity}%" else "" +
                                if (layer.mask != null) " · Mask" else "",
                            color = PsMuted, fontSize = 9.sp
                        )
                    }
                    if (layer.effects.anyOn())
                        Text("fx", color = PsBlue, fontSize = 10.sp, fontStyle = FontStyle.Italic)
                    if (layer.linked)
                        Icon(Icons.Filled.Link, "Linked", tint = PsBlue,
                            modifier = Modifier.size(14.dp))
                    Icon(
                        if (layer.locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                        "Lock",
                        tint = if (layer.locked) PsBlue else Color(0xFF777777),
                        modifier = Modifier.size(15.dp).clickable { onToggleLock(layer) }
                    )
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF383838)))
            }
        }
        // Footer icon row
        Row(
            Modifier.fillMaxWidth().background(PsPanel)
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.Link, "Link layer", tint = if (sel?.linked == true) PsBlue else PsText,
                modifier = Modifier.size(18.dp).clickable { sel?.let { onLinkToggle(it) } })
            Text("fx", color = if (sel?.effects?.anyOn() == true) PsBlue else PsText,
                fontSize = 13.sp, fontStyle = FontStyle.Italic,
                modifier = Modifier.clickable { onFxButton() })
            Box(Modifier.size(18.dp).border(1.dp, PsText).clickable { onMaskButton() },
                contentAlignment = Alignment.Center) {
                Box(Modifier.size(8.dp).background(PsText, CircleShape))
            }
            Text("◐", color = PsText, fontSize = 16.sp,
                modifier = Modifier.clickable { onAddAdjustment() })
            Icon(Icons.Filled.Image, "Add image layer", tint = PsText,
                modifier = Modifier.size(19.dp).clickable { onAddImage() })
            Icon(Icons.Filled.TextFields, "Add text layer", tint = PsText,
                modifier = Modifier.size(19.dp).clickable { onAddText() })
            Icon(Icons.Filled.Folder, "Group layers", tint = PsText,
                modifier = Modifier.size(18.dp).clickable { onGroupButton() })
            Icon(Icons.Filled.Add, "New paint layer", tint = PsText,
                modifier = Modifier.size(20.dp).clickable { onAddPaint() })
            Icon(Icons.Filled.Delete, "Delete layer", tint = PsText,
                modifier = Modifier.size(18.dp).clickable { onDelete() })
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PsChip("Duplicate") { onDuplicate() }
            PsChip("▲ Up") { sel?.let { onMove(it, +1) } }
            PsChip("▼ Down") { sel?.let { onMove(it, -1) } }
            Text("mask thumbnail နှိပ်ရင် mask ပြင်", color = PsMuted, fontSize = 9.sp)
        }
    }
}


// ---------------------------------------------------------------------------
// Adjustments panel: histogram + curves + sliders + film presets
// ---------------------------------------------------------------------------

@Composable
fun AdjustPanel(
    doc: Document, composite: Bitmap,
    onChanged: () -> Unit,
    onBeforeChange: () -> Unit,
    onApplyCurves: (IntArray) -> Unit
) {
    val sel = doc.selected()
    var curveX1 by remember { mutableFloatStateOf(0.25f) }
    var curveY1 by remember { mutableFloatStateOf(0.25f) }
    var curveX2 by remember { mutableFloatStateOf(0.75f) }
    var curveY2 by remember { mutableFloatStateOf(0.75f) }
    val hist = remember(composite) { histogram(composite) }
    var adjHistoryPushed by remember(sel?.id) { mutableStateOf(false) }
    fun adjChange(apply: () -> Unit) {
        if (!adjHistoryPushed) { onBeforeChange(); adjHistoryPushed = true }
        apply(); onChanged()
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)
    ) {
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("Layers", color = PsMuted, fontSize = 11.sp)
            Text("Adjustments", color = Color.White, fontSize = 11.sp)
            Text("Properties", color = PsMuted, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        if (sel == null) {
            Text("Layer ရွေးထားဖို့ လိုပါတယ်", color = PsMuted, fontSize = 11.sp)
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
            val maxBin = max(1, hist.maxOf { it.max() })
            val barW = size.width / 64f
            val colors = listOf(Color(0x88FF5555), Color(0x8855FF88), Color(0x885588FF))
            for (ch in 0..2) {
                for (i in 0 until 64) {
                    val h = hist[ch][i].toFloat() / maxBin * size.height * 0.92f
                    drawRect(colors[ch], Offset(i * barW, size.height - h),
                        androidx.compose.ui.geometry.Size(barW - 1f, h))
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
        PsSliderRow("Exposure", adj.exposure, -100f..100f, "%+.0f".format(adj.exposure)) {
            adjChange { adj.exposure = it }
        }
        PsSliderRow("Contrast", adj.contrast, -100f..100f, "%+.0f".format(adj.contrast)) {
            adjChange { adj.contrast = it }
        }
        PsSliderRow("Highlights", adj.highlights, -100f..100f, "%+.0f".format(adj.highlights)) {
            adjChange { adj.highlights = it }
        }
        PsSliderRow("Shadows", adj.shadows, -100f..100f, "%+.0f".format(adj.shadows)) {
            adjChange { adj.shadows = it }
        }
        PsSliderRow("Saturation", adj.saturation, -100f..100f, "%+.0f".format(adj.saturation)) {
            adjChange { adj.saturation = it }
        }
        PsSliderRow("Temperature", adj.temperature, -100f..100f, "%+.0f".format(adj.temperature)) {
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

// ---------------------------------------------------------------------------
// Properties panel
// ---------------------------------------------------------------------------

@Composable
fun PropertiesPanel(
    doc: Document, settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onChanged: () -> Unit, onBeforeChange: () -> Unit,
    onRename: (Layer) -> Unit
) {
    val sel = doc.selected()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp)
    ) {
        Text("Properties", color = Color.White, fontSize = 12.sp,
            fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
        if (sel == null) {
            Text("Layer မရှိပါ", color = PsMuted, fontSize = 11.sp)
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
            PsChip("Centre") {
                onBeforeChange()
                val b = sel.bounds(doc.width, doc.height)
                sel.offsetX += (doc.width - b.width()) / 2f - b.left
                sel.offsetY += (doc.height - b.height()) / 2f - b.top
                onChanged()
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Nudge (10 px)", color = PsMuted, fontSize = 10.sp)
        Spacer(Modifier.height(5.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            PsChip("←") { onBeforeChange(); sel.offsetX -= 10f; onChanged() }
            PsChip("→") { onBeforeChange(); sel.offsetX += 10f; onChanged() }
            PsChip("↑") { onBeforeChange(); sel.offsetY -= 10f; onChanged() }
            PsChip("↓") { onBeforeChange(); sel.offsetY += 10f; onChanged() }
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
                posX.toFloatOrNull()?.let { sel.offsetX = it }
                posY.toFloatOrNull()?.let { sel.offsetY = it }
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
        val bnd = sel.bounds(doc.width, doc.height)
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
            PsChip("Rotate 90°") { onBeforeChange(); transformCanvas(doc, "rotate90"); onChanged() }
            PsChip("Flip H") { onBeforeChange(); transformCanvas(doc, "flipH"); onChanged() }
            PsChip("Flip V") { onBeforeChange(); transformCanvas(doc, "flipV"); onChanged() }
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
                        onChanged()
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PsPanel,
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
                    modifier = Modifier.fillMaxWidth()
                        .background(Color(0xFF1A1A1A)).padding(10.dp)
                )
                Spacer(Modifier.height(8.dp))
                PsSliderRow("Size", size, 12f..400f, "${size.roundToInt()} px") { size = it }
                Spacer(Modifier.height(6.dp))
                ColorSwatches(color) { color = it }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    PsChip("Serif", active = serif) { serif = true }
                    PsChip("Sans", active = !serif) { serif = false }
                    PsChip("Bold", active = bold) { bold = !bold }
                }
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
    doc: Document, composite: Bitmap, settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit, onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var png by remember { mutableStateOf(settings.exportPng) }
    var quality by remember { mutableFloatStateOf(settings.exportQuality.toFloat()) }
    var busy by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PsPanel,
        title = { Text("Export", color = Color.White, fontSize = 15.sp) },
        text = {
            Column {
                Text(
                    "${doc.name} · ${doc.width} × ${doc.height} px\n" +
                        "Background ဖျောက်ထားရင် PNG က transparent ဖြစ်ပါမယ်။",
                    color = PsMuted, fontSize = 11.sp
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    PsChip("PNG (transparent)", active = png) { png = true }
                    PsChip("JPG", active = !png) { png = false }
                }
                if (!png) {
                    Spacer(Modifier.height(8.dp))
                    PsSliderRow("Quality", quality, 40f..100f, "${quality.roundToInt()}") { quality = it }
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
                                    exportToGallery(context, composite, doc.name, png, quality.roundToInt())
                                }
                                busy = false
                                Toast.makeText(
                                    context,
                                    if (name != null) "Pictures/ShwePhotoPro ထဲ သိမ်းပြီးပါပြီ: $name"
                                    else "သိမ်းလို့ မရပါ",
                                    Toast.LENGTH_LONG
                                ).show()
                                if (name != null) onDismiss()
                            }
                        }
                    }
                    PsButton("Share") {
                        scope.launch {
                            val file = withContext(Dispatchers.IO) {
                                writeShareFile(context, composite, png, quality.roundToInt())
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
                                    Toast.makeText(context, "Share လို့ မရပါ", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("Batch Export", color = Color.White, fontSize = 11.sp,
                    fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    PsChip("PNG + JPG") {
                        scope.launch {
                            val names = withContext(Dispatchers.IO) {
                                listOfNotNull(
                                    exportToGallery(context, composite, doc.name, true, 100),
                                    exportToGallery(context, composite, doc.name, false, quality.roundToInt())
                                )
                            }
                            Toast.makeText(context,
                                if (names.size == 2) "PNG + JPG သိမ်းပြီးပါပြီ" else "Batch export မအောင်မြင်ပါ",
                                Toast.LENGTH_LONG).show()
                        }
                    }
                    PsChip("Poster+Thumb+Square") {
                        scope.launch {
                            val sizes = listOf(1920 to 1080, 1280 to 720, 1080 to 1080)
                            var ok = 0
                            withContext(Dispatchers.IO) {
                                for ((tw, th) in sizes) {
                                    val scaled = Bitmap.createScaledBitmap(composite, tw, th, true)
                                    if (exportToGallery(context, scaled,
                                            doc.name + "-${tw}x$th", png, quality.roundToInt()) != null) ok++
                                    scaled.recycle()
                                }
                            }
                            Toast.makeText(context, "Batch: $ok / 3 ပုံ သိမ်းပြီးပါပြီ",
                                Toast.LENGTH_LONG).show()
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    PsButton("Export PSD") {
                        scope.launch {
                            val path = withContext(Dispatchers.IO) {
                                saveProject(context, doc)
                                exportPsd(context, doc)
                            }
                            Toast.makeText(context,
                                if (path != null) "PSD သိမ်းပြီးပါပြီ: $path"
                                else "PSD export မအောင်မြင်ပါ",
                                Toast.LENGTH_LONG).show()
                        }
                    }
                    Text("Layer ပါ PSD (အခြေခံ)", color = PsMuted, fontSize = 10.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = PsBlue) }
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

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PsPanel,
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
                    ColorSwatches(strokeColor) { strokeColor = it }
                }
                SettingSwitch("Outer Glow", glow) { glow = it }
                if (glow) {
                    PsSliderRow("Size", glowSize, 1f..100f, "${glowSize.roundToInt()} px") { glowSize = it }
                    PsSliderRow("Opacity", glowOpacity, 0f..100f, "${glowOpacity.roundToInt()}%") { glowOpacity = it }
                    ColorSwatches(glowColor) { glowColor = it }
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
        containerColor = PsPanel,
        title = { Text("Layer Mask — ${layer.name}", color = Color.White, fontSize = 14.sp) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (layer.mask == null)
                        "Mask မရှိသေးပါ။ Add လုပ်ရင် အဖြူ mask ပေါ်လာပြီး Brush နဲ့ အမည်း ဆေးရင် " +
                            "အဲဒီနေရာ ဖျောက်သွားပါမယ် (မူရင်းပုံ မပျက်)။"
                    else "Mask ရှိပါတယ်။ Brush tool နဲ့ ဆေးပါ — အမည်း = ဖျောက်၊ အဖြူ = ပြန်ပြ။",
                    color = PsMuted, fontSize = 11.sp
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
