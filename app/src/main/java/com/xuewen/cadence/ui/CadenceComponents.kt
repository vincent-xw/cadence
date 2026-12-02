package com.xuewen.cadence.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Image
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import com.xuewen.cadence.R
import com.xuewen.cadence.ui.theme.CadenceColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

val PrimaryBrush = Brush.horizontalGradient(
    0f to CadenceColors.AccentCyan,
    0.48f to CadenceColors.AccentMint,
    1f to CadenceColors.AccentLime,
)

val StopBrush = Brush.horizontalGradient(
    0f to CadenceColors.DangerStart,
    0.48f to CadenceColors.DangerMid,
    1f to CadenceColors.DangerEnd,
)

val CardBrush = Brush.linearGradient(
    0f to CadenceColors.SurfaceRaised,
    0.62f to CadenceColors.Surface,
    1f to CadenceColors.SurfaceTeal,
)

val SheetBrush = Brush.verticalGradient(
    0f to Color(0xFF16323D),
    1f to Color(0xFF091923),
)

@Composable
fun CadenceCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(CardBrush)
            .border(1.dp, CadenceColors.Border.copy(alpha = 0.7f), shape)
    ) {
        Image(
            painter = androidx.compose.ui.res.painterResource(R.drawable.card_wave),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .fillMaxWidth(0.78f)
                .height(46.dp),
            alpha = 0.42f,
        )
        Column(Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun GradientSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChangeFinished: (Float) -> Unit,
    modifier: Modifier = Modifier,
    showBubble: Boolean = true,
    enabled: Boolean = true,
) {
    var localValue by remember { mutableFloatStateOf(value) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(value) {
        if (!dragging) localValue = value
    }
    val fraction = ((localValue - valueRange.start) / (valueRange.endInclusive - valueRange.start))
        .coerceIn(0f, 1f)

    BoxWithConstraints(modifier.height(if (showBubble) 52.dp else 30.dp)) {
        val widthPx = constraints.maxWidth.toFloat()
        val density = LocalDensity.current
        val updateFromX: (Float) -> Unit = { x ->
            val f = (x / widthPx).coerceIn(0f, 1f)
            localValue = valueRange.start + f * (valueRange.endInclusive - valueRange.start)
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(enabled, widthPx, valueRange) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { offset ->
                        updateFromX(offset.x)
                        onValueChangeFinished(localValue)
                    }
                }
                .pointerInput(enabled, widthPx, valueRange) {
                    if (!enabled) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { dragging = true },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            updateFromX(change.position.x)
                        },
                        onDragEnd = {
                            dragging = false
                            onValueChangeFinished(localValue)
                        },
                        onDragCancel = { dragging = false },
                    )
                }
        ) {
            val trackHeight = 6.dp.toPx()
            val trackY = if (showBubble) size.height - 12.dp.toPx() else size.height / 2f
            val thumbRadius = 8.5.dp.toPx()
            drawRoundRect(
                color = CadenceColors.Track,
                topLeft = Offset(0f, trackY - trackHeight / 2f),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    listOf(CadenceColors.AccentCyan, CadenceColors.AccentMint, CadenceColors.AccentLime)
                ),
                topLeft = Offset(0f, trackY - trackHeight / 2f),
                size = Size(size.width * fraction, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )
            val thumbX = size.width * fraction
            drawCircle(
                color = CadenceColors.AccentCyan.copy(alpha = 0.20f),
                radius = thumbRadius * 2.6f,
                center = Offset(thumbX, trackY),
            )
            drawCircle(
                color = Color(0xFFE9FFFB),
                radius = thumbRadius,
                center = Offset(thumbX, trackY),
            )
            drawCircle(
                color = CadenceColors.AccentMint.copy(alpha = 0.35f),
                radius = thumbRadius * 1.55f,
                center = Offset(thumbX, trackY),
                style = Stroke(1.dp.toPx()),
            )
        }

        if (showBubble) {
            Box(
                Modifier
                    .offset(x = maxWidth * fraction - 22.dp, y = 0.dp)
                    .width(42.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(50))
                    .background(CadenceColors.AccentLime),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = localValue.roundToInt().toString(),
                    color = CadenceColors.TextOnAccent,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
fun PrimaryActionButton(running: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .shadow(
                elevation = 24.dp,
                shape = shape,
                ambientColor = if (running) CadenceColors.DangerEnd.copy(alpha = 0.25f) else CadenceColors.AccentCyan.copy(alpha = 0.28f),
                spotColor = if (running) CadenceColors.DangerEnd.copy(alpha = 0.25f) else CadenceColors.AccentCyan.copy(alpha = 0.28f),
            )
            .clip(shape)
            .background(if (running) StopBrush else PrimaryBrush)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = CadenceColors.TextOnAccent,
                modifier = Modifier.size(if (running) 26.dp else 30.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (running) "结束本次" else "开始跑步",
                color = CadenceColors.TextOnAccent,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
            )
        }
    }
}

@Composable
fun AlbumArt(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(48.dp)
            .clip(RoundedCornerShape(13.dp))
            .background(Brush.linearGradient(listOf(Color(0xFF35205C), Color(0xFFF18A63))))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = Color(0xFFFFD37A).copy(alpha = 0.9f),
                radius = size.minDimension * 0.16f,
                center = Offset(size.width * 0.68f, size.height * 0.34f),
            )
            val back = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, size.height * 0.60f)
                lineTo(size.width * 0.38f, size.height * 0.34f)
                lineTo(size.width * 0.66f, size.height * 0.66f)
                lineTo(size.width, size.height * 0.45f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(back, Color(0xFF2B1B45).copy(alpha = 0.92f))
            val front = Path().apply {
                moveTo(0f, size.height)
                lineTo(0f, size.height * 0.78f)
                lineTo(size.width * 0.42f, size.height * 0.55f)
                lineTo(size.width * 0.72f, size.height * 0.82f)
                lineTo(size.width, size.height * 0.68f)
                lineTo(size.width, size.height)
                close()
            }
            drawPath(front, Color(0xFF4A2A56).copy(alpha = 0.86f))
        }
        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(7.dp)
                .size(15.dp),
        )
    }
}

@Composable
fun EqualizerBars(playing: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "equalizer")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1_600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "equalizerPhase",
    )
    Canvas(modifier) {
        val barCount = 23
        val gap = size.width / barCount
        for (index in 0 until barCount) {
            val heightFactor = if (playing) {
                0.18f + 0.82f * abs(sin(phase + index * 0.82f))
            } else {
                0.10f
            }
            val barHeight = size.height * heightFactor
            drawRoundRect(
                color = CadenceColors.AccentCyan.copy(alpha = if (playing) 0.32f else 0.10f),
                topLeft = Offset(index * gap + gap * 0.22f, size.height - barHeight),
                size = Size(gap * 0.56f, barHeight),
                cornerRadius = CornerRadius(gap * 0.28f),
            )
        }
    }
}

@Composable
fun ReminderChip(
    minute: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .height(40.dp)
            .clip(shape)
            .background(if (selected) PrimaryBrush else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
            .border(
                width = 1.dp,
                color = if (selected) Color.Transparent else CadenceColors.Border,
                shape = shape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = minute.toString(),
            color = if (selected) CadenceColors.TextOnAccent else CadenceColors.TextSecondary,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}
