package dev.compixel.ui.ore.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Pixel-snapped layout and tactile-bevel metrics for OreUI controls (HTML 2px ≡ Compixel 1dp). */
@Immutable
data class OreMetrics(
    val buttonMinHeight: Dp,
    val buttonLedge: Dp,
    val buttonHorizontalPadding: Dp,
    val inlineButtonHeight: Dp,
    val iconButtonSize: Dp,
    val fieldMinHeight: Dp,
    val listItemMinHeight: Dp,
    val menuItemMinHeight: Dp,
    val headerMinHeight: Dp,
    val switchWidth: Dp,
    val switchHeight: Dp,
    val checkboxSize: Dp,
    val radioSize: Dp,
    val sliderTrackHeight: Dp,
    val sliderThumbWidth: Dp,
    val sliderThumbHeight: Dp,
    val scrollbarWidth: Dp,
    val slotCellSize: Dp,
    val slotGridGap: Dp,
    val spacingTight: Dp,
    val spacing: Dp,
    val spacingSection: Dp,
    val panelPadding: Dp,
) {
    companion object {
        val Standard =
            OreMetrics(
                buttonMinHeight = 20.dp,
                buttonLedge = 2.dp,
                buttonHorizontalPadding = 8.dp,
                inlineButtonHeight = 14.dp,
                iconButtonSize = 18.dp,
                fieldMinHeight = 16.dp,
                listItemMinHeight = 20.dp,
                menuItemMinHeight = 15.dp,
                headerMinHeight = 20.dp,
                switchWidth = 28.dp,
                switchHeight = 15.dp,
                checkboxSize = 11.dp,
                radioSize = 11.dp,
                sliderTrackHeight = 6.dp,
                sliderThumbWidth = 14.dp,
                sliderThumbHeight = 14.dp,
                scrollbarWidth = 6.dp,
                slotCellSize = 16.dp,
                slotGridGap = 2.dp,
                spacingTight = 2.dp,
                spacing = 4.dp,
                spacingSection = 6.dp,
                panelPadding = 6.dp,
            )
    }
}
