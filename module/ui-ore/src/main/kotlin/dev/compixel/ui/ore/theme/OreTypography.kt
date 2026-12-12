package dev.compixel.ui.ore.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/** Ore's integer-sp typography scale. Styles without a [TextStyle.fontFamily] inherit [OreTheme.fontFamily]. */
@Immutable
data class OreTypography(
    val body: TextStyle =
        TextStyle(
            fontSize = 9.sp,
            lineHeight = 12.sp,
            fontFeatureSettings = "liga=0,calt=0",
        ),
    val display: TextStyle = body.copy(fontSize = 14.sp, lineHeight = 17.sp),
    val headline: TextStyle = body.copy(fontSize = 11.sp, lineHeight = 15.sp),
    val title: TextStyle = body.copy(fontSize = 10.sp, lineHeight = 14.sp),
    val label: TextStyle = body.copy(fontSize = 8.sp, lineHeight = 11.sp),
    val caption: TextStyle = body.copy(fontSize = 7.sp, lineHeight = 10.sp),
    val mono: TextStyle = body.copy(fontSize = 8.sp, lineHeight = 11.sp, fontFeatureSettings = "tnum,liga=0,calt=0"),
)
