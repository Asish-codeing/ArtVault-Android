package com.artvault.android

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Paint as NativePaint
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val StudioBg = Color(0xFF0A0A0F)
private val StudioSurface = Color(0xFF15151F)
private val StudioSurface2 = Color(0xFF1D1D29)
private val StudioCyan = Color(0xFF00F0FF)
private val StudioViolet = Color(0xFF9D4EDD)
private val StudioAmber = Color(0xFFFFA64D)
private val StudioMuted = Color(0xFF9293A1)

private data class NewStudioStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float,
    val eraser: Boolean = false
)

@Composable
internal fun MangaStudioPro(onSaved: () -> Unit = {}) {
    val context = LocalContext.current
    var strokes by remember { mutableStateOf(emptyList<NewStudioStroke>()) }
    var redo by remember { mutableStateOf(emptyList<NewStudioStroke>()) }
    var livePoints by remember { mutableStateOf(emptyList<Offset>()) }
    var tool by remember { mutableStateOf("G-Pen") }
    var brushSize by remember { mutableFloatStateOf(12f) }
    var stabilizer by remember { mutableFloatStateOf(.85f) }
    var opacity by remember { mutableFloatStateOf(1f) }
    var inkColor by remember { mutableStateOf(Color(0xFF17171B)) }
    var activeTab by remember { mutableStateOf("Brushes") }
    var activePage by remember { mutableIntStateOf(4) }
    var pageCount by remember { mutableIntStateOf(5) }
    var showLayers by remember { mutableStateOf(false) }
    var showExportMessage by remember { mutableStateOf(false) }
    var showBubble by remember { mutableStateOf(false) }
    var panelGuides by remember { mutableStateOf(true) }
    var toneEnabled by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Story Mode • Page 04") }

    fun undoStroke() {
        if (strokes.isNotEmpty()) {
            redo = redo + strokes.last()
            strokes = strokes.dropLast(1)
        }
    }
    fun redoStroke() {
        if (redo.isNotEmpty()) {
            strokes = strokes + redo.last()
            redo = redo.dropLast(1)
        }
    }
    fun exportPage() {
        if (strokes.isEmpty()) {
            status = "Draw on the page before exporting."
            return
        }
        var bitmap: Bitmap? = null
        var uri: android.net.Uri? = null
        try {
            val width = 1400
            val height = 1900
            val image = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap = image
            val canvas = android.graphics.Canvas(image)
            canvas.drawColor(android.graphics.Color.WHITE)
            val scaleX = width / 340f
            val scaleY = height / 520f
            strokes.forEach { stroke ->
                val paint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                    color = if (stroke.eraser) android.graphics.Color.WHITE else stroke.color.copy(alpha = opacity).value.toLong().let { stroke.color.toArgb() }
                    style = NativePaint.Style.STROKE
                    strokeWidth = stroke.width * scaleX
                    strokeCap = NativePaint.Cap.ROUND
                    strokeJoin = NativePaint.Join.ROUND
                }
                val path = android.graphics.Path()
                stroke.points.forEachIndexed { index, point ->
                    val x = point.x * scaleX
                    val y = point.y * scaleY
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                canvas.drawPath(path, paint)
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "ArtVault-Manga-${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ArtVault")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create export image.")
            context.contentResolver.openOutputStream(uri!!)?.use { stream ->
                check(image.compress(Bitmap.CompressFormat.PNG, 100, stream))
            } ?: error("Unable to write export image.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.update(uri!!, ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }, null, null)
            }
            status = "Page exported to Pictures/ArtVault."
            onSaved()
        } catch (error: Exception) {
            uri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
            status = error.message ?: "Export failed."
        } finally {
            bitmap?.recycle()
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(StudioBg).verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().background(StudioSurface).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            IconButton(onClick = { status = "Use the app navigation to leave Manga Studio." }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Filled.ArrowBack, "Back", tint = Color.White)
            }
            Column(Modifier.weight(1f)) {
                Text("MANGA STUDIO", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, letterSpacing = 1.sp)
                Text("STORY MODE • PAGE ${activePage.toString().padStart(2, '0')}", color = StudioCyan, fontSize = 9.sp)
            }
            IconButton(onClick = { showLayers = !showLayers }, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Filled.Layers, "Layers", tint = StudioCyan)
            }
            IconButton(onClick = { undoStroke() }, enabled = strokes.isNotEmpty(), modifier = Modifier.size(30.dp)) {
                Icon(Icons.Filled.Undo, "Undo", tint = Color.White)
            }
            IconButton(onClick = { redoStroke() }, enabled = redo.isNotEmpty(), modifier = Modifier.size(30.dp)) {
                Icon(Icons.Filled.Redo, "Redo", tint = Color.White)
            }
            Button(
                onClick = { exportPage() },
                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp),
                colors = ButtonDefaults.buttonColors(containerColor = StudioAmber, contentColor = StudioBg),
                shape = RoundedCornerShape(10.dp)
            ) { Text("EXPORT", fontSize = 10.sp, fontWeight = FontWeight.Bold) }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier.width(64.dp).background(StudioSurface, RoundedCornerShape(16.dp)).padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf("G-Pen", "Maru", "Inking", "Tone", "Text", "Panel", "Eraser").forEach { item ->
                    val selected = tool == item
                    Surface(
                        onClick = {
                            tool = item
                            if (item == "Tone") toneEnabled = !toneEnabled
                            if (item == "Text") showBubble = true
                            if (item == "Panel") panelGuides = !panelGuides
                        },
                        color = if (selected) StudioCyan.copy(alpha = .16f) else Color.Transparent,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier.fillMaxWidth().border(
                            if (selected) 1.dp else 0.dp,
                            if (selected) StudioCyan else Color.Transparent,
                            RoundedCornerShape(9.dp)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                when (item) {
                                    "G-Pen" -> "✒"
                                    "Maru" -> "◉"
                                    "Inking" -> "〰"
                                    "Tone" -> "▦"
                                    "Text" -> "T"
                                    "Panel" -> "▱"
                                    else -> "⌫"
                                },
                                color = if (selected) StudioCyan else Color.White,
                                fontSize = 17.sp
                            )
                            Text(item, color = if (selected) StudioCyan else StudioMuted, fontSize = 8.sp)
                        }
                    }
                }
            }

            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("PAGE ${activePage.toString().padStart(2, '0')} / ${pageCount.toString().padStart(2, '0')}", color = StudioMuted, fontSize = 9.sp)
                    Text("CANVAS • 1,400 × 1,900", color = StudioCyan, fontSize = 8.sp)
                }
                Box(
                    modifier = Modifier.fillMaxWidth().aspectRatio(0.68f)
                        .background(Color.White, RoundedCornerShape(4.dp))
                        .border(1.dp, StudioCyan.copy(alpha = .5f), RoundedCornerShape(4.dp))
                ) {
                    Canvas(
                        modifier = Modifier.fillMaxSize().padding(8.dp)
                            .pointerInput(tool, brushSize, inkColor, opacity) {
                                detectDragGestures(
                                    onDragStart = { point -> livePoints = listOf(point) },
                                    onDrag = { change, _ ->
                                        livePoints = livePoints + change.position
                                        change.consume()
                                    },
                                    onDragEnd = {
                                        if (livePoints.isNotEmpty()) {
                                            strokes = strokes + NewStudioStroke(
                                                livePoints,
                                                inkColor.copy(alpha = opacity),
                                                brushSize,
                                                tool == "Eraser"
                                            )
                                            redo = emptyList()
                                        }
                                        livePoints = emptyList()
                                    },
                                    onDragCancel = { livePoints = emptyList() }
                                )
                            }
                    ) {
                        val pageBorder = Color(0xFF24242B)
                        drawRect(pageBorder, style = Stroke(width = 2.dp.toPx()))
                        val panels = listOf(
                            Rect(size.width * .04f, size.height * .04f, size.width * .96f, size.height * .34f),
                            Rect(size.width * .04f, size.height * .37f, size.width * .48f, size.height * .64f),
                            Rect(size.width * .52f, size.height * .37f, size.width * .96f, size.height * .64f),
                            Rect(size.width * .04f, size.height * .67f, size.width * .96f, size.height * .96f)
                        )
                        panels.forEachIndexed { index, panel ->
                            drawRect(Color(0xFF202027), panel.topLeft, androidx.compose.ui.geometry.Size(panel.width, panel.height), style = Stroke(width = 2.dp.toPx()))
                            if (index == 0) {
                                drawLine(Color(0xFF22222A), Offset(panel.left + 12, panel.bottom - 10), Offset(panel.right - 8, panel.top + 12), 1.dp.toPx())
                                drawLine(Color(0xFF22222A), Offset(panel.left + 20, panel.bottom - 8), Offset(panel.right - 4, panel.top + 25), 1.dp.toPx())
                            }
                        }
                        if (panelGuides) {
                            drawRect(StudioCyan.copy(alpha = .28f), panels[2].topLeft, androidx.compose.ui.geometry.Size(panels[2].width, panels[2].height), style = Stroke(width = 1.dp.toPx()))
                        }
                        if (toneEnabled) {
                            for (x in 0..24) for (y in 0..38) {
                                drawCircle(Color(0xFF777782).copy(alpha = .22f), 0.7.dp.toPx(), Offset(size.width * x / 24f, size.height * y / 38f))
                            }
                        }
                        (strokes + if (livePoints.isNotEmpty()) listOf(NewStudioStroke(livePoints, inkColor, brushSize, tool == "Eraser")) else emptyList()).forEach { stroke ->
                            if (stroke.points.isNotEmpty()) {
                                val path = Path().apply {
                                    moveTo(stroke.points.first().x, stroke.points.first().y)
                                    stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(
                                    path,
                                    if (stroke.eraser) Color.White else stroke.color,
                                    style = Stroke(width = stroke.width.dp.toPx(), cap = StrokeCap.Round)
                                )
                            }
                        }
                    }
                    if (showBubble) {
                        Surface(
                            color = Color.White,
                            contentColor = Color.Black,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.align(Alignment.Center).padding(22.dp)
                        ) {
                            Text("What a move!", modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Column(
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("PANEL 03 • TONE 45%", color = StudioCyan, fontSize = 7.sp, modifier = Modifier.background(StudioBg.copy(alpha = .85f), RoundedCornerShape(5.dp)).padding(4.dp))
                        Text("1-POINT GUIDE", color = StudioViolet, fontSize = 7.sp, modifier = Modifier.background(StudioBg.copy(alpha = .85f), RoundedCornerShape(5.dp)).padding(4.dp))
                    }
                }
                Row(
                    Modifier.fillMaxWidth().background(StudioSurface, RoundedCornerShape(12.dp)).padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.AutoAwesome, null, tint = StudioViolet, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(7.dp))
                    Column(Modifier.weight(1f)) {
                        Text("V-01 • CREATIVE ASSISTANT", color = StudioViolet, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                        Text("Need speedlines here?", color = Color.White, fontSize = 10.sp)
                    }
                    TextButton(onClick = { status = "V-01 suggestions are a preview in this build." }) { Text("IDEAS", color = StudioCyan, fontSize = 9.sp) }
                }
            }
        }

        if (showLayers) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                colors = CardDefaults.cardColors(containerColor = StudioSurface2),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text("LAYER STACK", color = StudioCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    Text("Layer 3: Inks  •  Visible  •  100%", color = Color.White, fontSize = 10.sp)
                    Text("Layer 2: Rough  •  Visible  •  65%", color = StudioMuted, fontSize = 10.sp)
                    Text("Layer 1: Paper  •  Locked", color = StudioMuted, fontSize = 10.sp)
                }
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)
                .background(StudioSurface, RoundedCornerShape(15.dp)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Brushes", "Tones", "Speech & Text", "Layers", "Asset Vault").forEach { tab ->
                    val selected = activeTab == tab
                    TextButton(
                        onClick = { activeTab = tab },
                        colors = ButtonDefaults.textButtonColors(contentColor = if (selected) StudioCyan else StudioMuted),
                        contentPadding = PaddingValues(horizontal = 8.dp)
                    ) { Text(tab, fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) }
                }
            }
            when (activeTab) {
                "Brushes" -> AssetChips(listOf("G-Pen", "Maru Pen", "Soft Brush", "Inking"), tool) { tool = it }
                "Tones" -> AssetChips(listOf("Dots 20%", "Dots 45%", "Speedlines", "Impact"), "Dots 45%") { toneEnabled = true; status = "Tone asset selected: $it" }
                "Speech & Text" -> AssetChips(listOf("Round Bubble", "Shout Bubble", "Caption", "SFX Stamp"), "") { showBubble = true; status = "Speech asset selected: $it" }
                "Layers" -> AssetChips(listOf("Layer 3: Inks", "Layer 2: Rough", "+ New Layer"), "Layer 3: Inks") { showLayers = true }
                else -> AssetChips(listOf("Speedlines", "KABOOM!", "ZING!", "Expressions"), "") { status = "Asset selected: $it" }
            }
        }

        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            StudioSlider("STABILIZER", stabilizer, { stabilizer = it }, " ${(stabilizer * 100).toInt()}%", 0f, 1f)
            StudioSlider("BRUSH SIZE", brushSize, { brushSize = it }, " ${brushSize.toInt()} px", 1f, 32f)
            StudioSlider("OPACITY", opacity, { opacity = it }, " ${(opacity * 100).toInt()}%", 0f, 1f)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("INK", color = StudioMuted, fontSize = 8.sp)
                listOf(Color(0xFF17171B), StudioCyan, StudioViolet, StudioAmber, Color(0xFFE5484D)).forEach { color ->
                    Surface(
                        onClick = { inkColor = color },
                        color = color,
                        shape = CircleShape,
                        modifier = Modifier.size(18.dp).border(if (inkColor == color) 2.dp else 0.dp, Color.White, CircleShape)
                    ) {}
                }
                Spacer(Modifier.weight(1f))
                Text(status, color = StudioMuted, fontSize = 8.sp, maxLines = 1)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(StudioSurface).horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (page in 1..pageCount) {
                val selected = page == activePage
                TextButton(
                    onClick = { activePage = page; status = "Story Mode • Page ${page.toString().padStart(2, '0')}" },
                    colors = ButtonDefaults.textButtonColors(contentColor = if (selected) StudioCyan else StudioMuted)
                ) { Text(if (selected) "[Page $page]" else "Page $page", fontSize = 9.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) }
            }
            TextButton(onClick = { pageCount += 1; activePage = pageCount; strokes = emptyList(); redo = emptyList() }) {
                Text("+ ADD PAGE", color = StudioAmber, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun AssetChips(items: List<String>, selected: String, onClick: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        items.forEach { item ->
            Surface(
                onClick = { onClick(item) },
                color = if (item == selected) StudioCyan.copy(alpha = .14f) else StudioSurface2,
                shape = RoundedCornerShape(9.dp),
                modifier = Modifier.border(1.dp, if (item == selected) StudioCyan else Color.Transparent, RoundedCornerShape(9.dp))
            ) {
                Text(item, color = if (item == selected) StudioCyan else Color.White, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp))
            }
        }
    }
}

@Composable
private fun StudioSlider(label: String, value: Float, onChange: (Float) -> Unit, suffix: String, min: Float, max: Float) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = StudioMuted, fontSize = 8.sp, modifier = Modifier.width(82.dp))
        Slider(value = value, onValueChange = onChange, valueRange = min..max, modifier = Modifier.weight(1f))
        Text(suffix, color = Color.White, fontSize = 8.sp, modifier = Modifier.width(42.dp))
    }
}
