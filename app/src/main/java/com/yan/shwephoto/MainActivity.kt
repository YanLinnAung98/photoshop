package com.yan.shwephoto

import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class Screen { HOME, EDITOR, ROADMAP, SETTINGS }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = PsBlue, background = PsBg, surface = PsPanel,
                    onBackground = PsText, onSurface = PsText
                )
            ) {
                Surface(Modifier.fillMaxSize(), color = PsBg) {
                    ShwePhotoApp()
                }
            }
        }
    }
}

fun loadSettings(context: Context): AppSettings {
    val p = context.getSharedPreferences("shwephoto", Context.MODE_PRIVATE)
    return AppSettings(
        rulers = p.getBoolean("rulers", true),
        guides = p.getBoolean("guides_v3", false),
        grid = p.getBoolean("grid", false),
        exportPng = p.getBoolean("exportPng", true),
        exportQuality = p.getInt("exportQuality", 92)
    )
}

fun storeSettings(context: Context, s: AppSettings) {
    context.getSharedPreferences("shwephoto", Context.MODE_PRIVATE).edit()
        .putBoolean("rulers", s.rulers).putBoolean("guides_v3", s.guides)
        .putBoolean("grid", s.grid).putBoolean("exportPng", s.exportPng)
        .putInt("exportQuality", s.exportQuality).apply()
}

