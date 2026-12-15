package dev.compixel.ui.ore.input

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.compixel.ui.UiCursors
import dev.compixel.ui.ore.display.OreText
import dev.compixel.ui.ore.internal.oreDisabled
import dev.compixel.ui.ore.internal.oreWellFrame
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreIconSize
import dev.compixel.ui.ore.theme.OreColors
import dev.compixel.ui.ore.theme.OreTheme

/**
 * State-based OreUI text field inside a borderless carved well. Focus and error rings draw a fully closed 4-side 1dp
 * frame ON TOP of the recessed well shadow so the top edge is never obscured.
 */
@Composable
fun OreTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    supportingText: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    isError: Boolean = false,
    inputTransformation: InputTransformation? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    textStyle: TextStyle = OreTheme.typography.body,
) {
    val colors = OreTheme.colors
    val metrics = OreTheme.metrics
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    val singleLine = lineLimits == TextFieldLineLimits.SingleLine
    val panel = colors[OreColors.panel]
    val ringColor =
        when {
            isError -> colors[OreColors.danger]
            focused && enabled -> colors[OreColors.focus]
            else -> null
        }
    val fillColor = if (enabled) colors[OreColors.field] else colors[OreColors.field].oreDisabled(panel, 0.45f)
    val shadowColor = if (enabled) colors[OreColors.shadow] else colors[OreColors.shadow].oreDisabled(panel, 0.45f)
    val lipColor = if (enabled) colors[OreColors.wellLight] else colors[OreColors.wellLight].oreDisabled(panel, 0.55f)
    val mergedStyle =
        OreTheme.typography.body
            .merge(textStyle)
            .copy(color = if (enabled) colors[OreColors.text] else colors[OreColors.disabledText])

    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (label != null)
            OreText(
                label,
                style = OreTheme.typography.label,
                color = if (enabled) colors[OreColors.mutedText] else colors[OreColors.disabledText],
            )
        BasicTextField(
            state = state,
            modifier =
                Modifier.fillMaxWidth()
                    .heightIn(min = metrics.fieldMinHeight)
                    .pointerHoverIcon(
                        if (enabled) UiCursors.Text else UiCursors.Default,
                        overrideDescendants = !enabled,
                    )
                    .oreWellFrame(
                        fill = fillColor,
                        shadow = shadowColor,
                        bottomLip = lipColor,
                        topShadowDepth = 1.dp,
                        ringColor = ringColor,
                    ),
            enabled = enabled,
            readOnly = readOnly,
            inputTransformation = inputTransformation,
            textStyle = mergedStyle,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits = lineLimits,
            interactionSource = interactions,
            cursorBrush = SolidColor(colors[OreColors.text]),
            decorator =
                TextFieldDecorator { inner ->
                    Row(
                        Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (leadingIcon != null) {
                            CompositionLocalProvider(
                                LocalOreContentColor provides
                                    if (enabled) colors[OreColors.mutedText] else colors[OreColors.disabledText],
                                LocalOreIconSize provides 8.dp,
                            ) {
                                leadingIcon()
                            }
                        }
                        Box(
                            Modifier.weight(1f),
                            contentAlignment = if (singleLine) Alignment.CenterStart else Alignment.TopStart,
                        ) {
                            if (state.text.isEmpty() && placeholder.isNotEmpty())
                                OreText(
                                    placeholder,
                                    color = colors[OreColors.mutedText],
                                    style = textStyle,
                                    maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                                    overflow = if (singleLine) TextOverflow.Ellipsis else TextOverflow.Clip,
                                )
                            inner()
                        }
                        if (trailingIcon != null) {
                            CompositionLocalProvider(
                                LocalOreContentColor provides
                                    if (isError) colors[OreColors.onDangerContainer] else colors[OreColors.mutedText],
                                LocalOreIconSize provides 8.dp,
                            ) {
                                trailingIcon()
                            }
                        }
                    }
                },
        )
        if (supportingText != null) {
            OreText(
                supportingText,
                style = OreTheme.typography.caption,
                color = if (isError) colors[OreColors.onDangerContainer] else colors[OreColors.mutedText],
            )
        }
    }
}

/** Controlled string convenience overload backed by [TextFieldState]. */
@Composable
fun OreTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "",
    supportingText: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    isError: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    textStyle: TextStyle = OreTheme.typography.body,
) {
    val state = rememberTextFieldState(value)
    val latestOnValueChange by rememberUpdatedState(onValueChange)
    // Observe state.text so rejected edits (where value stays unchanged) still recompose and revert synchronously.
    val currentText = state.text.toString()

    SideEffect {
        if (currentText != value) {
            state.setTextAndPlaceCursorAtEnd(value)
        }
    }

    val syncTransformation = remember {
        InputTransformation {
            val proposed = asCharSequence().toString()
            if (proposed != originalText.toString()) {
                latestOnValueChange(proposed)
            }
        }
    }

    val actionHandler =
        remember(keyboardActions) {
            if (keyboardActions == KeyboardActions.Default) null
            else
                KeyboardActionHandler { performDefault ->
                    val onDone = keyboardActions.onDone
                    if (onDone != null)
                        onDone(
                            object : androidx.compose.foundation.text.KeyboardActionScope {
                                override fun defaultKeyboardAction(
                                    imeAction: androidx.compose.ui.text.input.ImeAction
                                ) {
                                    performDefault()
                                }
                            }
                        )
                    else performDefault()
                }
        }

    OreTextField(
        state = state,
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        supportingText = supportingText,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        enabled = enabled,
        readOnly = readOnly,
        lineLimits = if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.Default,
        isError = isError,
        inputTransformation = syncTransformation,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = actionHandler,
        textStyle = textStyle,
    )
}
