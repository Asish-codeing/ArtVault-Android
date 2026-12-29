package com.artvault.android

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Paint as NativePaint
import android.graphics.Path as NativePath
import android.os.Build
import android.provider.MediaStore

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import kotlin.math.max

private data class StudioLayer(val id: Int, val name: String, val visible: Boolean = true, val opacity: Float = 1f, val locked: Boolean = false)
private data class StudioStroke(val points: List<Offset>, val color: Color, val width: Float, val layerId: Int, val clip: Rect, val eraser: Boolean = false, val pressures: List<Float> = emptyList())

// A light three-point filter reduces hand jitter while preserving endpoints and pressure indexing.
private fun smoothStrokePoints(points: List<Offset>): List<Offset> {
    if (points.size < 3) return points
    return points.mapIndexed { index, point ->
        if (index == 0 || index == points.lastIndex) point
        else {
            val previous = points[index - 1]
            val next = points[index + 1]
            Offset((previous.x + point.x * 2f + next.x) / 4f, (previous.y + point.y * 2f + next.y) / 4f)
        }
    }
}

@Composable
internal fun MangaStudioPro(onSaved: () -> Unit = {}) {
    val context = LocalContext.current
    val ink = Color(0xFF08080C)
    val panel = Color(0xFF14141E)
    val accent = Color(0xFF00F0FF)
    val muted = Color(0xFF9999A2)
    var layers by remember { mutableStateOf(listOf(StudioLayer(1, "Ink"), StudioLayer(2, "Rough Sketch"))) }
    var activeLayer by remember { mutableStateOf(1) }
    var nextLayerId by remember { mutableStateOf(3) }
    var strokes by remember { mutableStateOf<List<StudioStroke>>(emptyList()) }
    var redo by remember { mutableStateOf<List<StudioStroke>>(emptyList()) }
    var currentPoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var currentPressures by remember { mutableStateOf<List<Float>>(emptyList()) }
    var currentClip by remember { mutableStateOf(Rect.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var tool by remember { mutableStateOf("G-PEN") }
    var brushSize by remember { mutableStateOf(3.2f) }
    var brushColor by remember { mutableStateOf(Color(0xFF111111)) }
    var zoom by remember { mutableStateOf(1f) }
    var panX by remember { mutableStateOf(0f) }
    var panY by remember { mutableStateOf(0f) }
    var layout by remember { mutableStateOf(0) }
    var splitVertical by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("Choose a tool and start inking your page.") }
    var customPanels by remember { mutableStateOf<List<Rect>>(emptyList()) }

    fun panelRects(w: Float, h: Float): List<Rect> = when (layout) {
        0 -> listOf(Rect(0f, 0f, w, h))
        1 -> listOf(Rect(0f, 0f, w, h * .5f), Rect(0f, h * .5f, w, h))
        2 -> listOf(Rect(0f, 0f, w * .5f, h * .5f), Rect(w * .5f, 0f, w, h * .5f), Rect(0f, h * .5f, w * .5f, h), Rect(w * .5f, h * .5f, w, h))
        else -> listOf(Rect(0f, 0f, w * .58f, h * .58f), Rect(w * .58f, 0f, w, h * .58f), Rect(0f, h * .58f, w, h))
    }
    fun zoomTo(value: Float) {
        zoom = value.coerceIn(1f, 3f)
        val maxX = canvasSize.width * (zoom - 1f) / 2f
        val maxY = canvasSize.height * (zoom - 1f) / 2f
        panX = if (zoom == 1f) 0f else panX.coerceIn(-maxX, maxX)
        panY = if (zoom == 1f) 0f else panY.coerceIn(-maxY, maxY)
    }
    fun addLayer() {
        val layer = StudioLayer(nextLayerId, "Layer $nextLayerId")
        layers = layers + layer
        activeLayer = layer.id
        nextLayerId++
        status = "New editable layer added."
    }
    fun moveLayer(layerId: Int, direction: Int) {
        val from = layers.indexOfFirst { it.id == layerId }
        val to = from + direction
        if (from < 0 || to !in layers.indices) return
        val reordered = layers.toMutableList()
        val moved = reordered.removeAt(from)
        reordered.add(to, moved)
        layers = reordered
    }
    fun deleteLayer(layerId: Int) {
        if (layers.size <= 1) {
            status = "Keep at least one layer in your page."
            return
        }
        layers = layers.filterNot { it.id == layerId }
        strokes = strokes.filterNot { it.layerId == layerId }
        redo = redo.filterNot { it.layerId == layerId }
        if (activeLayer == layerId) activeLayer = layers.first().id
        status = "Layer and its strokes deleted."
    }
    fun splitPanels() {
        val existing = if (layout == 99 && customPanels.isNotEmpty()) customPanels.map { Rect(it.left * 1000f, it.top * 1400f, it.right * 1000f, it.bottom * 1400f) } else panelRects(1000f, 1400f)
        if (existing.size >= 8) { status = "Panel limit reached. Remove or combine panels before adding more."; return }
        val selected = existing.last()
        val extra = if (splitVertical) {
            Rect(selected.left, selected.top, selected.center.x, selected.bottom) to Rect(selected.center.x, selected.top, selected.right, selected.bottom)
        } else {
            Rect(selected.left, selected.top, selected.right, selected.center.y) to Rect(selected.left, selected.center.y, selected.right, selected.bottom)
        }
        // Switch to a custom split layout: retain existing panels and split the last one.
        customPanels = (existing.dropLast(1) + listOf(extra.first, extra.second)).map { Rect(it.left / 1000f, it.top / 1400f, it.right / 1000f, it.bottom / 1400f) }
        layout = 99
        status = "Panel split added. New strokes are clipped to their selected frame."
    }
    val panels = if (layout == 99) customPanels.map { Rect(it.left * canvasSize.width.toFloat(), it.top * canvasSize.height.toFloat(), it.right * canvasSize.width.toFloat(), it.bottom * canvasSize.height.toFloat()) } else panelRects(canvasSize.width.toFloat(), canvasSize.height.toFloat())
    val visibleLayerIds = layers.filter { it.visible }.map { it.id }.toSet()

    fun savePage() {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) {
            status = "Canvas is still loading."
            return
        }
        if (strokes.isEmpty()) {
            status = "Draw something before saving."
            return
        }
        try {
            val outWidth = 1600
            val outHeight = (outWidth.toFloat() * canvasSize.height / canvasSize.width).toInt().coerceAtLeast(1800)
            val bitmap = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
            try {
                val native = android.graphics.Canvas(bitmap)
                native.drawColor(android.graphics.Color.WHITE)
                native.save()
                native.scale(outWidth.toFloat() / canvasSize.width, outHeight.toFloat() / canvasSize.height)
                panels.forEach { frame ->
                    val framePaint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                        color = android.graphics.Color.rgb(32, 32, 36)
                        style = NativePaint.Style.STROKE
                        strokeWidth = 3f
                    }
                    native.drawRect(frame.left, frame.top, frame.right, frame.bottom, framePaint)
                }
                strokes.filter { it.layerId in visibleLayerIds }.forEach { stroke ->
                    val smoothPoints = smoothStrokePoints(stroke.points)
                    native.save()
                    native.clipRect(stroke.clip.left, stroke.clip.top, stroke.clip.right, stroke.clip.bottom)
                    val opacity = layers.firstOrNull { it.id == stroke.layerId }?.opacity ?: 1f
                    val paint = NativePaint(NativePaint.ANTI_ALIAS_FLAG).apply {
                        // Export keeps the manga paper white; eraser strokes reveal that paper.
                        color = (if (stroke.eraser) Color.White else stroke.color).copy(alpha = if (stroke.eraser) 1f else opacity).toArgb()
                        style = NativePaint.Style.STROKE
                        strokeWidth = stroke.width * context.resources.displayMetrics.density
                        strokeCap = NativePaint.Cap.ROUND
                        strokeJoin = NativePaint.Join.ROUND
                    }
                    if (smoothPoints.size == 1) {
                        val pressure = stroke.pressures.firstOrNull() ?: 1f
                        paint.strokeWidth = stroke.width * (0.35f + pressure * 0.9f) * context.resources.displayMetrics.density
                        native.drawCircle(smoothPoints.first().x, smoothPoints.first().y, paint.strokeWidth / 2f, paint)
                    } else {
                        for (index in 1 until smoothPoints.size) {
                            val p0 = smoothPoints[index - 1]
                            val p1 = smoothPoints[index]
                            val pressure = ((stroke.pressures.getOrNull(index - 1) ?: 1f) + (stroke.pressures.getOrNull(index) ?: 1f)) / 2f
                            paint.strokeWidth = stroke.width * (0.35f + pressure * 0.9f) * context.resources.displayMetrics.density
                            native.drawLine(p0.x, p0.y, p1.x, p1.y, paint)
                        }
                    }
                    native.restore()
                }
                native.restore()
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "ArtVault-Manga-${System.currentTimeMillis()}.png")
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/ArtVault")
                        put(MediaStore.Images.Media.IS_PENDING, 1)
                    }
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: throw IllegalStateException("Could not create the gallery image.")
                try {
                    resolver.openOutputStream(uri)?.use { stream ->
                        if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)) throw IllegalStateException("PNG export failed.")
                    } ?: throw IllegalStateException("Could not open the gallery image.")
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        resolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
                    }
                    status = "Saved to Pictures/ArtVault."
                    onSaved()
                } catch (error: Exception) {
                    resolver.delete(uri, null, null)
                    throw error
                }
            } finally {
                bitmap.recycle()
            }
        } catch (error: Exception) {
            status = error.message ?: "Could not save the manga page."
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("MANGA STUDIO / PRO WORKSPACE", color = accent, fontSize = 14.sp)
        Text("A focused drawing desk. Your existing page navigation is retained with bounded 300% zoom.", color = muted, fontSize = 12.sp)
        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("TOOLS", color = Color.White, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("G-PEN", "PENCIL", "BRUSH", "ERASER").forEach { name ->
                        if (tool == name) Button(onClick = { tool = name }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 8.dp), colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text(name, fontSize = 9.sp) }
                        else OutlinedButton(onClick = { tool = name }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 8.dp)) { Text(name, fontSize = 9.sp) }
                    }
                }
                Text("Brush size · ${brushSize.toInt()} px · pressure + smoothing", color = muted, fontSize = 11.sp)
                Slider(value = brushSize, onValueChange = { brushSize = it }, valueRange = 1f..18f)
                Text("BRUSH COLOUR", color = muted, fontSize = 10.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("INK" to Color(0xFF111111), "CYAN" to Color(0xFF00AFC0), "RED" to Color(0xFFE53935), "BLUE" to Color(0xFF3157C8), "GREY" to Color(0xFF8A8A8A)).forEach { (label, swatch) ->
                        Button(
                            onClick = { brushColor = swatch },
                            modifier = Modifier.weight(1f),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 2.dp, vertical = 7.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = if (brushColor == swatch) accent else swatch)
                        ) { Text(label, color = if (brushColor == swatch) Color(0xFF08080C) else Color.White, fontSize = 8.sp) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    OutlinedButton(onClick = { if (strokes.isNotEmpty()) { redo = redo + strokes.last(); strokes = strokes.dropLast(1) } }, modifier = Modifier.weight(1f), enabled = strokes.isNotEmpty()) { Text("UNDO") }
                    OutlinedButton(onClick = { if (redo.isNotEmpty()) { strokes = strokes + redo.last(); redo = redo.dropLast(1) } }, modifier = Modifier.weight(1f), enabled = redo.isNotEmpty()) { Text("REDO") }
                    OutlinedButton(onClick = { currentPoints = emptyList(); strokes = emptyList(); redo = emptyList(); status = "Page ink cleared." }, modifier = Modifier.weight(1f)) { Text("CLEAR") }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SMART PANEL LAYOUT", color = Color.White, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ONE", "STACK", "GRID", "HERO").forEachIndexed { index, label ->
                        val selected = layout == index
                        if (selected) Button(onClick = { layout = index }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp), colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text(label, fontSize = 9.sp) }
                        else OutlinedButton(onClick = { layout = index; customPanels = emptyList() }, modifier = Modifier.weight(1f), contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp)) { Text(label, fontSize = 9.sp) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { splitVertical = true; splitPanels() }, modifier = Modifier.weight(1f)) { Text("KNIFE · VERTICAL") }
                    OutlinedButton(onClick = { splitVertical = false; splitPanels() }, modifier = Modifier.weight(1f)) { Text("KNIFE · HORIZONTAL") }
                }
                Text("Each new stroke is clipped to the panel where the stroke begins.", color = muted, fontSize = 11.sp)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("LAYER STACK", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { addLayer() }) { Text("+ LAYER") }
                }
                layers.forEachIndexed { index, layer ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Button(onClick = { activeLayer = layer.id }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = if (activeLayer == layer.id) accent else Color(0xFF303038))) {
                            Text("${if (layer.locked) "LOCKED · " else ""}${layer.name}", fontSize = 10.sp)
                        }
                        OutlinedButton(onClick = { layers = layers.map { if (it.id == layer.id) it.copy(visible = !it.visible) else it } }) { Text(if (layer.visible) "HIDE" else "SHOW", fontSize = 8.sp) }
                        OutlinedButton(onClick = { layers = layers.map { if (it.id == layer.id) it.copy(locked = !it.locked) else it } }) { Text(if (layer.locked) "UNLOCK" else "LOCK", fontSize = 8.sp) }
                    }
                    if (activeLayer == layer.id) {
                        TextField(
                            value = layer.name,
                            onValueChange = { value -> layers = layers.map { if (it.id == layer.id) it.copy(name = value.take(28)) else it } },
                            label = { Text("Layer name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF292930),
                                unfocusedContainerColor = Color(0xFF292930),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedLabelColor = accent,
                                unfocusedLabelColor = muted
                            )
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            OutlinedButton(onClick = { moveLayer(layer.id, -1) }, enabled = index > 0, modifier = Modifier.weight(1f)) { Text("MOVE UP") }
                            OutlinedButton(onClick = { moveLayer(layer.id, 1) }, enabled = index < layers.lastIndex, modifier = Modifier.weight(1f)) { Text("MOVE DOWN") }
                            OutlinedButton(onClick = { deleteLayer(layer.id) }, enabled = layers.size > 1, modifier = Modifier.weight(1f)) { Text("DELETE") }
                        }
                        Text("Opacity · ${(layer.opacity * 100).toInt()}%", color = muted, fontSize = 11.sp)
                        Slider(value = layer.opacity, onValueChange = { value -> layers = layers.map { if (it.id == layer.id) it.copy(opacity = value) else it } }, valueRange = 0f..1f)
                    }
                }
                Text("Select a layer to rename, reorder, lock, delete or adjust opacity.", color = muted, fontSize = 11.sp)
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CANVAS NAVIGATION", color = Color.White, fontSize = 12.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { zoomTo(zoom - .2f) }, modifier = Modifier.weight(1f), enabled = zoom > 1f) { Text("−") }
                    Text("${(zoom * 100).toInt()}%", color = Color.White, modifier = Modifier.padding(horizontal = 12.dp))
                    OutlinedButton(onClick = { zoomTo(zoom + .2f) }, modifier = Modifier.weight(1f), enabled = zoom < 3f) { Text("+") }
                    OutlinedButton(onClick = { zoomTo(1f); panX = 0f; panY = 0f }) { Text("FIT") }
                }
                Slider(value = zoom, onValueChange = { zoomTo(it) }, valueRange = 1f..3f)
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().border(1.dp, accent.copy(alpha = .5f), RoundedCornerShape(14.dp)),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(14.dp)
        ) {
            Canvas(
                modifier = Modifier.fillMaxWidth().height(560.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .graphicsLayer { scaleX = zoom; scaleY = zoom; translationX = panX; translationY = panY }
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(tool, activeLayer, zoom, layout, panels, layers) {
                        detectDragGestures(
                            onDragStart = { position ->
                                if (layers.firstOrNull { it.id == activeLayer }?.locked == true) {
                                    status = "This layer is locked. Unlock it before drawing."
                                    currentPoints = emptyList()
                                } else {
                                val selected = panels.firstOrNull { it.contains(position) } ?: Rect(0f, 0f, size.width.toFloat(), size.height.toFloat())
                                currentClip = selected
                                currentPoints = listOf(position)
                                currentPressures = listOf(1f)
                                }
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                if (layers.firstOrNull { it.id == activeLayer }?.locked != true) {
                                    currentPoints = currentPoints + change.position
                                    currentPressures = currentPressures + change.pressure.coerceIn(0.05f, 1f)
                                }
                            },
                            onDragEnd = {
                                if (currentPoints.isNotEmpty()) {
                                    val eraser = tool == "ERASER"
                                    val color = brushColor
                                    val width = if (eraser) brushSize * 3f else brushSize
                                    strokes = strokes + StudioStroke(currentPoints, color, width, activeLayer, currentClip, eraser, currentPressures)
                                    redo = emptyList()
                                }
                                currentPoints = emptyList()
                                currentPressures = emptyList()
                            },
                            onDragCancel = { currentPoints = emptyList(); currentPressures = emptyList() }
                        )
                    }
            ) {
                val pagePanels = if (layout == 99) customPanels.map { Rect(it.left * size.width.toFloat(), it.top * size.height.toFloat(), it.right * size.width.toFloat(), it.bottom * size.height.toFloat()) } else panelRects(size.width, size.height)
                pagePanels.forEach { p ->
                    drawRect(Color(0xFF202024), Offset(p.left, p.top), androidx.compose.ui.geometry.Size(p.width, p.height), style = Stroke(width = 3.dp.toPx()))
                }
                (strokes + if (currentPoints.isNotEmpty()) listOf(StudioStroke(currentPoints, brushColor, if (tool == "ERASER") brushSize * 3f else brushSize, activeLayer, currentClip, tool == "ERASER", currentPressures)) else emptyList())
                    .filter { it.layerId in visibleLayerIds || it.layerId == activeLayer }
                    .forEach { stroke ->
                        val layerOpacity = layers.firstOrNull { it.id == stroke.layerId }?.opacity ?: 1f
                        clipRect(stroke.clip.left, stroke.clip.top, stroke.clip.right, stroke.clip.bottom) {
                            val smoothPoints = smoothStrokePoints(stroke.points)
                            val strokeColor = if (stroke.eraser) Color.Transparent else stroke.color.copy(alpha = layerOpacity)
                            val strokeBlend = if (stroke.eraser) androidx.compose.ui.graphics.BlendMode.Clear else androidx.compose.ui.graphics.BlendMode.SrcOver
                            if (smoothPoints.size == 1) {
                                val pressure = stroke.pressures.firstOrNull() ?: 1f
                                val width = stroke.width * (0.35f + pressure * 0.9f)
                                drawCircle(strokeColor, width.dp.toPx() / 2f, smoothPoints.first(), blendMode = strokeBlend)
                            } else {
                                for (index in 1 until smoothPoints.size) {
                                    val pressure = ((stroke.pressures.getOrNull(index - 1) ?: 1f) + (stroke.pressures.getOrNull(index) ?: 1f)) / 2f
                                    val width = stroke.width * (0.35f + pressure * 0.9f)
                                    drawLine(strokeColor, smoothPoints[index - 1], smoothPoints[index], strokeWidth = width.dp.toPx(), cap = StrokeCap.Round, blendMode = strokeBlend)
                                }
                            }
                        }
                    }
            }
        }
        Button(onClick = { savePage() }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = accent)) {
            Text("SAVE PAGE TO GALLERY")
        }
        Text(status, color = muted, fontSize = 11.sp)
        Text("Phase 1 core: live inking, pressure-aware smoothing, erasing, undo/redo, editable layers, panel templates and panel clipping. Export and additional effects are scheduled for later phases.", color = muted, fontSize = 11.sp)
        Spacer(Modifier.size(4.dp))
    }
}

