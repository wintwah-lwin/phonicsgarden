package com.example.phonicsgarden.ui.components

import com.example.phonicsgarden.ui.theme.Gold
import com.example.phonicsgarden.R
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Shared building blocks for the "sky garden" look, so every screen feels like one app. */

private val StarGold = Gold
private val StarGoldEdge = Color(0xFFE8A200)
private val StarEmpty = Color(0xFFD6E6F2)
private val StarEmptyEdge = Color(0xFFB8CEDF)
private val SegmentActive = Gold

/** A soft sky gradient with a few still clouds (they never move, so nothing distracts a child). */
@Composable
fun SkyBackground(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val top = if (dark) Color(0xFF0A1322) else Color(0xFFBFE5F8)
    val bottom = if (dark) Color(0xFF14233A) else Color(0xFFEAF7FD)
    val cloud = if (dark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.7f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .drawBehind {
                cloud(size.width * 0.18f, size.height * 0.10f, size.width * 0.42f, cloud)
                cloud(size.width * 0.86f, size.height * 0.28f, size.width * 0.36f, cloud)
                cloud(size.width * 0.22f, size.height * 0.62f, size.width * 0.40f, cloud)
                cloud(size.width * 0.82f, size.height * 0.86f, size.width * 0.46f, cloud)
            },
        content = content
    )
}

private fun DrawScope.cloud(cx: Float, cy: Float, width: Float, color: Color) {
    val h = width * 0.34f
    drawRoundRect(color, topLeft = Offset(cx - width / 2f, cy), size = Size(width, h), cornerRadius = CornerRadius(h / 2f))
    drawCircle(color, radius = h * 0.85f, center = Offset(cx - width * 0.15f, cy + h * 0.05f))
    drawCircle(color, radius = h * 1.10f, center = Offset(cx + width * 0.12f, cy - h * 0.10f))
}

/**
 * A big, rounded white card with a thick coloured border. Pass [onClick] to make it a button
 * (a whole tile is one large touch target); [enabled] = false dims it and turns taps off.
 */
@Composable
fun ChunkyCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(28.dp)
    val cardModifier = modifier.graphicsLayer { alpha = if (enabled) 1f else 0.55f }
    val inner: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(contentPadding), content = content)
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            modifier = cardModifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(3.dp, borderColor),
            shadowElevation = 4.dp,
            content = inner
        )
    } else {
        Surface(
            modifier = cardModifier,
            shape = shape,
            color = containerColor,
            border = BorderStroke(3.dp, borderColor),
            shadowElevation = 4.dp,
            content = inner
        )
    }
}

/** A small rounded counter, e.g. "🌸 4". */
@Composable
fun StatPill(emoji: String, text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(emoji, fontSize = 18.sp)
            Text(text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

/** A round button with a short label (an emoji or a symbol) and a spoken description. */
@Composable
fun RoundIconButton(
    label: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .size(48.dp)
            .semantics { contentDescription = description },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(label, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Sets a screen-reader description from an already-resolved string (usable inside a modifier chain). */
fun Modifier.describedAs(text: String): Modifier = this.semantics { contentDescription = text }

/** One short bar per question: done = green, current = yellow, still to come = pale blue. */
@Composable
fun SegmentedProgress(current: Int, total: Int, modifier: Modifier = Modifier) {
    if (total <= 0) return
    val done = MaterialTheme.colorScheme.primary
    val todo = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
    Row(
        modifier = modifier.describedAs(stringResource(R.string.garden_question_of, current, total)),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (index in 1..total) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(12.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            index < current -> done
                            index == current -> SegmentActive
                            else -> todo
                        }
                    )
            )
        }
    }
}

/**
 * The top of every game: a close button (a child can always leave), the segmented progress bar
 * and a "2 of 6" counter.
 */
@Composable
fun GameTopBar(
    current: Int,
    total: Int,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
    endless: Boolean = false,
    stars: Int = 0
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        RoundIconButton(label = "✕", description = stringResource(R.string.garden_leave_the_game), onClick = onExit)
        if (endless) {
            // Endless play has no end, so there is no progress bar: just a happy star count.
            Spacer(Modifier.weight(1f))
            StatPill(emoji = "♾️", text = stringResource(R.string.garden_endless))
            StatPill(emoji = "⭐", text = "$stars")
        } else if (total > 0) {
            SegmentedProgress(current = current, total = total, modifier = Modifier.weight(1f))
            Surface(shape = RoundedCornerShape(12.dp), color = SegmentActive) {
                Text(
                    stringResource(R.string.garden_progress_of, current, total),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF3B2300)
                )
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
    }
}

/** Gold stars for [filled] of [count]; the rest are pale outlines, never a "fail" mark. */
@Composable
fun StarRow(filled: Int, count: Int = 3, starSize: Dp = 64.dp, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.describedAs(stringResource(R.string.garden_stars_of, filled, count)),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (index in 0 until count) Star(isFilled = index < filled, size = starSize)
    }
}

@Composable
private fun Star(isFilled: Boolean, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f + this.size.height * 0.03f)
        val outer = this.size.minDimension / 2f * 0.92f
        val inner = outer * 0.5f
        val path = Path()
        for (i in 0 until 10) {
            val radius = if (i % 2 == 0) outer else inner
            val angle = -PI / 2 + i * PI / 5
            val x = center.x + (radius * cos(angle)).toFloat()
            val y = center.y + (radius * sin(angle)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, if (isFilled) StarGold else StarEmpty)
        drawPath(
            path,
            if (isFilled) StarGoldEdge else StarEmptyEdge,
            style = Stroke(width = this.size.minDimension * 0.06f, join = StrokeJoin.Round)
        )
    }
}
