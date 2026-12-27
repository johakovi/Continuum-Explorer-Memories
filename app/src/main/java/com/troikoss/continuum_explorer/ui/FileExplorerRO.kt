package com.troikoss.continuum_explorer.ui

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp

/**
 * Round variant styling for [FileExplorer].
 */
val FileExplorerStyleRO = FileExplorerStyle(
    modalDrawerShape = { sidebarIsRounded ->
        if (sidebarIsRounded) RoundedCornerShape(24.dp) else RectangleShape
    },
    permanentDrawerShape = { sidebarIsRounded ->
        if (sidebarIsRounded) RoundedCornerShape(24.dp) else RectangleShape
    },
    permanentDrawerShadowElevation = 4.dp,
    permanentSidebarBackground = { colors -> colors.sidebarBackground },
    showNavResizeDivider = { false },
    roundedContentVerticalPadding = 2.dp,
    detailsPaneModifier = { contentIsRounded ->
        (if (contentIsRounded) {
            Modifier.padding(vertical = 8.dp).padding(end = 8.dp)
        } else {
            Modifier.padding(start = 8.dp)
        }).fillMaxHeight()
    }
)
