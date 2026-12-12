package com.troikoss.continuum_explorer.ui.components

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import android.widget.Toast
import com.troikoss.continuum_explorer.utils.hasClipboardItems
import com.troikoss.continuum_explorer.utils.RemoteCache
import com.troikoss.continuum_explorer.utils.getUriForUniversalFile
import androidx.core.content.FileProvider
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.filled.Wallpaper
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.CopyAll
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.ViewModule
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.troikoss.continuum_explorer.R
import com.troikoss.continuum_explorer.managers.MusicMetadataManager
import com.troikoss.continuum_explorer.managers.SettingsManager
import com.troikoss.continuum_explorer.model.FileColumnType
import com.troikoss.continuum_explorer.model.LibraryItem
import com.troikoss.continuum_explorer.model.ViewMode
import com.troikoss.continuum_explorer.ui.theme.LocalExtendedColors
import com.troikoss.continuum_explorer.ui.theme.ThemeFolderColors
import com.troikoss.continuum_explorer.utils.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch


@Composable
private fun CtrlShortcut(key: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            painter = painterResource(id = R.drawable.ic_control),
            contentDescription = null,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = "+ $key",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Context menu shown when right-clicking or long-pressing a specific file or folder.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ItemContextMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    appState: FileExplorerState
) {
    val context = LocalContext.current
    var hasClipboardItems by remember { mutableStateOf(false) }

    var currentScreen by remember { mutableStateOf("MAIN") }

    LaunchedEffect(expanded) {
        if (expanded) {
            hasClipboardItems = hasClipboardItems(context)
        } else {
            currentScreen = "MAIN"
        }
    }
    val selectionManager = appState.selectionManager
    val virtualStorage = listOf(LibraryItem.RecycleBin, LibraryItem.Gallery, LibraryItem.Videos, LibraryItem.Recent, LibraryItem.Documents, LibraryItem.Games, LibraryItem.NetworkStorages)
    val isInVirtualStorage = appState.libraryItem in virtualStorage
    val isInGalleryOrVideos = appState.libraryItem == LibraryItem.Gallery || appState.libraryItem == LibraryItem.Videos
    val isInRecycleBin = appState.libraryItem == LibraryItem.RecycleBin
    val selectedItems = selectionManager.selectedItems.toList()
    val onlyOneSelected = selectedItems.size == 1
    val hasDirectories = selectedItems.any { it.isDirectory }
    val hasArchive = selectedItems.any { ZipUtils.isArchive(it) }
    val singleItem = if (onlyOneSelected) selectedItems.first() else null
    val singleExtension = singleItem?.name?.substringAfterLast('.', "")?.lowercase() ?: ""
    val singleMime = singleItem?.let { MimeTypeMap.getSingleton().getMimeTypeFromExtension(singleExtension) ?: it.mimeType }
    val isSingleImage = singleItem != null && !singleItem.isDirectory && (singleMime?.startsWith("image/") == true || setOf("jpg", "jpeg", "png", "gif", "webp", "bmp").contains(singleExtension))
    val wallpaperTitle = stringResource(R.string.menu_set_wallpaper)
    val wallpaperFailedMsg = stringResource(R.string.msg_failed_set_wallpaper)
    val shadowsEnabled = SettingsManager.isSidebarAndMenuShadowEnabled.value
    val hazeState = LocalHazeState.current

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .then(if (shadowsEnabled) Modifier.shadow(8.dp, RoundedCornerShape(16.dp)) else Modifier)
            .hazeBlur(hazeState, LocalExtendedColors.current.menuBackground.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        containerColor = Color.Transparent
    ) {
        when (currentScreen) {
            "MAIN" -> {
                if (appState.libraryItem == LibraryItem.NetworkStorages) {
                    val item = if (onlyOneSelected) selectedItems.first() else null
                    val connId = item?.providerId?.removePrefix("network://")
                    val conn = if (connId != null) appState.appConfigs.networkConnections.find { it.id == connId } else null

                    if (item != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_open)) },
                            onClick = {
                                onDismiss()
                                appState.open(item)
                            },
                            leadingIcon = { Icon(IconHelper.getIconForItem(item), null) }
                        )
                    }

                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_open_new_tab)) },
                        onClick = {
                            onDismiss()
                            appState.openInNewTab(selectedItems)
                        },
                        leadingIcon = { Icon(Icons.Default.Tab, null) }
                    )

                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_open_new_window)) },
                        onClick = {
                            onDismiss()
                            appState.openInNewWindow(selectedItems)
                        },
                        leadingIcon = { Icon(Icons.Default.Splitscreen, null) }
                    )

                    if (conn != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.nav_network_edit)) },
                            onClick = {
                                onDismiss()
                                appState.onEditNetwork?.invoke(conn)
                            },
                            leadingIcon = { Icon(Icons.Default.Edit, null) }
                        )

                        val isPinned = conn.showInSidebar
                        DropdownMenuItem(
                            text = { Text(stringResource(if (isPinned) R.string.menu_remove_sidebar else R.string.menu_pin_sidebar)) },
                            onClick = {
                                onDismiss()
                                appState.appConfigs.toggleNetworkConnectionSidebar(conn.id, !isPinned)
                            },
                            leadingIcon = { Icon(Icons.Default.PushPin, null) }
                        )

                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_delete)) },
                            onClick = {
                                onDismiss()
                                appState.appConfigs.removeNetworkConnection(conn.id)
                                appState.refresh()
                            },
                            leadingIcon = { Icon(Icons.Default.Delete, null) }
                        )
                    }

                    if (item != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_add_home)) },
                            onClick = {
                                onDismiss()
                                appState.pinSelectionToHome()
                            },
                            leadingIcon = { Icon(Icons.Default.PushPin, null) }
                        )
                    }

                    HorizontalDivider()

                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_properties)) },
                        onClick = {
                            onDismiss()
                            appState.showProperties(selectedItems)
                        },
                        leadingIcon = { Icon(Icons.Default.Info, null) }
                    )
                } else {
                if (onlyOneSelected && appState.libraryItem == LibraryItem.Games) {
                    val item = selectedItems.first()
                    if (item.providerId.startsWith("content://")) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_remove)) },
                            onClick = {
                                onDismiss()
                                appState.appConfigs.removeGameSafUri(Uri.parse(item.providerId))
                                appState.refresh()
                            },
                            leadingIcon = { Icon(Icons.Default.Delete, null) }
                        )
                        HorizontalDivider()
                    }
                }

                if (onlyOneSelected) {
                    val item = selectedItems.first()
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_open)) },
                        onClick = {
                            onDismiss()
                            appState.open(item)
                        },
                        leadingIcon = { Icon(IconHelper.getIconForItem(item), null) },
                        trailingIcon = {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardReturn,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    )

                    if (!hasDirectories) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_open_with)) },
                            onClick = {
                                onDismiss()
                                openWith(context, appState.scope, selectedItems.first())
                            },
                            leadingIcon = { Icon(Icons.Default.FolderOpen, null) }
                        )
                    }

                    HorizontalDivider()
                }

                if (hasDirectories || hasArchive) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_open_new_tab)) },
                        onClick = {
                            onDismiss()
                            appState.openInNewTab(selectedItems)
                        },
                        leadingIcon = { Icon(Icons.Default.Tab, null) },
                        trailingIcon = {
                            Text(
                                text = "MMB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )

                    if (onlyOneSelected && selectedItems.first().isDirectory && selectedItems.first().fileRef != null && isTermuxInstalled(context)) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_open_terminal)) },
                            onClick = {
                                onDismiss()
                                openInTermux(context, selectedItems.first().fileRef!!.absolutePath)
                            },
                            leadingIcon = { Icon(Icons.Default.Terminal, null) }
                        )
                    }

                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_open_new_window)) },
                        onClick = {
                            onDismiss()
                            appState.openInNewWindow(selectedItems)
                        },
                        leadingIcon = { Icon(Icons.Default.Splitscreen, null) },
                        trailingIcon = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_shift),
                                    contentDescription = null,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "+ MMB",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    )
                    HorizontalDivider()
                }

                if (onlyOneSelected && selectedItems.first().isDirectory) {
                    val folderItem = selectedItems.first()
                    val folderColor = SettingsManager.getFolderColor(folderItem.providerId)?.let { Color(it) } ?: LocalExtendedColors.current.folderIcon
                    val customIconKey = SettingsManager.getFolderIcon(folderItem.providerId)
                    val customIcon = customIconKey?.let { com.troikoss.continuum_explorer.ui.theme.ThemeFolderIcons.getIcon(it) }

                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_customize_folder)) },
                        onClick = { currentScreen = "COLORS" },
                        leadingIcon = {
                            Icon(
                                imageVector = customIcon ?: Icons.Default.Folder,
                                contentDescription = null,
                                tint = folderColor
                            )
                        },
                        trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) }
                    )
                    HorizontalDivider()
                }

                if (onlyOneSelected && selectedItems.first().isDirectory && selectedItems.first().fileRef != null) {
                    val path = selectedItems.first().fileRef!!.absolutePath
                    val isFav = appState.appConfigs.isFavorite(path)

                    DropdownMenuItem(
                        text = { Text(if (isFav) stringResource(R.string.menu_remove_favorites) else stringResource(R.string.menu_add_favorites)) },
                        onClick = {
                            if (isFav) appState.appConfigs.removeFavorite(path)
                            else appState.appConfigs.addFavorite(path)
                            onDismiss()
                        },
                        leadingIcon = { Icon(if (isFav) Icons.Default.StarOutline else Icons.Default.Star, null) }
                    )
                }

                if (onlyOneSelected) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_add_home)) },
                        onClick = {
                            onDismiss()
                            appState.pinSelectionToHome()
                        },
                        leadingIcon = { Icon(Icons.Default.PushPin, null) }
                    )
                    HorizontalDivider()
                }

                if (!isInVirtualStorage || (isInGalleryOrVideos && appState.currentPath != null)) {
                    if (hasArchive) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_extract)) },
                            onClick = {
                                onDismiss()
                                appState.extractSelection()
                            },
                            leadingIcon = { Icon(Icons.Default.Unarchive, null) }
                        )
                    }

                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_compress)) },
                        onClick = {
                            appState.compressSelection()
                            onDismiss()
                        },
                        leadingIcon = { Icon(Icons.Default.Archive, null) }
                    )
                    HorizontalDivider()
                }

                if (!isInRecycleBin) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_cut)) },
                        onClick = {
                            appState.cutSelection()
                            onDismiss()
                        },
                        leadingIcon = { Icon(Icons.Default.ContentCut, null) },
                        trailingIcon = { CtrlShortcut("X") }
                    )
                }

                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_copy)) },
                    onClick = {
                        appState.copySelection()
                        onDismiss()
                    },
                    leadingIcon = { Icon(Icons.Default.CopyAll, null) },
                    trailingIcon = { CtrlShortcut("C") }
                )

                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_copy_to_terminal)) },
                    onClick = {
                        appState.copyTerminalPath()
                        onDismiss()
                    },
                    leadingIcon = { Icon(Icons.Default.Terminal, null) }
                )

                if (hasClipboardItems && (!isInVirtualStorage || isInGalleryOrVideos)) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_paste)) },
                        onClick = {
                            appState.paste()
                            onDismiss()
                        },
                        leadingIcon = { Icon(Icons.Default.ContentPaste, null) },
                        trailingIcon = { CtrlShortcut("V") }
                    )
                }

                HorizontalDivider()

                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_select_all)) },
                    onClick = {
                        appState.selectionManager.selectAll()
                        onDismiss()
                    },
                    leadingIcon = { Icon(Icons.Default.SelectAll, null) },
                    trailingIcon = { CtrlShortcut("A") }
                )

                val hasAudioOrMusic = selectedItems.any { item ->
                    item.mimeType?.startsWith("audio/") == true ||
                    setOf("mp3", "wav", "ogg", "m4a", "aac", "flac").contains(item.name.substringAfterLast('.', "").lowercase()) ||
                    item.isDirectory ||
                    appState.libraryItem == LibraryItem.Music
                }
                if (hasAudioOrMusic && !isInRecycleBin) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_add_to_playlist)) },
                        onClick = {
                            onDismiss()
                            appState.addToPlaylist(selectedItems)
                        },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null) }
                    )
                }

                if (!isInRecycleBin) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_rename)) },
                        onClick = {
                            appState.renameSelection()
                            onDismiss()
                        },
                        leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, null) },
                        trailingIcon = {
                            Text(
                                text = "F2",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    )
                }
                if (!hasDirectories) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_share)) },
                        onClick = {
                            shareFiles(context, appState.scope, selectedItems)
                            onDismiss()
                        },
                        leadingIcon = { Icon(Icons.Default.Share, null) }
                    )
                }

                if (isSingleImage) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_set_wallpaper)) },
                        onClick = {
                            onDismiss()
                            singleItem.let { file ->
                                appState.scope.launch {
                                    try {
                                        val uri = withContext(Dispatchers.IO) {
                                            if (file.provider.capabilities.isRemote) {
                                                val cached = RemoteCache.cache(context, file)
                                                FileProvider.getUriForFile(context, context.packageName + ".provider", cached)
                                            } else {
                                                getUriForUniversalFile(context, file)
                                            }
                                        }
                                        if (uri != null) {
                                            val wallpaperIntent = Intent(Intent.ACTION_ATTACH_DATA).apply {
                                                setDataAndType(uri, "image/*")
                                                putExtra("mimeType", "image/*")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(wallpaperIntent, wallpaperTitle))
                                        } else {
                                            Toast.makeText(context, wallpaperFailedMsg, Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (_: Exception) {
                                        Toast.makeText(context, wallpaperFailedMsg, Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        },
                        leadingIcon = { Icon(Icons.Default.Wallpaper, null) }
                    )
                }

                if (!isInRecycleBin) {
                    val isPlaylist = appState.currentPath != null && (appState.currentPath!!.name.endsWith(".m3u", true) || appState.currentPath!!.name.endsWith(".m3u8", true) || appState.currentPath!!.name.endsWith(".wpl", true))
                    val isFavourites = appState.getCurrentStorageKey() == "virtual://music/favourites"
                    val deleteLabel = when {
                        isPlaylist -> stringResource(R.string.menu_remove_from_playlist)
                        isFavourites -> stringResource(R.string.menu_remove_from_favourites)
                        else -> stringResource(R.string.menu_delete)
                    }

                    DropdownMenuItem(
                        text = { Text(deleteLabel) },
                        onClick = {
                            appState.deleteSelection()
                            onDismiss()
                        },
                        leadingIcon = { Icon(Icons.Default.Delete, null) },
                        trailingIcon = if (!isPlaylist && !isFavourites) {
                            {
                                Text(
                                    text = "DEL",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else null
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_restore)) },
                        onClick = {
                            appState.restoreSelection()
                            onDismiss()
                        },
                        leadingIcon = { Icon(Icons.Default.Restore, null) }
                    )

                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_delete_permanently)) },
                        onClick = {
                            appState.deleteSelection(forcePermanent = true)
                            onDismiss()
                        },
                        leadingIcon = { Icon(Icons.Default.Delete, null) }
                    )
                }

                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_properties)) },
                    onClick = {
                        onDismiss()
                        appState.showProperties()
                    },
                    leadingIcon = { Icon(Icons.Default.Info, null) }
                )
                }
            }

            "COLORS" -> {
                val item = selectedItems.first()
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.back), color = MaterialTheme.colorScheme.primary) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = { currentScreen = "MAIN" }
                )
                HorizontalDivider()

                DropdownMenuItem(
                    text = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                stringResource(R.string.menu_select_folder_color),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val selectedColor = SettingsManager.getFolderColor(item.providerId)
                                ThemeFolderColors.defaultOptions.forEach { colorLong ->
                                    val color = Color(colorLong)
                                    val isSelected = selectedColor == colorLong
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(color, CircleShape)
                                            .then(
                                                if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                                else Modifier
                                            )
                                            .clickable {
                                                SettingsManager.setFolderColor(context, item.providerId, if (isSelected) null else colorLong)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                // Reset option
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                        .clickable {
                                            SettingsManager.setFolderColor(context, item.providerId, null)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                            Text(
                                stringResource(R.string.menu_select_folder_icon),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val selectedIconKey = SettingsManager.getFolderIcon(item.providerId)
                                com.troikoss.continuum_explorer.ui.theme.ThemeFolderIcons.options.forEach { option ->
                                    val isSelected = selectedIconKey == option.key
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .background(
                                                if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                                CircleShape
                                            )
                                            .then(
                                                if (isSelected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                                else Modifier
                                            )
                                            .clickable {
                                                SettingsManager.setFolderIcon(context, item.providerId, if (isSelected) null else option.key)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = option.icon,
                                            contentDescription = option.key,
                                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                // Reset option
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                                        .clickable {
                                            SettingsManager.setFolderIcon(context, item.providerId, null)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Refresh, null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    },
                    onClick = {}
                )
            }
        }
    }
}

/**
 * Context menu shown when right-clicking the empty background area of the file explorer.
 */
@Composable
fun BackgroundContextMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    appState: FileExplorerState,
    onAddStorage: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var hasClipboardItems by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) {
        if (expanded) {
            hasClipboardItems = hasClipboardItems(context)
        }
    }

    var currentScreen by remember { mutableStateOf("MAIN") }
    val virtualStorage = listOf(LibraryItem.RecycleBin, LibraryItem.Gallery, LibraryItem.Videos, LibraryItem.Recent, LibraryItem.Documents, LibraryItem.Games, LibraryItem.NetworkStorages)
    val isInVirtualStorage = appState.libraryItem in virtualStorage
    val isInGalleryOrVideos = appState.libraryItem == LibraryItem.Gallery || appState.libraryItem == LibraryItem.Videos
    val isInRecycleBin = appState.libraryItem == LibraryItem.RecycleBin

    LaunchedEffect(expanded) {
        if (!expanded) {
            currentScreen = "MAIN"
        }
    }

    val shadowsEnabled = SettingsManager.isSidebarAndMenuShadowEnabled.value
    val hazeState = LocalHazeState.current

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        modifier = Modifier
            .then(if (shadowsEnabled) Modifier.shadow(8.dp, RoundedCornerShape(16.dp)) else Modifier)
            .hazeBlur(hazeState, LocalExtendedColors.current.menuBackground.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        containerColor = Color.Transparent
    ) {
        when (currentScreen) {
            "MAIN" -> {
                if (appState.libraryItem == LibraryItem.NetworkStorages) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.nav_add_network_storage)) },
                        leadingIcon = { Icon(Icons.Default.Cloud, null) },
                        onClick = {
                            onDismiss()
                            appState.onAddNetwork?.invoke()
                        }
                    )
                    HorizontalDivider()
                }

                if (appState.libraryItem == LibraryItem.Games) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.nav_add_storage)) },
                        leadingIcon = { Icon(Icons.Default.Add, null) },
                        onClick = {
                            onDismiss()
                            if (onAddStorage != null) {
                                appState.isAddingGameShortcut = true
                                onAddStorage()
                            }
                        }
                    )
                    HorizontalDivider()
                }

                if (!isInVirtualStorage || isInGalleryOrVideos) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_new)) },
                        leadingIcon = { Icon(Icons.Default.Add, null) },
                        trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                        onClick = { currentScreen = "NEW" }
                    )
                }

                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_sort)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, null) },
                    trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                    onClick = { currentScreen = "SORT" }
                )

                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_view)) },
                    leadingIcon = { Icon(Icons.Default.ViewModule, null) },
                    trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                    onClick = { currentScreen = "VIEW" }
                )

                if (appState.libraryItem == LibraryItem.Music || appState.getCurrentStorageKey()?.startsWith("virtual://music") == true) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_music)) },
                        leadingIcon = { Icon(Icons.Default.MusicNote, null) },
                        trailingIcon = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                        onClick = { currentScreen = "MUSIC_MANAGER" }
                    )
                }

                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_select_all)) },
                    leadingIcon = { Icon(Icons.Default.SelectAll, null) },
                    onClick = {
                        appState.selectionManager.selectAll()
                        onDismiss()
                    },
                    trailingIcon = { CtrlShortcut("A") }
                )

                if (appState.currentPath != null && isTermuxInstalled(context)) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_open_terminal)) },
                        leadingIcon = { Icon(Icons.Default.Terminal, null) },
                        onClick = {
                            onDismiss()
                            openInTermux(context, appState.currentPath!!.absolutePath)
                        }
                    )
                }

                if (appState.currentPath != null) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_copy_to_terminal)) },
                        leadingIcon = { Icon(Icons.Default.Terminal, null) },
                        onClick = {
                            appState.copyTerminalPath()
                            onDismiss()
                        }
                    )
                }

                HorizontalDivider()

                if (isInRecycleBin) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_empty_recycle_bin)) },
                        leadingIcon = { Icon(Icons.Default.DeleteForever, null) },
                        onClick = { appState.emptyRecycleBin() }
                    )
                }

                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_refresh)) },
                    leadingIcon = { Icon(Icons.Default.Refresh, null) },
                    onClick = {
                        appState.refresh()
                        onDismiss()
                    },
                    trailingIcon = {
                        Text(
                            text = "F5",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                )

                if (hasClipboardItems && (!isInVirtualStorage || isInGalleryOrVideos)) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_paste)) },
                        leadingIcon = { Icon(Icons.Default.ContentPaste, null) },
                        onClick = {
                            appState.paste()
                            onDismiss()
                        },
                        trailingIcon = { CtrlShortcut("V") }
                    )
                }
            }

            "NEW" -> {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.back), color = MaterialTheme.colorScheme.primary) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = { currentScreen = "MAIN" }
                )
                HorizontalDivider()

                if (!isInVirtualStorage || isInGalleryOrVideos) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.folder)) },
                        leadingIcon = { Icon(Icons.Default.Folder, null) },
                        onClick = {
                            appState.createNewFolder()
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_text_document)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.InsertDriveFile, null) },
                        onClick = {
                            appState.createNewFile()
                            onDismiss()
                        }
                    )
                }
            }

            "MUSIC_MANAGER" -> {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.back), color = MaterialTheme.colorScheme.primary) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = { currentScreen = "MAIN" }
                )
                HorizontalDivider()

                val isFilterEnabled by SettingsManager.isMusicFilterEnabled
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.menu_music_folders))
                            if (isFilterEnabled) {
                                Spacer(Modifier.weight(1f))
                                Icon(Icons.Default.Check, null, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    onClick = {
                        onDismiss()
                        if (!isFilterEnabled) {
                            SettingsManager.setMusicFilterEnabled(context, true)
                            appState.refresh()
                        }
                        appState.isConfiguringMusicFolders = true
                    },
                    leadingIcon = { Icon(Icons.Default.Folder, null) }
                )

                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_create_playlist)) },
                    onClick = {
                        appState.createNewPlaylist()
                        onDismiss()
                    },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null) }
                )

                DropdownMenuItem(
                    text = { Text(stringResource(R.string.menu_sync_list)) },
                    onClick = {
                        onDismiss()
                        appState.scope.launch(Dispatchers.IO) {
                            MusicMetadataManager.sync(appState.context, SettingsManager.musicFolders.value)
                            GlobalEvents.triggerRefresh()
                        }
                    },
                    leadingIcon = { Icon(Icons.Default.Sync, null) }
                )
            }

            "SORT" -> {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.back), color = MaterialTheme.colorScheme.primary) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = { currentScreen = "MAIN" }
                )
                HorizontalDivider()

                val storageKey = appState.getCurrentStorageKey() ?: ""
                val isMusic = appState.libraryItem == LibraryItem.Music || storageKey.startsWith("virtual://music") || storageKey.startsWith("virtual://playlist")

                if (isMusic) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_by_song_name)) },
                        leadingIcon = { Icon(Icons.Default.TextFormat, null) },
                        trailingIcon = { appState.folderConfigs.SortArrow(FileColumnType.MUSIC_TITLE) },
                        onClick = {
                            appState.folderConfigs.toggleSort(FileColumnType.MUSIC_TITLE, storageKey) { appState.refresh() }
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_by_artist_name)) },
                        leadingIcon = { Icon(Icons.Default.MusicNote, null) },
                        trailingIcon = { appState.folderConfigs.SortArrow(FileColumnType.MUSIC_ARTIST) },
                        onClick = {
                            appState.folderConfigs.toggleSort(FileColumnType.MUSIC_ARTIST, storageKey) { appState.refresh() }
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_by_album_name)) },
                        leadingIcon = { Icon(Icons.Default.Folder, null) },
                        trailingIcon = { appState.folderConfigs.SortArrow(FileColumnType.MUSIC_ALBUM) },
                        onClick = {
                            appState.folderConfigs.toggleSort(FileColumnType.MUSIC_ALBUM, storageKey) { appState.refresh() }
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_by_publish_date)) },
                        leadingIcon = { Icon(Icons.Default.DateRange, null) },
                        trailingIcon = { appState.folderConfigs.SortArrow(FileColumnType.MUSIC_PUBLISHED) },
                        onClick = {
                            appState.folderConfigs.toggleSort(FileColumnType.MUSIC_PUBLISHED, storageKey) { appState.refresh() }
                            onDismiss()
                        }
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_by_name)) },
                        leadingIcon = { Icon(Icons.Default.TextFormat, null) },
                        trailingIcon = { appState.folderConfigs.SortArrow(FileColumnType.NAME) },
                        onClick = {
                            appState.folderConfigs.toggleSort(FileColumnType.NAME, appState.getCurrentStorageKey()) { appState.refresh() }
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_by_date)) },
                        leadingIcon = { Icon(Icons.Default.DateRange, null) },
                        trailingIcon = { appState.folderConfigs.SortArrow(FileColumnType.DATE) },
                        onClick = {
                            appState.folderConfigs.toggleSort(FileColumnType.DATE, appState.getCurrentStorageKey()) { appState.refresh() }
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_by_type)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, null) },
                        trailingIcon = { appState.folderConfigs.SortArrow(FileColumnType.TYPE) },
                        onClick = {
                            appState.folderConfigs.toggleSort(FileColumnType.TYPE, appState.getCurrentStorageKey()) { appState.refresh() }
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_by_size)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, null) },
                        trailingIcon = { appState.folderConfigs.SortArrow(FileColumnType.SIZE) },
                        onClick = {
                            appState.folderConfigs.toggleSort(FileColumnType.SIZE, appState.getCurrentStorageKey()) { appState.refresh() }
                            onDismiss()
                        }
                    )
                    if (isInRecycleBin) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_by_date_deleted)) },
                            leadingIcon = { Icon(Icons.Default.DateRange, null) },
                            trailingIcon = { appState.folderConfigs.SortArrow(FileColumnType.DATE_DELETED) },
                            onClick = {
                                appState.folderConfigs.toggleSort(FileColumnType.DATE_DELETED, appState.getCurrentStorageKey()) { appState.refresh() }
                                onDismiss()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_by_location)) },
                            leadingIcon = { Icon(Icons.Default.LocationOn, null) },
                            trailingIcon = { appState.folderConfigs.SortArrow(FileColumnType.DELETED_FROM) },
                            onClick = {
                                appState.folderConfigs.toggleSort(FileColumnType.DELETED_FROM, appState.getCurrentStorageKey()) { appState.refresh() }
                                onDismiss()
                            }
                        )
                    }
                }
            }

            "VIEW" -> {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.back), color = MaterialTheme.colorScheme.primary) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = MaterialTheme.colorScheme.primary) },
                    onClick = { currentScreen = "MAIN" }
                )
                HorizontalDivider()

                val storageKey = appState.getCurrentStorageKey() ?: ""
                val isMusicRoot = storageKey == "virtual://music"
                val isMusicSub = storageKey.startsWith("virtual://music/") ||
                        storageKey.startsWith("virtual://music_album:") ||
                        storageKey.startsWith("virtual://playlist:")

                val isMusicSection = isMusicRoot || isMusicSub || appState.libraryItem == LibraryItem.Music

                if (isMusicSection) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_gallery)) },
                        leadingIcon = { Icon(Icons.Default.PhotoLibrary, null) },
                        trailingIcon = { if (appState.activeViewMode == ViewMode.GALLERY) { Icon(Icons.Default.Done, null) } },
                        onClick = {
                            appState.folderConfigs.updateViewMode(ViewMode.GALLERY, storageKey)
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_grid)) },
                        leadingIcon = { Icon(Icons.Default.ViewModule, null) },
                        trailingIcon = { if (appState.activeViewMode == ViewMode.GRID) { Icon(Icons.Default.Done, null) } },
                        onClick = {
                            appState.folderConfigs.updateViewMode(ViewMode.GRID, storageKey)
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_music)) },
                        leadingIcon = { Icon(Icons.Default.MusicNote, null) },
                        trailingIcon = { if (appState.activeViewMode == ViewMode.MUSIC) { Icon(Icons.Default.Done, null) } },
                        onClick = {
                            appState.folderConfigs.updateViewMode(ViewMode.MUSIC, storageKey)
                            onDismiss()
                        }
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_details)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.ListAlt, null) },
                        trailingIcon = { if (appState.activeViewMode == ViewMode.DETAILS) { Icon(Icons.Default.Done, null) } },
                        onClick = {
                            appState.folderConfigs.updateViewMode(ViewMode.DETAILS, storageKey)
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_grid)) },
                        leadingIcon = { Icon(Icons.Default.ViewModule, null) },
                        trailingIcon = { if (appState.activeViewMode == ViewMode.GRID) { Icon(Icons.Default.Done, null) } },
                        onClick = {
                            appState.folderConfigs.updateViewMode(ViewMode.GRID, storageKey)
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_gallery)) },
                        leadingIcon = { Icon(Icons.Default.PhotoLibrary, null) },
                        trailingIcon = { if (appState.activeViewMode == ViewMode.GALLERY) { Icon(Icons.Default.Done, null) } },
                        onClick = {
                            appState.folderConfigs.updateViewMode(ViewMode.GALLERY, storageKey)
                            onDismiss()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.menu_content)) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, null) },
                        trailingIcon = { if (appState.activeViewMode == ViewMode.CONTENT) { Icon(Icons.Default.Done, null) } },
                        onClick = {
                            appState.folderConfigs.updateViewMode(ViewMode.CONTENT, storageKey)
                            onDismiss()
                        }
                    )
                }

                HorizontalDivider()

                val showHidden = SettingsManager.showHiddenFiles.value
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_show_hidden_files)) },
                    leadingIcon = { Icon(if (showHidden) Icons.Default.VisibilityOff else Icons.Default.Visibility, null) },
                    trailingIcon = {
                        Checkbox(
                            checked = showHidden,
                            onCheckedChange = null
                        )
                    },
                    onClick = {
                        SettingsManager.setShowHiddenFiles(context, !showHidden)
                    }
                )
            }
        }
    }
}
