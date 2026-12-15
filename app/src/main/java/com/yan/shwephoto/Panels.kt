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
    settings: AppSettings, onSettingsChange: (AppSettings) -> Unit
) {
    Row(
        Modifier.fillMaxWidth().background(PsPanel2)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(tool.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        if (tool.phase2) {
            PsChip("Phase 2", active = true)
            Text("ဒီ tool က Phase 2 မှာ အလုပ်လုပ်ပါမယ်", color = PsMuted, fontSize = 10.sp)
        }
        when (tool) {
            Tool.BRUSH, Tool.ERASER -> {
                MiniSlider("Size", brushSize, 1f..300f, "${brushSize.roundToInt()} px", onBrushSize)
                MiniSlider("Hardness", brushHardness, 0f..100f, "${brushHardness.roundToInt()}%", onBrushHardness)
                MiniSlider("Opacity", brushOpacity, 1f..100f, "${brushOpacity.roundToInt()}%", onBrushOpacity)
                MiniSlider("Flow", brushFlow, 1f..100f, "${brushFlow.roundToInt()}%", onBrushFlow)
                if (tool == Tool.BRUSH) ColorSwatches(fgColor, onFgColor)
            }
            Tool.MOVE -> Text("Layer ကို ဆွဲရွှေ့ပါ · Properties မှာ တိကျတဲ့ တန်ဖိုး ချိန်နိုင်ပါတယ်",
                color = PsMuted, fontSize = 10.sp)
            Tool.MARQUEE -> {
                Text(
                    if (selection == null) "ဧရိယာ ဆွဲရွေးပါ"
                    else "${selection.width().roundToInt()} × ${selection.height().roundToInt()} px",
                    color = PsMuted, fontSize = 10.sp
                )
                PsChip("Fill") { onFillSelection() }
                PsChip("Delete") { onDeleteSelection() }
                ColorSwatches(fgColor, onFgColor)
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
            else -> {}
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
    onMaskPhase2: () -> Unit
) {
    var blendMenu by remember { mutableStateOf(false) }
    val sel = doc.selected()
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.padding(start = 12.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("Layers", color = Color.White, fontSize = 11.sp,
                modifier = Modifier.border(width = 0.dp, color = Color.Transparent)
                    .padding(bottom = 5.dp))
            Text("Channels", color = PsMuted, fontSize = 11.sp)
            Text("Paths", color = PsMuted, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text("≡", color = PsMuted, fontSize = 13.sp, modifier = Modifier.padding(end = 12.dp))
        }
        Box(Modifier.fillMaxWidth().height(2.dp).background(PsBlue).padding(start = 12.dp))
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
            doc.layers.asReversed().forEach { layer ->
                val isSel = layer.id == doc.selectedId
                Row(
                    Modifier.fillMaxWidth()
                        .background(if (isSel) PsSelected else Color.Transparent)
                        .clickable { onSelect(layer.id) }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (layer.visible) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                        "Visibility",
                        tint = if (layer.visible) PsText else Color(0xFF666666),
                        modifier = Modifier.size(18.dp).clickable { onToggleEye(layer) }
                    )
                    // Thumbnail
                    Box(
                        Modifier.size(width = 38.dp, height = 29.dp)
                            .background(Color(0xFF3A3A3A))
                            .border(1.dp, Color(0xFF555555))
                    ) {
                        when {
                            layer.type == LayerType.TEXT -> Text("T", color = Color.White,
                                fontSize = 15.sp, fontFamily = FontFamily.Serif,
                                modifier = Modifier.align(Alignment.Center))
                            layer.bitmap != null -> Image(
                                bitmap = remember(layer.id, version) { layer.bitmap!!.asImageBitmap() },
                                contentDescription = layer.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    if (layer.type == LayerType.IMAGE) {
                        // Mask thumbnail placeholder slot (mask itself is Phase 2)
                        Box(
                            Modifier.size(width = 26.dp, height = 29.dp)
                                .background(Color(0xFF242424))
                                .border(1.dp, Color(0xFF555555))
                                .clickable { onMaskPhase2() },
                            contentAlignment = Alignment.Center
                        ) { Text("M", color = Color(0xFF777777), fontSize = 9.sp) }
                    }
                    Column(Modifier.weight(1f).clickable { onRename(layer) }) {
                        Text(layer.name, color = Color(0xFFE6E6E6), fontSize = 11.sp, maxLines = 1)
                        Text(
                            layer.typeLabel() + if (layer.opacity < 100) " · ${layer.opacity}%" else "",
                            color = PsMuted, fontSize = 9.sp
                        )
                    }
                    if (layer.type == LayerType.TEXT)
                        Text("fx", color = PsMuted, fontSize = 10.sp, fontStyle = FontStyle.Italic)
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
            Icon(Icons.Filled.Link, "Link (Phase 2)", tint = Color(0xFF777777),
                modifier = Modifier.size(18.dp).clickable { onMaskPhase2() })
            Text("fx", color = Color(0xFF777777), fontSize = 13.sp, fontStyle = FontStyle.Italic,
                modifier = Modifier.clickable { onMaskPhase2() })
            Box(Modifier.size(18.dp).border(1.dp, Color(0xFF777777)).clickable { onMaskPhase2() },
                contentAlignment = Alignment.Center) {
                Box(Modifier.size(8.dp).background(Color(0xFF777777), CircleShape))
            }
            Icon(Icons.Filled.Image, "Add image layer", tint = PsText,
                modifier = Modifier.size(19.dp).clickable { onAddImage() })
            Icon(Icons.Filled.TextFields, "Add text layer", tint = PsText,
                modifier = Modifier.size(19.dp).clickable { onAddText() })
            Icon(Icons.Filled.Folder, "Group (Phase 2)", tint = Color(0xFF777777),
                modifier = Modifier.size(18.dp).clickable { onMaskPhase2() })
            Icon(Icons.Filled.Add, "New paint layer", tint = PsText,
                modifier = Modifier.size(20.dp).clickable { onAddPaint() })
            Icon(Icons.Filled.Delete, "Delete layer", tint = PsText,
                modifier = Modifier.size(18.dp).clickable { onDelete() })
        }
        // Reorder / duplicate row
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PsChip("Duplicate") { onDuplicate() }
            PsChip("▲ Up") { sel?.let { onMove(it, +1) } }
            PsChip("▼ Down") { sel?.let { onMove(it, -1) } }
            Text("အမည်နှိပ်ရင် rename", color = PsMuted, fontSize = 9.sp)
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
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = PsBlue) }
        }
    )
}
