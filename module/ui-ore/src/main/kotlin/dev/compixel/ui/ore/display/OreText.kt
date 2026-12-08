package dev.compixel.ui.ore.display

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import dev.compixel.ui.ore.theme.LocalOreContentColor
import dev.compixel.ui.ore.theme.LocalOreTextStyle
import dev.compixel.ui.ore.theme.OreTheme

@Composable
fun OreText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = LocalOreContentColor.current,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    shadow: Shadow? = null,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle = LocalOreTextStyle.current ?: OreTheme.typography.body,
) {
    BasicText(
        text,
        modifier,
        style =
            OreTheme.typography.body
                .merge(style)
                .merge(
                    TextStyle(
                        color = color,
                        fontSize = fontSize,
                        fontWeight = fontWeight,
                        fontFamily = fontFamily,
                        shadow = shadow,
                        textAlign = textAlign ?: TextAlign.Unspecified,
                    )
                ),
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
fun OreText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    color: Color = LocalOreContentColor.current,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    shadow: Shadow? = null,
    textAlign: TextAlign? = null,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalOreTextStyle.current ?: OreTheme.typography.body,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style =
            OreTheme.typography.body
                .merge(style)
                .merge(
                    TextStyle(
                        color = color,
                        fontSize = fontSize,
                        fontWeight = fontWeight,
                        fontFamily = fontFamily,
                        shadow = shadow,
                        textAlign = textAlign ?: TextAlign.Unspecified,
                    )
                ),
        softWrap = softWrap,
        maxLines = maxLines,
        overflow = overflow,
        onTextLayout = onTextLayout,
    )
}
