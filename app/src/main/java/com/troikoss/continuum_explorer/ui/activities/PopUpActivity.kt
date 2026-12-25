package com.troikoss.continuum_explorer.ui.activities

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.text.format.Formatter
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.view.WindowCompat
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import java.io.File
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatPaint
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Storage
import com.troikoss.continuum_explorer.managers.UniversalMediaDataSource
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.troikoss.continuum_explorer.R
import com.troikoss.continuum_explorer.model.NetworkConnection
import com.troikoss.continuum_explorer.model.NetworkProtocol
import com.troikoss.continuum_explorer.model.UniversalFile
import com.troikoss.continuum_explorer.providers.LocalProvider
import com.troikoss.continuum_explorer.providers.SafProvider
import com.troikoss.continuum_explorer.ui.theme.FileExplorerTheme
import com.troikoss.continuum_explorer.ui.theme.LocalExtendedColors
import com.troikoss.continuum_explorer.managers.ArchiveSettings
import com.troikoss.continuum_explorer.managers.CollisionResult
import com.troikoss.continuum_explorer.managers.DeleteResult
import com.troikoss.continuum_explorer.managers.ExtractSettings
import com.troikoss.continuum_explorer.managers.FileOperationsManager
import com.troikoss.continuum_explorer.managers.MoveCopyResult
import com.troikoss.continuum_explorer.managers.PlaylistDuplicateResult
import com.troikoss.continuum_explorer.managers.PopupType
import com.troikoss.continuum_explorer.utils.IconHelper
import com.troikoss.continuum_explorer.managers.SettingsManager
import com.troikoss.continuum_explorer.managers.IconTheme
import com.troikoss.continuum_explorer.managers.WaitResult
import com.troikoss.continuum_explorer.utils.calculateSizeRecursively
import com.troikoss.continuum_explorer.utils.getDeletedAt
import com.troikoss.continuum_explorer.utils.getDeletedFrom
import com.troikoss.continuum_explorer.utils.getFileType
import com.troikoss.continuum_explorer.utils.getImageResolution
import com.troikoss.continuum_explorer.utils.getMediaDuration
import com.troikoss.continuum_explorer.utils.getVideoResolution
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.lingala.zip4j.model.enums.CompressionLevel
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

class PopUpActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
            window.insetsController?.setSystemBarsAppearance(
                android.view.WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND,
                android.view.WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND
            )
            window.insetsController?.hide(android.view.WindowInsets.Type.captionBar())
        }

        window.setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT, android.view.ViewGroup.LayoutParams.MATCH_PARENT)

        FileOperationsManager.setClosePopupListener {
            finish()
        }

        window.setRestrictedCaptionAreaListener { rect ->
            val density = resources.displayMetrics.density
            val screenWidth = resources.displayMetrics.widthPixels
            if (rect.width() > 0) {
                val rightPadding = if (rect.left > screenWidth / 2) rect.width() else 0
                val leftPadding = if (rect.right < screenWidth / 2) rect.width() else 0
                com.troikoss.continuum_explorer.managers.WindowManager.updateRestrictedArea(
                    (leftPadding / density).dp,
                    (rightPadding / density).dp
                )
            } else {
                com.troikoss.continuum_explorer.managers.WindowManager.updateRestrictedArea(0.dp, 0.dp)
            }
        }

        setContent {
            FileExplorerTheme {
                val extendedColors = LocalExtendedColors.current
                var isVisible by remember { mutableStateOf(false) }
                
                LaunchedEffect(Unit) {
                    isVisible = true
                }

                BackHandler {
                    FileOperationsManager.cancel()
                    finish()
                }

                val context = LocalContext.current
                val isWindowed = try { (context as? Activity)?.isInMultiWindowMode == true } catch (_: Exception) { false }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedVisibility(
                        visible = isVisible,
                        enter = scaleIn(initialScale = 0.9f, animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)) + fadeIn(animationSpec = tween(300)),
                        exit = scaleOut(targetScale = 0.9f) + fadeOut()
                    ) {
                        val popupTypeState by FileOperationsManager.popupType
                        val maxPopUpWidth = if (popupTypeState == PopupType.PROPERTIES) 580.dp else 480.dp

                        Surface(
                            modifier = if (isWindowed) {
                                Modifier.fillMaxSize()
                            } else {
                                Modifier
                                    .widthIn(min = 280.dp, max = maxPopUpWidth)
                                    .fillMaxWidth(0.9f)
                                    .padding(horizontal = 16.dp, vertical = 24.dp)
                                    .shadow(12.dp, MaterialTheme.shapes.medium)
                            },
                            shape = if (isWindowed) androidx.compose.ui.graphics.RectangleShape else MaterialTheme.shapes.medium,
                            color = extendedColors.popUpWindow,
                            contentColor = extendedColors.textColor,
                            border = if (isWindowed) null else BorderStroke(1.dp, extendedColors.popUpBorder),
                            tonalElevation = if (isWindowed) 0.dp else 4.dp
                        ) {
                            CompositionLocalProvider(LocalContentColor provides extendedColors.textColor) {
                                val popupType by FileOperationsManager.popupType

                                AnimatedContent(
                                    targetState = popupType,
                                    transitionSpec = {
                                        (fadeIn(animationSpec = tween(220, delayMillis = 90)) +
                                                scaleIn(initialScale = 0.92f, animationSpec = tween(220, delayMillis = 90)))
                                            .togetherWith(fadeOut(animationSpec = tween(90)))
                                    },
                                    label = "PopupContentTransition"
                                ) { targetPopupType ->
                                    when (targetPopupType) {
                                        PopupType.INPUT_TEXT -> InputContent { finish() }
                                        PopupType.COLLISION -> CollisionContent()
                                        PopupType.MOVE_COPY_CHOICE -> MoveCopyContent { finish() }
                                        PopupType.DELETE_CONFIRM -> DeleteConfirmContent { finish() }
                                        PopupType.DELETE_PERMANENT_CONFIRM -> DeletePermanentConfirmContent { finish() }
                                        PopupType.PASSWORD_INPUT -> PasswordInputContent { finish() }
                                        PopupType.EXTRACT_OPTIONS -> ExtractOptionsContent { finish() }
                                        PopupType.ARCHIVE_OPTIONS -> ArchiveOptionsContent { finish() }
                                        PopupType.SHORTCUTS -> ShortcutsContent { finish() }
                                        PopupType.PROPERTIES -> PropertiesContent { finish() }
                                        PopupType.NETWORK_CONNECTION -> NetworkConnectionContent { finish() }
                                        PopupType.TERMINAL_DEBUG -> TerminalDebugContent { finish() }
                                        PopupType.UNRESPONSIVE_SERVER -> UnresponsiveServerContent { finish() }
                                        PopupType.ADD_TO_PLAYLIST -> AddToPlaylistContent { finish() }
                                        PopupType.PLAYLIST_DUPLICATE_CONFIRM -> PlaylistDuplicateConfirmContent { finish() }
                                        else -> ProgressContent { finish() }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        FileOperationsManager.setClosePopupListener(null)
    }
    
    override fun onResume() {
        super.onResume()
    }
}

@Composable
fun AdaptiveButtonBar(
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    content: @Composable () -> Unit
) {
    Layout(
        content = content,
        modifier = modifier
    ) { measurables, constraints ->
        if (measurables.isEmpty()) {
            return@Layout layout(0, 0) {}
        }

        val spacingPx = spacing.roundToPx()
        val intrinsicConstraints = Constraints()
        val placeables = measurables.map { it.measure(intrinsicConstraints) }

        val totalSpacingAll = (placeables.size - 1) * spacingPx
        val totalWidthAll = placeables.sumOf { it.width } + totalSpacingAll

        val actionPlaceables = if (placeables.size > 1) placeables.subList(1, placeables.size) else emptyList()
        val totalSpacingAction = if (actionPlaceables.size > 1) (actionPlaceables.size - 1) * spacingPx else 0
        val totalWidthAction = actionPlaceables.sumOf { it.width } + totalSpacingAction

        val fitsAllInOneRow = constraints.hasBoundedWidth && totalWidthAll <= constraints.maxWidth
        val fitsActionInOneRow = constraints.hasBoundedWidth && actionPlaceables.isNotEmpty() && totalWidthAction <= constraints.maxWidth

        if (fitsAllInOneRow) {
            // State 1: All buttons fit in 1 horizontal row
            val width = constraints.maxWidth
            val height = placeables.maxOfOrNull { it.height } ?: 0
            layout(width, height) {
                var currentX = width
                placeables.reversed().forEach { placeable ->
                    currentX -= placeable.width
                    placeable.placeRelative(x = currentX, y = (height - placeable.height) / 2)
                    currentX -= spacingPx
                }
            }
        } else if (fitsActionInOneRow && placeables.size > 2) {
            // State 2: In-between state — Cancel (placeables[0]) on line 1, main action buttons side-by-side on line 2
            val cancelPlaceable = placeables[0]
            val line1Height = cancelPlaceable.height
            val line2Height = actionPlaceables.maxOfOrNull { it.height } ?: 0
            val totalHeight = line1Height + spacingPx + line2Height
            val width = constraints.maxWidth

            layout(width, totalHeight) {
                // Line 1: Cancel button right-aligned
                cancelPlaceable.placeRelative(
                    x = width - cancelPlaceable.width,
                    y = (line1Height - cancelPlaceable.height) / 2
                )
                // Line 2: Action buttons side-by-side, right-aligned
                var currentX = width
                val line2Y = line1Height + spacingPx
                actionPlaceables.reversed().forEach { placeable ->
                    currentX -= placeable.width
                    placeable.placeRelative(x = currentX, y = line2Y + (line2Height - placeable.height) / 2)
                    currentX -= spacingPx
                }
            }
        } else {
            // State 3: Small screen — All buttons stacked vertically
            val totalHeight = placeables.sumOf { it.height } + (placeables.size - 1) * spacingPx
            val width = constraints.maxWidth

            layout(width, totalHeight) {
                var currentY = 0
                placeables.forEach { placeable ->
                    val x = width - placeable.width
                    placeable.placeRelative(x = x.coerceAtLeast(0), y = currentY)
                    currentY += placeable.height + spacingPx
                }
            }
        }
    }
}

@Composable
fun AddToPlaylistContent(onDismiss: () -> Unit) {
    val playlists = FileOperationsManager.playlistOptions
    val song = FileOperationsManager.songToAddToPlaylist.value
    val songs = FileOperationsManager.songsToAddToPlaylist

    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
        Text(
            text = stringResource(R.string.menu_add_to_playlist),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        
        val displayText = when {
            songs.size > 1 -> "${songs.size} ${stringResource(R.string.menu_music)}"
            song != null -> song.name
            else -> ""
        }

        Text(
            text = displayText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        LazyColumn(modifier = Modifier.heightIn(max = 400.dp).fillMaxWidth()) {
            items(playlists) { playlist ->
                Surface(
                    onClick = {
                        FileOperationsManager.confirmPlaylistSelection(playlist)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val iconTheme = SettingsManager.getEffectiveIconTheme(com.troikoss.continuum_explorer.managers.IconCategory.MUSIC)
                        val resId = if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_music_playlist_duo else R.drawable.ic_music_playlist
                        Icon(
                            painter = IconHelper.rememberThemePainter(resId = resId, category = com.troikoss.continuum_explorer.managers.IconCategory.MUSIC),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = playlist.name,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = {
                FileOperationsManager.confirmPlaylistSelection(null)
                FileOperationsManager.closePopup()
            }) {
                Text(stringResource(id = android.R.string.cancel))
            }
        }
    }
}

@Composable
fun PlaylistDuplicateConfirmContent(onClose: () -> Unit) {
    val songName = FileOperationsManager.playlistDuplicateSongName.value
    val playlistName = FileOperationsManager.playlistDuplicatePlaylistName.value
    val duplicateCount = FileOperationsManager.playlistDuplicateCount.intValue
    val totalCount = FileOperationsManager.playlistDuplicateTotalCount.intValue
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.padding(16.dp)) {
        val titleText = if (duplicateCount > 1) {
            stringResource(R.string.playlist_duplicate_title_multiple)
        } else {
            stringResource(R.string.playlist_duplicate_title_single)
        }
        
        Text(
            text = titleText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        
        val messageText = if (totalCount == 1 || duplicateCount == 1) {
            stringResource(R.string.playlist_duplicate_message_single, songName, playlistName)
        } else {
            stringResource(R.string.playlist_duplicate_message_multiple, duplicateCount, playlistName)
        }

        Text(
            text = messageText,
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(24.dp))

        AdaptiveButtonBar(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = {
                FileOperationsManager.onPlaylistDuplicateChoice(PlaylistDuplicateResult.CANCEL)
                onClose()
            }) {
                Text(stringResource(R.string.cancel), maxLines = 1, softWrap = false)
            }

            if (duplicateCount < totalCount) {
                Button(
                    onClick = {
                        FileOperationsManager.onPlaylistDuplicateChoice(PlaylistDuplicateResult.SKIP_DUPLICATES)
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    )
                ) {
                    Text(stringResource(R.string.playlist_duplicate_skip), maxLines = 1, softWrap = false)
                }
            }

            Button(
                onClick = {
                    FileOperationsManager.onPlaylistDuplicateChoice(PlaylistDuplicateResult.ADD_ALL)
                    onClose()
                },
                modifier = Modifier.focusRequester(focusRequester),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                val buttonText = if (totalCount > 1) {
                    stringResource(R.string.playlist_duplicate_add_all)
                } else {
                    stringResource(R.string.playlist_duplicate_add)
                }
                Text(buttonText, maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
fun UnresponsiveServerContent(onClose: () -> Unit) {
    val serverName = FileOperationsManager.dialogTitle.value
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = stringResource(R.string.dialog_unresponsive_server_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.dialog_unresponsive_server_message, serverName),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(24.dp))
        AdaptiveButtonBar(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = {
                FileOperationsManager.onWaitChoice(WaitResult.CANCEL)
                onClose()
            }) {
                Text(stringResource(R.string.cancel), maxLines = 1, softWrap = false)
            }
            Button(
                onClick = {
                    FileOperationsManager.onWaitChoice(com.troikoss.continuum_explorer.managers.WaitResult.WAIT)
                },
                modifier = Modifier.focusRequester(focusRequester),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.dialog_wait), maxLines = 1, softWrap = false)
            }
        }
    }
}

data class MusicFileMetadata(
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val published: String? = null,
    val track: String? = null,
    val genre: String? = null,
    val composer: String? = null,
    val duration: String? = null,
    val bitrate: String? = null,
    val albumArtBitmap: ImageBitmap? = null,
    val albumArtPath: String? = null
)

private fun isAudioFileName(fileName: String): Boolean {
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return ext in setOf("mp3", "m4a", "ogg", "wav", "flac", "aac", "opus", "wma", "aiff", "ape", "alac")
}

private fun formatDurationMs(ms: Long): String {
    val totalSeconds = ms / 1000
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3600
    return if (hours > 0) {
        String.format(Locale.getDefault(), "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.getDefault(), "%02d:%02d", minutes, seconds)
    }
}

private suspend fun loadMusicFileMetadata(context: Context, file: UniversalFile): MusicFileMetadata? = withContext(Dispatchers.IO) {
    val retriever = MediaMetadataRetriever()
    try {
        val fileRef = file.fileRef
        val docRef = file.documentFileRef
        if (fileRef != null && fileRef.exists()) {
            retriever.setDataSource(fileRef.absolutePath)
        } else if (docRef != null) {
            retriever.setDataSource(context, docRef.uri)
        } else if (file.providerId.startsWith("content://")) {
            retriever.setDataSource(context, Uri.parse(file.providerId))
        } else if (file.providerId.startsWith("/") && File(file.providerId).exists()) {
            retriever.setDataSource(file.providerId)
        } else if (file.providerId.startsWith("file://")) {
            val path = Uri.parse(file.providerId).path ?: file.providerId
            if (File(path).exists()) retriever.setDataSource(path)
            else retriever.setDataSource(UniversalMediaDataSource(file.provider, file.providerId, file.length))
        } else {
            retriever.setDataSource(UniversalMediaDataSource(file.provider, file.providerId, file.length))
        }

        val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
        val artist = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUMARTIST))?.takeIf { it.isNotBlank() }
        val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.takeIf { it.isNotBlank() }
        val published = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
            ?: retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE))?.takeIf { it.isNotBlank() }
        val track = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_CD_TRACK_NUMBER)?.takeIf { it.isNotBlank() }
        val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.takeIf { it.isNotBlank() }
        val composer = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_COMPOSER)?.takeIf { it.isNotBlank() }
        val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        val durationStr = if (durationMs != null && durationMs > 0) formatDurationMs(durationMs) else null
        val bitrateRaw = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull()
        val bitrateStr = if (bitrateRaw != null && bitrateRaw > 0) "${bitrateRaw / 1000} kbps" else null

        var albumArtBitmap: ImageBitmap? = null
        val embeddedPicture = retriever.embeddedPicture
        if (embeddedPicture != null && embeddedPicture.isNotEmpty()) {
            val bmp = BitmapFactory.decodeByteArray(embeddedPicture, 0, embeddedPicture.size)
            if (bmp != null) {
                albumArtBitmap = bmp.asImageBitmap()
            }
        }

        val cachedSong = com.troikoss.continuum_explorer.managers.MusicMetadataManager.getSongMetadata(file.providerId)
        val cachedCoverPath = if (albumArtBitmap == null) {
            com.troikoss.continuum_explorer.managers.MusicMetadataManager.getCoverPathForSong(context, file)
                ?: album?.let { com.troikoss.continuum_explorer.managers.MusicMetadataManager.getCoverPath(it, context) }
        } else null

        MusicFileMetadata(
            title = title ?: cachedSong?.title,
            artist = artist ?: cachedSong?.artist,
            album = album ?: cachedSong?.album,
            published = published,
            duration = durationStr ?: (cachedSong?.duration?.takeIf { it > 0 }?.let { formatDurationMs(it) }),
            track = track ?: cachedSong?.trackNumber?.toString(),
            genre = genre,
            composer = composer,
            bitrate = bitrateStr,
            albumArtBitmap = albumArtBitmap,
            albumArtPath = cachedCoverPath
        )
    } catch (e: Exception) {
        e.printStackTrace()
        val cachedSong = com.troikoss.continuum_explorer.managers.MusicMetadataManager.getSongMetadata(file.providerId)
        if (cachedSong != null) {
            val coverPath = com.troikoss.continuum_explorer.managers.MusicMetadataManager.getCoverPathForSong(context, file)
                ?: cachedSong.album?.let { com.troikoss.continuum_explorer.managers.MusicMetadataManager.getCoverPath(it, context) }
            MusicFileMetadata(
                title = cachedSong.title,
                artist = cachedSong.artist,
                album = cachedSong.album,
                duration = if (cachedSong.duration > 0) formatDurationMs(cachedSong.duration) else null,
                track = cachedSong.trackNumber?.toString(),
                albumArtPath = coverPath
            )
        } else {
            null
        }
    } finally {
        try { retriever.release() } catch (_: Exception) {}
    }
}

@Composable
private fun BigAlbumArtView(
    metadata: MusicFileMetadata?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.shadow(8.dp, RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        val bitmap = metadata?.albumArtBitmap
        val path = metadata?.albumArtPath
        when {
            bitmap != null -> {
                Image(
                    bitmap = bitmap,
                    contentDescription = stringResource(R.string.album_art),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            !path.isNullOrEmpty() && File(path).exists() -> {
                coil.compose.AsyncImage(
                    model = File(path),
                    contentDescription = stringResource(R.string.album_art),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = stringResource(R.string.album_art),
                        modifier = Modifier.size(56.dp),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SingleFilePropertiesView(
    file: UniversalFile,
    fileType: String,
    fsType: String,
    calculatedSize: Long?,
    calculatedSizeOnDisk: Long?,
    isCalculatingSize: Boolean,
    formattedDate: String,
    deletedAt: Long?,
    deletedFrom: String?,
    extraRes: String?,
    extraDur: String?,
    isLoadingExtra: Boolean,
    musicMeta: MusicFileMetadata?,
    isLoadingMusicMeta: Boolean,
    context: Context,
    formatter: SimpleDateFormat,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        val isAudio = fileType == stringResource(R.string.audio) || file.mimeType?.startsWith("audio/") == true || isAudioFileName(file.name)

        if (isAudio) {
            if (isLoadingMusicMeta) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.prop_loading_metadata), style = MaterialTheme.typography.bodySmall)
                }
            } else {
                val title = musicMeta?.title ?: file.name.substringBeforeLast('.')
                PropertyRow(stringResource(R.string.prop_title), title)
                if (musicMeta?.artist != null) PropertyRow(stringResource(R.string.prop_artist), musicMeta.artist)
                if (musicMeta?.album != null) PropertyRow(stringResource(R.string.prop_album), musicMeta.album)
                if (musicMeta?.published != null) PropertyRow(stringResource(R.string.prop_published), musicMeta.published)
                if (musicMeta?.track != null) PropertyRow(stringResource(R.string.prop_track), musicMeta.track)
                if (musicMeta?.genre != null) PropertyRow(stringResource(R.string.prop_genre), musicMeta.genre)
                if (musicMeta?.composer != null) PropertyRow(stringResource(R.string.prop_composer), musicMeta.composer)
                if (musicMeta?.duration != null) PropertyRow(stringResource(R.string.prop_duration), musicMeta.duration)
                if (musicMeta?.bitrate != null) PropertyRow(stringResource(R.string.prop_bitrate), musicMeta.bitrate)
            }
            return@Column
        }

        PropertyRow(stringResource(R.string.prop_name), file.name)
        PropertyRow(stringResource(R.string.prop_type), fileType)
        PropertyRow(stringResource(R.string.prop_filesystem), fsType)

        if (file.isDirectory) {
            remember(file) { file.fileRef?.listFiles()?.size }?.let { childCount ->
                PropertyRow(
                    stringResource(R.string.prop_items),
                    if (childCount == 1) stringResource(R.string.details_item_count_singular)
                    else stringResource(R.string.details_item_count_plural, childCount)
                )
            }
        }

        if (isCalculatingSize) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                Text(
                    text = stringResource(R.string.prop_size),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.width(105.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.calculating), style = MaterialTheme.typography.bodyMedium)
            }
        } else {
            PropertyRow(stringResource(R.string.prop_size), formatSizeWithBytes(context, calculatedSize ?: 0L))
            PropertyRow(stringResource(R.string.prop_size_on_disk), formatSizeWithBytes(context, calculatedSizeOnDisk ?: 0L))
        }

        PropertyRow(stringResource(R.string.prop_location), file.absolutePath)
        PropertyRow(stringResource(R.string.prop_modified), formattedDate)
        if (deletedAt != null) {
            PropertyRow(stringResource(R.string.prop_deleted), formatter.format(deletedAt))
        }
        if (deletedFrom != null) {
            PropertyRow(stringResource(R.string.prop_deleted_from), deletedFrom!!)
        }

        if (isLoadingExtra || extraRes != null || extraDur != null) {
            if (isLoadingExtra) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.prop_loading_metadata), style = MaterialTheme.typography.bodySmall)
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                if (extraRes != null) PropertyRow(stringResource(R.string.prop_resolution), extraRes)
                if (extraDur != null) PropertyRow(stringResource(R.string.prop_duration), extraDur)
            }
        }
    }
}

