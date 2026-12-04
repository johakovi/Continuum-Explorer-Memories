package com.troikoss.continuum_explorer.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfRenderer
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.ParcelFileDescriptor
import android.content.pm.PackageManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import com.troikoss.continuum_explorer.managers.ThemePackManager
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import com.troikoss.continuum_explorer.ui.theme.LocalExtendedColors
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import coil.Coil
import coil.compose.AsyncImagePainter
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.troikoss.continuum_explorer.R
import com.troikoss.continuum_explorer.managers.SettingsManager
import com.troikoss.continuum_explorer.managers.IconTheme
import com.troikoss.continuum_explorer.model.UniversalFile
import com.troikoss.continuum_explorer.ui.theme.ExtendedColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Helper to determine the appropriate icon and handle thumbnails for files and folders.
 */
object IconHelper {

    @Composable
    fun rememberThemePainter(
        resId: Int,
        isDuoExempt: Boolean = false,
        category: com.troikoss.continuum_explorer.managers.IconCategory = com.troikoss.continuum_explorer.managers.IconCategory.FILES_FOLDERS
    ): Painter {
        val context = LocalContext.current
        val pack by ThemePackManager.currentPack
        val name = remember(resId) { context.resources.getResourceEntryName(resId) }

        var customBitmap = remember(name, pack) { ThemePackManager.getCustomIcon(name) }

        // Fallback: if we are looking for a "_duo" icon but only have the base one
        if (customBitmap == null && name.endsWith("_duo")) {
            customBitmap = remember(name, pack) { ThemePackManager.getCustomIcon(name.removeSuffix("_duo")) }
        }

        val iconTheme = SettingsManager.getEffectiveIconTheme(category)
        val isDuo = iconTheme == IconTheme.COLOURFULDUO

        return if (customBitmap != null) {
            remember(customBitmap) { BitmapPainter(customBitmap.asImageBitmap()) }
        } else if (isDuo && isDuoExempt) {
            painterResource(id = resId)
        } else {
            painterResource(id = resId)
        }
    }

    /**
     * List of game folder names (or substrings) that should use the "external" game save color
     * (like PSP) even if they are technically located in restricted Android/data paths.
     */
    private val EMULATOR_FOLDERS = listOf("PSP", "Dolphin", "PS2", "NetherSX2", "NDS", "PSVita")

    /**
     * Mapping of emulator folder names/substrings to their respective package names.
     */
    private val EMULATOR_PACKAGE_MAPPING = mapOf(
        "PSP" to "org.ppsspp.ppsspp",
        "PPSSPP" to "org.ppsspp.ppsspp",
        "Dolphin" to "org.dolphinemu.dolphinemu",
        "NetherSX2" to "xyz.aethersx2.android",
        "AetherSX2" to "xyz.aethersx2.android",
        "Vita3K" to "org.vita3k.emulator",
        "DraStic" to "com.dsemu.drastic",
        "DuckStation" to "com.github.stenzek.duckstation",
        "Citra" to "org.citra.citra_emu",
        "Yuzu" to "org.yuzu.yuzu_emu"
    )

    // --- Public UI Components ---

    private fun getRootFolderColor(iconName: String, extendedColors: ExtendedColors, isDuo: Boolean): Color {
        return if (isDuo) {
            when (iconName) {
                "ic_documents_folder" -> extendedColors.documentsIconDuo
                "ic_download_folder" -> extendedColors.downloadsIconDuo
                "ic_android_folder" -> extendedColors.androidIconDuo
                "ic_dcim_folder" -> extendedColors.dcimIconDuo
                "ic_pictures_folder" -> extendedColors.picturesIconDuo
                "ic_music_folder" -> extendedColors.musicIconDuo
                "ic_video_folder" -> extendedColors.videoIconDuo
                else -> extendedColors.folderIconDuo
            }
        } else {
            when (iconName) {
                "ic_documents_folder" -> extendedColors.documentsIcon
                "ic_download_folder" -> extendedColors.downloadsIcon
                "ic_android_folder" -> extendedColors.androidIcon
                "ic_dcim_folder" -> extendedColors.dcimIcon
                "ic_pictures_folder" -> extendedColors.picturesIcon
                "ic_music_folder" -> extendedColors.musicIcon
                "ic_video_folder" -> extendedColors.videoIcon
                else -> extendedColors.folderIcon
            }
        }
    }

    @Composable
    fun FolderIcon(
        modifier: Modifier = Modifier,
        name: String,
        path: String,
        providerId: String = "",
        iconSize: Dp = 24.dp,
        tint: Color = LocalExtendedColors.current.folderIcon,
        isFavorite: Boolean = false,
        category: com.troikoss.continuum_explorer.managers.IconCategory = com.troikoss.continuum_explorer.managers.IconCategory.FILES_FOLDERS
    ) {
        val pack by ThemePackManager.currentPack
        val isCustomPack = pack != null
        val customColor = SettingsManager.getFolderColor(providerId.ifEmpty { path })
        val finalTint = customColor?.let { Color(it) } ?: tint

        val customIconKey = SettingsManager.getFolderIcon(providerId.ifEmpty { path })
        val customMaterialIcon = customIconKey?.let { com.troikoss.continuum_explorer.ui.theme.ThemeFolderIcons.getIcon(it) }

        val effectiveIconTheme = if (isCustomPack) {
            val theme = SettingsManager.getEffectiveIconTheme(category)
            if (theme == IconTheme.COLOURFULDUO) IconTheme.COLOURFULDUO else IconTheme.COLOURFUL
        } else SettingsManager.getEffectiveIconTheme(category)

        if (effectiveIconTheme == IconTheme.MATERIAL) {
            val isFavFolder = isFavorite || name.equals("Favourites", ignoreCase = true) || providerId.contains("favourites", ignoreCase = true)
            val iconVector = customMaterialIcon ?: (if (isFavFolder) Icons.Default.Star else Icons.Default.Folder)
            Icon(
                imageVector = iconVector,
                contentDescription = null,
                modifier = modifier.size(iconSize),
                tint = finalTint
            )
            return
        }

        val overlayRes = getOverlayIconRes(name, path, providerId)
        val rootCustomIconName = getRootFolderCustomIconName(name, providerId.ifEmpty { path })
        val rootCustomIcon = if (rootCustomIconName != null) {
            val isDuo = effectiveIconTheme == IconTheme.COLOURFULDUO
            val fullName = if (isDuo) "${rootCustomIconName}_duo" else rootCustomIconName
            var bmp = remember(fullName, pack) { ThemePackManager.getCustomIcon(fullName) }
            if (bmp == null && isDuo) {
                bmp = remember(rootCustomIconName, pack) { ThemePackManager.getCustomIcon(rootCustomIconName) }
            }
            bmp
        } else null

        Box(contentAlignment = Alignment.Center, modifier = modifier.size(iconSize)) {
            var packageName = getPackageNameFromPath(providerId.ifEmpty { path })

            // Fallback for emulators in sidebar or other places where name might be descriptive
            if (packageName == null) {
                val lowerName = name.lowercase()
                val lowerPath = (providerId.ifEmpty { path }).lowercase()
                packageName = EMULATOR_PACKAGE_MAPPING.entries.find {
                    lowerName.contains(it.key.lowercase()) || lowerPath.contains("/${it.key.lowercase()}/")
                }?.value
            }

            val extendedColors = LocalExtendedColors.current
            val isDuo = effectiveIconTheme == IconTheme.COLOURFULDUO

            if (rootCustomIcon != null) {
                val iconTint = getRootFolderColor(rootCustomIconName!!, extendedColors, isDuo)
                Icon(
                    painter = remember(rootCustomIcon) { BitmapPainter(rootCustomIcon.asImageBitmap()) },
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    tint = iconTint
                )
            } else if (packageName != null) {
                AppIcon(packageName, fallbackPainter = rememberThemePainter(resId = R.drawable.ic_folder, category = category), modifier = modifier, iconSize = iconSize, tint = finalTint)
            } else {
                val baseFolderRes = if (isDuo) R.drawable.ic_folder_duo else R.drawable.ic_folder
                Icon(
                    painter = rememberThemePainter(resId = baseFolderRes, category = category),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    tint = finalTint
                )
            }

            if (customMaterialIcon != null && rootCustomIcon == null) {
                Icon(
                    imageVector = customMaterialIcon,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(0.40f).offset(y = iconSize * 0.1f),
                    tint = Color.White
                )
            } else if (overlayRes != null && rootCustomIcon == null) {
                val finalOverlayRes = if (isDuo) {
                    when (overlayRes) {
                        R.drawable.ic_nav_gallery -> R.drawable.ic_nav_gallery_duo
                        R.drawable.ic_nav_recent -> R.drawable.ic_nav_recent_duo
                        R.drawable.ic_nav_downloads -> R.drawable.ic_nav_downloads_duo
                        R.drawable.ic_nav_documents -> R.drawable.ic_nav_documents_duo
                        R.drawable.ic_zip -> R.drawable.ic_zip_duo
                        R.drawable.ic_nav_game -> R.drawable.ic_nav_game_duo
                        R.drawable.ic_nav_trash -> R.drawable.ic_nav_trash_duo
                        R.drawable.ic_music_logo -> R.drawable.ic_music_logo_duo
                        R.drawable.ic_storage -> R.drawable.ic_storage_duo
                        else -> overlayRes
                    }
                } else overlayRes

                Icon(
                    painter = rememberThemePainter(resId = finalOverlayRes, category = category),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(0.40f).offset(y = iconSize * 0.1f),
                    tint = Color.White
                )
            }
        }
    }

