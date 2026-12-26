@file:OptIn(ExperimentalMaterial3Api::class)

package online.eventeu.app.ui.apple

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CardElevation
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.AlertDialog as M3AlertDialog
import androidx.compose.material3.AssistChip as M3AssistChip
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.Card as M3Card
import androidx.compose.material3.CenterAlignedTopAppBar as M3CenterAlignedTopAppBar
import androidx.compose.material3.FilterChip as M3FilterChip
import androidx.compose.material3.HorizontalDivider as M3HorizontalDivider
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.LinearProgressIndicator as M3LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField as M3OutlinedTextField
import androidx.compose.material3.TextButton as M3TextButton

/*
 * Material controls with the look and the touch response of iOS. They keep the names and the
 * parameters of the Material ones, so a screen picks them by its imports. Every color comes from
 * the color scheme of the chosen theme.
 */

@Composable
private fun WithoutRipple(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalRippleConfiguration provides null, content = content)

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    WithoutRipple {
        M3Button(
            onClick, modifier.heightIn(min = 44.dp).applePress(source, shape), enabled, shape, colors,
            elevation = null, contentPadding = contentPadding, interactionSource = source, content = content,
        )
    }
}

/** The secondary button of iOS: a quiet fill with the accent color on it, no outline. */
@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = CircleShape,
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit,
) = Button(
    onClick, modifier, enabled, shape,
    colors = ButtonDefaults.buttonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.primary,
    ),
    contentPadding = contentPadding,
    content = content,
)

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    WithoutRipple {
        M3TextButton(
            onClick, modifier.applePress(source, CircleShape, scale = 1f, dim = 0.4f), enabled,
            contentPadding = contentPadding, interactionSource = source, content = content,
        )
    }
}

@Composable
fun IconButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, content: @Composable () -> Unit) {
    val source = remember { MutableInteractionSource() }
    WithoutRipple {
        M3IconButton(onClick, modifier.applePress(source, CircleShape, scale = 0.92f, dim = 0.4f), enabled, interactionSource = source, content = content)
    }
}

@Composable
fun Card(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    colors: CardColors = CardDefaults.cardColors(),
    elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    WithoutRipple {
        M3Card(onClick, modifier.applePress(source, shape, dim = 0.9f), true, shape, colors, elevation, border, source, content)
    }
}

@Composable
fun FilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = CircleShape,
) {
    val source = remember { MutableInteractionSource() }
    WithoutRipple { M3FilterChip(selected, onClick, label, modifier.applePress(source, shape, scale = 0.95f), shape = shape, interactionSource = source) }
}

@Composable
fun AssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    shape: Shape = CircleShape,
) {
    val source = remember { MutableInteractionSource() }
    WithoutRipple { M3AssistChip(onClick, label, modifier.applePress(source, shape, scale = 0.95f), leadingIcon = leadingIcon, shape = shape, interactionSource = source) }
}

@Composable
fun Switch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val position by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.8f, stiffness = 500f), label = "switch")
    val track by animateColorAsState(if (checked) colors.primary else colors.surfaceContainerHighest, label = "track")
    val toggle = if (onCheckedChange == null) Modifier else Modifier
        .minimumInteractiveComponentSize()
        .toggleable(checked, remember { MutableInteractionSource() }, indication = null, enabled = enabled, role = Role.Switch) {
            haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
            onCheckedChange(it)
        }
    Box(
        modifier.then(toggle)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .size(51.dp, 31.dp)
            .background(track, CircleShape)
            .border(Hairline, colors.outlineVariant.copy(alpha = 1f - position.coerceIn(0f, 1f)), CircleShape),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .layout { measurable, constraints ->
                    val knob = measurable.measure(constraints)
                    layout(knob.width, knob.height) { knob.placeRelative((2.dp.toPx() + position * 20.dp.toPx()).toInt(), 0) }
                }
                .shadow(2.dp, CircleShape)
                .size(27.dp)
                .background(Color.White, CircleShape),
        )
    }
}

