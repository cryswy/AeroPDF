package com.brayan.aeropdf.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.brayan.aeropdf.ui.theme.Aero
import com.brayan.aeropdf.ui.theme.darker
import com.brayan.aeropdf.ui.theme.lighter
import kotlin.math.sin
import kotlin.random.Random

private data class Bubble(val x: Float, val radius: Float, val speed: Float, val phase: Float, val sway: Float)

@Composable
fun AeroBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val bubbles = remember {
        val rnd = Random(7)
        List(16) {
            Bubble(
                x = rnd.nextFloat(),
                radius = 10f + rnd.nextFloat() * 38f,
                speed = 0.6f + rnd.nextFloat() * 0.9f,
                phase = rnd.nextFloat(),
                sway = 8f + rnd.nextFloat() * 22f
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "bubbles")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(40000, easing = LinearEasing), RepeatMode.Restart),
        label = "t"
    )
    Box(
        modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Aero.SkyTop, Aero.SkyMid, Aero.SkyDeep)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (i in 0 until 4) {
                val p = Path().apply {
                    moveTo(-w * 0.1f + i * w * 0.08f, -10f)
                    lineTo(w * 0.05f + i * w * 0.16f, -10f)
                    lineTo(w * 0.55f + i * w * 0.22f, h * 0.75f)
                    lineTo(w * 0.35f + i * w * 0.18f, h * 0.75f)
                    close()
                }
                drawPath(p, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), 0f, h * 0.75f))
            }
            val hill1 = Path().apply {
                moveTo(0f, h * 0.84f)
                cubicTo(w * 0.3f, h * 0.76f, w * 0.65f, h * 0.92f, w, h * 0.8f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(hill1, Brush.verticalGradient(listOf(Aero.LimeLight.copy(alpha = 0.75f), Aero.Grass.copy(alpha = 0.85f)), h * 0.76f, h))
            val hill2 = Path().apply {
                moveTo(0f, h * 0.92f)
                cubicTo(w * 0.35f, h * 0.86f, w * 0.7f, h * 0.98f, w, h * 0.9f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(hill2, Brush.verticalGradient(listOf(Aero.Lime.copy(alpha = 0.8f), Aero.Grass), h * 0.86f, h))
            drawOval(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent)),
                topLeft = Offset(w * 0.1f, h * 0.8f),
                size = Size(w * 0.8f, h * 0.05f)
            )
            bubbles.forEach { b ->
                val prog = ((t * b.speed + b.phase) % 1f)
                val cy = h * 1.1f - prog * h * 1.3f
                val cx = b.x * w + sin((prog * 6.28f * 2f) + b.phase * 6f) * b.sway
                val r = b.radius * density / 2.2f
                val center = Offset(cx, cy)
                drawCircle(
                    Brush.radialGradient(
                        listOf(Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.55f)),
                        center = center,
                        radius = r
                    ),
                    radius = r,
                    center = center
                )
                drawOval(
                    Color.White.copy(alpha = 0.7f),
                    topLeft = Offset(cx - r * 0.55f, cy - r * 0.72f),
                    size = Size(r * 0.6f, r * 0.32f)
                )
            }
        }
        content()
    }
}

@Composable
fun GlassPanel(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    tint: Color = Color.White,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier
            .shadow(6.dp, shape, ambientColor = Aero.DeepBlue, spotColor = Aero.DeepBlue)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(tint.copy(alpha = 0.82f), tint.copy(alpha = 0.55f), tint.copy(alpha = 0.42f))
                )
            )
            .drawBehind {
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.05f)), 0f, size.height * 0.5f),
                    topLeft = Offset(4f, 3f),
                    size = Size(size.width - 8f, size.height * 0.48f),
                    cornerRadius = CornerRadius(40f, 40f)
                )
            }
            .border(1.dp, Brush.verticalGradient(listOf(Color.White, Color.White.copy(alpha = 0.35f))), shape),
        content = content
    )
}

