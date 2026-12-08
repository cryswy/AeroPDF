package com.brayan.aeropdf.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brayan.aeropdf.PdfViewModel
import com.brayan.aeropdf.Tool
import com.brayan.aeropdf.pdf.InkAnnot
import com.brayan.aeropdf.pdf.StampAnnot
import com.brayan.aeropdf.ui.components.ColorOrb
import com.brayan.aeropdf.ui.components.FormDialog
import com.brayan.aeropdf.ui.components.GlassPanel
import com.brayan.aeropdf.ui.components.GlossyButton
import com.brayan.aeropdf.ui.components.GlossyOrb
import com.brayan.aeropdf.ui.components.SignatureDialog
import com.brayan.aeropdf.ui.components.TextNoteDialog
import com.brayan.aeropdf.ui.theme.Aero
import kotlin.math.roundToInt

private data class TapTarget(val page: Int, val u: Float, val v: Float)

@Composable
fun ViewerScreen(
    vm: PdfViewModel,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit
) {
    val listState = rememberLazyListState()
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    val currentTool by rememberUpdatedState(vm.tool)
    var showSignature by remember { mutableStateOf(false) }
    var textTarget by remember { mutableStateOf<TapTarget?>(null) }
    val currentPage by remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }
    val renderScale = if (scale > 1.6f) 2f else 1f

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val editing = vm.tool == Tool.PEN || vm.tool == Tool.HIGHLIGHT

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.count { it.pressed }
                            if (pressed >= 2) {
                                val zoom = event.calculateZoom()
                                val pan = event.calculatePan()
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = newScale
                                val maxOff = (newScale - 1f) * size.width / 2f
                                offsetX = (offsetX + pan.x).coerceIn(-maxOff, maxOff)
                                if (pan.y != 0f) listState.dispatchRawDelta(-pan.y / newScale)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            } else if (pressed == 1 && scale > 1f && currentTool == Tool.VIEW) {
                                val pan = event.calculatePan()
                                val maxOff = (scale - 1f) * size.width / 2f
                                offsetX = (offsetX + pan.x).coerceIn(-maxOff, maxOff)
                            }
                        } while (event.changes.any { it.pressed })
                    }
                }
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offsetX
                    },
                contentPadding = PaddingValues(top = statusTop + 86.dp, bottom = navBottom + (if (editing) 190.dp else 120.dp))
            ) {
                items(count = vm.pageCount, key = { "${vm.version}-$it" }) { index ->
                    PdfPageItem(
                        vm = vm,
                        index = index,
                        aspect = vm.pageAspects.getOrElse(index) { 1.414f },
                        tool = vm.tool,
                        renderScale = renderScale,
                        onTap = { page, u, v ->
                            when (vm.tool) {
                                Tool.TEXT -> {
                                    textTarget = TapTarget(page, u, v)
                                }
                                Tool.SIGN -> {
                                    if (vm.pendingStamp != null) {
                                        vm.placeStamp(page, u, v)
                                    } else {
                                        showSignature = true
                                    }
                                }
                                else -> {}
                            }
                        }
                    )
                }
            }
        }

        TopBar(
            title = vm.fileName,
            subtitle = "Página $currentPage de ${vm.pageCount}" + if (vm.dirty) "  •  sin guardar" else "",
            onBack = onBack,
            onSave = onSave,
            onShare = onShare
        )

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (scale > 1.01f) {
                GlossyButton(
                    "Restablecer zoom",
                    {
                        scale = 1f
                        offsetX = 0f
                    },
                    icon = Icons.Filled.ZoomOut,
                    color = Aero.SkyDeep,
                    height = 38.dp
                )
            }
            if (vm.pendingStamp != null) {
                GlassPanel(shape = RoundedCornerShape(50), tint = Color(0xFFEFFFE6)) {
                    Row(Modifier.padding(start = 18.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("Toca la página donde quieres colocarla", color = Aero.Ink, fontWeight = FontWeight.Medium)
                        Spacer(Modifier.width(8.dp))
                        GlossyOrb(Icons.Filled.Close, { vm.cancelStamp() }, color = Aero.Danger, size = 32.dp)
                    }
                }
            }
            if (editing) {
                ToolOptions(vm)
            }
            Toolbar(
                vm = vm,
                onSign = {
                    vm.tool = Tool.SIGN
                    showSignature = true
                }
            )
        }
    }

    if (showSignature) {
        SignatureDialog(
            onDismiss = { showSignature = false },
            onDone = { bmp ->
                showSignature = false
                vm.prepareStamp(bmp, 0.32f)
            }
        )
    }
    textTarget?.let { target ->
        TextNoteDialog(
            onDismiss = { textTarget = null },
            onDone = { bmp, width ->
                textTarget = null
                vm.prepareStamp(bmp, width)
                vm.placeStamp(target.page, target.u, target.v)
            }
        )
    }
    vm.formFields?.let { fields ->
        FormDialog(
            fields = fields,
            onDismiss = { vm.dismissForm() },
            onApply = { vm.applyFormFields(it) }
        )
    }
}

