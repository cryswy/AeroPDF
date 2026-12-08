package com.brayan.aeropdf.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.brayan.aeropdf.pdf.FieldType
import com.brayan.aeropdf.pdf.FormFieldInfo
import com.brayan.aeropdf.ui.theme.Aero
import com.brayan.aeropdf.ui.theme.lighter
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

private const val TEXT_PX = 64f

fun textToBitmap(text: String, color: Color, bold: Boolean): Bitmap {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = TEXT_PX
        this.color = color.toArgb()
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }
    val lines = text.trimEnd().split("\n")
    val fm = paint.fontMetrics
    val lineH = fm.descent - fm.ascent
    val width = lines.maxOf { paint.measureText(it) }.coerceAtLeast(8f)
    val bmp = Bitmap.createBitmap(ceil(width).toInt() + 8, ceil(lineH * lines.size).toInt() + 8, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    lines.forEachIndexed { i, line -> canvas.drawText(line, 4f, 4f - fm.ascent + i * lineH, paint) }
    return bmp
}

fun textWidthFraction(bitmap: Bitmap, sizeFactor: Float): Float =
    (bitmap.width * (0.02f / TEXT_PX) * sizeFactor).coerceIn(0.03f, 0.95f)

private fun strokesToBitmap(strokes: List<List<Offset>>, color: Color, strokePx: Float): Bitmap? {
    val all = strokes.flatten()
    if (all.isEmpty()) return null
    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = -Float.MAX_VALUE
    var maxY = -Float.MAX_VALUE
    all.forEach {
        minX = min(minX, it.x); minY = min(minY, it.y)
        maxX = max(maxX, it.x); maxY = max(maxY, it.y)
    }
    val pad = strokePx * 2f
    val w = (maxX - minX + pad * 2).toInt().coerceAtLeast(8)
    val h = (maxY - minY + pad * 2).toInt().coerceAtLeast(8)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        this.color = color.toArgb()
    }
    strokes.forEach { s ->
        if (s.isEmpty()) return@forEach
        val path = android.graphics.Path()
        path.moveTo(s[0].x - minX + pad, s[0].y - minY + pad)
        if (s.size == 1) path.lineTo(s[0].x - minX + pad + 0.5f, s[0].y - minY + pad + 0.5f)
        for (i in 1 until s.size) path.lineTo(s[i].x - minX + pad, s[i].y - minY + pad)
        canvas.drawPath(path, paint)
    }
    return bmp
}

@Composable
private fun DialogFrame(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        GlassPanel(
            Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 640.dp),
            tint = Color(0xFFF4FCFF)
        ) {
            Column(Modifier.padding(18.dp)) { content() }
        }
    }
}

@Composable
private fun DialogTitle(text: String) {
    Text(text, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Aero.Ink)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun aeroFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Aero.Aqua,
    unfocusedBorderColor = Aero.Blue.lighter(0.5f),
    focusedLabelColor = Aero.Blue,
    cursorColor = Aero.Blue,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White.copy(alpha = 0.85f)
)