@Composable
fun PropertiesContent(onClose: () -> Unit) {
    val targets = FileOperationsManager.propertiesTargets.value
    if (targets.isEmpty()) {
        onClose()
        return
    }

    val context = LocalContext.current
    val resources = LocalResources.current
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
            .fillMaxWidth()
    ) {
        Text(
            text = stringResource(R.string.properties),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        var fileForFormat by remember { mutableStateOf<UniversalFile?>(null) }
        var currentFsForFormat by remember { mutableStateOf("") }
        var isExternalStorage by remember { mutableStateOf(false) }
        var showFormatDialog by remember { mutableStateOf(false) }

        if (targets.size == 1) {
            val file = targets.first()
            val fileType = remember(file) { getFileType(file, context) }
            val fsType = remember(file) { com.troikoss.continuum_explorer.utils.FileSystemUtils.getFilesystemType(file, context) }
            val isExt = remember(file) { com.troikoss.continuum_explorer.utils.FileSystemUtils.isExternalStorage(file, context) }
            val isAudio = fileType == stringResource(R.string.audio) || file.mimeType?.startsWith("audio/") == true || isAudioFileName(file.name)

            LaunchedEffect(file) {
                isExternalStorage = isExt
                fileForFormat = file
                currentFsForFormat = fsType
            }

            val formatter = remember { SimpleDateFormat("MMM dd, yyyy HH:mm:ss", Locale.getDefault()) }
            val formattedDate = remember(file.lastModified) { formatter.format(file.lastModified) }

            var calculatedSize by remember { mutableStateOf<Long?>(null) }
            var calculatedSizeOnDisk by remember { mutableStateOf<Long?>(null) }
            var isCalculatingSize by remember { mutableStateOf(file.isDirectory) }
            
            var extraRes by remember { mutableStateOf<String?>(null) }
            var extraDur by remember { mutableStateOf<String?>(null) }
            var isLoadingExtra by remember { mutableStateOf(false) }

            var musicMeta by remember { mutableStateOf<MusicFileMetadata?>(null) }
            var isLoadingMusicMeta by remember { mutableStateOf(false) }

            var deletedAt by remember { mutableStateOf<Long?>(null) }
            var deletedFrom by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(file) {
                val parent = file.fileRef?.parentFile
                if (parent?.parentFile?.name == ".Trash") {
                    val uuid = parent.name
                    withContext(Dispatchers.IO) {
                        val at = getDeletedAt(uuid)
                        val from = getDeletedFrom(uuid)
                        withContext(Dispatchers.Main) {
                            deletedAt = at
                            deletedFrom = from
                        }
                    }
                }
                if (file.isDirectory) {
                    withContext(Dispatchers.IO) {
                        val size = calculateSizeRecursively(context, file)
                        val sizeOnDisk = calculateSizeOnDiskRecursively(file)
                        withContext(Dispatchers.Main) {
                            calculatedSize = size
                            calculatedSizeOnDisk = sizeOnDisk
                            isCalculatingSize = false
                        }
                    }
                } else {
                    calculatedSize = file.length
                    calculatedSizeOnDisk = ((file.length + 4095L) / 4096L) * 4096L
                }

                if (isAudio) {
                    isLoadingMusicMeta = true
                    withContext(Dispatchers.IO) {
                        val meta = loadMusicFileMetadata(context, file)
                        withContext(Dispatchers.Main) {
                            musicMeta = meta
                            isLoadingMusicMeta = false
                        }
                    }
                } else {
                    when (fileType) {
                        resources.getString(R.string.image) -> {
                            isLoadingExtra = true
                            withContext(Dispatchers.IO) {
                                val res = getImageResolution(context, file)
                                withContext(Dispatchers.Main) {
                                    extraRes = res
                                    isLoadingExtra = false
                                }
                            }
                        }
                        resources.getString(R.string.video) -> {
                            isLoadingExtra = true
                            withContext(Dispatchers.IO) {
                                val res = getVideoResolution(context, file)
                                val duration = getMediaDuration(context, file)
                                withContext(Dispatchers.Main) {
                                    extraRes = res
                                    extraDur = duration
                                    isLoadingExtra = false
                                }
                            }
                        }
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isSlimmerScreen = maxWidth < 460.dp

                if (isAudio) {
                    if (isSlimmerScreen) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                BigAlbumArtView(
                                    metadata = musicMeta,
                                    modifier = Modifier
                                        .size(170.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            }

                            SingleFilePropertiesView(
                                file = file,
                                fileType = fileType,
                                fsType = fsType,
                                calculatedSize = calculatedSize,
                                calculatedSizeOnDisk = calculatedSizeOnDisk,
                                isCalculatingSize = isCalculatingSize,
                                formattedDate = formattedDate,
                                deletedAt = deletedAt,
                                deletedFrom = deletedFrom,
                                extraRes = extraRes,
                                extraDur = extraDur,
                                isLoadingExtra = isLoadingExtra,
                                musicMeta = musicMeta,
                                isLoadingMusicMeta = isLoadingMusicMeta,
                                context = context,
                                formatter = formatter
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                SingleFilePropertiesView(
                                    file = file,
                                    fileType = fileType,
                                    fsType = fsType,
                                    calculatedSize = calculatedSize,
                                    calculatedSizeOnDisk = calculatedSizeOnDisk,
                                    isCalculatingSize = isCalculatingSize,
                                    formattedDate = formattedDate,
                                    deletedAt = deletedAt,
                                    deletedFrom = deletedFrom,
                                    extraRes = extraRes,
                                    extraDur = extraDur,
                                    isLoadingExtra = isLoadingExtra,
                                    musicMeta = musicMeta,
                                    isLoadingMusicMeta = isLoadingMusicMeta,
                                    context = context,
                                    formatter = formatter
                                )
                            }

                            BigAlbumArtView(
                                metadata = musicMeta,
                                modifier = Modifier
                                    .size(160.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                    }
                } else {
                    SingleFilePropertiesView(
                        file = file,
                        fileType = fileType,
                        fsType = fsType,
                        calculatedSize = calculatedSize,
                        calculatedSizeOnDisk = calculatedSizeOnDisk,
                        isCalculatingSize = isCalculatingSize,
                        formattedDate = formattedDate,
                        deletedAt = deletedAt,
                        deletedFrom = deletedFrom,
                        extraRes = extraRes,
                        extraDur = extraDur,
                        isLoadingExtra = isLoadingExtra,
                        musicMeta = musicMeta,
                        isLoadingMusicMeta = isLoadingMusicMeta,
                        context = context,
                        formatter = formatter
                    )
                }
            }
        } else {
            // Multiple files
            var totalSize by remember { mutableStateOf<Long?>(null) }
            var totalSizeOnDisk by remember { mutableStateOf<Long?>(null) }
            var isCalculatingSize by remember { mutableStateOf(true) }

            LaunchedEffect(targets) {
                withContext(Dispatchers.IO) {
                    var size = 0L
                    var sizeOnDisk = 0L
                    for (target in targets) {
                        size += calculateSizeRecursively(context, target)
                        sizeOnDisk += calculateSizeOnDiskRecursively(target)
                    }
                    withContext(Dispatchers.Main) {
                        totalSize = size
                        totalSizeOnDisk = sizeOnDisk
                        isCalculatingSize = false
                    }
                }
            }

            val dirsCount = targets.count { it.isDirectory }
            val filesCount = targets.size - dirsCount

            PropertyRow(stringResource(R.string.prop_items), stringResource(R.string.prop_selected_count, targets.size))
            PropertyRow(stringResource(R.string.prop_contains), "${stringResource(R.string.prop_folders_count, dirsCount)}, ${stringResource(R.string.prop_files_count, filesCount)}")

            if (isCalculatingSize) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = stringResource(R.string.prop_total_size),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.width(105.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.calculating), style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                PropertyRow(stringResource(R.string.prop_total_size), formatSizeWithBytes(context, totalSize ?: 0L))
                PropertyRow(stringResource(R.string.prop_size_on_disk), formatSizeWithBytes(context, totalSizeOnDisk ?: 0L))
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isExternalStorage && fileForFormat != null) {
                OutlinedButton(
                    onClick = { showFormatDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatPaint,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.format_storage), style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            Button(
                onClick = onClose,
                modifier = Modifier.focusRequester(focusRequester),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.close))
            }
        }

        if (showFormatDialog && fileForFormat != null) {
            FormatStorageDialog(
                file = fileForFormat!!,
                currentFs = currentFsForFormat,
                onDismiss = { showFormatDialog = false },
                onFormatted = {
                    showFormatDialog = false
                    onClose()
                }
            )
        }
    }
}

@Composable
fun PropertyRow(label: String, value: String) {
    SelectionContainer {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(105.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun ShortcutsContent(onClose: () -> Unit) {
    Column(
        modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .fillMaxWidth()
        ) {
            Text(
                text = stringResource(R.string.shortcuts_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(16.dp))

            ShortcutCategory(stringResource(R.string.shortcuts_nav_selection))
            ShortcutItem(
                stringResource(R.string.shortcuts_arrow_keys),
                stringResource(R.string.shortcuts_arrow_keys_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_home_end),
                stringResource(R.string.shortcuts_home_end_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_page_up_down),
                stringResource(R.string.shortcuts_page_up_down_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_ctrl_a),
                stringResource(R.string.shortcuts_ctrl_a_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_backspace),
                stringResource(R.string.shortcuts_backspace_desc)
            )

            Spacer(modifier = Modifier.height(16.dp))
            ShortcutCategory(stringResource(R.string.shortcuts_file_ops))
            ShortcutItem(
                stringResource(R.string.shortcuts_enter),
                stringResource(R.string.shortcuts_enter_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_ctrl_enter),
                stringResource(R.string.shortcuts_ctrl_enter_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_shift_enter),
                stringResource(R.string.shortcuts_shift_enter_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_ctrl_cvx),
                stringResource(R.string.shortcuts_ctrl_cvx_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_delete),
                stringResource(R.string.shortcuts_delete_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_f2),
                stringResource(R.string.shortcuts_f2_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_f5),
                stringResource(R.string.shortcuts_f5_desc)
            )

            Spacer(modifier = Modifier.height(16.dp))
            ShortcutCategory(stringResource(R.string.shortcuts_app_actions))
            ShortcutItem(
                stringResource(R.string.shortcuts_ctrl_n),
                stringResource(R.string.shortcuts_ctrl_n_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_ctrl_w),
                stringResource(R.string.shortcuts_ctrl_w_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_ctrl_zy),
                stringResource(R.string.shortcuts_ctrl_zy_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_ctrl_wheel),
                stringResource(R.string.shortcuts_ctrl_wheel_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_ctrl_slash),
                stringResource(R.string.shortcuts_ctrl_slash_desc)
            )

            Spacer(modifier = Modifier.height(16.dp))
            ShortcutCategory(stringResource(R.string.shortcuts_mouse))
            ShortcutItem(
                stringResource(R.string.shortcuts_right_click),
                stringResource(R.string.shortcuts_right_click_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_middle_click),
                stringResource(R.string.shortcuts_middle_click_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_shift_middle_click),
                stringResource(R.string.shortcuts_shift_middle_click_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_drag),
                stringResource(R.string.shortcuts_drag_desc)
            )
            ShortcutItem(
                stringResource(R.string.shortcuts_shift_drag),
                stringResource(R.string.shortcuts_shift_drag_desc)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        HorizontalDivider()
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.close))
            }
        }
    }
}



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchiveOptionsContent(onClose: () -> Unit) {
    val initialName = FileOperationsManager.initialInputText.value
    var nameState by remember(initialName) { mutableStateOf(TextFieldValue(initialName)) }
    
    var compressionMethod by remember { mutableStateOf(CompressionMethod.DEFLATE) }
    var compressionLevel by remember { mutableStateOf(CompressionLevel.NORMAL) }
    var encryptionMethod by remember { mutableStateOf(EncryptionMethod.NONE) }
    var password by remember { mutableStateOf("") }
    var deleteSource by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()
    val focusRequester = remember { FocusRequester() }

    val onConfirm = {
        if (nameState.text.isNotBlank() && (encryptionMethod == EncryptionMethod.NONE || password.isNotEmpty())) {
            val finalName = if (nameState.text.endsWith(".zip", ignoreCase = true)) nameState.text else "${nameState.text}.zip"
            val settings = ArchiveSettings(
                archiveName = finalName,
                compressionMethod = compressionMethod,
                compressionLevel = compressionLevel,
                encryptionMethod = encryptionMethod,
                password = if (encryptionMethod != EncryptionMethod.NONE) password else null,
                deleteSource = deleteSource,
                isCancelled = false
            )
            FileOperationsManager.onArchiveResult(settings)
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.padding(16.dp).verticalScroll(scrollState)) {
        Text(
            text = stringResource(R.string.archive_create),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = nameState,
            onValueChange = { nameState = it },
            label = { Text(stringResource(R.string.archive_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onConfirm() })
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Compression Method
        var expCompMethod by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = expCompMethod,
            onExpandedChange = { expCompMethod = !expCompMethod },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = compressionMethod.name,
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.archive_comp_method)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expCompMethod) },
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = expCompMethod,
                onDismissRequest = { expCompMethod = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = LocalExtendedColors.current.menuBackground
            ) {
                CompressionMethod.entries.forEach { method ->
                    DropdownMenuItem(
                        text = { Text(method.name) },
                        onClick = {
                            compressionMethod = method
                            expCompMethod = false
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Compression Level
        var expCompLevel by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = expCompLevel,
            onExpandedChange = { expCompLevel = !expCompLevel },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = compressionLevel.name,
                onValueChange = {},
                readOnly = true,
                enabled = compressionMethod == CompressionMethod.DEFLATE,
                label = { Text(stringResource(R.string.archive_comp_level)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expCompLevel) },
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = expCompLevel,
                onDismissRequest = { expCompLevel = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = LocalExtendedColors.current.menuBackground
            ) {
                CompressionLevel.entries.forEach { level ->
                    DropdownMenuItem(
                        text = { Text(level.name) },
                        onClick = {
                            compressionLevel = level
                            expCompLevel = false
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Encryption Method
        var expEncMethod by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = expEncMethod,
            onExpandedChange = { expEncMethod = !expEncMethod },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = encryptionMethod.name,
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.archive_enc_method)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expEncMethod) },
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = expEncMethod,
                onDismissRequest = { expEncMethod = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = LocalExtendedColors.current.menuBackground
            ) {
                EncryptionMethod.entries.forEach { method ->
                    DropdownMenuItem(
                        text = { Text(method.name) },
                        onClick = {
                            encryptionMethod = method
                            expEncMethod = false
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (encryptionMethod != EncryptionMethod.NONE) {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text(stringResource(R.string.archive_password)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onConfirm() })
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = deleteSource, onCheckedChange = { deleteSource = it })
            Text(text = stringResource(R.string.archive_delete_source), modifier = Modifier.padding(start = 8.dp))
        }

        Spacer(modifier = Modifier.height(16.dp))

        AdaptiveButtonBar(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = {
                FileOperationsManager.onArchiveResult(ArchiveSettings("", CompressionMethod.STORE, CompressionLevel.NORMAL, EncryptionMethod.NONE, null, false, true))
                onClose()
            }) {
                Text(stringResource(R.string.cancel), maxLines = 1, softWrap = false)
            }
            Button(
                onClick = onConfirm,
                enabled = nameState.text.isNotBlank() && (encryptionMethod == EncryptionMethod.NONE || password.isNotEmpty()),
                modifier = Modifier.focusRequester(focusRequester),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.archive_button), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
fun ExtractOptionsContent(onClose: () -> Unit) {
    val title = FileOperationsManager.dialogTitle.value
    var toSeparateFolder by remember { mutableStateOf(true) }
    var deleteSource by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = stringResource(R.string.archive_extract),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.archive_extract_options, title),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = toSeparateFolder,
                onClick = { toSeparateFolder = true }
            )
            Text(
                text = stringResource(R.string.archive_extract_separate),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = !toSeparateFolder,
                onClick = { toSeparateFolder = false }
            )
            Text(
                text = stringResource(R.string.archive_extract_current),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider()
        Spacer(modifier = Modifier.height(8.dp))
        
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = deleteSource,
                onCheckedChange = { deleteSource = it }
            )
            Text(
                text = stringResource(R.string.archive_extract_delete_source),
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        AdaptiveButtonBar(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { 
                FileOperationsManager.onExtractResult(ExtractSettings(false, false, true))
                onClose() 
            }) {
                Text(stringResource(R.string.cancel), maxLines = 1, softWrap = false)
            }
            Button(
                onClick = { 
                    FileOperationsManager.onExtractResult(ExtractSettings(toSeparateFolder, deleteSource))
                },
                modifier = Modifier.focusRequester(focusRequester),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.extract_button), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
fun PasswordInputContent(onClose: () -> Unit) {
    val title = FileOperationsManager.dialogTitle.value
    var password by remember { mutableStateOf("") }
    val isOperating = FileOperationsManager.isOperating.value
    val focusRequester = remember { FocusRequester() }

    val onConfirm = {
        FileOperationsManager.onPasswordResult(password)
        if (!isOperating) {
            onClose()
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = stringResource(R.string.archive_encrypted_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.archive_enter_password, title),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(stringResource(R.string.archive_password)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onConfirm() })
        )
        Spacer(modifier = Modifier.height(16.dp))
        AdaptiveButtonBar(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { 
                FileOperationsManager.onPasswordResult(null)
                onClose() 
            }) {
                Text(stringResource(R.string.cancel), maxLines = 1, softWrap = false)
            }
            Button(
                onClick = onConfirm,
                modifier = Modifier.focusRequester(focusRequester),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.ok), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
fun InputContent(onClose: () -> Unit) {
    val title = FileOperationsManager.dialogTitle.value
    val buttonLabel = FileOperationsManager.confirmButtonText.value
    val initialText = FileOperationsManager.initialInputText.value
    val onConfirmAction = FileOperationsManager.onTextInputConfirm
    val focusRequester = remember { FocusRequester() }

    var textState by remember(initialText) {
        val lastDotIndex = initialText.lastIndexOf('.')
        val selectionEnd = if (lastDotIndex > 0) lastDotIndex else initialText.length
        mutableStateOf(TextFieldValue(text = initialText, selection = TextRange(0, selectionEnd)))
    }

    val onConfirm = {
        if (textState.text.isNotBlank()) {
            onConfirmAction?.invoke(textState.text)
            if (!FileOperationsManager.isOperating.value) {
                onClose()
            }
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    
    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedTextField(
            value = textState,
            onValueChange = { textState = it },
            label = { Text(stringResource(R.string.archive_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onConfirm() })
        )
        Spacer(modifier = Modifier.height(16.dp))
        AdaptiveButtonBar(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onClose) { Text(stringResource(R.string.cancel), maxLines = 1, softWrap = false) }
            Button(
                onClick = onConfirm,
                enabled = textState.text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(buttonLabel, maxLines = 1, softWrap = false)
            }
        }
    }
}


@Composable
fun CollisionContent() {
    val fileName = FileOperationsManager.collisionFileName.value
    var rememberSelection by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val isDirectory = FileOperationsManager.collisionIsDirectory.value

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = stringResource(R.string.conflict_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        Text(text = stringResource(R.string.conflict_message, fileName), style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = rememberSelection, onCheckedChange = { rememberSelection = it })
            Text(text = stringResource(R.string.conflict_remember), style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(16.dp))
        AdaptiveButtonBar(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { FileOperationsManager.onCollisionChoice(CollisionResult.CANCEL, false) }) {
                Text(stringResource(R.string.cancel), maxLines = 1, softWrap = false)
            }
            if (isDirectory) {
                Button(
                    onClick = { FileOperationsManager.onCollisionChoice(CollisionResult.MERGE, rememberSelection) },
                    modifier = Modifier.focusRequester(focusRequester),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(stringResource(R.string.conflict_merge), maxLines = 1, softWrap = false)
                }
            } else {
                Button(
                    onClick = { FileOperationsManager.onCollisionChoice(CollisionResult.REPLACE, rememberSelection) },
                    modifier = Modifier.focusRequester(focusRequester),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(stringResource(R.string.conflict_replace), maxLines = 1, softWrap = false)
                }
            }
            Button(
                onClick = { FileOperationsManager.onCollisionChoice(CollisionResult.KEEP_BOTH, rememberSelection) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) { Text(stringResource(R.string.conflict_keep_both), maxLines = 1, softWrap = false) }
        }
    }
}

@Composable
fun MoveCopyContent(onClose: () -> Unit) {
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = stringResource(R.string.move_or_copy_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.move_or_copy_message),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(24.dp))
        AdaptiveButtonBar(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = {
                FileOperationsManager.onMoveCopyChoice(MoveCopyResult.CANCEL)
                onClose()
            }) {
                Text(stringResource(R.string.cancel), maxLines = 1, softWrap = false)
            }
            Button(
                onClick = {
                    FileOperationsManager.onMoveCopyChoice(MoveCopyResult.COPY)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.menu_copy), maxLines = 1, softWrap = false)
            }
            Button(
                onClick = {
                    FileOperationsManager.onMoveCopyChoice(MoveCopyResult.MOVE)
                },
                modifier = Modifier.focusRequester(focusRequester),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.menu_move), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
fun DeleteConfirmContent(onClose: () -> Unit) {
    val count = FileOperationsManager.deleteItemCount.intValue
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    
    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = stringResource(R.string.delete_confirm_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        val itemText = if (count == 1) stringResource(R.string.delete_item_this) else stringResource(R.string.delete_items_count, count)
        Text(text = stringResource(R.string.delete_confirm_message, itemText), style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(24.dp))

        AdaptiveButtonBar(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                onClick = { 
                    FileOperationsManager.onDeleteChoice(DeleteResult.CANCEL)
                    onClose()
                },
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Text(stringResource(R.string.cancel), maxLines = 1, softWrap = false)
            }
            
            Button(
                onClick = { FileOperationsManager.onDeleteChoice(DeleteResult.RECYCLE) },
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.focusRequester(focusRequester),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.delete_recycle_bin), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
fun DeletePermanentConfirmContent(onClose: () -> Unit) {
    val count = FileOperationsManager.deleteItemCount.intValue
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    
    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = stringResource(R.string.delete_permanent_title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))
        val itemText = if (count == 1) stringResource(R.string.delete_item_this) else stringResource(R.string.delete_items_count, count)
        Text(text = stringResource(R.string.delete_permanent_message, itemText), style = MaterialTheme.typography.bodyMedium)
        Spacer(modifier = Modifier.height(24.dp))

        AdaptiveButtonBar(modifier = Modifier.fillMaxWidth()) {
            TextButton(
                onClick = { 
                    FileOperationsManager.onDeleteChoice(DeleteResult.CANCEL)
                    onClose()
                },
                contentPadding = PaddingValues(horizontal = 8.dp)
            ) {
                Text(stringResource(R.string.cancel), maxLines = 1, softWrap = false)
            }
            
            Button(
                onClick = { FileOperationsManager.onDeleteChoice(DeleteResult.PERMANENT) },
                contentPadding = PaddingValues(horizontal = 12.dp),
                modifier = Modifier.focusRequester(focusRequester),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(stringResource(R.string.delete_permanently), maxLines = 1, softWrap = false)
            }
        }
    }
}


@Composable
fun ProgressContent (onClose: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val progress = FileOperationsManager.progress.floatValue
    val isRunning = FileOperationsManager.isOperating.value
    val currentFileName = FileOperationsManager.currentFileName.value ?: ""
    val itemsTotal = FileOperationsManager.itemsTotal.intValue
    val itemsProcessed = FileOperationsManager.itemsProcessed.intValue
    val totalSize = FileOperationsManager.totalSize.longValue
    val processedSize = FileOperationsManager.processedSize.longValue
    val speedBytesPerSec = FileOperationsManager.currentSpeed.longValue
    val timeRemainingMillis = FileOperationsManager.timeRemaining.longValue
    val focusRequester = remember { FocusRequester() }

    val itemsRemaining = if (itemsTotal > itemsProcessed) itemsTotal - itemsProcessed else 0
    val sizeRemainingString = remember(totalSize, processedSize) {
        val remaining = if (totalSize > processedSize) totalSize - processedSize else 0L
        Formatter.formatFileSize(context, remaining)
    }
    
    val timeString = remember(timeRemainingMillis, isRunning) {
        if (!isRunning) resources.getString(R.string.done)
        else if (timeRemainingMillis <= 0) resources.getString(R.string.calculating)
        else {
            val seconds = timeRemainingMillis / 1000
            if (seconds > 60) resources.getString(R.string.op_min_remaining, seconds / 60) else resources.getString(R.string.op_sec_remaining, seconds)
        }
    }

    LaunchedEffect(isRunning) { 
        if (!isRunning) { 
            focusRequester.requestFocus()
        } 
    }

    Column(modifier = Modifier.padding(16.dp)) {
        Text(text = FileOperationsManager.getTitleText(context), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        
        if (FileOperationsManager.operationQueue.isNotEmpty()) {
            Text(
                text = stringResource(R.string.op_items_remaining) + " ${FileOperationsManager.operationQueue.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (isRunning) {
            Box(modifier = Modifier.fillMaxWidth().height(18.dp).clip(MaterialTheme.shapes.small).background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f))) {
                Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
            }
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            DetailRow(label = stringResource(R.string.prop_name), value = currentFileName)
            DetailRow(label = stringResource(R.string.op_time_remaining), value = timeString)
            DetailRow(label = stringResource(R.string.op_items_remaining), value = "$itemsRemaining ($sizeRemainingString)")
            DetailRow(label = stringResource(R.string.op_speed), value = "${Formatter.formatFileSize(context, speedBytesPerSec)}/${resources.getString(R.string.op_sec)}")
        } else {
            val isCancelled = FileOperationsManager.isCancelled.value
            Text(
                text = if (isCancelled) stringResource(R.string.msg_operation_cancelled) else stringResource(R.string.msg_op_completed),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (!isCancelled) {
                DetailRow(label = stringResource(R.string.prop_items), value = itemsProcessed.toString())
                DetailRow(label = stringResource(R.string.prop_total_size), value = Formatter.formatFileSize(context, processedSize))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            if (!isRunning) {
                Button(
                    onClick = onClose,
                    modifier = Modifier.focusRequester(focusRequester),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text(stringResource(R.string.ok)) }
            } else {
                TextButton(onClick = { onClose() }) { Text(stringResource(R.string.op_background)) }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { FileOperationsManager.cancel() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) { Text(stringResource(R.string.cancel)) }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.Start) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(100.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@SuppressLint("LocalContextGetResourceValueCall")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkConnectionContent(onClose: () -> Unit) {
    val existing = FileOperationsManager.networkConnectionToEdit.value
    var protocol by remember { mutableStateOf(existing?.protocol ?: NetworkProtocol.FTP) }
    var displayName by remember { mutableStateOf(existing?.displayName ?: "") }
    var host by remember { mutableStateOf(existing?.host ?: "") }
    var port by remember { mutableStateOf(existing?.port?.takeIf { it > 0 }?.toString() ?: protocol.defaultPort.toString()) }
    var username by remember { mutableStateOf(existing?.username ?: "") }
    var password by remember { mutableStateOf(existing?.password ?: "") }
    var remotePath by remember { mutableStateOf(existing?.remotePath ?: "/") }
    var useTls by remember { mutableStateOf(existing?.useTls ?: false) }
    var ftpPassiveMode by remember { mutableStateOf(existing?.ftpPassiveMode ?: true) }
    var rootUrl by remember { mutableStateOf(existing?.rootUrl ?: "") }
    var acceptUntrustedCerts by remember { mutableStateOf(existing?.acceptUntrustedCerts ?: false) }
    var smbDomain by remember { mutableStateOf(existing?.smbDomain ?: "") }
    var sftpPrivateKeyUri by remember { mutableStateOf(existing?.sftpPrivateKeyUri ?: "") }
    var sftpPrivateKeyPassphrase by remember { mutableStateOf(existing?.sftpPrivateKeyPassphrase ?: "") }
    var sftpPrivateKey by remember { mutableStateOf(existing?.sftpPrivateKey ?: "") }
    var showPassword by remember { mutableStateOf(false) }
    var showSftpKeyPassphrase by remember { mutableStateOf(false) }
    var showPastedPrivateKey by remember { mutableStateOf(false) }
    var displayNameEdited by remember { mutableStateOf(existing != null) }
    var testResult by remember { mutableStateOf<String?>(null) }
    var isTesting by remember { mutableStateOf(false) }

    val isFtp = protocol == NetworkProtocol.FTP
    val isSftp = protocol == NetworkProtocol.SFTP
    val isWebDav = protocol == NetworkProtocol.WEBDAV
    val isSmb = protocol == NetworkProtocol.SMB
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val remotePathPlaceholder = when {
        isSmb -> "/ShareName  or  /ShareName/subfolder"
        isFtp -> "/"
        isSftp -> "/"
        isWebDav -> "/remote.php/dav/files/username"
        else -> "/"
    }
    val remotePathHint = when {
        isSmb -> stringResource(R.string.nav_network_smb_path_hint)
        isSftp -> stringResource(R.string.nav_network_sftp_path_hint)
        isWebDav -> stringResource(R.string.nav_network_webdav_path_hint)
        else -> null
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    val onSave = {
        val connection = NetworkConnection(
            id = existing?.id ?: UUID.randomUUID().toString(),
            protocol = protocol,
            displayName = displayName.trim(),
            host = host.trim(),
            port = port.toIntOrNull() ?: protocol.defaultPort,
            username = username.trim(),
            password = password,
            remotePath = remotePath.trim().ifEmpty { "/" },
            useTls = useTls,
            ftpPassiveMode = ftpPassiveMode,
            rootUrl = rootUrl.trim(),
            acceptUntrustedCerts = acceptUntrustedCerts,
            smbDomain = smbDomain.trim(),
            sftpPrivateKeyUri = sftpPrivateKeyUri.trim(),
            sftpPrivateKeyPassphrase = sftpPrivateKeyPassphrase,
            sftpPrivateKey = sftpPrivateKey.trim(),
            showInSidebar = existing?.showInSidebar ?: false,
        )
        FileOperationsManager.onNetworkConnectionResult(connection)
        onClose()
    }

    Column(
        modifier = Modifier
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
            .fillMaxWidth()
    ) {
        Text(
            text = stringResource(if (existing == null) R.string.nav_add_network_storage else R.string.nav_network_edit),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))

        var expProtocol by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = expProtocol,
            onExpandedChange = { expProtocol = !expProtocol },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = protocol.name.replace('_', ' '),
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.nav_network_protocol)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expProtocol) },
                modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = expProtocol,
                onDismissRequest = { expProtocol = false },
                shape = RoundedCornerShape(16.dp),
                containerColor = LocalExtendedColors.current.menuBackground
            ) {
                NetworkProtocol.entries.forEach { p ->
                    DropdownMenuItem(
                        text = { Text(p.name.replace('_', ' ')) },
                        onClick = {
                            protocol = p
                            port = p.defaultPort.takeIf { it > 0 }?.toString() ?: ""
                            expProtocol = false
                        }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it; displayNameEdited = true },
            label = { Text(stringResource(R.string.nav_network_display_name)) },
            placeholder = { Text(stringResource(R.string.nav_network_display_name_placeholder), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = host,
            onValueChange = {
                host = it
                if (!displayNameEdited) displayName = it
            },
            label = { Text(stringResource(R.string.nav_network_host)) },
            placeholder = { Text(stringResource(R.string.nav_network_host_placeholder), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = port,
            onValueChange = { port = it },
            label = { Text(stringResource(R.string.nav_network_port)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next)
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = username,
            onValueChange = { username = it },
            label = { Text(stringResource(R.string.nav_network_username)) },
            placeholder = { Text(if (isFtp) stringResource(R.string.nav_network_username_anon_placeholder) else stringResource(R.string.nav_network_username_placeholder), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(stringResource(R.string.nav_network_password)) },
            singleLine = true,
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = stringResource(if (showPassword) R.string.nav_network_hide_password else R.string.nav_network_show_password)
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
        )
        if (isSftp) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = sftpPrivateKeyUri,
                onValueChange = { sftpPrivateKeyUri = it },
                label = { Text(stringResource(R.string.nav_network_sftp_key_uri)) },
                placeholder = { Text(stringResource(R.string.nav_network_sftp_key_uri_placeholder), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = sftpPrivateKeyPassphrase,
                onValueChange = { sftpPrivateKeyPassphrase = it },
                label = { Text(stringResource(R.string.nav_network_sftp_key_passphrase)) },
                singleLine = true,
                visualTransformation = if (showSftpKeyPassphrase) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showSftpKeyPassphrase = !showSftpKeyPassphrase }) {
                        Icon(
                            imageVector = if (showSftpKeyPassphrase) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = stringResource(if (showSftpKeyPassphrase) R.string.nav_network_hide_passphrase else R.string.nav_network_show_passphrase)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = sftpPrivateKey,
                onValueChange = { sftpPrivateKey = it },
                label = { Text(stringResource(R.string.nav_network_sftp_key_fallback)) },
                placeholder = { Text(stringResource(R.string.nav_network_sftp_key_fallback_placeholder), color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
                singleLine = false,
                minLines = 4,
                visualTransformation = if (showPastedPrivateKey) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showPastedPrivateKey = !showPastedPrivateKey }) {
                        Icon(
                            imageVector = if (showPastedPrivateKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = stringResource(if (showPastedPrivateKey) R.string.nav_network_hide_key else R.string.nav_network_show_key)
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
        }
        if (isSmb) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = smbDomain,
                onValueChange = { smbDomain = it },
                label = { Text(stringResource(R.string.nav_network_smb_domain)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        OutlinedTextField(
            value = remotePath,
            onValueChange = { remotePath = it },
            label = { Text(stringResource(R.string.nav_network_remote_path)) },
            placeholder = { Text(remotePathPlaceholder, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)) },
            supportingText = remotePathHint?.let { hint -> { Text(hint, style = MaterialTheme.typography.bodySmall) } },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { if (displayName.isNotBlank()) onSave() })
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (isFtp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = useTls, onCheckedChange = { useTls = it })
                Text(stringResource(R.string.nav_network_use_tls))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = ftpPassiveMode, onCheckedChange = { ftpPassiveMode = it })
                Text(stringResource(R.string.nav_network_passive_mode))
            }
        }
        if (isWebDav) {
            OutlinedTextField(
                value = rootUrl,
                onValueChange = { rootUrl = it },
                label = { Text(stringResource(R.string.nav_network_root_url)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        if ((isFtp && useTls) || isWebDav) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = acceptUntrustedCerts, onCheckedChange = { acceptUntrustedCerts = it })
                Text(stringResource(R.string.nav_network_accept_untrusted))
            }
        }

        if (isFtp || isSftp || isWebDav || isSmb) {
            Spacer(modifier = Modifier.height(8.dp))
            val canTest = (host.isNotBlank() || rootUrl.isNotBlank()) && !isTesting
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(
                    onClick = {
                        isTesting = true
                        testResult = null
                        val conn = NetworkConnection(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            protocol = protocol,
                            displayName = displayName.trim(),
                            host = host.trim(),
                            port = port.toIntOrNull() ?: protocol.defaultPort,
                            username = username.trim(),
                            password = password,
                            remotePath = remotePath.trim().ifEmpty { "/" },
                            useTls = useTls, ftpPassiveMode = ftpPassiveMode,
                            rootUrl = rootUrl.trim(), acceptUntrustedCerts = acceptUntrustedCerts,
                            smbDomain = smbDomain.trim(),
                            sftpPrivateKeyUri = sftpPrivateKeyUri.trim(),
                            sftpPrivateKeyPassphrase = sftpPrivateKeyPassphrase,
                            sftpPrivateKey = sftpPrivateKey.trim(),
                        )
                        scope.launch {
                            val result = FileOperationsManager.testNetworkConnection(conn)
                            isTesting = false
                            testResult = if (result.isSuccess) "✓ ${context.getString(R.string.nav_network_test_success)}" else "✗ ${context.getString(R.string.nav_network_test_failed)}: ${result.exceptionOrNull()?.message ?: context.getString(R.string.unknown)}"
                        }
                    },
                    enabled = canTest
                ) {
                    if (isTesting) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(stringResource(R.string.nav_network_test))
                }
                testResult?.let {
                    Spacer(Modifier.width(12.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall,
                        color = if (it.startsWith("✓")) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = {
                FileOperationsManager.onNetworkConnectionResult(null)
                onClose()
            }) {
                Text(stringResource(R.string.cancel))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onSave,
                enabled = displayName.isNotBlank() && (host.isNotBlank())
            ) {
                Text(stringResource(R.string.nav_network_save))
            }
        }
    }
}

@Composable
fun TerminalDebugContent(onClose: () -> Unit) {
    val output = FileOperationsManager.terminalOutput.value
    
    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
        Text(
            text = stringResource(R.string.terminal_debug_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Color.Black)
                .padding(8.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = output,
                color = Color.Green,
                style = androidx.compose.ui.text.TextStyle(
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    fontSize = 12.sp
                )
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Button(onClick = onClose) {
                Text(stringResource(R.string.close))
            }
        }
    }
}

private fun formatSizeWithBytes(context: Context, sizeInBytes: Long): String {
    val formattedSize = Formatter.formatFileSize(context, sizeInBytes)
    val exactBytes = NumberFormat.getInstance().format(sizeInBytes)
    return "$formattedSize ($exactBytes ${context.getString(R.string.prop_bytes)})"
}

private fun calculateSizeOnDiskRecursively(file: UniversalFile): Long {
    if (!file.isDirectory) {
        val length = file.length
        return if (length == 0L) 0L else ((length + 4095L) / 4096L) * 4096L
    }

    var total = 4096L
    val popupFileRef = file.fileRef
    val popupDocRef = file.documentFileRef
    if (popupFileRef != null) {
        popupFileRef.listFiles()?.forEach { child ->
            val tempFile = UniversalFile(
                name = child.name,
                isDirectory = child.isDirectory,
                lastModified = child.lastModified(),
                length = child.length(),
                provider = LocalProvider,
                providerId = child.absolutePath,
                parentId = child.parentFile?.absolutePath,
            )
            total += calculateSizeOnDiskRecursively(tempFile)
        }
    } else if (popupDocRef != null) {
        popupDocRef.listFiles().forEach { child ->
            val tempFile = UniversalFile(
                name = child.name ?: "Unknown",
                isDirectory = child.isDirectory,
                lastModified = child.lastModified(),
                length = child.length(),
                provider = SafProvider,
                providerId = child.uri.toString(),
                parentId = child.parentFile?.uri?.toString(),
                mimeType = child.type,
            )
            total += calculateSizeOnDiskRecursively(tempFile)
        }
    }
    return total
}

@Composable
fun FormatStorageDialog(
    file: UniversalFile,
    currentFs: String,
    onDismiss: () -> Unit,
    onFormatted: () -> Unit
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val volumePath = file.fileRef?.absolutePath ?: file.absolutePath
    var volumeLabel by remember { mutableStateOf(file.name.takeIf { it.isNotBlank() && it != "/" } ?: "STORAGE") }
    var isFormatting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = { if (!isFormatting) onDismiss() }
    ) {
        Surface(
            modifier = Modifier.widthIn(min = 280.dp, max = 560.dp),
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.format_tool_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(weight = 1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = volumePath,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (currentFs.isNotBlank()) {
                        PropertyRow(stringResource(R.string.prop_filesystem), currentFs)
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    OutlinedTextField(
                        value = volumeLabel,
                        onValueChange = { volumeLabel = it },
                        label = { Text(stringResource(R.string.format_tool_volume_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.format_tool_warning),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }

                    if (isFormatting) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.format_tool_formatting), style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    if (statusMessage != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = statusMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // "Open System Storage Settings" button on top
                OutlinedButton(
                    enabled = !isFormatting,
                    onClick = {
                        com.troikoss.continuum_explorer.utils.FileSystemUtils.openSystemStorageSettings(context, volumePath)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.format_tool_open_system_settings),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // "Cancel" and "Format" buttons side by side below it
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        enabled = !isFormatting,
                        onClick = onDismiss
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = !isFormatting,
                        onClick = {
                            isFormatting = true
                            statusMessage = null
                            com.troikoss.continuum_explorer.utils.FileSystemUtils.formatStorageVolume(
                                context = context,
                                volumePath = volumePath,
                                label = volumeLabel
                            ) { success, _ ->
                                isFormatting = false
                                if (success) {
                                    onFormatted()
                                } else {
                                    statusMessage = resources.getString(R.string.format_tool_failed)
                                    com.troikoss.continuum_explorer.utils.FileSystemUtils.openSystemStorageSettings(context, volumePath)
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(stringResource(R.string.format_tool_confirm_button), maxLines = 1)
                    }
                }
            }
        }
    }
}