@Composable
fun ShwePhotoApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Screen + open document id survive process death; the document itself
    // is restored from the autosaved project in Recent Files storage.
    var screenName by rememberSaveable { mutableStateOf(Screen.HOME.name) }
    var openDocId by rememberSaveable { mutableStateOf("") }
    var doc by remember { mutableStateOf<Document?>(null) }
    var settings by remember { mutableStateOf(loadSettings(context)) }
    var homeRefresh by remember { mutableIntStateOf(0) }

    fun updateSettings(s: AppSettings) {
        settings = s
        storeSettings(context, s)
    }

    fun openDocument(d: Document) {
        doc = d
        openDocId = d.id
        screenName = Screen.EDITOR.name
        scope.launch(Dispatchers.IO) { saveProject(context, d) }
    }

    val openPhotoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) { decodeImage(context, uri) }
                if (bmp == null) {
                    Toast.makeText(context, "ပုံဖွင့်လို့ မရပါ", Toast.LENGTH_SHORT).show()
                } else {
                    openDocument(documentFromPhoto("Untitled-Photo", bmp))
                }
            }
        }
    }

    // Open PSD / DNG / RAW / any image file.
    val openFileLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                var displayName = "Untitled"
                try {
                    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                        val idx = cursor.getColumnIndex(
                            android.provider.OpenableColumns.DISPLAY_NAME
                        )
                        if (idx >= 0 && cursor.moveToFirst()) {
                            displayName = cursor.getString(idx) ?: displayName
                        }
                    }
                } catch (_: Exception) { }
                val lower = displayName.lowercase()
                if (lower.endsWith(".psd")) {
                    val result = withContext(Dispatchers.IO) {
                        val bytes = try {
                            context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        } catch (_: Exception) { null }
                        if (bytes == null) null to "PSD file ဖတ်မရပါ"
                        else importPsd(bytes, displayName.removeSuffix(".psd"))
                    }
                    val (psdDoc, message) = result
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    if (psdDoc != null) openDocument(psdDoc)
                } else {
                    val bmp = withContext(Dispatchers.IO) { decodeImage(context, uri) }
                    if (bmp == null) {
                        Toast.makeText(
                            context,
                            "ဒီ file ကို ဒီဖုန်းမှာ ဖွင့်လို့ မရပါ " +
                                "(RAW/DNG က ဖုန်း decoder ထောက်ပံ့မှ ရပါတယ်)",
                            Toast.LENGTH_LONG
                        ).show()
                    } else {
                        openDocument(documentFromPhoto(
                            displayName.substringBeforeLast('.'), bmp
                        ))
                        if (lower.endsWith(".dng") || lower.endsWith(".raw") ||
                            lower.endsWith(".cr2") || lower.endsWith(".nef") ||
                            lower.endsWith(".arw")
                        ) {
                            Toast.makeText(context, "RAW/DNG preview ဖွင့်ပြီးပါပြီ",
                                Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
    }

    val screen = try { Screen.valueOf(screenName) } catch (_: Exception) { Screen.HOME }
    // Process-death restore: reopen the autosaved document.
    LaunchedEffect(screenName, openDocId) {
        if (screen == Screen.EDITOR && doc == null && openDocId.isNotEmpty()) {
            val loaded = withContext(Dispatchers.IO) { loadProject(context, openDocId) }
            if (loaded != null) doc = loaded
            else screenName = Screen.HOME.name
        }
    }
    BackHandler(enabled = screen == Screen.ROADMAP || screen == Screen.SETTINGS) {
        screenName = Screen.HOME.name
    }
    when (screen) {
        Screen.EDITOR -> {
            val d = doc
            if (d == null) {
                if (openDocId.isEmpty()) screenName = Screen.HOME.name
                Box(Modifier.fillMaxSize().background(PsBg), contentAlignment = Alignment.Center) {
                    Text("Project ပြန်ဖွင့်နေပါတယ်…", color = PsMuted, fontSize = 12.sp,
                        lineHeight = 17.sp)
                }
            } else {
                EditorScreen(
                    initialDoc = d,
                    settings = settings,
                    onSettingsChange = { updateSettings(it) },
                    onBack = {
                        homeRefresh++
                        openDocId = ""
                        screenName = Screen.HOME.name
                    }
                )
            }
        }
        Screen.ROADMAP -> RoadmapScreen(onBack = { screenName = Screen.HOME.name })
        Screen.SETTINGS -> SettingsScreen(
            settings = settings,
            onSettingsChange = { updateSettings(it) },
            onBack = { screenName = Screen.HOME.name },
            onRoadmap = { screenName = Screen.ROADMAP.name }
        )
        Screen.HOME -> HomeScreen(
            refreshKey = homeRefresh,
            onNewDocument = { name, w, h -> openDocument(newBlankDocument(name, w, h)) },
            onOpenPhoto = { openPhotoLauncher.launch("image/*") },
            onOpenFile = { openFileLauncher.launch("*/*") },
            onTemplate = { kind -> openDocument(templateDocument(kind)) },
            onOpenProject = { meta ->
                scope.launch {
                    val loaded = withContext(Dispatchers.IO) { loadProject(context, meta.id) }
                    if (loaded == null) {
                        Toast.makeText(context, "Project ဖွင့်လို့ မရပါ", Toast.LENGTH_SHORT).show()
                    } else {
                        doc = loaded
                        openDocId = loaded.id
                        screenName = Screen.EDITOR.name
                    }
                }
            },
            onSettings = { screenName = Screen.SETTINGS.name },
            onRoadmap = { screenName = Screen.ROADMAP.name }
        )
    }
}

@Composable
fun AppTopBar(title: String, subtitle: String, onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().background(PsPanel)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Box(
                Modifier.size(40.dp).clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.ArrowBack, "Back", tint = PsMuted,
                    modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(4.dp))
        }
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(5.dp))
                .background(Color(0xFF001E36)).border(1.dp, PsBlue, RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) { Text("S", color = PsBlue, fontWeight = FontWeight.Bold, fontSize = 15.sp) }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = PsMuted, fontSize = 10.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
        }
        actions()
    }
}

