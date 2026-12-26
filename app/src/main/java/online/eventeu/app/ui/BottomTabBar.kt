package online.eventeu.app.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import online.eventeu.app.ui.apple.Hairline

/** Room a scrolling tab leaves at its end, so its last row can rise above the floating menu. */
val LocalTabBarInset = compositionLocalOf { 0.dp }

private val PillRadius = 22.dp
private val BarInset = 4.dp

/**
 * The floating bottom menu: one pill slides between the tabs on a spring.
 *
 * Compose scales these animations by the phone's animator setting, so "Remove animations"
 * makes the pill jump straight to the new tab.
 */
@Composable
fun BottomTabBar(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val tabs = Tab.entries
    val haptics = LocalHapticFeedback.current
    val pillColor = MaterialTheme.colorScheme.secondaryContainer

    // The pill's two edges, counted in tabs. The edge in front moves faster than the one behind,
    // which stretches the pill on the way and lets it settle back into shape.
    val startEdge = remember { Animatable(selected.ordinal.toFloat()) }
    val endEdge = remember { Animatable(selected.ordinal + 1f) }
    LaunchedEffect(selected) {
        val target = selected.ordinal.toFloat()
        val towardsEnd = target > startEdge.value
        launch { startEdge.animateTo(target, edgeSpring(leading = !towardsEnd)) }
        launch { endEdge.animateTo(target + 1f, edgeSpring(leading = towardsEnd)) }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            shape = RoundedCornerShape(PillRadius + BarInset),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(Hairline, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 6.dp,
        ) {
            Row(
                modifier = Modifier
                    .padding(BarInset)
                    .selectableGroup()
                    .drawBehind {
                        val slot = size.width / tabs.size
                        val from = startEdge.value * slot
                        val to = endEdge.value * slot
                        drawRoundRect(
                            color = pillColor,
                            topLeft = Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - to else from, 0f),
                            size = Size(to - from, size.height),
                            cornerRadius = CornerRadius(PillRadius.toPx()),
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    TabItem(
                        tab = tab,
                        selected = tab == selected,
                        onClick = {
                            if (tab != selected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                            onSelect(tab)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TabItem(tab: Tab, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val focused by interaction.collectIsFocusedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(stiffness = Spring.StiffnessMedium), label = "press")
    val iconScale by animateFloatAsState(
        if (selected) 1.1f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "icon",
    )
    val filled by animateFloatAsState(if (selected) 1f else 0f, label = "filled")
    val iconColor by animateColorAsState(if (selected) colors.primary else colors.onSurfaceVariant, label = "icon color")
    val textColor by animateColorAsState(if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant, label = "text color")

    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            // The sliding pill replaces the ripple; keyboard focus still needs its own outline.
            .border(2.dp, if (focused) colors.primary else Color.Transparent, RoundedCornerShape(PillRadius))
            .selectable(
                selected = selected,
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .padding(horizontal = 1.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier.size(28.dp).graphicsLayer {
                scaleX = iconScale
                scaleY = iconScale
            },
            contentAlignment = Alignment.Center,
        ) {
            if (tab == Tab.PUBLISH) {
                Surface(shape = CircleShape, color = colors.primary, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.padding(3.dp))
                }
            } else {
                Icon(tab.icon, contentDescription = null, tint = iconColor, modifier = Modifier.graphicsLayer { alpha = 1f - filled })
                Icon(tab.selectedIcon, contentDescription = null, tint = iconColor, modifier = Modifier.graphicsLayer { alpha = filled })
            }
        }
        Text(
            stringResource(tab.label),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            // Long names (German, Russian) shrink a little before they are cut.
            autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 11.sp, stepSize = 0.5.sp),
        )
    }
}

private fun edgeSpring(leading: Boolean) = spring<Float>(
    dampingRatio = 0.8f,
    stiffness = if (leading) 700f else 320f,
)