@Composable
private fun TopBar(title: String, subtitle: String, onBack: () -> Unit, onSave: () -> Unit, onShare: () -> Unit) {
    GlassPanel(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlossyOrb(Icons.AutoMirrored.Filled.ArrowBack, onBack, size = 40.dp, color = Aero.SkyDeep)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Aero.Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Aero.DeepBlue, fontSize = 12.sp, maxLines = 1)
            }
            GlossyOrb(Icons.Filled.Share, onShare, size = 40.dp, color = Aero.Aqua)
            Spacer(Modifier.width(8.dp))
            GlossyOrb(Icons.Filled.Save, onSave, size = 40.dp, color = Aero.Lime)
        }
    }
}

@Composable
private fun Toolbar(vm: PdfViewModel, onSign: () -> Unit) {
    GlassPanel(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlossyOrb(Icons.Filled.TouchApp, { vm.tool = Tool.VIEW }, selected = vm.tool == Tool.VIEW, label = "Leer", color = Aero.SkyDeep)
            GlossyOrb(Icons.Filled.Edit, { vm.tool = Tool.PEN }, selected = vm.tool == Tool.PEN, label = "Lápiz")
            GlossyOrb(Icons.Filled.BorderColor, { vm.tool = Tool.HIGHLIGHT }, selected = vm.tool == Tool.HIGHLIGHT, label = "Resaltar", color = Aero.Amber)
            GlossyOrb(Icons.Filled.TextFields, { vm.tool = Tool.TEXT }, selected = vm.tool == Tool.TEXT, label = "Texto", color = Aero.Aqua)
            GlossyOrb(Icons.Filled.Draw, onSign, selected = vm.tool == Tool.SIGN, label = "Firma", color = Color(0xFF7B5CD6))
            GlossyOrb(Icons.AutoMirrored.Filled.Undo, { vm.undo() }, enabled = vm.canUndo, label = "Deshacer", color = Aero.SkyDeep)
            GlossyOrb(Icons.Filled.Checklist, { vm.loadFormFields() }, label = "Formulario", color = Aero.Lime)
            GlossyOrb(Icons.Filled.GridView, { vm.screen = com.brayan.aeropdf.Screen.PAGES }, label = "Páginas", color = Aero.Grass)
        }
    }
}

@Composable
private fun ToolOptions(vm: PdfViewModel) {
    val highlight = vm.tool == Tool.HIGHLIGHT
    GlassPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                val colors = if (highlight) Aero.HighlightColors else Aero.PenColors
                val selected = if (highlight) vm.highlightColor else vm.penColor
                colors.forEach { c ->
                    ColorOrb(c, c == selected, {
                        if (highlight) {
                            vm.highlightColor = c
                        } else {
                            vm.penColor = c
                        }
                    })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Grosor", color = Aero.Ink, fontSize = 13.sp)
                Spacer(Modifier.width(10.dp))
                Slider(
                    value = if (highlight) vm.highlightWidth else vm.penWidth,
                    onValueChange = {
                        if (highlight) {
                            vm.highlightWidth = it
                        } else {
                            vm.penWidth = it
                        }
                    },
                    valueRange = if (highlight) 0.012f..0.06f else 0.002f..0.016f,
                    colors = SliderDefaults.colors(thumbColor = Aero.Blue, activeTrackColor = Aero.Aqua, inactiveTrackColor = Color.White),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PdfPageItem(
    vm: PdfViewModel,
    index: Int,
    aspect: Float,
    tool: Tool,
    renderScale: Float,
    onTap: (Int, Float, Float) -> Unit
) {
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        val pageWidth = maxWidth
        val pageHeight = maxWidth * aspect
        val targetPx = (constraints.maxWidth * renderScale).toInt().coerceIn(1, 2600)
        var bitmap by remember(index) { mutableStateOf<Bitmap?>(null) }
        LaunchedEffect(index, vm.version, targetPx) {
            bitmap = vm.render(index, targetPx)
        }
        Box(
            Modifier
                .size(pageWidth, pageHeight)
                .shadow(8.dp, RoundedCornerShape(4.dp), ambientColor = Aero.DeepBlue, spotColor = Aero.DeepBlue)
                .background(Color.White)
        ) {
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bmp.asImageBitmap(),
                    contentDescription = "Página ${index + 1}",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.FillBounds
                )
            } else {
                CircularProgressIndicator(
                    color = Aero.Aqua,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(30.dp)
                )
            }
            AnnotationLayer(vm, index, tool, onTap)
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Aero.DeepBlue.copy(alpha = 0.55f))
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text("${index + 1}", color = Color.White, fontSize = 11.sp)
            }
        }
    }
}