    @Composable
    fun FileThumbnail(
        file: UniversalFile,
        modifier: Modifier = Modifier,
        iconSize: Dp = 24.dp,
        selected: Boolean = false,
        tint: Color = MaterialTheme.colorScheme.secondary,
        isDetailView: Boolean = false,
        contentScale: ContentScale = ContentScale.Fit
    ) {
        val pack by ThemePackManager.currentPack
        val isCustomPack = pack != null
        val extendedColors = LocalExtendedColors.current
        
        val isAudio = file.name.lowercase().let { 
            it.endsWith(".mp3") || it.endsWith(".wav") || it.endsWith(".ogg") ||
            it.endsWith(".m4a") || it.endsWith(".flac") || file.mimeType?.startsWith("audio/") == true
        }
        
        val isMusicVirtual = file.providerId.startsWith("virtual://music") || file.providerId.startsWith("virtual://music_album:")
        val isPlaylistFile = file.providerId.lowercase().let { it.endsWith(".m3u") || it.endsWith(".m3u8") || it.endsWith(".wpl") }
        
        val category = if (isAudio || isMusicVirtual || isPlaylistFile) com.troikoss.continuum_explorer.managers.IconCategory.MUSIC 
                       else com.troikoss.continuum_explorer.managers.IconCategory.FILES_FOLDERS
        
        val iconTheme = SettingsManager.getEffectiveIconTheme(category)
        val effectiveIconTheme = if (isCustomPack) {
            if (iconTheme == IconTheme.COLOURFULDUO) IconTheme.COLOURFULDUO else IconTheme.COLOURFUL
        } else iconTheme

        val isExempt = !file.isDirectory && (
            file.name.lowercase().endsWith(".pdf") || 
            file.name.lowercase().endsWith(".sh") || 
            file.name.lowercase().endsWith(".bash") || 
            file.name.lowercase().endsWith(".zsh")
        )

        val finalTint = if (!selected) {
            if (isExempt && effectiveIconTheme == IconTheme.COLOURFULDUO) {
                Color.Unspecified
            } else if (file.isDirectory) {
                when {
                    file.providerId == "virtual://gallery" || file.providerId.startsWith("virtual://gallery_album:") -> extendedColors.galleryIcon
                    file.providerId == "virtual://videos" || file.providerId.startsWith("virtual://videos_album:") -> extendedColors.videoIcon
                    file.providerId == "virtual://music" || file.providerId.startsWith("virtual://music/") || file.providerId.startsWith("virtual://music_album:") || file.mimeType == "album" ||
                            file.providerId.lowercase().let { it.endsWith(".m3u") || it.endsWith(".m3u8") || it.endsWith(".wpl") } -> MaterialTheme.colorScheme.primary
                    file.providerId == "virtual://recent" -> extendedColors.recentIcon
                    file.providerId == "virtual://downloads" -> extendedColors.downloadsIcon
                    file.providerId == "virtual://documents" -> extendedColors.documentsIcon
                    file.providerId == "virtual://games_manager" -> extendedColors.gameIcon
                    file.providerId == "virtual://recycle_bin" || file.absolutePath.contains("/.Trash") -> extendedColors.recycleBinIcon
                    file.parentId == "virtual://network_storages" || file.providerId.startsWith("network://") -> extendedColors.sidebarIcons
                    file.parentId == "virtual://games_manager" -> {
                        val isEmulator = EMULATOR_FOLDERS.any { file.name.contains(it, ignoreCase = true) }
                        when {
                            file.provider == com.troikoss.continuum_explorer.providers.SafProvider -> extendedColors.gameShortcutIcon
                            isEmulator -> extendedColors.recentIcon
                            else -> {
                                val customColor = SettingsManager.getFolderColor(file.providerId)
                                if (customColor != null) Color(customColor) else extendedColors.folderIcon
                            }
                        }
                    }
                    else -> {
                        val customColor = SettingsManager.getFolderColor(file.providerId)
                        if (customColor != null) Color(customColor) else extendedColors.folderIcon
                    }
                }
            } else {
                val name = file.name.lowercase()
                when {
                    name.endsWith(".zip") || name.endsWith(".rar") || name.endsWith(".7z") ||
                            name.endsWith(".tar") || name.endsWith(".gz") -> extendedColors.zipIcon
                    name.endsWith(".pdf") -> extendedColors.pdfIcon
                    name.endsWith(".xls") || name.endsWith(".xlsx") || name.endsWith(".ods") ||
                            name.endsWith(".csv") -> extendedColors.xlsIcon
                    name.endsWith(".doc") || name.endsWith(".docx") || name.endsWith(".odt") -> extendedColors.docxIcon
                    name.endsWith(".txt") -> extendedColors.txtIcon
                    name.endsWith(".sh") || name.endsWith(".bash") || name.endsWith(".zsh") -> extendedColors.terminalIcon
                    name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".ogg") ||
                            name.endsWith(".m4a") || name.endsWith(".flac") -> extendedColors.musicIcon
                    name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".avi") ||
                            name.endsWith(".mov") || name.endsWith(".webm") -> extendedColors.videoIcon
                    name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") ||
                            name.endsWith(".gif") || name.endsWith(".webp") || name.endsWith(".bmp") -> extendedColors.imageIcon
                    else -> extendedColors.filesIcon
                }
            }
        } else {
            tint
        }

        if (file.isDirectory) {
            val isAlbum = file.mimeType == "album" || file.providerId.startsWith("virtual://music_album:")
            val isLibraryAlbum = file.parentId == "virtual://gallery"

            if (isLibraryAlbum && effectiveIconTheme != IconTheme.MATERIAL) {
                Grid2x2FolderIcon(file, modifier, iconSize)
                return
            }

            if (isAlbum) {
                val isDuo = effectiveIconTheme == IconTheme.COLOURFULDUO
                Box(contentAlignment = Alignment.Center, modifier = modifier.size(iconSize)) {
                    SubcomposeAsyncImage(
                        model = file,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = contentScale,
                    ) {
                        if (painter.state is AsyncImagePainter.State.Success) {
                            SubcomposeAsyncImageContent()
                        } else {
                            val albumRes = if (isDuo) R.drawable.ic_music_album_duo else R.drawable.ic_music_album
                            Icon(
                                painter = rememberThemePainter(resId = albumRes),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                tint = finalTint
                            )
                        }
                    }
                }
                return
            }

            val isNetworkShortcut = file.parentId == "virtual://network_storages" || file.providerId.startsWith("network://")
            if (isNetworkShortcut) {
                Icon(
                    painter = rememberThemePainter(resId = R.drawable.ic_network_icon),
                    contentDescription = null,
                    modifier = modifier.size(iconSize),
                    tint = finalTint
                )
                return
            }

            val overlayRes = getOverlayIconRes(file)
            val rootCustomIconName = getRootFolderCustomIconName(file.name, file.providerId)
            val isDuo = effectiveIconTheme == IconTheme.COLOURFULDUO

            val rootCustomIcon = if (rootCustomIconName != null) {
                val baseName = rootCustomIconName
                val fullName = if (isDuo) "${baseName}_duo" else baseName
                var bmp = remember(fullName, pack) { ThemePackManager.getCustomIcon(fullName) }
                if (bmp == null && isDuo) {
                    bmp = remember(baseName, pack) { ThemePackManager.getCustomIcon(baseName) }
                }
                bmp
            } else null

            val customIconKey = SettingsManager.getFolderIcon(file.providerId)
            val customMaterialIcon = customIconKey?.let { com.troikoss.continuum_explorer.ui.theme.ThemeFolderIcons.getIcon(it) }

            if (effectiveIconTheme == IconTheme.MATERIAL) {
                Icon(
                    imageVector = customMaterialIcon ?: getIconForItem(file),
                    contentDescription = null,
                    modifier = modifier.size(iconSize),
                    tint = finalTint
                )
                return
            }

            Box(contentAlignment = Alignment.Center, modifier = modifier.size(iconSize)) {
                val isGameSave = file.parentId == "virtual://games_manager"
                var packageName = getPackageNameFromPath(file.providerId, strict = !isGameSave)

                if (packageName == null && isGameSave) {
                    val lowerName = file.name.lowercase()
                    val lowerPath = file.providerId.lowercase()
                    packageName = EMULATOR_PACKAGE_MAPPING.entries.find {
                        lowerName.contains(it.key.lowercase()) || lowerPath.contains("/${it.key.lowercase()}/")
                    }?.value
                }

                val isShowingAppIcon = packageName != null && effectiveIconTheme != IconTheme.MATERIAL

                if (rootCustomIcon != null) {
                    val iconTint = getRootFolderColor(rootCustomIconName!!, extendedColors, isDuo)
                    Icon(
                        painter = remember(rootCustomIcon) { BitmapPainter(rootCustomIcon.asImageBitmap()) },
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        tint = iconTint
                    )
                } else if (isShowingAppIcon) {
                    AppIcon(packageName, fallbackPainter = rememberThemePainter(resId = R.drawable.ic_nav_game_material), modifier = modifier, iconSize = iconSize, tint = finalTint)
                } else {
                    val providerPath = file.providerId.ifEmpty { file.absolutePath }
                    val isMusicVirtual = providerPath.startsWith("virtual://music") || providerPath.startsWith("virtual://music_album:")
                    val isPlaylistFile = providerPath.lowercase().let { it.endsWith(".m3u") || it.endsWith(".m3u8") || it.endsWith(".wpl") }

                    if (isMusicVirtual || isPlaylistFile) {
                        val musicIconTheme = SettingsManager.getEffectiveIconTheme(com.troikoss.continuum_explorer.managers.IconCategory.MUSIC)
                        if (musicIconTheme == IconTheme.MATERIAL) {
                            Icon(
                                imageVector = getIconForItem(file),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                tint = finalTint
                            )
                        } else {
                            val isMusicDuo = musicIconTheme == IconTheme.COLOURFULDUO
                            val musicRes = when {
                                providerPath.endsWith("/songs") -> if (isMusicDuo) R.drawable.ic_music_music_duo else R.drawable.ic_music_music
                                providerPath.endsWith("/albums") -> if (isMusicDuo) R.drawable.ic_music_album_duo else R.drawable.ic_music_album
                                providerPath.endsWith("/favourites") -> if (isMusicDuo) R.drawable.ic_music_favourite_duo else R.drawable.ic_music_favourite
                                providerPath.endsWith("/playlists") || isPlaylistFile -> if (isMusicDuo) R.drawable.ic_music_playlist_duo else R.drawable.ic_music_playlist
                                else -> if (isMusicDuo) R.drawable.ic_music_logo_duo else R.drawable.ic_music_logo
                            }
                            Icon(
                                painter = rememberThemePainter(resId = musicRes, category = com.troikoss.continuum_explorer.managers.IconCategory.MUSIC),
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                tint = finalTint
                            )
                        }
                    } else {
                        val baseFolderRes = if (isDuo) R.drawable.ic_folder_duo else R.drawable.ic_folder
                        Icon(
                            painter = rememberThemePainter(resId = baseFolderRes),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            tint = finalTint
                        )
                    }
                }

                if (customMaterialIcon != null && !isShowingAppIcon && rootCustomIcon == null) {
                    Icon(
                        imageVector = customMaterialIcon,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(0.40f).offset(y = iconSize * 0.1f),
                        tint = Color.White
                    )
                } else if (overlayRes != null && overlayRes != R.drawable.ic_nav_music && !isShowingAppIcon && rootCustomIcon == null) {
                    val finalOverlayRes = if (isDuo) {
                        when (overlayRes) {
                            R.drawable.ic_nav_gallery -> R.drawable.ic_nav_gallery_duo
                            R.drawable.ic_nav_recent -> R.drawable.ic_nav_recent_duo
                            R.drawable.ic_nav_downloads -> R.drawable.ic_nav_downloads_duo
                            R.drawable.ic_nav_documents -> R.drawable.ic_nav_documents_duo
                            R.drawable.ic_nav_game -> R.drawable.ic_nav_game_duo
                            R.drawable.ic_nav_trash -> R.drawable.ic_nav_trash_duo
                            R.drawable.ic_music_logo -> R.drawable.ic_music_logo
                            R.drawable.ic_storage -> R.drawable.ic_storage_duo
                            else -> overlayRes
                        }
                    } else overlayRes

                    Icon(
                        painter = rememberThemePainter(resId = finalOverlayRes),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(0.40f).offset(y = iconSize * 0.1f),
                        tint = Color.White.copy(alpha = 1f)
                    )
                }
            }
            return
        }



        val fallbackPainter = if (effectiveIconTheme == IconTheme.COLOURFUL || effectiveIconTheme == IconTheme.COLOURFULDUO) {
            rememberThemePainter(resId = getDrawableForItem(file, effectiveIconTheme), isDuoExempt = isExempt, category = category)
        } else {
            rememberVectorPainter(getIconForItem(file))
        }

        val name = file.name.lowercase()

        if (!file.isDirectory && isMimeTypePreviewable(file)) {
            when {
                name.endsWith(".pdf") -> PdfThumbnail(file, fallbackPainter, modifier, iconSize, finalTint)
                name.endsWith(".apk") -> ApkThumbnail(file, fallbackPainter, modifier, iconSize, finalTint)
                name.endsWith(".txt") -> TextFilePreview(file, fallbackPainter, modifier, iconSize, finalTint, isDetailView)
                else -> {
                    val context = LocalContext.current
                    val thumbFile = remember(file) { DiskCache.getCacheFile(context, file) }
                    var hasDiskThumb by remember(file) { mutableStateOf(thumbFile.exists()) }

                    val request = remember(file, hasDiskThumb) {
                        val data: Any = if (hasDiskThumb) thumbFile else (if (isAudio || file.provider.capabilities.isRemote) file else (file.documentFileRef?.uri ?: file.fileRef?.absolutePath ?: file))
                        ImageRequest.Builder(context)
                            .data(data)
                            .crossfade(true)
                            .apply {
                                if (file.provider.capabilities.isRemote && !hasDiskThumb) {
                                    listener(
                                        onSuccess = { _, result ->
                                            val bitmap = drawableToBitmap(result.drawable)
                                            saveBitmapToCache(bitmap, thumbFile)
                                        }
                                    )
                                }
                            }
                            .build()
                    }

                    SubcomposeAsyncImage(
                        model = request,
                        contentDescription = null,
                        modifier = modifier,
                        contentScale = contentScale,
                    ) {
                        if (painter.state is AsyncImagePainter.State.Success) {
                            SubcomposeAsyncImageContent()
                        } else {
                            val painterToUse = if (isAudio) {
                                val audioRes = if (effectiveIconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_music_music_duo else R.drawable.ic_music_music
                                rememberThemePainter(resId = audioRes, category = com.troikoss.continuum_explorer.managers.IconCategory.MUSIC)
                            } else fallbackPainter
                            if (finalTint == Color.Unspecified) {
                                androidx.compose.foundation.Image(painter = painterToUse, contentDescription = null, modifier = Modifier.size(iconSize))
                            } else {
                                Icon(painter = painterToUse, contentDescription = null, modifier = Modifier.size(iconSize), tint = finalTint)
                            }
                        }
                    }
                }
            }
        } else {
            val painterToUse = if (isAudio) {
                val audioRes = if (effectiveIconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_music_music_duo else R.drawable.ic_music_music
                rememberThemePainter(resId = audioRes, category = com.troikoss.continuum_explorer.managers.IconCategory.MUSIC)
            } else fallbackPainter
            if (finalTint == Color.Unspecified) {
                androidx.compose.foundation.Image(
                    painter = painterToUse,
                    contentDescription = null,
                    modifier = modifier.size(iconSize)
                )
            } else {
                Icon(
                    painter = painterToUse,
                    contentDescription = null,
                    modifier = modifier.size(iconSize),
                    tint = finalTint
                )
            }
        }
    }

    // --- Icon Logic ---

    /**
     * Returns the appropriate icon for a given UniversalFile.
     */
    fun getIconForItem(file: UniversalFile): ImageVector {
        if (file.isDirectory) {
            val customIconKey = SettingsManager.getFolderIcon(file.providerId)
            val customIconVector = customIconKey?.let { com.troikoss.continuum_explorer.ui.theme.ThemeFolderIcons.getIcon(it) }
            if (customIconVector != null) return customIconVector

            val isFav = file.name.equals("Favourites", ignoreCase = true) || file.providerId.contains("favourites", ignoreCase = true)
            return when {
                file.providerId == "virtual://recent" -> Icons.Default.History
                file.providerId == "virtual://documents" -> Icons.Default.Description
                file.providerId == "virtual://archives" -> Icons.Default.FolderZip
                file.providerId == "virtual://apks" -> Icons.Default.Android
                file.providerId == "virtual://gallery" || file.providerId.startsWith("virtual://gallery_album:") -> Icons.Default.Collections
                file.providerId == "virtual://music" -> Icons.Default.MusicNote
                file.providerId == "virtual://music/songs" -> Icons.Default.MusicNote
                file.providerId == "virtual://music/albums" -> Icons.Default.Album
                file.providerId == "virtual://music/favourites" -> Icons.Default.Star
                file.providerId == "virtual://music/playlists" -> Icons.AutoMirrored.Filled.PlaylistPlay
                file.providerId.lowercase().let { it.endsWith(".m3u") || it.endsWith(".m3u8") || it.endsWith(".wpl") } -> Icons.AutoMirrored.Filled.PlaylistPlay
                file.providerId.startsWith("virtual://music_album:") -> Icons.Default.MusicNote
                file.providerId == "virtual://recycle_bin" || file.absolutePath.contains("/.Trash") -> Icons.Default.Delete
                file.parentId == "virtual://games_manager" -> Icons.AutoMirrored.Filled.ListAlt
                isFav -> Icons.Default.Star
                else -> Icons.Default.Folder
            }
        }
        if (file.mimeType?.startsWith("audio/") == true) return Icons.Default.AudioFile
        return getIconByFileName(file.name)
    }

    /**
     * Internal helper to determine icon based on file extension.
     */
    private fun getIconByFileName(fileName: String): ImageVector {
        val name = fileName.lowercase()
        return when {
            // Archives
            name.endsWith(".zip") || name.endsWith(".rar") || name.endsWith(".7z") ||
                    name.endsWith(".tar") || name.endsWith(".gz") -> Icons.Default.FolderZip

            // Images
            name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") ||
                    name.endsWith(".gif") || name.endsWith(".webp") || name.endsWith(".bmp") -> Icons.Default.Image

            // Videos
            name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".avi") ||
                    name.endsWith(".mov") || name.endsWith(".webm") -> Icons.Default.VideoFile

            // Audio
            name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".ogg") ||
                    name.endsWith(".m4a") || name.endsWith(".flac") -> Icons.Default.AudioFile

            // Documents
            name.endsWith(".pdf") -> Icons.Default.PictureAsPdf
            name.endsWith(".csv") || name.endsWith(".xls") || name.endsWith(".xlsx") ||
                    name.endsWith(".ods") -> Icons.AutoMirrored.Filled.ListAlt
            name.endsWith(".txt") || name.endsWith(".doc") || name.endsWith(".docx") ||
                    name.endsWith(".odt") -> Icons.Default.Description
            name.endsWith(".ppt") || name.endsWith(".pptx") || name.endsWith(".odp") -> Icons.Default.Slideshow

            name.endsWith(".apk") -> Icons.Default.Android
            name.endsWith(".sh") -> Icons.Default.Terminal

            // Default file icon
            else -> Icons.AutoMirrored.Filled.InsertDriveFile
        }
    }

    /**
     * Internal helper to determine drawable based on file extension for COLOURFUL theme.
     */
    fun getDrawableForItem(file: UniversalFile, iconTheme: IconTheme = IconTheme.COLOURFUL): Int {
        val isDuo = iconTheme == IconTheme.COLOURFULDUO
        if (file.isDirectory) {
            return when {
                file.providerId == "virtual://gallery" || file.providerId.startsWith("virtual://gallery_album:") -> if (isDuo) R.drawable.ic_nav_gallery_duo else R.drawable.ic_nav_gallery
                file.providerId == "virtual://music" -> if (isDuo) R.drawable.ic_music_logo_duo else R.drawable.ic_music_logo
                file.providerId == "virtual://music/songs" -> if (isDuo) R.drawable.ic_music_music_duo else R.drawable.ic_music_music
                file.providerId == "virtual://music/albums" -> if (isDuo) R.drawable.ic_music_album_duo else R.drawable.ic_music_album
                file.providerId == "virtual://music/favourites" -> if (isDuo) R.drawable.ic_music_favourite_duo else R.drawable.ic_music_favourite
                file.providerId == "virtual://music/playlists" -> if (isDuo) R.drawable.ic_music_playlist_duo else R.drawable.ic_music_playlist
                file.providerId.lowercase().let { it.endsWith(".m3u") || it.endsWith(".m3u8") || it.endsWith(".wpl") } -> if (isDuo) R.drawable.ic_music_playlist_duo else R.drawable.ic_music_playlist
                file.providerId.startsWith("virtual://music_album:") || file.mimeType == "album" -> if (isDuo) R.drawable.ic_music_album_duo else R.drawable.ic_music_album
                file.providerId == "virtual://recent" -> if (isDuo) R.drawable.ic_nav_recent_duo else R.drawable.ic_nav_recent
                file.providerId == "virtual://downloads" -> if (isDuo) R.drawable.ic_nav_downloads_duo else R.drawable.ic_nav_downloads
                file.providerId == "virtual://documents" -> if (isDuo) R.drawable.ic_nav_documents_duo else R.drawable.ic_nav_documents
                file.providerId == "virtual://archives" -> if (isDuo) R.drawable.ic_zip_duo else R.drawable.ic_zip
                file.providerId == "virtual://apks" -> R.drawable.ic_android_logo
                file.providerId == "virtual://network_storages" -> R.drawable.ic_network_home
                file.parentId == "virtual://network_storages" || file.providerId.startsWith("network://") -> R.drawable.ic_network_icon
                file.providerId == "virtual://games_manager" -> if (isDuo) R.drawable.ic_nav_game_duo else R.drawable.ic_nav_game
                file.parentId == "virtual://games_manager" -> if (isDuo) R.drawable.ic_nav_game_duo else R.drawable.ic_nav_game
                file.providerId == "virtual://recycle_bin" || (file.fileRef?.absolutePath ?: "").contains("/.Trash") -> if (isDuo) R.drawable.ic_nav_trash_duo else R.drawable.ic_nav_trash
                else -> if (isDuo) R.drawable.ic_folder_duo else R.drawable.ic_folder
            }
        }
        if (file.mimeType?.startsWith("audio/") == true) {
            return if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_music_music_duo else R.drawable.ic_music_music
        }
        return getDrawableByFileName(file.name, iconTheme)
    }

    /**
     * Internal helper to determine drawable based on file extension for COLOURFUL theme.
     */
    fun getDrawableByFileName(fileName: String, iconTheme: IconTheme = IconTheme.COLOURFUL): Int {
        val name = fileName.lowercase()
        return when {
            // Archives
            name.endsWith(".zip") || name.endsWith(".rar") || name.endsWith(".7z") ||
                    name.endsWith(".tar") || name.endsWith(".gz") -> if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_zip_duo else R.drawable.ic_zip

            // Documents
            name.endsWith(".pdf") -> if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_pdf_duo else R.drawable.ic_pdf
            name.endsWith(".xls") || name.endsWith(".xlsx") || name.endsWith(".ods") || name.endsWith(
                ".csv"
            ) -> if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_xls_duo else R.drawable.ic_xls

            name.endsWith(".doc") || name.endsWith(".docx") || name.endsWith(".odt") -> if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_docx_duo else R.drawable.ic_docx
            name.endsWith(".txt") -> if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_txt_duo else R.drawable.ic_txt
            name.endsWith(".sh") -> if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_terminal_duo else R.drawable.ic_terminal
            name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".ogg") ||
                    name.endsWith(".flac") -> if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_music_music_duo else R.drawable.ic_music_music
            name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".avi") ||
                    name.endsWith(".mov") || name.endsWith(".webm") -> if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_video_duo else R.drawable.ic_video
            name.endsWith(".m4a") -> if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_audio_rec_duo else R.drawable.ic_audio_rec

            // Default file icon
            else -> if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_file_duo else R.drawable.ic_file
        }
    }

    fun getOverlayIconRes(file: UniversalFile): Int? {
        val internalRoot = android.os.Environment.getExternalStorageDirectory().absolutePath
        val rootId = file.provider.rootId()
        val isRoot = file.parentId == rootId || file.parentId == internalRoot ||
                (file.providerId.startsWith("webdav://") && file.parentId != null && file.parentId!!.endsWith("//"))
        val isVirtual = file.providerId.startsWith("virtual://")
        val isGameSaveItem = file.parentId == "virtual://games_manager"

        // Only show overlays if the folder is in a storage root or is a virtual library item
        if (!isRoot && !isVirtual && !file.absolutePath.contains("/.trash") && !isGameSaveItem) {
            return null
        }
        if (file.providerId == "virtual://games_manager" || isGameSaveItem) return R.drawable.ic_nav_game
        return getOverlayIconRes(file.name, file.providerId, file.providerId)
    }

    fun getOverlayIconRes(name: String, path: String, providerId: String = ""): Int? {
        val lName = name.lowercase()
        val lPath = path.replace("\\", "/").lowercase()
        val lProviderId = providerId.lowercase()

        // 1. Virtual providers always get their icons
        if (lProviderId.startsWith("virtual://") || lPath.startsWith("virtual://")) {
            return when {
                lPath.contains("recent") -> R.drawable.ic_nav_recent
                lPath.contains("gallery") -> R.drawable.ic_nav_gallery
                //lPath.contains("music") -> R.drawable.ic_nav_music
                lPath.contains("downloads") -> R.drawable.ic_nav_downloads
                lPath.contains("documents") -> R.drawable.ic_nav_documents
                lPath.contains("archives") -> R.drawable.ic_zip
                lPath.contains("apks") -> R.drawable.ic_android_logo
                lPath.contains("network_storages") -> R.drawable.ic_network_home
                lPath.contains("games_manager") -> R.drawable.ic_nav_game
                lPath.contains("trash") || lPath.contains("recycle_bin") -> R.drawable.ic_nav_trash
                else -> null
            }
        }

        // 2. Exception for .trash which we always want to show if it matches
        if (lPath.endsWith("/.trash") || lPath.contains("/.trash/")) return R.drawable.ic_nav_trash

        // 3. Determine if we are at a "root" level for various providers
        val internalRoot = android.os.Environment.getExternalStorageDirectory().absolutePath.replace("\\", "/").lowercase()

        val isDirectChildOfInternalRoot = lPath.startsWith("$internalRoot/") &&
                !lPath.substring(internalRoot.length + 1).contains('/')

        val isDirectChildOfStorageRoot = lPath.startsWith("/storage/") && !lPath.startsWith(internalRoot) &&
                lPath.substring(9).let { it.contains('/') && !it.substringAfter('/').contains('/') }

        // SAF, Network (WebDAV, FTP, SMB, etc.), Archives
        val isRemoteOrVirtualRoot = when {
            lProviderId.startsWith("webdav://") -> {
                val pathPart = lProviderId.substringAfter("://").substringAfter("/", "")
                pathPart.isNotEmpty() && !pathPart.trimEnd('/').contains('/')
            }
            lProviderId.startsWith("ftp://") || lProviderId.startsWith("sftp://") || lProviderId.startsWith("smb://") -> {
                val pathPart = lProviderId.substringAfter("://").substringAfter("/", "")
                pathPart.isNotEmpty() && !pathPart.trimEnd('/').contains('/')
            }
            lProviderId.startsWith("content://") -> {
                // For SAF, if there's no parent-like structure in the ID, it's likely a root child
                !lProviderId.substringAfterLast("%2f", "").contains("%2f") &&
                        !lProviderId.substringAfterLast("/", "").contains("/")
            }
            else -> false
        }

        // 4. Restrict to root directory as requested
        if (!isDirectChildOfInternalRoot && !isDirectChildOfStorageRoot && !isRemoteOrVirtualRoot) return null

        // 5. Root folders get their overlays
        return when {
            lName == "documents" || lPath.endsWith("/documents") -> R.drawable.ic_documents_logo
            lName == "download" || lName == "downloads" || lPath.endsWith("/download") || lPath.endsWith("/downloads") -> R.drawable.ic_download_logo
            lName == "dcim" || lPath.endsWith("/dcim") || lName == "camera" || lPath.endsWith("/camera") -> R.drawable.ic_camera_logo
            lName == "pictures" || lPath.endsWith("/pictures") || lName == "photos" || lPath.endsWith("/photos") || lName == "screenshots" || lPath.endsWith("/screenshots") -> R.drawable.ic_gallery_logo
            lName == "music" || lPath.endsWith("/music") -> R.drawable.ic_music_logo
            lName == "android" || lPath.endsWith("/android") -> R.drawable.ic_android_logo
            else -> null
        }
    }

    private fun getRootFolderCustomIconName(name: String, path: String): String? {
        val lName = name.lowercase()
        val lPath = path.replace("\\", "/").lowercase()

        val internalRoot = android.os.Environment.getExternalStorageDirectory().absolutePath.replace("\\", "/").lowercase()
        val isRoot = (lPath.startsWith("$internalRoot/") && !lPath.substring(internalRoot.length + 1).contains('/')) ||
                (lPath.startsWith("/storage/") && !lPath.startsWith(internalRoot) && lPath.substring(9).let { it.contains('/') && !it.substringAfter('/').contains('/') })

        if (!isRoot) return null

        return when {
            lName == "documents" || lPath.endsWith("/documents") -> "ic_documents_folder"
            lName == "download" || lName == "downloads" || lPath.endsWith("/download") || lPath.endsWith("/downloads") -> "ic_download_folder"
            lName == "android" || lPath.endsWith("/android") -> "ic_android_folder"
            lName == "dcim" || lPath.endsWith("/dcim") || lName == "camera" || lPath.endsWith("/camera") -> "ic_dcim_folder"
            lName == "pictures" || lPath.endsWith("/pictures") || lName == "photos" || lPath.endsWith("/photos") || lName == "screenshots" || lPath.endsWith("/screenshots") -> "ic_pictures_folder"
            lName == "music" || lPath.endsWith("/music") -> "ic_music_folder"
            lName == "movies" || lName == "video" || lName == "videos" || lPath.endsWith("/movies") || lPath.endsWith("/video") || lPath.endsWith("/videos") -> "ic_video_folder"
            else -> null
        }
    }


    fun isMimeTypePreviewable(file: UniversalFile): Boolean {
        val name = file.name.lowercase()
        return PREVIEWABLE_EXTENSIONS.any { name.endsWith(it) } || file.mimeType?.startsWith("audio/") == true
    }

    private val PREVIEWABLE_EXTENSIONS = setOf(
        ".jpg", ".jpeg", ".png", ".gif", ".webp", ".bmp",
        ".mp4", ".mkv", ".avi", ".pdf", ".apk", ".txt",
        ".mp3", ".wav", ".ogg", ".m4a", ".flac"
    )

    // --- Internal Thumbnail Helpers ---

    @Composable
    fun Grid2x2FolderIcon(
        folder: UniversalFile,
        modifier: Modifier = Modifier,
        iconSize: Dp
    ) {
        var previewFiles by remember(folder) {
            mutableStateOf<List<UniversalFile>>(emptyList())
        }

        LaunchedEffect(folder) {
            withContext(Dispatchers.IO) {
                val files = when {
                    folder.fileRef != null ->
                        folder.fileRef!!.listFiles()?.asSequence()?.map { it.toUniversal() }
                            ?.filter { !it.isDirectory && isMimeTypePreviewable(it) && !it.name.lowercase().endsWith(".txt") }
                            ?.take(4)?.toList()
                    folder.documentFileRef != null ->
                        folder.documentFileRef!!.listFiles().asSequence().map { it.toUniversal() }
                            .filter { !it.isDirectory && isMimeTypePreviewable(it) && !it.name.lowercase().endsWith(".txt") }
                            .take(4).toList()
                    else -> try {
                        folder.provider.listChildren(folder.providerId)
                            .filter { !it.isDirectory && isMimeTypePreviewable(it) && !it.name.lowercase().endsWith(".txt") }
                            .take(4)
                    } catch (_: Exception) { null }
                } ?: emptyList()
                previewFiles = files
            }
        }

        val placeholderColor = Color.Black.copy(alpha = 0.3f)

        Box(modifier = modifier.size(iconSize).clip(RoundedCornerShape(8.dp))) {
            Column {
                Row(modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.weight(1f).fillMaxSize().padding(0.5.dp).background(placeholderColor)) {
                        previewFiles.getOrNull(0)?.let { FileThumbnail(it, Modifier.fillMaxSize(), iconSize / 2, contentScale = ContentScale.Crop) }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxSize().padding(0.5.dp).background(placeholderColor)) {
                        previewFiles.getOrNull(1)?.let { FileThumbnail(it, Modifier.fillMaxSize(), iconSize / 2, contentScale = ContentScale.Crop) }
                    }
                }
                Row(modifier = Modifier.weight(1f)) {
                    Box(modifier = Modifier.weight(1f).fillMaxSize().padding(0.5.dp).background(placeholderColor)) {
                        previewFiles.getOrNull(2)?.let { FileThumbnail(it, Modifier.fillMaxSize(), iconSize / 2, contentScale = ContentScale.Crop) }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxSize().padding(0.5.dp).background(placeholderColor)) {
                        previewFiles.getOrNull(3)?.let { FileThumbnail(it, Modifier.fillMaxSize(), iconSize / 2, contentScale = ContentScale.Crop) }
                    }
                }
            }
        }
    }

    private val folderPreviewCache = android.util.LruCache<String, java.util.Optional<UniversalFile>>(256)

    @Composable
    fun FolderPreview(
        folder: UniversalFile,
        thumbSize: Dp,
        modifier: Modifier = Modifier,
    ) {
        if (!folder.isDirectory) return

        // Skip previews for folders in the root of internal storage, library albums (which use 2x2 grids), or those with custom overlays
        val internalRoot = android.os.Environment.getExternalStorageDirectory().absolutePath
        if (folder.parentId == internalRoot || folder.parentId == "virtual://gallery" || folder.parentId == "virtual://videos" || getOverlayIconRes(folder) != null) return

        val cacheKey = "${folder.provider.kind}:${folder.absolutePath}"
        var previewFile by remember(folder) {
            mutableStateOf(folderPreviewCache[cacheKey]?.orElse(null))
        }

        LaunchedEffect(folder) {
            if (folderPreviewCache[cacheKey] != null) return@LaunchedEffect
            withContext(Dispatchers.IO) {
                val found = when {
                    folder.fileRef != null ->
                        folder.fileRef!!.listFiles()?.asSequence()?.map { it.toUniversal() }
                            ?.find { !it.isDirectory && isMimeTypePreviewable(it) && !it.name.lowercase().endsWith(".txt") }
                    folder.documentFileRef != null ->
                        folder.documentFileRef!!.listFiles().asSequence().map { it.toUniversal() }
                            .find { !it.isDirectory && isMimeTypePreviewable(it) && !it.name.lowercase().endsWith(".txt") }
                    else -> try {
                        folder.provider.listChildren(folder.providerId)
                            .find { !it.isDirectory && isMimeTypePreviewable(it) && !it.name.lowercase().endsWith(".txt") }
                    } catch (_: Exception) { null }
                }
                folderPreviewCache.put(cacheKey, java.util.Optional.ofNullable(found))
                previewFile = found
            }
        }

        Box(modifier = modifier) {
            previewFile?.let { file ->
                FileThumbnail(
                    file = file,
                    modifier = Modifier.size(thumbSize),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }

    @Composable
    private fun PdfThumbnail(
        file: UniversalFile,
        fallbackPainter: Painter,
        modifier: Modifier = Modifier,
        iconSize: Dp,
        tint: Color = MaterialTheme.colorScheme.primary
    ) {
        val context = LocalContext.current
        val thumbFile = remember(file) { DiskCache.getCacheFile(context, file) }
        var isReady by remember(file) { mutableStateOf(thumbFile.exists()) }

        LaunchedEffect(file) {
            if (!thumbFile.exists()) {
                withContext(Dispatchers.IO) { renderPdfThumbnail(context, file, thumbFile) }
                isReady = true
            }
        }

        ThumbnailImage(isReady, thumbFile, fallbackPainter, modifier, iconSize, tint)
    }

    @Composable
    private fun ApkThumbnail(
        file: UniversalFile,
        fallbackPainter: Painter,
        modifier: Modifier,
        iconSize: Dp,
        tint: Color
    ) {
        val context = LocalContext.current
        val thumbFile = remember(file) { DiskCache.getCacheFile(context, file) }
        var isReady by remember(file) { mutableStateOf(thumbFile.exists()) }

        LaunchedEffect(file) {
            if (!thumbFile.exists()) {
                withContext(Dispatchers.IO) { renderApkThumbnail(context, file, thumbFile) }
                isReady = true
            }
        }

        ThumbnailImage(isReady, thumbFile, fallbackPainter, modifier, iconSize, tint)
    }

    @Composable
    private fun ThumbnailImage(isReady: Boolean, thumbFile: File, fallbackPainter: Painter, modifier: Modifier, iconSize: Dp, tint: Color) {
        if (isReady && thumbFile.exists()) {
            SubcomposeAsyncImage(
                model = thumbFile,
                contentDescription = null,
                modifier = modifier,
                contentScale = ContentScale.Fit,
            ) {
                if (painter.state is AsyncImagePainter.State.Success) {
                    SubcomposeAsyncImageContent()
                } else {
                    if (tint == Color.Unspecified) {
                        androidx.compose.foundation.Image(painter = fallbackPainter, contentDescription = null, modifier = Modifier.size(iconSize))
                    } else {
                        Icon(painter = fallbackPainter, contentDescription = null, modifier = Modifier.size(iconSize), tint = tint)
                    }
                }
            }
        } else {
            if (tint == Color.Unspecified) {
                androidx.compose.foundation.Image(painter = fallbackPainter, contentDescription = null, modifier = Modifier.size(iconSize))
            } else {
                Icon(painter = fallbackPainter, contentDescription = null, modifier = Modifier.size(iconSize), tint = tint)
            }
        }
    }

    @Composable
    private fun TextFilePreview(
        file: UniversalFile,
        fallbackPainter: Painter,
        modifier: Modifier,
        iconSize: Dp,
        tint: Color,
        isDetailView: Boolean
    ) {
        var textSnippet by remember(file) { mutableStateOf("") }

        LaunchedEffect(file) {
            textSnippet = withContext(Dispatchers.IO) {
                try {
                    val stream = try { file.provider.openInput(file.providerId) } catch (_: Exception) { null }
                    stream?.use { it.bufferedReader().use { reader ->
                        val buffer = CharArray(300)
                        val length = reader.read(buffer)
                        if (length > 0) String(buffer, 0, length) else ""
                    } } ?: ""
                } catch (e: Exception) { "" }
            }
        }

        if (isDetailView && textSnippet.isNotEmpty()) {
            Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.extraSmall) {
                Text(
                    text = textSnippet,
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(4.dp),
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Icon(painter = fallbackPainter, contentDescription = null, modifier = modifier.size(iconSize), tint = tint)
        }
    }

    @Composable
    fun AppIcon(
        packageName: String,
        fallbackPainter: Painter,
        modifier: Modifier = Modifier,
        iconSize: Dp,
        tint: Color
    ) {
        val context = LocalContext.current
        var appIcon by remember(packageName) { mutableStateOf<Drawable?>(null) }

        LaunchedEffect(packageName) {
            withContext(Dispatchers.IO) {
                try {
                    val pm = context.packageManager
                    appIcon = pm.getApplicationIcon(packageName)
                } catch (e: Exception) { }
            }
        }

        if (appIcon != null) {
            androidx.compose.foundation.Image(
                painter = coil.compose.rememberAsyncImagePainter(appIcon),
                contentDescription = null,
                modifier = modifier.size(iconSize)
            )
        } else {
            Icon(painter = fallbackPainter, contentDescription = null, modifier = modifier.size(iconSize), tint = tint)
        }
    }

    // --- Rendering Logic ---
    private suspend fun renderPdfThumbnail(context: Context, file: UniversalFile, thumbFile: File) {
        var cachedFileToDelete: File? = null
        var success = false
        try {
            val pfd = when {
                file.documentFileRef != null ->
                    context.contentResolver.openFileDescriptor(file.documentFileRef!!.uri, "r")
                file.fileRef != null ->
                    ParcelFileDescriptor.open(file.fileRef, ParcelFileDescriptor.MODE_READ_ONLY)
                else -> {
                    val cached = RemoteCache.cache(context, file)
                    cachedFileToDelete = cached
                    ParcelFileDescriptor.open(cached, ParcelFileDescriptor.MODE_READ_ONLY)
                }
            }
            pfd?.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    if (renderer.pageCount > 0) {
                        renderer.openPage(0).use { page ->
                            val scale = 0.1f
                            val targetWidth = (page.width * scale).toInt().coerceIn(1, 512)
                            val targetHeight = (page.height * scale).toInt().coerceIn(1, 512)
                            val bmp = createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                            try {
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                saveBitmapToCache(bmp, thumbFile)
                                success = true
                            } finally {
                                bmp.recycle()
                            }
                        }
                    }
                }
            }
        } catch (t: Throwable) {
            t.printStackTrace()
        } finally {
            if (!success && thumbFile.exists()) {
                thumbFile.delete()
            }
            cachedFileToDelete?.delete()
        }
    }

    private suspend fun renderApkThumbnail(context: Context, file: UniversalFile, thumbFile: File) {
        var cachedFileToDelete: File? = null
        try {
            val apkPath = when {
                file.fileRef != null -> file.fileRef!!.absolutePath
                file.provider.capabilities.isRemote -> {
                    val cached = RemoteCache.cache(context, file)
                    cachedFileToDelete = cached
                    cached.absolutePath
                }
                else -> return
            }
            val pm = context.packageManager
            val info = pm.getPackageArchiveInfo(apkPath, 0)
            info?.applicationInfo?.let { appInfo ->
                appInfo.sourceDir = apkPath
                appInfo.publicSourceDir = apkPath
                saveBitmapToCache(drawableToBitmap(appInfo.loadIcon(pm)), thumbFile)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            cachedFileToDelete?.delete()
        }
    }

    private fun saveBitmapToCache(bitmap: Bitmap, file: File) {
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
    }

    // --- Utilities ---

    fun getPackageNameFromPath(path: String, strict: Boolean = true): String? {
        val separators = charArrayOf('/', '\\')
        val segments = path.split(*separators).filter { it.isNotEmpty() }

        var dataIndex = -1
        for (i in 1 until segments.size) {
            val segment = segments[i]
            if (segment.equals("data", ignoreCase = true) || segment.equals("obb", ignoreCase = true)) {
                val prev = segments[i - 1]
                // Handle both standard paths and SAF URIs (which might have primary:Android)
                if (prev.equals("android", ignoreCase = true) || prev.endsWith(":android", ignoreCase = true)) {
                    dataIndex = i
                }
            }
        }

        if (dataIndex != -1 && dataIndex + 1 < segments.size) {
            if (strict && dataIndex + 1 != segments.size - 1) {
                return null
            }
            val potentialPackage = segments[dataIndex + 1]
            // Package names usually have at least one dot and don't start with it
            if (potentialPackage.contains(".") && !potentialPackage.startsWith(".")) {
                return potentialPackage
            }
        }
        return null
    }

    fun getAppName(context: Context, packageName: String): String? {
        return try {
            val pm = context.packageManager
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(info).toString()
        } catch (_: Exception) {
            null
        }
    }

    fun getFolderBitmap(context: Context, path: String, name: String): Bitmap {
        val iconTheme = SettingsManager.getEffectiveIconTheme(com.troikoss.continuum_explorer.managers.IconCategory.FILES_FOLDERS)
        val folderRes = if (iconTheme == IconTheme.COLOURFULDUO) R.drawable.ic_folder_duo else R.drawable.ic_folder
        val overlayRes = getOverlayIconRes(name, path, "")

        val folderColor = when (iconTheme) {
            IconTheme.COLOURFUL, IconTheme.COLOURFULDUO -> SettingsManager.defaultFolderColor.value.toInt()
            else -> android.graphics.Color.DKGRAY
        }

        val size = 128
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Draw folder
        val folderDrawable = androidx.core.content.ContextCompat.getDrawable(context, folderRes)
        folderDrawable?.let {
            it.setTint(folderColor)
            it.setBounds(0, 0, size, size)
            it.draw(canvas)
        }

        // Draw overlay
        if (overlayRes != null && iconTheme != IconTheme.MATERIAL) {
                    val finalOverlayRes = if (iconTheme == IconTheme.COLOURFULDUO) {
                when (overlayRes) {
                    R.drawable.ic_nav_gallery -> R.drawable.ic_nav_gallery_duo
                    R.drawable.ic_nav_recent -> R.drawable.ic_nav_recent_duo
                    R.drawable.ic_nav_downloads -> R.drawable.ic_nav_downloads_duo
                    R.drawable.ic_nav_documents -> R.drawable.ic_nav_documents_duo
                    R.drawable.ic_nav_trash -> R.drawable.ic_nav_trash_duo
                    R.drawable.ic_music_logo -> R.drawable.ic_music_logo_duo
                    R.drawable.ic_storage -> R.drawable.ic_storage_duo
                    else -> overlayRes
                }
            } else overlayRes

            val overlayDrawable = androidx.core.content.ContextCompat.getDrawable(context, finalOverlayRes)
            overlayDrawable?.let {
                it.setTint(android.graphics.Color.WHITE)
                val overlaySize = (size * 0.40f).toInt()
                val x = (size - overlaySize) / 2
                val y = (size - overlaySize) / 2 + (size * 0.1f).toInt()
                it.setBounds(x, y, x + overlaySize, y + overlaySize)
                it.draw(canvas)
            }
        }

        return bitmap
    }

    suspend fun getFileBitmap(context: Context, file: UniversalFile): Bitmap = withContext(Dispatchers.IO) {
        getThumbnailBitmap(context, file) ?: getIconForItem(file).toBitmap(sizePx = 96)
    }

    suspend fun getShortcutIconBitmap(context: Context, item: UniversalFile): Bitmap = withContext(Dispatchers.IO) {
        val xxx = if (item.isDirectory) {
            val lName = item.name.lowercase()
            val lPath = (item.fileRef?.absolutePath ?: item.documentFileRef?.uri?.toString() ?: "").lowercase()
            when {
                lName.contains("doc") || lPath.endsWith("/documents") -> "documents"
                lName.contains("download") || lPath.endsWith("/download") || lPath.endsWith("/downloads") -> "downloads"
                lName.contains("music") || lPath.endsWith("/music") -> "music"
                lName.contains("picture") || lName.contains("photo") || lName.contains("dcim") -> "gallery"
                lName.contains("archive") || lPath.endsWith("/archives") -> "zip"
                lName.contains("trash") || lPath.endsWith("/trash") || lPath.endsWith("/recycle_bin") -> "trash"
                lName.contains("apk") || lPath.endsWith("/apks") -> "apk"
                lName.contains("game") || lPath.endsWith("/games_manager") -> "game"
                else -> "folder"
            }
        } else {
            val name = item.name.lowercase()
            val ext = name.substringAfterLast('.', "")
            if (ext.isNotEmpty()) {
                val resId = context.resources.getIdentifier("ic_sh_$ext", "drawable", context.packageName)
                if (resId != 0) {
                    val drawable = ContextCompat.getDrawable(context, resId)
                    if (drawable != null) return@withContext drawableToBitmap(drawable)
                }
            }
            when {
                name.endsWith(".zip") || name.endsWith(".rar") || name.endsWith(".7z") ||
                        name.endsWith(".tar") || name.endsWith(".gz") -> "zip"
                name.endsWith(".pdf") -> "pdf"
                name.endsWith(".xls") || name.endsWith(".xlsx") || name.endsWith(".ods") || name.endsWith(".csv") -> "xls"
                name.endsWith(".doc") || name.endsWith(".docx") || name.endsWith(".odt") -> "docx"
                name.endsWith(".txt") -> "txt"
                name.endsWith(".sh") -> "sh"
                name.endsWith(".mp3") || name.endsWith(".wav") || name.endsWith(".ogg") || name.endsWith(".flac") || name.endsWith(".m4a") -> "audio"
                name.endsWith(".mp4") || name.endsWith(".mkv") || name.endsWith(".avi") || name.endsWith(".mov") || name.endsWith(".webm") -> "video"
                name.endsWith(".jpg") || name.endsWith(".jpeg") || name.endsWith(".png") || name.endsWith(".webp") -> "image"
                name.endsWith(".apk") -> "apk"
                else -> "file"
            }
        }

        val resId = context.resources.getIdentifier("ic_sh_$xxx", "drawable", context.packageName)
        if (resId != 0) {
            val drawable = ContextCompat.getDrawable(context, resId)
            if (drawable != null) return@withContext drawableToBitmap(drawable)
        }

        return@withContext getFileBitmap(context, item)
    }

    private suspend fun getThumbnailBitmap(context: Context, file: UniversalFile): Bitmap? = withContext(Dispatchers.IO) {
        if (file.isDirectory) return@withContext null

        val thumbFile = DiskCache.getCacheFile(context, file)

        // Early return if already cached on disk
        if (thumbFile.exists()) {
            return@withContext BitmapFactory.decodeFile(thumbFile.absolutePath)
        }

        val name = file.name.lowercase()
        when {
            name.endsWith(".pdf") -> {
                renderPdfThumbnail(context, file, thumbFile)
                if (thumbFile.exists()) return@withContext BitmapFactory.decodeFile(thumbFile.absolutePath)
            }
            name.endsWith(".apk") -> {
                renderApkThumbnail(context, file, thumbFile)
                if (thumbFile.exists()) return@withContext BitmapFactory.decodeFile(thumbFile.absolutePath)
            }
            // Images and videos — load via Coil, no disk cache needed
            isMimeTypePreviewable(file) && !name.endsWith(".txt") -> {
                val loader = Coil.imageLoader(context)
                val data: Any = file.documentFileRef?.uri ?: file.fileRef?.absolutePath ?: file
                val request = ImageRequest.Builder(context)
                    .data(data)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request)
                if (result is SuccessResult) {
                    val bitmap = drawableToBitmap(result.drawable)
                    saveBitmapToCache(bitmap, thumbFile) // cache it so next call hits disk
                    return@withContext bitmap
                }
            }
        }
        return@withContext null
    }

    fun drawableToBitmap(drawable: Drawable): Bitmap {
        if (drawable is BitmapDrawable) return drawable.bitmap
        val bitmap = createBitmap(drawable.intrinsicWidth.coerceAtLeast(1), drawable.intrinsicHeight.coerceAtLeast(1))
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    fun ImageVector.toBitmap(sizePx: Int, tintArgb: Int = android.graphics.Color.DKGRAY): Bitmap {
        val bitmap = createBitmap(sizePx, sizePx)
        val canvas = Canvas(bitmap)
        canvas.scale(sizePx / viewportWidth, sizePx / viewportHeight)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tintArgb
            style = Paint.Style.FILL
        }
        drawVectorGroup(canvas, root, paint)
        return bitmap
    }

    private fun drawVectorGroup(canvas: Canvas, group: VectorGroup, paint: Paint) {
        canvas.save()
        if (group.rotation != 0f) canvas.rotate(group.rotation, group.pivotX, group.pivotY)
        canvas.translate(group.translationX, group.translationY)
        canvas.scale(group.scaleX, group.scaleY, group.pivotX, group.pivotY)

        for (node in group) {
            when (node) {
                is VectorGroup -> drawVectorGroup(canvas, node, paint)
                is VectorPath -> canvas.drawPath(PathParser().addPathNodes(node.pathData).toPath().asAndroidPath(), paint)
            }
        }
        canvas.restore()
    }
}

object DiskCache {
    fun getThumbnailFolder(context: Context): File {
        val folder = File(context.cacheDir, "thumbnails")
        if (!folder.exists()) folder.mkdirs()
        return folder
    }

    fun getCacheFile(context: Context, file: UniversalFile): File {
        val size = file.length
        val lastModified = file.lastModified
        val key = "${file.providerId}_${size}_${lastModified}"
        val hash = java.security.MessageDigest.getInstance("MD5")
            .digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }
        return File(getThumbnailFolder(context), "$hash.png")
    }
}