@Composable
fun HomeScreen(
    refreshKey: Int,
    onNewDocument: (String, Int, Int) -> Unit,
    onOpenPhoto: () -> Unit,
    onOpenFile: () -> Unit = {},
    onTemplate: (String) -> Unit = {},
    onOpenProject: (ProjectMeta) -> Unit,
    onSettings: () -> Unit,
    onRoadmap: () -> Unit
) {
    val context = LocalContext.current
    var projects by remember { mutableStateOf<List<ProjectMeta>>(emptyList()) }
    val homeScope = rememberCoroutineScope()
    LaunchedEffect(refreshKey) {
        projects = withContext(Dispatchers.IO) { listProjects(context) }
    }
    var showCustom by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ProjectMeta?>(null) }

    Column(
        Modifier.fillMaxSize().background(PsPanel)
            .statusBarsPadding().navigationBarsPadding().background(PsBg)
    ) {
        AppTopBar("ShwePhoto Pro", "$APP_VERSION · Home · Offline · No account") {
            Box(
                Modifier.size(40.dp).clickable { onSettings() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Settings, "Settings", tint = PsMuted,
                    modifier = Modifier.size(21.dp))
            }
        }
        Column(Modifier.fillMaxSize().background(PsBg)
                .verticalScroll(rememberScrollState())) {
            Text("New Document", color = Color.White, fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 14.dp, top = 14.dp, bottom = 6.dp))

            val presets = listOf(
                Triple("Movie Poster", "1920 × 1080 px", 1920 to 1080),
                Triple("YouTube Thumbnail", "1280 × 720 px", 1280 to 720),
                Triple("Facebook Post", "1080 × 1080 px", 1080 to 1080),
                Triple("TikTok / Reels", "1080 × 1920 px", 1080 to 1920)
            )
            presets.forEach { (name, dim, size) ->
                HomeRow(
                    thumb = { PresetThumb(size.first, size.second) },
                    title = name, subtitle = dim,
                    trailing = {
                        Icon(Icons.Filled.Add, "Create", tint = PsBlue, modifier = Modifier.size(20.dp))
                    }
                ) { onNewDocument(name, size.first, size.second) }
            }
            HomeRow(
                thumb = {
                    Box(Modifier.size(width = 46.dp, height = 34.dp).background(Color(0xFF333333))
                        .border(1.dp, PsLine), contentAlignment = Alignment.Center) {
                        Text("W×H", color = PsMuted, fontSize = 10.sp)
                    }
                },
                title = "Custom Size…",
                subtitle = "Width · Height (max $MAX_DOC_DIMENSION px)",
                trailing = { Icon(Icons.Filled.Add, "Create", tint = PsBlue, modifier = Modifier.size(20.dp)) }
            ) { showCustom = true }

            HomeRow(
                thumb = {
                    Box(Modifier.size(width = 46.dp, height = 34.dp).background(Color(0xFF333333))
                        .border(1.dp, PsLine), contentAlignment = Alignment.Center) {
                        Icon(Icons.Filled.Image, null, tint = PsMuted, modifier = Modifier.size(19.dp))
                    }
                },
                title = "Open Photo",
                subtitle = "ပုံကို Background layer အဖြစ် ဖွင့်မယ်",
                trailing = { Text("›", color = PsMuted, fontSize = 18.sp) }
            ) { onOpenPhoto() }

            HomeRow(
                thumb = {
                    Box(Modifier.size(width = 46.dp, height = 34.dp).background(Color(0xFF001E36))
                        .border(1.dp, PsBlue), contentAlignment = Alignment.Center) {
                        Text("PSD", color = PsBlue, fontSize = 10.sp,
                            fontWeight = FontWeight.Bold)
                    }
                },
                title = "Open PSD / DNG / RAW",
                subtitle = "PSD layer ပါ ဖွင့် · DNG/RAW preview (ဖုန်းထောက်ပံ့ရင်)",
                trailing = { Text("›", color = PsMuted, fontSize = 18.sp) }
            ) { onOpenFile() }

            Text("Templates", color = Color.White, fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 14.dp, top = 18.dp, bottom = 6.dp))
            listOf(
                Triple("poster", "Movie Poster Template", "1920 × 1080 · စာသား/line layer ပါ"),
                Triple("thumbnail", "YouTube Thumbnail", "1280 × 720 · headline layer ပါ"),
                Triple("facebook", "Facebook Post", "1080 × 1080 · card + စာသား"),
                Triple("shop", "Shop Promo", "1080 × 1080 · price badge ပါ"),
                Triple("idphoto", "ID Photo", "1050 × 1350 · frame + photo area")
            ).forEach { (kind, title, subtitle) ->
                HomeRow(
                    thumb = { PresetThumb(16, 9) },
                    title = title, subtitle = subtitle,
                    trailing = {
                        Icon(Icons.Filled.Add, "Use template", tint = PsBlue,
                            modifier = Modifier.size(20.dp))
                    }
                ) { onTemplate(kind) }
            }

            Text("Recent Files", color = Color.White, fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(start = 14.dp, top = 18.dp, bottom = 6.dp))

            if (projects.isEmpty()) {
                Text(
                    "Project မရှိသေးပါ။ အပေါ်က preset တစ်ခုနဲ့ စတင်ပါ — " +
                        "လုပ်ထားတဲ့ project တွေ ဒီမှာ အလိုအလျောက် သိမ်းပြီး ပြန်ဖွင့်နိုင်ပါတယ်။",
                    color = PsMuted, fontSize = 11.sp, lineHeight = 17.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            val fmt = remember { SimpleDateFormat("d MMM, HH:mm", Locale.US) }
            projects.forEach { meta ->
                HomeRow(
                    thumb = { RecentThumb(meta) },
                    title = meta.name,
                    subtitle = "${meta.width} × ${meta.height} px · ${fmt.format(Date(meta.modified))}",
                    trailing = {
                        Box(Modifier.size(40.dp).clickable { deleteTarget = meta },
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Delete, "Delete project",
                                tint = Color(0xFF888888), modifier = Modifier.size(19.dp))
                        }
                    }
                ) { onOpenProject(meta) }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                Modifier.padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PsButton("Features / Roadmap") { onRoadmap() }
                PsButton("Settings") { onSettings() }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "$APP_VERSION · UI ရိုးရှင်း + bug ပြင် · Internet မလို · Generative Fill မပါ",
                color = Color(0xFF777777), fontSize = 10.sp,
                modifier = Modifier.padding(start = 14.dp, end = 20.dp),
                lineHeight = 15.sp
            )
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showCustom) {
        var name by remember { mutableStateOf("Untitled") }
        var width by remember { mutableStateOf("1920") }
        var height by remember { mutableStateOf("1080") }
        AlertDialog(
            onDismissRequest = { showCustom = false },
            containerColor = PsPanel, shape = RoundedCornerShape(10.dp),
            title = { Text("New Document", color = Color.White, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            width, { width = it.filter { c -> c.isDigit() } },
                            label = { Text("Width px") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            height, { height = it.filter { c -> c.isDigit() } },
                            label = { Text("Height px") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Text("အများဆုံး $MAX_DOC_DIMENSION px (ဖုန်း memory အတွက်)",
                        color = PsMuted, fontSize = 10.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val w = width.toIntOrNull() ?: 1080
                    val h = height.toIntOrNull() ?: 1080
                    showCustom = false
                    onNewDocument(name.ifBlank { "Untitled" }, w, h)
                }) { Text("Create", color = PsBlue, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showCustom = false }) { Text("Cancel", color = PsMuted) }
            }
        )
    }

    deleteTarget?.let { meta ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = PsPanel, shape = RoundedCornerShape(10.dp),
            title = { Text("Delete Project", color = Color.White, fontSize = 15.sp) },
            text = { Text("“${meta.name}” ကို ဖျက်မှာ သေချာလား?", color = PsText, fontSize = 12.sp) },
            confirmButton = {
                TextButton(onClick = {
                    deleteTarget = null
                    homeScope.launch {
                        projects = withContext(Dispatchers.IO) {
                            deleteProject(context, meta.id)
                            listProjects(context)
                        }
                    }
                }) { Text("Delete", color = Color(0xFFE4572E)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel", color = PsMuted) }
            }
        )
    }
}

@Composable
fun RecentThumb(meta: ProjectMeta) {
    var bmp by remember(meta.id, meta.modified) {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    LaunchedEffect(meta.id, meta.modified) {
        bmp = withContext(Dispatchers.IO) {
            meta.thumbPath?.let { path ->
                try {
                    val opts = android.graphics.BitmapFactory.Options()
                        .apply { inSampleSize = 4 }
                    android.graphics.BitmapFactory.decodeFile(path, opts)
                } catch (_: Exception) { null }
            }
        }
    }
    Box(
        Modifier.size(width = 46.dp, height = 34.dp)
            .background(Color(0xFF333333)).border(1.dp, PsLine)
    ) {
        val thumbBmp = bmp
        if (thumbBmp != null) {
            Image(
                bitmap = thumbBmp.asImageBitmap(), contentDescription = meta.name,
                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize()
            )
        } else {
            PresetThumb(meta.width.coerceAtLeast(1), meta.height.coerceAtLeast(1))
        }
    }
}

@Composable
fun PresetThumb(w: Int, h: Int) {
    Box(
        Modifier.size(width = 46.dp, height = 34.dp)
            .background(Color(0xFF2A2A2A)).border(1.dp, PsLine),
        contentAlignment = Alignment.Center
    ) {
        val aspect = w.toFloat() / h.coerceAtLeast(1)
        val tw = if (aspect >= 46f / 34f) 42.dp else (34f * aspect).dp
        val th = if (aspect >= 46f / 34f) (42f / aspect).dp else 30.dp
        Box(
            Modifier.size(width = tw, height = th)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF31456E), Color(0xFFC97E4E)))
                )
                .border(1.dp, Color(0xFF555555))
        )
    }
}