private fun DrawScope.drawInk(points: List<Offset>, color: Color, width: Float, highlight: Boolean) {
    if (points.isEmpty()) return
    val strokeW = (width * size.width).coerceAtLeast(1f)
    val alpha = if (highlight) 0.45f else 1f
    val blend = if (highlight) BlendMode.Multiply else BlendMode.SrcOver
    if (points.size == 1) {
        drawCircle(color, radius = strokeW / 2f, center = Offset(points[0].x * size.width, points[0].y * size.height), alpha = alpha, blendMode = blend)
        return
    }
    val path = Path().apply {
        moveTo(points[0].x * size.width, points[0].y * size.height)
        for (i in 1 until points.size) lineTo(points[i].x * size.width, points[i].y * size.height)
    }
    drawPath(
        path,
        color,
        alpha = alpha,
        style = Stroke(width = strokeW, cap = if (highlight) StrokeCap.Square else StrokeCap.Round, join = StrokeJoin.Round),
        blendMode = blend
    )
}

@Composable
private fun AnnotationLayer(vm: PdfViewModel, page: Int, tool: Tool, onTap: (Int, Float, Float) -> Unit) {
    val annots = vm.annotations[page] ?: emptyList()
    var live by remember { mutableStateOf<List<Offset>>(emptyList()) }
    val highlight = tool == Tool.HIGHLIGHT
    val liveColor = if (highlight) vm.highlightColor else vm.penColor
    val liveWidth = if (highlight) vm.highlightWidth else vm.penWidth
    val tapHandler by rememberUpdatedState(onTap)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        val input = when (tool) {
            Tool.PEN, Tool.HIGHLIGHT -> Modifier.pointerInput(tool) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val pts = mutableListOf(Offset(down.position.x / size.width, down.position.y / size.height))
                    live = pts.toList()
                    var cancelled = false
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.changes.size > 1) {
                            cancelled = true
                            break
                        }
                        val c = event.changes.first()
                        if (c.isConsumed) {
                            cancelled = true
                            break
                        }
                        if (!c.pressed) break
                        if (c.positionChanged()) {
                            pts += Offset(c.position.x / size.width, c.position.y / size.height)
                            c.consume()
                            live = pts.toList()
                        }
                    }
                    if (!cancelled) vm.addInk(page, pts.toList(), tool == Tool.HIGHLIGHT)
                    live = emptyList()
                }
            }
            Tool.TEXT, Tool.SIGN -> Modifier.pointerInput(tool) {
                detectTapGestures { o -> tapHandler(page, o.x / size.width, o.y / size.height) }
            }
            else -> Modifier
        }
        Canvas(
            Modifier
                .fillMaxSize()
                .then(input)
        ) {
            annots.forEach { a ->
                if (a is InkAnnot) drawInk(a.points, a.color, a.width, a.highlight)
            }
            if (live.isNotEmpty()) drawInk(live, liveColor, liveWidth, highlight)
        }
        annots.forEach { a ->
            if (a is StampAnnot) {
                StampView(
                    stamp = a,
                    wPx = wPx,
                    hPx = hPx,
                    editable = tool != Tool.VIEW,
                    onMove = { dx, dy -> vm.moveStamp(page, a.id, dx, dy) },
                    onResize = { f -> vm.resizeStamp(page, a.id, f) },
                    onDelete = { vm.removeAnnot(page, a.id) }
                )
            }
        }
    }
}

@Composable
private fun StampView(
    stamp: StampAnnot,
    wPx: Float,
    hPx: Float,
    editable: Boolean,
    onMove: (Float, Float) -> Unit,
    onResize: (Float) -> Unit,
    onDelete: () -> Unit
) {
    val density = LocalDensity.current
    var selected by remember(stamp.id) { mutableStateOf(false) }
    val move by rememberUpdatedState(onMove)
    val widthDp = with(density) { (stamp.w * wPx).toDp() }
    val heightDp = with(density) { (stamp.h * hPx).toDp() }
    val x = (stamp.x * wPx).roundToInt()
    val y = (stamp.y * hPx).roundToInt()

    Box(
        Modifier
            .offset { IntOffset(x, y) }
            .size(widthDp, heightDp)
            .then(
                if (editable) {
                    Modifier
                        .border(1.dp, if (selected) Aero.Lime else Aero.Aqua.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .pointerInput(stamp.id, wPx, hPx) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                move(drag.x / wPx, drag.y / hPx)
                            }
                        }
                        .pointerInput(stamp.id) {
                            detectTapGestures(onTap = { selected = !selected })
                        }
                } else Modifier
            )
    ) {
        Image(
            stamp.bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.FillBounds
        )
    }
    if (editable && selected) {
        val controlsY = with(density) { (y - 48.dp.toPx()).roundToInt().coerceAtLeast(0) }
        Row(
            Modifier
                .offset { IntOffset(x, controlsY) }
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.85f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            GlossyOrb(Icons.Filled.Remove, { onResize(0.85f) }, size = 34.dp, color = Aero.SkyDeep)
            GlossyOrb(Icons.Filled.Add, { onResize(1.18f) }, size = 34.dp, color = Aero.SkyDeep)
            GlossyOrb(Icons.Filled.Delete, onDelete, size = 34.dp, color = Aero.Danger)
        }
    }
}
