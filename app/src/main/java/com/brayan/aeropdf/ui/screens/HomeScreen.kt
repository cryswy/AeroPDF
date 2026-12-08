package com.brayan.aeropdf.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brayan.aeropdf.RecentFile
import com.brayan.aeropdf.ui.components.AeroTitle
import com.brayan.aeropdf.ui.components.GlassPanel
import com.brayan.aeropdf.ui.components.GlossyButton
import com.brayan.aeropdf.ui.theme.Aero
import com.brayan.aeropdf.ui.theme.lighter

@Composable
fun HomeScreen(
    recents: List<RecentFile>,
    onOpenPicker: () -> Unit,
    onOpenRecent: (RecentFile) -> Unit,
    onRemoveRecent: (RecentFile) -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(36.dp))
        AeroLogo()
        Spacer(Modifier.height(10.dp))
        AeroTitle("AeroPDF")
        Text(
            "Lee, anota, firma y organiza tus PDF",
            color = Aero.DeepBlue,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.height(28.dp))
        GlossyButton(
            "Abrir PDF",
            onOpenPicker,
            icon = Icons.Filled.FolderOpen,
            color = Aero.Lime,
            height = 60.dp,
            modifier = Modifier.fillMaxWidth(0.75f)
        )
        Spacer(Modifier.height(28.dp))
        if (recents.isNotEmpty()) {
            GlassPanel(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(bottom = 24.dp)
            ) {
                Column(Modifier.padding(vertical = 14.dp)) {
                    Text(
                        "Recientes",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Aero.Ink,
                        modifier = Modifier.padding(horizontal = 18.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    LazyColumn {
                        items(recents, key = { it.uri }) { r ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenRecent(r) }
                                    .padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Brush.verticalGradient(listOf(Aero.Aqua.lighter(0.4f), Aero.Blue))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Filled.PictureAsPdf, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    r.name,
                                    modifier = Modifier.weight(1f),
                                    color = Aero.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontWeight = FontWeight.Medium
                                )
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Quitar",
                                    tint = Aero.Ink.copy(alpha = 0.5f),
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onRemoveRecent(r) }
                                        .padding(8.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else {
            GlassPanel(Modifier.fillMaxWidth()) {
                Text(
                    "Abre un PDF para empezar. También puedes abrirlos desde tu gestor de archivos o WhatsApp con «Abrir con AeroPDF».",
                    color = Aero.Ink,
                    modifier = Modifier.padding(18.dp)
                )
            }
        }
    }
}

@Composable
private fun AeroLogo() {
    Canvas(Modifier.size(110.dp)) {
        val r = size.minDimension / 2f
        drawCircle(
            Brush.radialGradient(
                listOf(Color(0xFFDFFFFF), Aero.Aqua, Aero.Blue),
                center = Offset(r * 0.8f, r * 0.7f),
                radius = r * 1.3f
            ),
            radius = r
        )
        drawCircle(Color.White.copy(alpha = 0.6f), radius = r, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3f))
        val pw = r * 0.9f
        val ph = r * 1.15f
        drawRoundRect(
            Color.White,
            topLeft = Offset(center.x - pw / 2f, center.y - ph / 2f),
            size = Size(pw, ph),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(8f, 8f)
        )
        for (i in 0 until 4) {
            drawRoundRect(
                Aero.Blue.copy(alpha = 0.8f),
                topLeft = Offset(center.x - pw * 0.35f, center.y - ph * 0.28f + i * ph * 0.16f),
                size = Size(if (i == 3) pw * 0.4f else pw * 0.7f, ph * 0.06f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f)
            )
        }
        drawCircle(
            Brush.radialGradient(listOf(Aero.LimeLight, Aero.Lime, Aero.Grass), center = Offset(center.x + pw * 0.45f, center.y + ph * 0.35f), radius = r * 0.32f),
            radius = r * 0.3f,
            center = Offset(center.x + pw * 0.4f, center.y + ph * 0.4f)
        )
        drawOval(
            Color.White.copy(alpha = 0.5f),
            topLeft = Offset(r * 0.4f, r * 0.08f),
            size = Size(r * 1.2f, r * 0.36f)
        )
    }
}
