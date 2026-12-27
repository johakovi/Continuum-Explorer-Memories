package com.troikoss.continuum_explorer.ui

import androidx.compose.ui.unit.dp

/**
 * Round variant styling for [FileContent].
 */
val FileContentStyleRO = FileContentStyle(
    clipContainerToBounds = false,
    fadeHeight = { bottomInset, isGestureNav ->
        val extraHeight = if (isGestureNav) 0.dp else 8.dp
        if (bottomInset > 0.dp) (bottomInset + extraHeight).coerceAtMost(36.dp) else 28.dp
    },
    gridBottomPadding = { bottomInset, isGestureNav ->
        val extraHeight = if (isGestureNav) 0.dp else 8.dp
        if (bottomInset > 0.dp) (bottomInset + extraHeight).coerceAtMost(36.dp) else 28.dp
    },
)