@Composable
private fun SegmentChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .background(
                if (selected) Brush.verticalGradient(listOf(Aero.Lime.lighter(0.4f), Aero.Lime))
                else Brush.verticalGradient(listOf(Color.White, Color.White.copy(alpha = 0.7f)))
            )
            .border(1.dp, if (selected) Aero.Grass else Aero.Blue.lighter(0.5f), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(text, color = if (selected) Color.White else Aero.Ink, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun TextNoteDialog(onDismiss: () -> Unit, onDone: (Bitmap, Float) -> Unit) {
    var text by remember { mutableStateOf("") }
    var color by remember { mutableStateOf(Aero.PenColors[0]) }
    var size by remember { mutableStateOf(1.2f) }
    var bold by remember { mutableStateOf(false) }
    DialogFrame(onDismiss) {
        DialogTitle("Agregar texto")
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text("Escribe aquí") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 6,
            colors = aeroFieldColors(),
            shape = RoundedCornerShape(14.dp)
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Aero.PenColors.forEach { c -> ColorOrb(c, c == color, { color = c }) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            SegmentChip("Pequeño", size == 0.8f) { size = 0.8f }
            SegmentChip("Medio", size == 1.2f) { size = 1.2f }
            SegmentChip("Grande", size == 1.8f) { size = 1.8f }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(bold, { bold = it }, colors = CheckboxDefaults.colors(checkedColor = Aero.Lime))
            Text("Negrita", color = Aero.Ink)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
            GlossyButton("Cancelar", onDismiss, color = Aero.SkyDeep, height = 44.dp)
            GlossyButton(
                "Colocar",
                {
                    val bmp = textToBitmap(text, color, bold)
                    onDone(bmp, textWidthFraction(bmp, size))
                },
                color = Aero.Lime,
                icon = Icons.Filled.Check,
                enabled = text.isNotBlank(),
                height = 44.dp
            )
        }
    }
}

@Composable
fun SignatureDialog(onDismiss: () -> Unit, onDone: (Bitmap) -> Unit) {
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var color by remember { mutableStateOf(Color(0xFF0B2A6B)) }
    val inkColors = listOf(Color(0xFF0B2A6B), Color(0xFF111111), Color(0xFF1A7FC4))
    DialogFrame(onDismiss) {
        DialogTitle("Dibuja tu firma")
        Box(
            Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(Color.White)
                .border(1.dp, Aero.Blue.lighter(0.4f), RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        val pts = mutableListOf(down.position)
                        current = pts.toList()
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.first()
                            if (change.pressed) {
                                pts += change.position
                                change.consume()
                                current = pts.toList()
                            }
                        } while (event.changes.any { it.pressed })
                        strokes += pts.toList()
                        current = emptyList()
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val y = size.height * 0.75f
                drawLine(
                    Aero.Blue.lighter(0.5f),
                    Offset(24f, y),
                    Offset(size.width - 24f, y),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                )
                (strokes + listOf(current)).forEach { s ->
                    if (s.isEmpty()) return@forEach
                    val path = Path().apply {
                        moveTo(s[0].x, s[0].y)
                        for (i in 1 until s.size) lineTo(s[i].x, s[i].y)
                    }
                    drawPath(path, color, style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            if (strokes.isEmpty() && current.isEmpty()) {
                Text("Firma aquí", color = Color.Gray, modifier = Modifier.align(Alignment.Center))
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            inkColors.forEach { c -> ColorOrb(c, c == color, { color = c }) }
            Spacer(Modifier.width(8.dp))
            GlossyOrb(Icons.Filled.Delete, { strokes.clear() }, color = Aero.Danger, size = 36.dp)
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
            GlossyButton("Cancelar", onDismiss, color = Aero.SkyDeep, height = 44.dp)
            GlossyButton(
                "Usar firma",
                { strokesToBitmap(strokes.toList(), color, 7f)?.let(onDone) },
                color = Aero.Lime,
                icon = Icons.Filled.Check,
                enabled = strokes.isNotEmpty(),
                height = 44.dp
            )
        }
    }
}

@Composable
fun FormDialog(fields: List<FormFieldInfo>, onDismiss: () -> Unit, onApply: (Map<String, String>) -> Unit) {
    val values = remember(fields) { mutableStateMapOf<String, String>().apply { fields.forEach { put(it.name, it.value) } } }
    DialogFrame(onDismiss) {
        DialogTitle("Llenar formulario")
        if (fields.isEmpty()) {
            Text("Este PDF no tiene campos de formulario. Usa la herramienta Texto para escribir sobre la página.", color = Aero.Ink)
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                GlossyButton("Entendido", onDismiss, height = 44.dp)
            }
            return@DialogFrame
        }
        LazyColumn(
            Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(fields, key = { it.name }) { f ->
                when (f.type) {
                    FieldType.TEXT -> OutlinedTextField(
                        value = values[f.name] ?: "",
                        onValueChange = { values[f.name] = it },
                        label = { Text(f.label) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = aeroFieldColors(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    FieldType.CHECK -> Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = values[f.name] == "true",
                            onCheckedChange = { values[f.name] = it.toString() },
                            colors = CheckboxDefaults.colors(checkedColor = Aero.Lime)
                        )
                        Text(f.label, color = Aero.Ink)
                    }
                    FieldType.CHOICE -> Column {
                        Text(f.label, fontWeight = FontWeight.SemiBold, color = Aero.Ink)
                        f.options.forEach { opt ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { values[f.name] = opt },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = values[f.name] == opt,
                                    onClick = { values[f.name] = opt },
                                    colors = RadioButtonDefaults.colors(selectedColor = Aero.Blue)
                                )
                                Text(opt, color = Aero.Ink)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
            GlossyButton("Cancelar", onDismiss, color = Aero.SkyDeep, height = 44.dp)
            GlossyButton("Aplicar", { onApply(values.toMap()) }, color = Aero.Lime, icon = Icons.Filled.Check, height = 44.dp)
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    dismissText: String = "Cancelar"
) {
    DialogFrame(onDismiss) {
        DialogTitle(title)
        Text(text, color = Aero.Ink)
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
            GlossyButton(dismissText, onDismiss, color = Aero.SkyDeep, height = 44.dp)
            GlossyButton(confirmText, onConfirm, color = Aero.Danger, height = 44.dp)
        }
    }
}
