package online.eventeu.app.ui.apple

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Separator and outline width. */
val Hairline = 0.5.dp

/** The curve and duration of an iOS push. */
val PushEasing = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)
const val PUSH_MILLIS = 380

/** A pressed control shrinks and dims a little instead of showing a ripple. Keyboard focus gets an outline. */
@Composable
internal fun Modifier.applePress(source: InteractionSource, shape: Shape, scale: Float = 0.97f, dim: Float = 0.75f): Modifier {
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val amount by animateFloatAsState(if (pressed) 1f else 0f, spring(stiffness = Spring.StiffnessMedium), label = "press")
    val outline = if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.tertiary, shape) else Modifier
    return graphicsLayer {
        val size = 1f - (1f - scale) * amount
        scaleX = size
        scaleY = size
        alpha = (1f - (1f - dim) * amount).coerceIn(0f, 1f)
    }.then(outline)
}

/** The highlight of a list row: it appears at once under the finger and fades out after it. */
data class RowHighlight(private val color: Color) : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = Node(interactionSource, color)

    private class Node(private val source: InteractionSource, private val color: Color) : Modifier.Node(), DrawModifierNode {
        private val strength = Animatable(0f)

        override fun onAttach() {
            coroutineScope.launch {
                var pressed = 0
                var focused = 0
                var hovered = 0
                source.interactions.collect { interaction ->
                    when (interaction) {
                        is PressInteraction.Press -> pressed++
                        is PressInteraction.Release, is PressInteraction.Cancel -> pressed--
                        is FocusInteraction.Focus -> focused++
                        is FocusInteraction.Unfocus -> focused--
                        is HoverInteraction.Enter -> hovered++
                        is HoverInteraction.Exit -> hovered--
                    }
                    val target = when {
                        pressed > 0 -> 0.10f
                        focused > 0 -> 0.12f
                        hovered > 0 -> 0.05f
                        else -> 0f
                    }
                    launch { if (target > strength.value) strength.snapTo(target) else strength.animateTo(target, tween(300)) }
                }
            }
        }

        override fun ContentDrawScope.draw() {
            if (strength.value > 0f) drawRect(color, alpha = strength.value)
            drawContent()
        }
    }
}