/** The round check mark of iOS lists. */
@Composable
private fun CheckMark(checked: Boolean, enabled: Boolean, modifier: Modifier, color: Color, markColor: Color) {
    val amount by animateFloatAsState(if (checked) 1f else 0f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium), label = "check")
    Box(
        modifier
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .size(24.dp)
            .border(1.5.dp, if (checked) color else MaterialTheme.colorScheme.outline, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(24.dp).graphicsLayer { scaleX = amount; scaleY = amount; alpha = amount.coerceIn(0f, 1f) }
                .background(color, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Filled.Check, contentDescription = null, tint = markColor, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
fun Checkbox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    markColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
    val toggle = if (onCheckedChange == null) Modifier else Modifier
        .minimumInteractiveComponentSize()
        .toggleable(checked, remember { MutableInteractionSource() }, indication = null, enabled = enabled, role = Role.Checkbox, onValueChange = onCheckedChange)
    CheckMark(checked, enabled, modifier.then(toggle), color, markColor)
}

@Composable
fun RadioButton(selected: Boolean, onClick: (() -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val select = if (onClick == null) Modifier else Modifier
        .minimumInteractiveComponentSize()
        .selectable(selected, remember { MutableInteractionSource() }, indication = null, enabled = enabled, role = Role.RadioButton, onClick = onClick)
    CheckMark(selected, enabled, modifier.then(select), MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary)
}

/** One choice out of a few, with a thumb that slides to it. */
@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val position by animateFloatAsState(selectedIndex.toFloat(), spring(dampingRatio = 0.85f, stiffness = 450f), label = "segment")
    Row(
        modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = if (enabled) 1f else 0.5f }
            .background(colors.surfaceContainerHigh, RoundedCornerShape(12.dp))
            .border(Hairline, colors.outlineVariant, RoundedCornerShape(12.dp))
            .padding(3.dp)
            .selectableGroup()
            .drawBehind {
                val width = size.width / options.size
                val x = position * width
                val left = if (layoutDirection == LayoutDirection.Rtl) size.width - x - width else x
                val corner = CornerRadius(9.dp.toPx())
                drawRoundRect(colors.surface, Offset(left, 0f), Size(width, size.height), corner)
                drawRoundRect(colors.outlineVariant, Offset(left, 0f), Size(width, size.height), corner, Stroke(Hairline.toPx()))
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, option ->
            val source = remember { MutableInteractionSource() }
            Box(
                Modifier.weight(1f).heightIn(min = 44.dp)
                    .applePress(source, RoundedCornerShape(9.dp))
                    .selectable(index == selectedIndex, source, indication = null, enabled = enabled, role = Role.RadioButton) {
                        if (index != selectedIndex) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onSelect(index)
                    }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (index == selectedIndex) FontWeight.SemiBold else FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
fun HorizontalDivider(modifier: Modifier = Modifier, thickness: Dp = Hairline, color: Color = MaterialTheme.colorScheme.outlineVariant) =
    M3HorizontalDivider(modifier, thickness, color)

@Composable
fun LinearProgressIndicator(
    progress: () -> Float,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) = M3LinearProgressIndicator(progress, modifier, color, trackColor, gapSize = 0.dp, drawStopIndicator = {})

@Composable
fun LinearProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
) = M3LinearProgressIndicator(modifier, color, trackColor, gapSize = 0.dp)

/** The activity indicator of iOS: eight spokes that light up one after another. */
@Composable
fun CircularProgressIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val step by rememberInfiniteTransition(label = "activity")
        .animateFloat(0f, SPOKES.toFloat(), infiniteRepeatable(tween(800, easing = LinearEasing)), label = "spoke")
    Canvas(modifier.progressSemantics().defaultMinSize(28.dp, 28.dp)) {
        val radius = size.minDimension / 2
        val thick = radius * 0.24f
        repeat(SPOKES) { spoke ->
            val age = (step.toInt() - spoke + SPOKES) % SPOKES
            rotate(360f / SPOKES * spoke) {
                drawRoundRect(
                    color.copy(alpha = color.alpha * (1f - age * 0.11f)),
                    topLeft = Offset(center.x - thick / 2, center.y - radius),
                    size = Size(thick, radius * 0.52f),
                    cornerRadius = CornerRadius(thick / 2),
                )
            }
        }
    }
}

private const val SPOKES = 8

/** Navigation bar with a centered title. */
@Composable
fun TopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) = M3CenterAlignedTopAppBar(
    title = { ProvideTextStyle(MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp), title) },
    modifier = modifier,
    navigationIcon = navigationIcon,
    actions = actions,
    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
)

@Composable
fun AlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    title: (@Composable () -> Unit)? = null,
    text: (@Composable () -> Unit)? = null,
    containerColor: Color = AlertDialogDefaults.containerColor,
) = M3AlertDialog(
    onDismissRequest = onDismissRequest,
    confirmButton = confirmButton,
    modifier = modifier,
    dismissButton = dismissButton,
    title = title?.let {
        {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                ProvideTextStyle(MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center), it)
            }
        }
    },
    text = text,
    shape = RoundedCornerShape(28.dp),
    containerColor = containerColor,
)

@Composable
fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = RoundedCornerShape(12.dp),
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant),
) = M3OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    modifier = modifier,
    enabled = enabled,
    readOnly = readOnly,
    textStyle = textStyle,
    label = label,
    placeholder = placeholder,
    leadingIcon = leadingIcon,
    trailingIcon = trailingIcon,
    supportingText = supportingText,
    isError = isError,
    keyboardOptions = keyboardOptions,
    keyboardActions = keyboardActions,
    singleLine = singleLine,
    maxLines = maxLines,
    minLines = minLines,
    shape = shape,
    colors = colors,
)

/** The filled, borderless search field of iOS. */
@Composable
fun searchFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = Color.Transparent,
)
