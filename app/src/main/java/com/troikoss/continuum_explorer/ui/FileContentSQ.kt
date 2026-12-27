package com.troikoss.continuum_explorer.ui

import androidx.compose.ui.unit.dp

/**
 * Square variant styling for [FileContent].
 */
val FileContentStyleSQ = FileContentStyle(
    clipContainerToBounds = true,
    fadeHeight = { bottomInset, isGestureNav ->
        val extraHeight = if (isGestureNav) 0.dp else 10.dp
        if (bottomInset > 0.dp) bottomInset + extraHeight else 0.dp
    },
    gridBottomPadding = { bottomInset, isGestureNav ->
        val extraHeight = if (isGestureNav) 0.dp else 20.dp
        if (bottomInset > 0.dp) bottomInset + extraHeight else 0.dp
    },
)