@Composable
fun GlossyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Aero.Blue,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 52.dp
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .alpha(if (enabled) 1f else 0.5f)
            .height(height)
            .shadow(8.dp, shape, ambientColor = color.darker(0.4f), spotColor = color.darker(0.4f))
            .clip(shape)
            .background(Brush.verticalGradient(listOf(color.lighter(0.4f), color, color.darker(0.2f))))
            .drawBehind {
                drawRoundRect(
                    Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.1f)), 0f, size.height * 0.5f),
                    topLeft = Offset(size.height * 0.25f, 2.5f),
                    size = Size(size.width - size.height * 0.5f, size.height * 0.46f),
                    cornerRadius = CornerRadius(size.height, size.height)
                )
                drawOval(
                    Color.White.copy(alpha = 0.18f),
                    topLeft = Offset(size.width * 0.2f, size.height * 0.78f),
                    size = Size(size.width * 0.6f, size.height * 0.3f)
                )
            }
            .border(1.dp, color.darker(0.35f).copy(alpha = 0.7f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text,
                color = Color.White,
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    shadow = Shadow(color.darker(0.5f), Offset(0f, 2f), 3f)
                )
            )
        }
    }
}

@Composable
fun GlossyOrb(
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Aero.Blue,
    size: Dp = 46.dp,
    selected: Boolean = false,
    enabled: Boolean = true,
    label: String? = null
) {
    Column(
        modifier.alpha(if (enabled) 1f else 0.45f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            Modifier
                .size(size + 6.dp)
                .drawBehind {
                    if (selected) {
                        drawCircle(
                            Brush.radialGradient(listOf(Aero.LimeLight, Aero.Lime.copy(alpha = 0f))),
                            radius = this.size.minDimension / 2f
                        )
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(size)
                    .shadow(6.dp, CircleShape, ambientColor = color.darker(0.4f), spotColor = color.darker(0.4f))
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(color.lighter(0.35f), color, color.darker(0.3f)),
                        )
                    )
                    .drawBehind {
                        drawOval(
                            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.05f)), 0f, this.size.height * 0.5f),
                            topLeft = Offset(this.size.width * 0.16f, this.size.height * 0.05f),
                            size = Size(this.size.width * 0.68f, this.size.height * 0.45f)
                        )
                    }
                    .border(if (selected) 2.dp else 1.dp, if (selected) Color.White else color.darker(0.35f), CircleShape)
                    .clickable(enabled = enabled, onClick = onClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(size * 0.5f))
            }
        }
        if (label != null) {
            Text(
                label,
                fontSize = 10.sp,
                color = Aero.Ink,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ColorOrb(color: Color, selected: Boolean, onClick: () -> Unit, size: Dp = 30.dp) {
    Box(
        Modifier
            .size(size)
            .shadow(3.dp, CircleShape)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(color.lighter(0.3f), color, color.darker(0.2f))))
            .drawBehind {
                drawOval(
                    Color.White.copy(alpha = 0.6f),
                    topLeft = Offset(this.size.width * 0.22f, this.size.height * 0.08f),
                    size = Size(this.size.width * 0.56f, this.size.height * 0.34f)
                )
            }
            .border(if (selected) 3.dp else 1.dp, if (selected) Color.White else Color.Black.copy(alpha = 0.2f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
    )
}

@Composable
fun AeroToast(message: String?, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it }
    ) {
        GlassPanel(shape = RoundedCornerShape(50), tint = Color(0xFFE8FFF4)) {
            Text(
                message ?: "",
                color = Aero.Ink,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
fun BusyOverlay(visible: Boolean, text: String = "Procesando…") {
    if (!visible) return
    Box(
        Modifier
            .fillMaxSize()
            .background(Aero.DeepBlue.copy(alpha = 0.25f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        GlassPanel {
            Row(
                Modifier.padding(horizontal = 26.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularProgressIndicator(color = Aero.Aqua, trackColor = Color.White.copy(alpha = 0.6f), strokeWidth = 4.dp, modifier = Modifier.size(30.dp))
                Text(text, style = MaterialTheme.typography.titleMedium, color = Aero.Ink)
            }
        }
    }
}

@Composable
fun AeroTitle(text: String, modifier: Modifier = Modifier, fontSize: Int = 44) {
    Text(
        text,
        modifier = modifier,
        style = TextStyle(
            fontSize = fontSize.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            shadow = Shadow(Aero.DeepBlue.copy(alpha = 0.6f), Offset(0f, 4f), 8f)
        )
    )
}
