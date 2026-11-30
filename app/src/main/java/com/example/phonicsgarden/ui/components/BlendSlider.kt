package com.example.phonicsgarden.ui.components

import com.example.phonicsgarden.ui.theme.Orange
import com.example.phonicsgarden.ui.theme.Gold
import com.example.phonicsgarden.ui.theme.Ink
import com.example.phonicsgarden.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Passed = Orange
private val Here = Gold
private val Ahead = Ink.copy(alpha = 0.18f)
private val ThumbSize = 52.dp

/**
 * A slide-to-blend control: a track made of one short bar per word (or sound), and a big round
 * handle to drag along it. Children move the handle with their finger while they say the sounds
 * and blend them, which gets them moving too. Tapping the track jumps the handle there.
 *
 * @param weights how wide each segment is (relative to the others)
 * @param fraction where the handle is, from 0 (left) to 1 (right)
 * @param current the segment under the handle, or -1 when it has not been used yet
 * @param onStep shows back and forward buttons (-1 or +1) for anyone who cannot drag, and for TalkBack
 */
@Composable
fun BlendSlider(
    weights: List<Float>,
    fraction: Float,
    current: Int,
    onFractionChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onFractionChangeFinished: () -> Unit = {},
    onStep: ((Int) -> Unit)? = null,
    animate: Boolean = true,
    description: String = "Blending slider"
) {
    val latestChange by rememberUpdatedState(onFractionChange)
    val latestFinished by rememberUpdatedState(onFractionChangeFinished)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (onStep != null) RoundIconButton(label = "‹", description = stringResource(R.string.blend_slider_back_one), onClick = { onStep(-1) })

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .height(ThumbSize + 8.dp)
                .padding(horizontal = ThumbSize / 2)
        ) {
            // The bar's width, read straight from the BoxWithConstraints scope.
            val trackWidth = maxWidth
            var dragging by remember { mutableStateOf(false) }
            val shown by animateFloatAsState(
                targetValue = fraction.coerceIn(0f, 1f),
                animationSpec = tween(if (animate && !dragging) 250 else 0),
                label = "sliderThumb"
            )

            // One short bar for each word or sound: done, here, still to come.
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .height(12.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                weights.forEachIndexed { index, weight ->
                    Box(
                        modifier = Modifier
                            .weight(weight.coerceAtLeast(0.01f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(
                                when {
                                    current < 0 -> Ahead
                                    index < current -> Passed
                                    index == current -> Here
                                    else -> Ahead
                                }
                            )
                    )
                }
            }

            // The handle, with grip marks like a real slider.
            Surface(
                shape = CircleShape,
                color = Here,
                border = BorderStroke(3.dp, Ink),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(ThumbSize)
                    .align(Alignment.CenterStart)
                    .offset(x = trackWidth * shown - ThumbSize / 2)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text("|||", fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                }
            }

            // Touch layer over the whole bar: drag anywhere, or tap to jump.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            latestChange((offset.x / size.width).coerceIn(0f, 1f))
                            latestFinished()
                        }
                    }
                    .pointerInput(Unit) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                dragging = true
                                latestChange((offset.x / size.width).coerceIn(0f, 1f))
                            },
                            onDragEnd = {
                                dragging = false
                                latestFinished()
                            },
                            onDragCancel = {
                                dragging = false
                                latestFinished()
                            },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                latestChange((change.position.x / size.width).coerceIn(0f, 1f))
                            }
                        )
                    }
                    // TalkBack and switch users can move it like any slider.
                    .semantics {
                        contentDescription = description
                        progressBarRangeInfo = ProgressBarRangeInfo(fraction.coerceIn(0f, 1f), 0f..1f)
                        setProgress { value ->
                            latestChange(value.coerceIn(0f, 1f))
                            latestFinished()
                            true
                        }
                    }
            )
        }

        if (onStep != null) RoundIconButton(label = "›", description = stringResource(R.string.blend_slider_forward_one), onClick = { onStep(1) })
    }
}
