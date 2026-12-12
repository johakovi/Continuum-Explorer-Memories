package com.troikoss.continuum_explorer.ui.components

import androidx.annotation.OptIn
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.SliderDefaults as SliderDefaults2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import ir.mahozad.multiplatform.wavyslider.material.WavySlider
import ir.mahozad.multiplatform.wavyslider.WaveDirection
import com.troikoss.continuum_explorer.model.UIAppearance
import com.troikoss.continuum_explorer.managers.AudioManager
import com.troikoss.continuum_explorer.managers.MusicMetadataManager
import com.troikoss.continuum_explorer.managers.SettingsManager
import com.troikoss.continuum_explorer.managers.IconTheme
import com.troikoss.continuum_explorer.ui.theme.LocalExtendedColors
import com.troikoss.continuum_explorer.R
import com.troikoss.continuum_explorer.utils.*
import androidx.compose.ui.res.stringResource
import androidx.media3.common.util.UnstableApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun AudioPlayerBar(appState: FileExplorerState, modifier: Modifier = Modifier) {
    val appearance = appState.getUIAppearance()
    val isPhone = appearance == UIAppearance.PHONE
    val currentTrack = AudioManager.currentTrack
    val currentTitle = AudioManager.currentTitle
    val currentArtist = AudioManager.currentArtist
    val isPlaying = AudioManager.isAudioPlaying
    val isShuffleEnabled = AudioManager.isShuffleEnabled
    val isRepeatEnabled = AudioManager.isRepeatEnabled
    val position = AudioManager.currentPosition
    val duration = AudioManager.duration
    val playlist = AudioManager.playlist
    val currentIndex = AudioManager.currentIndex
    val isMinimized = AudioManager.isMinimized
    val isExpanded = AudioManager.isExpanded
    val context = LocalContext.current
    val density = LocalDensity.current
    val hazeState = LocalHazeState.current
    val playerContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val configuration = LocalConfiguration.current
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Calculate max height by subtracting bottom constraints so it doesn't overflow the top
    val bottomClearance = if (configuration.orientation == android.content.res.Configuration.ORIENTATION_PORTRAIT) 84.dp else 16.dp
    val maxHeight = configuration.screenHeightDp.dp - statusBarHeight - navBarHeight - bottomClearance - 23.dp

    var verticalDragOffset by remember { mutableStateOf(0f) }
    var horizontalDragOffset by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    val interactiveHeight = remember(verticalDragOffset, isExpanded) {
        with(density) {
            val offsetDp = -verticalDragOffset.toDp()
            if (isExpanded) {
                (maxHeight + offsetDp).coerceIn(120.dp, maxHeight)
            } else {
                (120.dp + offsetDp).coerceIn(120.dp, maxHeight)
            }
        }
    }

    val animatedHeight by animateDpAsState(
        targetValue = if (isDragging) interactiveHeight else (if (isExpanded) maxHeight.coerceAtLeast(120.dp) else 120.dp),
        animationSpec = if (isDragging) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "PillHeight"
    )

    val animatedHorizontalOffset by animateFloatAsState(
        targetValue = if (isDragging) horizontalDragOffset.coerceAtLeast(0f) else 0f,
        animationSpec = if (isDragging) snap() else spring(dampingRatio = Spring.DampingRatioNoBouncy),
        label = "CloseOffset"
    )

    AnimatedVisibility(
        visible = currentTrack != null,
        enter = slideInVertically(initialOffsetY = { it }),
        exit = slideOutVertically(targetOffsetY = { it }),
        modifier = modifier.fillMaxWidth()
    ) {
        AnimatedContent(
            targetState = isMinimized,
            transitionSpec = {
                (fadeIn(animationSpec = tween(220, delayMillis = 90)) + scaleIn(initialScale = 0.92f, animationSpec = tween(220, delayMillis = 90)))
                    .togetherWith(fadeOut(animationSpec = tween(90)))
            },
            label = "PlayerMinimization"
        ) { minimized ->
            if (minimized) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Box(
                        modifier = Modifier
                            .padding(16.dp)
                            .size(64.dp)
                            .hazeBackground(hazeState, zIndex = 2f)
                    ) {
                        Surface(
                            onClick = { AudioManager.isMinimized = false },
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeBlur(
                                    hazeState,
                                    playerContainerColor.copy(alpha = 0.65f),
                                    CircleShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                ),
                            shape = CircleShape,
                            color = Color.Transparent,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isPlaying) {
                                    AXWaveAnimation(
                                        modifier = Modifier.fillMaxSize(),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                val iconTheme = SettingsManager.getEffectiveIconTheme(com.troikoss.continuum_explorer.managers.IconCategory.MUSIC)
                                val logoRes = if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_music_music else R.drawable.ic_music_music
                                Icon(
                                    painter = IconHelper.rememberThemePainter(resId = logoRes, category = com.troikoss.continuum_explorer.managers.IconCategory.MUSIC),
                                    contentDescription = stringResource(R.string.audio_expand_player),
                                    modifier = Modifier.size(32.dp),
                                    tint = if (isPlaying) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth()
                        .height(animatedHeight)
                        .graphicsLayer {
                            translationX = animatedHorizontalOffset
                            // Fade out as it slides away
                            alpha = (1f - (animatedHorizontalOffset / size.width)).coerceIn(0f, 1f)
                        }
                        .hazeBackground(hazeState, zIndex = 2f)
                ) {
                    val availableWidth = maxWidth
                    val showShuffleRepeatInMain = availableWidth > 450.dp
                    val showPlaylistAdd = availableWidth > 420.dp
                    val showName = availableWidth > 380.dp
                    val horizontalPadding = if (availableWidth < 480.dp) 28.dp else 40.dp
                    val showDrawer = animatedHeight > 124.dp
                    val drawerShape = if (isPhone) {
                        RoundedCornerShape(24.dp)
                    } else {
                        RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp, bottomStart = 32.dp, bottomEnd = 32.dp)
                    }
                    val pillShape = drawerShape

                    // Drawer (Playlist) behind the pill
                    if (showDrawer) {
                        Surface(
                            modifier = Modifier
                                .fillMaxSize()
                                .hazeBlur(
                                    hazeState,
                                    playerContainerColor.copy(alpha = 0.65f),
                                    drawerShape,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                ),
                            shape = drawerShape,
                            color = Color.Transparent,
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(bottom = 120.dp) // Space for the pill
                                    .pointerInput(Unit) {
                                        detectDragGestures(
                                            onDragStart = {
                                                isDragging = true
                                                verticalDragOffset = 0f
                                            },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                verticalDragOffset += dragAmount.y
                                            },
                                            onDragEnd = {
                                                isDragging = false
                                                if (verticalDragOffset > 100f) {
                                                    AudioManager.isExpanded = false
                                                }
                                                verticalDragOffset = 0f
                                            },
                                            onDragCancel = {
                                                isDragging = false
                                                verticalDragOffset = 0f
                                            }
                                        )
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { AudioManager.isExpanded = false }
                                        .padding(top = 24.dp, start = 32.dp, end = 32.dp, bottom = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = stringResource(R.string.playlist),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )

                                    var showMusicManagerMenu by remember { mutableStateOf(false) }
                                    Box {
                                        IconButton(onClick = { showMusicManagerMenu = true }) {
                                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                                        }

                                        DropdownMenu(
                                            expanded = showMusicManagerMenu,
                                            onDismissRequest = { showMusicManagerMenu = false },
                                            modifier = Modifier.hazeBlur(
                                                hazeState,
                                                LocalExtendedColors.current.menuBackground.copy(alpha = 0.65f),
                                                RoundedCornerShape(16.dp)
                                            ),
                                            shape = RoundedCornerShape(16.dp),
                                            containerColor = Color.Transparent
                                        ) {
                                            val isFilterEnabled by SettingsManager.isMusicFilterEnabled
                                            DropdownMenuItem(
                                                text = {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(stringResource(R.string.menu_music_folders), color = MaterialTheme.colorScheme.onSurface)
                                                        if (isFilterEnabled) {
                                                            Spacer(Modifier.weight(1f))
                                                            Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    showMusicManagerMenu = false
                                                    if (!isFilterEnabled) {
                                                        SettingsManager.setMusicFilterEnabled(context, true)
                                                        appState.refresh()
                                                    }
                                                    appState.isConfiguringMusicFolders = true
                                                },
                                                leadingIcon = { Icon(Icons.Default.Folder, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                                            )

                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.menu_create_playlist), color = MaterialTheme.colorScheme.onSurface) },
                                                onClick = {
                                                    showMusicManagerMenu = false
                                                    appState.createNewPlaylist()
                                                },
                                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                                            )

                                            DropdownMenuItem(
                                                text = { Text(stringResource(R.string.menu_sync_list), color = MaterialTheme.colorScheme.onSurface) },
                                                onClick = {
                                                    showMusicManagerMenu = false
                                                    appState.scope.launch(Dispatchers.IO) {
                                                        MusicMetadataManager.sync(appState.context, SettingsManager.musicFolders.value)
                                                        GlobalEvents.triggerRefresh()
                                                    }
                                                },
                                                leadingIcon = { Icon(Icons.Default.Sync, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                                            )

                                            val trackToInspect = currentTrack
                                            if (trackToInspect != null) {
                                                DropdownMenuItem(
                                                    text = { Text(stringResource(R.string.menu_properties), color = MaterialTheme.colorScheme.onSurface) },
                                                    onClick = {
                                                        showMusicManagerMenu = false
                                                        appState.showProperties(listOf(trackToInspect))
                                                    },
                                                    leadingIcon = { Icon(Icons.Default.Info, null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }
                                                )
                                            }
                                        }
                                    }

                                    if (!showShuffleRepeatInMain) {
                                        IconButton(onClick = { AudioManager.toggleShuffle() }) {
                                            Icon(
                                                imageVector = Icons.Default.Shuffle,
                                                contentDescription = stringResource(R.string.shuffle),
                                                tint = if (isShuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { AudioManager.toggleRepeat() }) {
                                            Icon(
                                                imageVector = if (isRepeatEnabled) Icons.Default.RepeatOn else Icons.Default.Repeat,
                                                contentDescription = stringResource(R.string.repeat),
                                                tint = if (isRepeatEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    IconButton(onClick = { AudioManager.isExpanded = false }) {
                                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = stringResource(R.string.nav_collapse), tint = MaterialTheme.colorScheme.onSurface)
                                    }
                                }

                                val listState = rememberLazyListState()
                                LaunchedEffect(currentIndex) {
                                    if (currentIndex >= 0) {
                                        listState.animateScrollToItem(currentIndex)
                                    }
                                }

                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                ) {
                                    itemsIndexed(playlist) { index, file ->
                                        val isCurrent = index == currentIndex
                                        val isFavourite = MusicMetadataManager.isFavourite(file.providerId)

                                        ListItem(
                                            headlineContent = {
                                                Text(
                                                    text = file.name,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            leadingContent = {
                                                if (isCurrent && isPlaying) {
                                                    Icon(
                                                        Icons.AutoMirrored.Filled.VolumeUp,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary
                                                    )
                                                } else {
                                                    Icon(
                                                        Icons.Default.MusicNote,
                                                        contentDescription = null,
                                                        tint = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            },
                                            trailingContent = {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(onClick = { appState.addToPlaylist(file) }) {
                                                        Icon(
                                                            imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                                            contentDescription = stringResource(R.string.menu_add_to_playlist),
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                    IconButton(onClick = { MusicMetadataManager.toggleFavourite(context, file.providerId) }) {
                                                        val iconTheme = SettingsManager.getEffectiveIconTheme(com.troikoss.continuum_explorer.managers.IconCategory.MUSIC)
                                                        val favRes = if (isFavourite) {
                                                            if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_music_favourite else R.drawable.ic_music_favourite
                                                        } else {
                                                            R.drawable.ic_music_not_favourite
                                                        }
                                                        Icon(
                                                            painter = IconHelper.rememberThemePainter(resId = favRes, category = com.troikoss.continuum_explorer.managers.IconCategory.MUSIC),
                                                            contentDescription = stringResource(R.string.menu_favourite),
                                                            tint = if (isFavourite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(24.dp)
                                                        )
                                                    }
                                                    IconButton(onClick = { appState.showProperties(listOf(file)) }) {
                                                        Icon(
                                                            imageVector = Icons.Default.Info,
                                                            contentDescription = stringResource(R.string.menu_properties),
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(22.dp)
                                                        )
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(30.dp))
                                                .clickable {
                                                    AudioManager.play(context, file, playlist, initialIndex = index)
                                                },
                                            colors = ListItemDefaults.colors(
                                                containerColor = if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f) else Color.Transparent
                                            )
                                        )
                                    }
                                }
                                HorizontalDivider(modifier = Modifier.padding(horizontal = 32.dp))
                            }
                        }
                    }

                    // Pill (Controls) in front
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(120.dp)
                            .then(
                                if (!showDrawer) {
                                    Modifier.hazeBlur(
                                        hazeState,
                                        playerContainerColor.copy(alpha = 0.65f),
                                        pillShape,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                    )
                                } else {
                                    Modifier.clip(pillShape)
                                }
                            ),
                        shape = pillShape,
                        color = Color.Transparent,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    var lockedAxis = 0 // 0: None, 1: Vertical, 2: Horizontal
                                    detectDragGestures(
                                        onDragStart = {
                                            isDragging = true
                                            verticalDragOffset = 0f
                                            horizontalDragOffset = 0f
                                            lockedAxis = 0
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            if (lockedAxis == 0) {
                                                horizontalDragOffset += dragAmount.x
                                                verticalDragOffset += dragAmount.y
                                                if (kotlin.math.abs(horizontalDragOffset) > 15f || kotlin.math.abs(verticalDragOffset) > 15f) {
                                                    if (kotlin.math.abs(verticalDragOffset) > kotlin.math.abs(horizontalDragOffset)) {
                                                        lockedAxis = 1
                                                        horizontalDragOffset = 0f
                                                    } else {
                                                        lockedAxis = 2
                                                        verticalDragOffset = 0f
                                                    }
                                                }
                                            } else if (lockedAxis == 1) {
                                                verticalDragOffset += dragAmount.y
                                                horizontalDragOffset = 0f
                                            } else {
                                                horizontalDragOffset += dragAmount.x
                                                verticalDragOffset = 0f
                                            }
                                        },
                                        onDragEnd = {
                                            isDragging = false
                                            val vThreshold = 100f
                                            val hThreshold = 150f

                                            if (kotlin.math.abs(horizontalDragOffset) > kotlin.math.abs(verticalDragOffset) && horizontalDragOffset > hThreshold) {
                                                AudioManager.stop()
                                            } else {
                                                if (verticalDragOffset < -vThreshold) { // Swipe Up
                                                    AudioManager.isExpanded = true
                                                } else if (verticalDragOffset > vThreshold) { // Swipe Down
                                                    if (AudioManager.isExpanded) {
                                                        AudioManager.isExpanded = false
                                                    } else {
                                                        AudioManager.isMinimized = true
                                                    }
                                                }
                                            }
                                            verticalDragOffset = 0f
                                            horizontalDragOffset = 0f
                                        },
                                        onDragCancel = {
                                            isDragging = false
                                            verticalDragOffset = 0f
                                            horizontalDragOffset = 0f
                                        }
                                    )
                                }
                                .clickable {
                                    if (AudioManager.isExpanded) {
                                        AudioManager.isExpanded = false
                                    } else {
                                        AudioManager.isMinimized = true
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = horizontalPadding),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isPhone && currentTrack != null) {
                                    Box(
                                        modifier = Modifier
                                            .padding(end = 12.dp)
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        SubcomposeAsyncImage(
                                            model = currentTrack,
                                            contentDescription = null,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        ) {
                                            if (painter.state is AsyncImagePainter.State.Success) {
                                                SubcomposeAsyncImageContent()
                                            } else {
                                                val iconTheme = SettingsManager.getEffectiveIconTheme(com.troikoss.continuum_explorer.managers.IconCategory.MUSIC)
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(12.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (iconTheme == IconTheme.COLOURFULDUO) {
                                                        Icon(
                                                            painter = IconHelper.rememberThemePainter(resId = R.drawable.ic_music_logo_duo, category = com.troikoss.continuum_explorer.managers.IconCategory.MUSIC),
                                                            contentDescription = null,
                                                            modifier = Modifier.size(24.dp),
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    } else if (iconTheme == IconTheme.COLOURFUL) {
                                                        Icon(
                                                            painter = IconHelper.rememberThemePainter(resId = R.drawable.ic_music_logo, category = com.troikoss.continuum_explorer.managers.IconCategory.MUSIC),
                                                            contentDescription = null,
                                                            modifier = Modifier.size(24.dp),
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    } else {
                                                        Icon(
                                                            imageVector = Icons.Default.MusicNote,
                                                            contentDescription = null,
                                                            modifier = Modifier.size(24.dp),
                                                            tint = MaterialTheme.colorScheme.primary
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                BoxWithConstraints(
                                    modifier = Modifier.weight(1f),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (maxWidth >= 60.dp) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            if (showName) {
                                                val displayName = remember(currentTitle, currentArtist, currentTrack) {
                                                    if (!currentTitle.isNullOrBlank()) {
                                                        if (!currentArtist.isNullOrBlank()) "$currentArtist - $currentTitle" else currentTitle
                                                    } else {
                                                        currentTrack?.name ?: ""
                                                    }
                                                }
                                                Text(
                                                    text = displayName,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            Text(
                                                text = formatTime(position) + " / " + formatTime(duration),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                if (!isExpanded && showPlaylistAdd) {
                                    currentTrack?.let { track ->
                                        IconButton(onClick = { appState.addToPlaylist(track) }) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.PlaylistAdd,
                                                contentDescription = stringResource(R.string.menu_add_to_playlist),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { AudioManager.isExpanded = !AudioManager.isExpanded }) {
                                        Icon(
                                            if (isExpanded) Icons.AutoMirrored.Filled.QueueMusic else Icons.AutoMirrored.Filled.PlaylistPlay,
                                            contentDescription = stringResource(R.string.playlist),
                                            tint = if (isExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    if (showShuffleRepeatInMain) {
                                        IconButton(onClick = { AudioManager.toggleShuffle() }) {
                                            Icon(
                                                imageVector = Icons.Default.Shuffle,
                                                contentDescription = stringResource(R.string.shuffle),
                                                tint = if (isShuffleEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        IconButton(onClick = { AudioManager.toggleRepeat() }) {
                                            Icon(
                                                imageVector = if (isRepeatEnabled) Icons.Default.RepeatOn else Icons.Default.Repeat,
                                                contentDescription = stringResource(R.string.repeat),
                                                tint = if (isRepeatEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                    IconButton(onClick = { AudioManager.playPrevious() }) {
                                        Icon(
                                            Icons.Default.SkipPrevious,
                                            contentDescription = stringResource(R.string.previous),
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isPlaying) {
                                            PlayPulseAnimation(
                                                modifier = Modifier.size(48.dp),
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        FilledIconButton(
                                            onClick = { AudioManager.togglePlayPause() },
                                            modifier = Modifier.size(48.dp),
                                            shape = CircleShape,
                                            colors = IconButtonDefaults.filledIconButtonColors(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                            )
                                        ) {
                                            AnimatedContent(
                                                targetState = isPlaying,
                                                transitionSpec = {
                                                    fadeIn(animationSpec = tween(200)) + scaleIn(initialScale = 0.5f) togetherWith
                                                            fadeOut(animationSpec = tween(200)) + scaleOut(targetScale = 0.5f)
                                                },
                                                label = "PlayPauseAnimation"
                                            ) { playing ->
                                                Icon(
                                                    imageVector = if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                                                    contentDescription = if (playing) stringResource(R.string.pause) else stringResource(R.string.play),
                                                    tint = MaterialTheme.colorScheme.onPrimary
                                                )
                                            }
                                        }
                                    }
                                    IconButton(onClick = { AudioManager.playNext() }) {
                                        Icon(
                                            Icons.Default.SkipNext,
                                            contentDescription = stringResource(R.string.next),
                                            tint = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    IconButton(onClick = { AudioManager.stop() }) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = stringResource(R.string.close),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            val progress = if (duration > 0) position.toFloat() / duration.toFloat() else 0f

                            WavySlider(
                                value = progress,
                                onValueChange = { AudioManager.seekTo((it * duration).toLong()) },
                                enabled = true,
                                waveLength = 45.dp,
                                waveHeight = if (isPlaying) 11.dp else 0.dp,
                                waveVelocity = 18.dp to WaveDirection.TAIL,
                                waveThickness = 4.dp,
                                trackThickness = 6.dp,
                                incremental = true,
                                colors = SliderDefaults2.colors(
                                    thumbColor = MaterialTheme.colorScheme.primary,
                                    activeTrackColor = MaterialTheme.colorScheme.primary,
                                    inactiveTrackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = if (availableWidth < 480.dp) 24.dp else 40.dp) // Match horizontal padding for alignment
                                    .padding(bottom = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(millis: Long): String {
    val seconds = (millis / 1000) % 60
    val minutes = (millis / (1000 * 60)) % 60
    val hours = (millis / (1000 * 60 * 60))
    val locale = java.util.Locale.getDefault()
    return if (hours > 0) {
        String.format(locale, "%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(locale, "%02d:%02d", minutes, seconds)
    }
}

@Composable
fun AXWaveAnimation(
    modifier: Modifier = Modifier,
    color: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "AXWave")

    val phase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing)),
        label = "Phase1"
    )

    val phase2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2000, easing = LinearEasing)),
        label = "Phase2"
    )

    val waveHeight by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.6f,
        animationSpec = infiniteRepeatable(tween(2500, easing = LinearOutSlowInEasing), repeatMode = RepeatMode.Reverse),
        label = "WaveHeight"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        fun drawWave(phase: Float, alpha: Float, ampScale: Float, freq: Float, baseOffset: Float) {
            val path = Path()
            val baseLine = height * baseOffset
            val amplitude = height * 0.2f * ampScale

            path.moveTo(0f, baseLine)
            for (x in 0..width.toInt() step 5) {
                val relX = x.toFloat() / width
                val y = baseLine + kotlin.math.sin((relX * freq + phase) * 2f * Math.PI.toFloat()) * amplitude
                path.lineTo(x.toFloat(), y)
            }
            path.lineTo(width, height)
            path.lineTo(0f, height)
            path.close()
            drawPath(path, color.copy(alpha = alpha))
        }

        drawWave(phase1, 1f, 1f, 1.2f, 1f - waveHeight)
        drawWave(phase2, 0.5f, 0.7f, 1.8f, 1f - (waveHeight * 0.9f))
    }
}

@Composable
fun PlayPulseAnimation(
    modifier: Modifier = Modifier,
    color: Color
) {
    val infiniteTransition = rememberInfiniteTransition(label = "PlayPulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Scale"
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.6f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "Alpha"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .background(color, CircleShape)
    )
}