@Composable
fun HomeRow(
    thumb: @Composable () -> Unit,
    title: String, subtitle: String,
    trailing: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().height(56.dp).background(PsBg)
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        thumb()
        Column(Modifier.weight(1f)) {
            Text(title, color = Color(0xFFEEEEEE), fontSize = 13.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = PsMuted, fontSize = 10.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, lineHeight = 14.sp)
        }
        trailing()
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(Color(0xFF333333)))
}

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onSettingsChange: (AppSettings) -> Unit,
    onBack: () -> Unit,
    onRoadmap: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().background(PsPanel)
            .statusBarsPadding().navigationBarsPadding().background(PsBg)
    ) {
        AppTopBar("Settings", "ShwePhoto Pro", onBack = onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)
        ) {
            Text("Workspace", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 14.dp, bottom = 4.dp))
            SettingSwitch("Rulers", settings.rulers) { onSettingsChange(settings.copy(rulers = it)) }
            SettingSwitch("Guide lines", settings.guides) { onSettingsChange(settings.copy(guides = it)) }
            SettingSwitch("Grid", settings.grid) { onSettingsChange(settings.copy(grid = it)) }

            Text("Export", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                PsChip("PNG default", active = settings.exportPng) {
                    onSettingsChange(settings.copy(exportPng = true))
                }
                PsChip("JPG default", active = !settings.exportPng) {
                    onSettingsChange(settings.copy(exportPng = false))
                }
            }
            Spacer(Modifier.height(8.dp))
            PsSliderRow(
                "JPG Quality", settings.exportQuality.toFloat(), 40f..100f,
                "${settings.exportQuality}"
            ) { onSettingsChange(settings.copy(exportQuality = it.toInt())) }

            Spacer(Modifier.height(18.dp))
            PsButton("Features / Roadmap") { onRoadmap() }
            Spacer(Modifier.height(18.dp))
            Text(
                "ShwePhoto Pro $APP_VERSION (Phase 1+2+3)\nOffline editor — internet permission မပါပါ၊ " +
                    "account မလိုပါ၊ ပုံတွေ ဖုန်းအပြင် မထွက်ပါ။\n" +
                    "Export: Pictures/ShwePhotoPro",
                color = PsMuted, fontSize = 11.sp, lineHeight = 17.sp
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun RoadmapScreen(onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(PsPanel)
            .statusBarsPadding().navigationBarsPadding().background(PsBg)
    ) {
        AppTopBar("Features", "$APP_VERSION · Phase 1 + 2 + 3 + UI ရိုးရှင်း", onBack = onBack)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp)
        ) {
            RoadmapPhase(
                "Phase 1 — ပြီးပြီ ✓", done = true,
                items = listOf(
                    "New Document preset + Custom size + Open Photo",
                    "Layer: Image / Paint / Type၊ duplicate၊ delete၊ reorder၊ rename၊ lock",
                    "Visibility · Opacity · Fill · Blend Mode ၇ မျိုး",
                    "Move · Brush · Eraser · Eyedropper · Marquee · Crop · Gradient · Type",
                    "Hand · Zoom · pinch zoom · rulers/guides/grid",
                    "Adjustments + Histogram + Curves + Film preset ၇ မျိုး",
                    "Undo/Redo · Autosave · Recent Files · Export PNG/JPG + Share"
                )
            )
            RoadmapPhase(
                "Phase 2 — ပြီးပြီ ✓", done = true,
                items = listOf(
                    "Layer Mask: add/delete/apply/disable၊ mask brush (အမည်း=ဖျောက် အဖြူ=ပြ)",
                    "Selection: Lasso · Magic Wand (tolerance) · Quick Select · Feather · Invert",
                    "Selection Fill / Delete / Copy to Layer · marching-ants outline",
                    "Clone Stamp (source point) · Healing Brush (blend approximation)",
                    "Transform: rotate/scale/flip (numeric + tool) · Perspective · Warp bulge/twist",
                    "Liquify push brush",
                    "Adjustment Layers (အောက်က layer အားလုံးကို သက်ရောက်)",
                    "Layer Effects fx: Drop Shadow · Stroke · Outer Glow",
                    "Shapes: Rectangle / Rounded / Ellipse / Line / Star",
                    "Layer Groups (collapse/expand) · Link layers",
                    "Channels R/G/B preview · Paths (selection သိမ်း/ပြန်တင်)",
                    "History panel (အဆင့်အမည်နဲ့ jump) · Properties numeric fields",
                    "Canvas/Image Size · Rotate/Flip canvas · Batch Export"
                )
            )
            RoadmapPhase(
                "Phase 3 — ပြီးပြီ ✓", done = true,
                items = listOf(
                    "Background Remover: နောက်ခံနှိပ်ဖြတ် (tolerance/feather) + Erase/Restore edge brush",
                    "Templates: Poster · Thumbnail · Facebook · Shop Promo · ID Photo",
                    "PSD Export: layer ပါ PSD file (Downloads/ShwePhotoPro)",
                    "PSD Import: layer တွေ ဖွင့် (မရရင် composite ပုံ)",
                    "RAW/DNG: ဖုန်း decoder ထောက်ပံ့ရင် preview ဖွင့်",
                    "Stylus pressure: S Pen ဖိအားအလိုက် brush size/opacity",
                    "Brush preset · Recent colours"
                )
            )
            RoadmapPhase(
                "v0.4.0 — UI / Smoothness / Bug Fix ✓", done = true,
                items = listOf(
                    "Status bar overlap ပြင် · canvas က tool bar ပေါ် မကျော်",
                    "Photoshop ပုံစံ thin slider · options bar scroll fade",
                    "Brush overlay stroke (smooth) · preview composite မြန်",
                    "Move/pinch gesture ခွဲ · centre snap guide",
                    "Layer panel drag handle (collapse/half/full) · Fit/100%",
                    "FG/BG swatch + Colour Picker (HSV/Hex/Recent)",
                    "Histogram အသစ် · guides default ပိတ် · rename မှားဖွင့်တာ ပြင်"
                )
            )
            RoadmapPhase(
                "v0.4.0 — Tool Bar သိမ်း/ထုတ် · Preview · Select ပြင် ✓", done = true,
                items = listOf(
                    "ဘယ် tool bar / ညာ dock: မြှားခလုတ် နှိပ် (ဒါမှမဟုတ် swipe) ပြီး သိမ်း/ထုတ်",
                    "Preview သီးသန့်: အပေါ် ⛶ ခလုတ် — ပုံပဲ အပြည့်ကြည့်၊ pinch zoom၊ နှစ်ချက်နှိပ် Fit/100%",
                    "Layer select/unselect: row နှိပ် = ရွေး၊ ✓ / Layer ✕ / canvas အပြင် နှိပ် = ဖြုတ်",
                    "Move Auto-select: ပုံပေါ် နှိပ်ရင် အဲဒီ layer ရွေး · Nudge 1px/10px",
                    "Brush smoothing + [ − / + ] size · Selection floating action bar",
                    "Crop/Transform/Warp Apply-Cancel bar · Text align + line spacing",
                    "Zoom နှိပ်တဲ့နေရာ centre · ကြာကြာဖိ zoom out · Eyedropper ဖိဆွဲ အရောင်ယူ",
                    "Bug hunt: lasso selection, group delete, undo/busy race, back button, process-death restore"
                )
            )
            RoadmapPhase(
                "v0.5.0 — UI ရိုးရှင်း + Bug ပြင် ✓", done = true,
                items = listOf(
                    "Options bar: scroll မလို၊ tool တစ်ခုကို တစ်တန်း + More နှိပ်မှ နောက်တစ်တန်း",
                    "Rulers/Guides/Grid: အပေါ် မျက်လုံး (View) menu ထဲ ရွှေ့",
                    "Chip ရှုပ်တာတွေ ဖြုတ်: Selection ✕ နဲ့ Layer ✕ ပဲ ကျန်",
                    "Layers panel ကျစ်: Blend+Opacity တစ်တန်း၊ Fill က ▾ နှိပ်မှ၊ footer icon တစ်တန်း",
                    "Workspace ပျောက်တာ ပြင်: bar အရွယ် အသေ၊ မြှားနှိပ်မှ သိမ်း/ထုတ်",
                    "Message ထပ်မပေါ် (3s dedupe) · FG အမည်း default · lasso အပြင် မထွက်",
                    "Selection outline မြင်သာအောင် အမည်း+အဖြူ · Home row ghost ပြင်"
                )
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "ရိုးသားတဲ့ ကန့်သတ်ချက်များ:\n" +
                    "• Background Remover က အရောင်အခြေခံ (AI မဟုတ်) — နောက်ခံရိုးရှင်းပြီး " +
                    "အရောင်ကွဲရင် အကောင်းဆုံးပါ။\n" +
                    "• Healing Brush က sample-and-blend approximation ပါ။\n" +
                    "• PSD က အခြေခံ layer PSD ပါ — text/smart object/adjustment layer တွေ " +
                    "raster ဖြစ်သွားပါမယ်၊ Photoshop အပြည့်အဝ မဟုတ်ပါ။\n" +
                    "• Generative Fill / cloud AI မပါပါ — Yan မသုံးတဲ့အတွက် ရည်ရွယ်ချက်ရှိရှိ ချန်ထားတာပါ။",
                color = PsMuted, fontSize = 11.sp
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
fun RoadmapPhase(title: String, done: Boolean, items: List<String>) {
    Text(
        title,
        color = if (done) PsBlue else Color.White,
        fontSize = 13.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 16.dp, bottom = 6.dp)
    )
    items.forEach { item ->
        Row(Modifier.padding(vertical = 3.dp)) {
            Text(if (done) "✓" else "○",
                color = if (done) PsBlue else Color(0xFF777777), fontSize = 12.sp)
            Spacer(Modifier.width(9.dp))
            Text(item, color = PsText, fontSize = 12.sp)
        }
    }
}
