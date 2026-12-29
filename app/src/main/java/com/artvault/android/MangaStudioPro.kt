package com.artvault.android

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Paint as AndroidPaint
import android.os.Build
import android.provider.MediaStore
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class StudioLayer(
    val id: Int,
    val name: String,
    val visible: Boolean = true,
    val opacity: Float = 1f,
    val locked: Boolean = false
)

private data class StudioStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float,
    val layerId: Int,
    val clip: Rect,
    val eraser: Boolean
)

private fun studioPanels(layout: Int, width: Float, height: Float, custom: List<Rect>): List<Rect> {
    if (width <= 0f || height <= 0f) return emptyList()
    if (layout == 99 && custom.isNotEmpty()) {
        return custom.map { Rect(it.left * width, it.top * height, it.right * width, it.bottom * height) }
    }
    return when (layout) {
        1 -> listOf(Rect(0f, 0f, width, height * .5f), Rect(0f, height * .5f, width, height))
        2 -> listOf(
            Rect(0f, 0f, width * .5f, height * .5f),
            Rect(width * .5f, 0f, width, height * .5f),
            Rect(0f, height * .5f, width * .5f, height),
            Rect(width * .5f, height * .5f, width, height)
        )
        3 -> listOf(
            Rect(0f, 0f, width * .58f, height * .58f),
            Rect(width * .58f, 0f, width, height * .58f),
            Rect(0f, height * .58f, width, height)
        )
        else -> listOf(Rect(0f, 0f, width, height))
    }
}

private fun studioPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 1) {
        path.lineTo(points.first().x + .01f, points.first().y + .01f)
    } else {
        for (index in 1 until points.size) path.lineTo(points[index].x, points[index].y)
    }
    return path
}

