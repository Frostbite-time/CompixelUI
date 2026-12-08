package dev.compixel.ui.ore.layout

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Single-row horizontal toolbar (0dp ledge, optional 1dp bottom hairline divider). */
@Composable
fun OreToolbar(
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Transparent,
    showBottomDivider: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth().background(backgroundColor)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 22.dp).padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            content = content,
        )
        if (showBottomDivider) OreDivider()
    }
}
