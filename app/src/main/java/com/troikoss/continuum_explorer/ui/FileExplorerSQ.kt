package com.troikoss.continuum_explorer.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp

/**
 * Square variant styling for [FileExplorer].
 */
val FileExplorerStyleSQ = FileExplorerStyle(
    modalDrawerShape = { RoundedCornerShape(8.dp) },
    permanentDrawerShape = { sidebarIsRounded ->
        if (sidebarIsRounded) RoundedCornerShape(12.dp) else RectangleShape
    },
    permanentDrawerShadowElevation = 8.dp,
    permanentSidebarBackground = { colors -> colors.topBarBackground },
    showNavResizeDivider = { contentIsRounded -> !contentIsRounded },
    roundedContentVerticalPadding = 8.dp,
    detailsPaneModifier = { contentIsRounded ->
        if (contentIsRounded) {
            Modifier.padding(vertical = 8.dp).padding(end = 8.dp)
        } else {
            Modifier
        }
    }
)