private fun DrawScope.drawStudioStroke(stroke: StudioStroke, opacity: Float, densityScale: Float = 1f) {
    if (stroke.points.isEmpty()) return
    val paintColor = if (stroke.eraser) Color.White else stroke.color.copy(alpha = opacity)
    clipRect(stroke.clip.left, stroke.clip.top, stroke.clip.right, stroke.clip.bottom) {
        val width = (stroke.width * densityScale).coerceAtLeast(1f)
        if (stroke.points.size == 1) {
            drawCircle(paintColor, width / 2f, stroke.points.first())
        } else {
            drawPath(
                path = studioPath(stroke.points),
                color = paintColor,
                style = Stroke(width = width, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
internal fun MangaStudioPro(onSaved: () -> Unit = {}) {
    val context = LocalContext.current
    val background = Color(0xFF08080C)
    val cardColor = Color(0xFF14141E)
    val accent = Color(0xFF00F0FF)
    val muted = Color(0xFF9999A2)

    var layers by remember { mutableStateOf(listOf(StudioLayer(1, "Ink"), StudioLayer(2, "Rough Sketch"))) }
    var activeLayerId by remember { mutableStateOf(1) }
    var nextLayerId by remember { mutableStateOf(3) }
    var strokes by remember { mutableStateOf(emptyList<StudioStroke>()) }
    var redoStrokes by remember { mutableStateOf(emptyList<StudioStroke>()) }
    var livePoints by remember { mutableStateOf(emptyList<Offset>()) }
    var liveClip by remember { mutableStateOf(Rect.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var selectedTool by remember { mutableStateOf("G-PEN") }
    var brushSize by remember { mutableStateOf(3.2f) }
    var brushColor by remember { mutableStateOf(Color(0xFF111111)) }
    var zoom by remember { mutableStateOf(1f) }
    var layout by remember { mutableStateOf(0) }
    var customPanels by remember { mutableStateOf(emptyList<Rect>()) }
    var splitVertical by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("Choose a tool and start drawing.") }

    val activeLayer = layers.firstOrNull { it.id == activeLayerId } ?: layers.first()
    val visibleIds = layers.filter { it.visible }.map { it.id }.toSet()
    val panelRects = studioPanels(layout, canvasSize.width.toFloat(), canvasSize.height.toFloat(), customPanels)

    fun setZoom(value: Float) {
        zoom = value.coerceIn(1f, 3f)
    }

    fun addLayer() {
        val layer = StudioLayer(nextLayerId, "Layer $nextLayerId")
        layers = layers + layer
        activeLayerId = layer.id
        nextLayerId += 1
        status = "New layer added."
    }

    fun splitLastPanel() {
        val base = if (layout == 99 && customPanels.isNotEmpty()) customPanels
        else studioPanels(layout, 1f, 1f, emptyList())
        if (base.size >= 8) {
            status = "Maximum of eight panels reached."
            return
        }
        val last = base.last()
        val first: Rect
        val second: Rect
        if (splitVertical) {
            val middle = (last.left + last.right) / 2f
            first = Rect(last.left, last.top, middle, last.bottom)
            second = Rect(middle, last.top, last.right, last.bottom)
        } else {
            val middle = (last.top + last.bottom) / 2f
            first = Rect(last.left, last.top, last.right, middle)
            second = Rect(last.left, middle, last.right, last.bottom)
        }
        customPanels = base.dropLast(1) + listOf(first, second)
        layout = 99
        status = "Panel divided."
    }

    fun savePage() {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) {
            status = "Canvas is not ready yet."
            return
        }
        val exportStrokes = strokes.filter { it.layerId in visibleIds }
        if (exportStrokes.isEmpty()) {
            status = "Draw something before saving."
            return
        }
        var bitmap: Bitmap? = null
        var savedUri: android.net.Uri? = null
        try {
            val outputWidth = 1600
            val outputHeight = (outputWidth.toFloat() * canvasSize.height / canvasSize.width).toInt().coerceIn(1800, 6000)
            val outputBitmap = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
            bitmap = outputBitmap
            val nativeCanvas = android.graphics.Canvas(outputBitmap)
            nativeCanvas.drawColor(android.graphics.Color.WHITE)
            val scale = outputWidth.toFloat() / canvasSize.width.toFloat()
            nativeCanvas.save()
            nativeCanvas.scale(scale, scale)
            val framePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.rgb(32, 32, 36)
                style = AndroidPaint.Style.STROKE
                strokeWidth = 3f
            }
            panelRects.forEach { frame ->
                nativeCanvas.drawRect(frame.left, frame.top, frame.right, frame.bottom, framePaint)
            }
            exportStrokes.forEach { stroke ->
                nativeCanvas.save()
                nativeCanvas.clipRect(stroke.clip.left, stroke.clip.top, stroke.clip.right, stroke.clip.bottom)
                val layerOpacity = layers.firstOrNull { it.id == stroke.layerId }?.opacity ?: 1f
                val paint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                    color = if (stroke.eraser) android.graphics.Color.WHITE
                    else stroke.color.copy(alpha = layerOpacity).toArgb()
                    style = AndroidPaint.Style.STROKE
                    strokeWidth = stroke.width
                    strokeCap = AndroidPaint.Cap.ROUND
                    strokeJoin = AndroidPaint.Join.ROUND
                }
                nativeCanvas.drawPath(android.graphics.Path().apply {
                    if (stroke.points.isNotEmpty()) {
                        moveTo(stroke.points.first().x, stroke.points.first().y)
                        stroke.points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                }, paint)
                nativeCanvas.restore()
            }
            nativeCanvas.restore()

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "ArtVault-Manga-${System.currentTimeMillis()}.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ArtVault")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            savedUri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create the gallery image.")
            context.contentResolver.openOutputStream(savedUri!!)?.use { stream ->
                check(outputBitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) { "PNG export failed." }
            } ?: error("Could not open the gallery image.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                context.contentResolver.update(savedUri!!, ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }, null, null)
            }
            status = "Saved to Pictures/ArtVault."
            onSaved()
        } catch (error: Exception) {
            savedUri?.let { runCatching { context.contentResolver.delete(it, null, null) } }
            status = error.message ?: "Could not save the page."
        } finally {
            bitmap?.recycle()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("MANGA STUDIO / PRO WORKSPACE", color = accent, fontSize = 14.sp)
        Text("A responsive drawing workspace with panels, layers and export.", color = muted, fontSize = 12.sp)

        Card(colors = CardDefaults.cardColors(containerColor = cardColor), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DRAWING TOOLS", color = Color.White, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("G-PEN", "PENCIL", "BRUSH", "ERASER").forEach { name ->
                        val chosen = selectedTool == name
                        if (chosen) Button(
                            onClick = { selectedTool = name },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = background)
                        ) { Text(name, fontSize = 9.sp) }
                        else OutlinedButton(
                            onClick = { selectedTool = name },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 2.dp, vertical = 8.dp)
                        ) { Text(name, fontSize = 9.sp) }
                    }
                }
                Text("Brush size · ${brushSize.toInt()} px", color = muted, fontSize = 11.sp)
                Slider(value = brushSize, onValueChange = { brushSize = it }, valueRange = 1f..18f)
                Text("COLOUR", color = muted, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(
                        "INK" to Color(0xFF111111),
                        "CYAN" to Color(0xFF00AFC0),
                        "RED" to Color(0xFFE53935),
                        "BLUE" to Color(0xFF3157C8),
                        "GREY" to Color(0xFF8A8A8A)
                    ).forEach { (label, swatch) ->
                        Button(
                            onClick = { brushColor = swatch },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 1.dp, vertical = 7.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = swatch)
                        ) { Text(label, color = Color.White, fontSize = 8.sp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (strokes.isNotEmpty()) {
                                redoStrokes = redoStrokes + strokes.last()
                                strokes = strokes.dropLast(1)
                            }
                        }, enabled = strokes.isNotEmpty(), modifier = Modifier.weight(1f)
                    ) { Text("UNDO") }
                    OutlinedButton(
                        onClick = {
                            if (redoStrokes.isNotEmpty()) {
                                strokes = strokes + redoStrokes.last()
                                redoStrokes = redoStrokes.dropLast(1)
                            }
                        }, enabled = redoStrokes.isNotEmpty(), modifier = Modifier.weight(1f)
                    ) { Text("REDO") }
                    OutlinedButton(
                        onClick = {
                            strokes = emptyList()
                            redoStrokes = emptyList()
                            livePoints = emptyList()
                            status = "Page cleared."
                        }, modifier = Modifier.weight(1f)
                    ) { Text("CLEAR") }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = cardColor), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("PANEL LAYOUT", color = Color.White, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf("ONE", "STACK", "GRID", "HERO").forEachIndexed { index, label ->
                        val chosen = layout == index
                        if (chosen) Button(
                            onClick = { layout = index; customPanels = emptyList() },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(1.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = background)
                        ) { Text(label, fontSize = 9.sp) }
                        else OutlinedButton(
                            onClick = { layout = index; customPanels = emptyList() },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(1.dp)
                        ) { Text(label, fontSize = 9.sp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { splitVertical = true; splitLastPanel() }, modifier = Modifier.weight(1f)) { Text("SPLIT VERTICAL") }
                    OutlinedButton(onClick = { splitVertical = false; splitLastPanel() }, modifier = Modifier.weight(1f)) { Text("SPLIT HORIZONTAL") }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = cardColor), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("LAYER STACK", color = Color.White, modifier = Modifier.weight(1f), fontSize = 12.sp)
                    OutlinedButton(onClick = { addLayer() }) { Text("+ LAYER") }
                }
                layers.forEachIndexed { index, layer ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Button(
                            onClick = { activeLayerId = layer.id },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = if (activeLayerId == layer.id) accent else Color(0xFF303038))
                        ) { Text(layer.name, fontSize = 10.sp) }
                        OutlinedButton(onClick = {
                            layers = layers.map { if (it.id == layer.id) it.copy(visible = !it.visible) else it }
                        }) { Text(if (layer.visible) "HIDE" else "SHOW", fontSize = 8.sp) }
                        OutlinedButton(onClick = {
                            layers = layers.map { if (it.id == layer.id) it.copy(locked = !it.locked) else it }
                        }) { Text(if (layer.locked) "LOCKED" else "LOCK", fontSize = 8.sp) }
                    }
                    if (activeLayerId == layer.id) {
                        Text("Opacity · ${(layer.opacity * 100).toInt()}%", color = muted, fontSize = 11.sp)
                        Slider(value = layer.opacity, onValueChange = { value ->
                            layers = layers.map { if (it.id == layer.id) it.copy(opacity = value) else it }
                        }, valueRange = 0f..1f)
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            OutlinedButton(onClick = {
                                val from = layers.indexOfFirst { it.id == layer.id }
                                if (from > 0) {
                                    val changed = layers.toMutableList()
                                    val item = changed.removeAt(from)
                                    changed.add(from - 1, item)
                                    layers = changed
                                }
                            }, enabled = index > 0, modifier = Modifier.weight(1f)) { Text("MOVE UP") }
                            OutlinedButton(onClick = {
                                val from = layers.indexOfFirst { it.id == layer.id }
                                if (from >= 0 && from < layers.lastIndex) {
                                    val changed = layers.toMutableList()
                                    val item = changed.removeAt(from)
                                    changed.add(from + 1, item)
                                    layers = changed
                                }
                            }, enabled = index < layers.lastIndex, modifier = Modifier.weight(1f)) { Text("MOVE DOWN") }
                            OutlinedButton(onClick = {
                                if (layers.size > 1) {
                                    layers = layers.filterNot { it.id == layer.id }
                                    strokes = strokes.filterNot { it.layerId == layer.id }
                                    redoStrokes = redoStrokes.filterNot { it.layerId == layer.id }
                                    activeLayerId = layers.first().id
                                }
                            }, enabled = layers.size > 1, modifier = Modifier.weight(1f)) { Text("DELETE") }
                        }
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = cardColor), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("CANVAS ZOOM", color = Color.White, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { setZoom(zoom - .2f) }, enabled = zoom > 1f, modifier = Modifier.weight(1f)) { Text("−") }
                    Text("${(zoom * 100).toInt()}%", color = Color.White)
                    OutlinedButton(onClick = { setZoom(zoom + .2f) }, enabled = zoom < 3f, modifier = Modifier.weight(1f)) { Text("+") }
                    OutlinedButton(onClick = { setZoom(1f) }) { Text("FIT") }
                }
                Slider(value = zoom, onValueChange = { setZoom(it) }, valueRange = 1f..3f)
            }
        }

        Canvas(
            modifier = Modifier.fillMaxWidth().height(560.dp)
                .border(1.dp, accent.copy(alpha = .55f), RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .graphicsLayer { scaleX = zoom; scaleY = zoom }
                .onSizeChanged { canvasSize = it }
                .pointerInput(selectedTool, activeLayerId, layers, layout, customPanels) {
                    detectDragGestures(
                        onDragStart = { point ->
                            if (layers.firstOrNull { it.id == activeLayerId }?.locked == true) {
                                livePoints = emptyList()
                                status = "Unlock the active layer before drawing."
                            } else {
                                val frames = studioPanels(layout, size.width.toFloat(), size.height.toFloat(), customPanels)
                                liveClip = frames.firstOrNull { it.contains(point) }
                                    ?: Rect(0f, 0f, size.width.toFloat(), size.height.toFloat())
                                livePoints = listOf(point)
                            }
                        },
                        onDrag = { change, _ ->
                            if (layers.firstOrNull { it.id == activeLayerId }?.locked != true) {
                                livePoints = livePoints + change.position
                                change.consume()
                            }
                        },
                        onDragEnd = {
                            if (livePoints.isNotEmpty()) {
                                strokes = strokes + StudioStroke(
                                    points = livePoints,
                                    color = brushColor,
                                    width = if (selectedTool == "ERASER") brushSize * 3f else brushSize,
                                    layerId = activeLayerId,
                                    clip = liveClip,
                                    eraser = selectedTool == "ERASER"
                                )
                                redoStrokes = emptyList()
                            }
                            livePoints = emptyList()
                        },
                        onDragCancel = { livePoints = emptyList() }
                    )
                }
        ) {
            drawRect(Color.White)
            val frames = studioPanels(layout, size.width, size.height, customPanels)
            frames.forEach { frame ->
                drawRect(Color(0xFF202024), topLeft = Offset(frame.left, frame.top),
                    size = androidx.compose.ui.geometry.Size(frame.width, frame.height),
                    style = Stroke(width = 3.dp.toPx()))
            }
            strokes.forEach { stroke ->
                if (stroke.layerId in visibleIds) {
                    val opacity = layers.firstOrNull { it.id == stroke.layerId }?.opacity ?: 1f
                    drawStudioStroke(stroke, opacity, density)
                }
            }
            if (livePoints.isNotEmpty() && activeLayerId in visibleIds) {
                drawStudioStroke(
                    StudioStroke(livePoints, brushColor,
                        if (selectedTool == "ERASER") brushSize * 3f else brushSize,
                        activeLayerId, liveClip, selectedTool == "ERASER"),
                    activeLayer.opacity,
                    density
                )
            }
        }

        Button(
            onClick = { savePage() },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = background)
        ) { Text("SAVE PAGE TO GALLERY") }
        Text(status, color = muted, fontSize = 11.sp)
        Text("Draw with pen, pencil, brush or eraser. Undo and redo strokes, manage layers, split panels and export your page.", color = muted, fontSize = 11.sp)
        Spacer(Modifier.height(4.dp))
    }
}
