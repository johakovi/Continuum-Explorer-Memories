package com.troikoss.continuum_explorer.managers

import android.content.Context
import android.net.Uri
import com.troikoss.continuum_explorer.utils.AppConfigurations
import com.troikoss.continuum_explorer.utils.GlobalEvents
import com.troikoss.continuum_explorer.utils.SecurePrefs
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object SettingsBackupManager {

    private val KNOWN_PREF_FILES = listOf(
        "explorer_settings",
        "folder_colors",
        "folder_icons",
        "favorites",
        "column_visibility",
        "column_widths",
        "folder_view_modes",
        "folder_sort_params",
        "folder_grid_sizes",
        "folder_details_sizes",
        "folder_content_sizes",
        "pane_widths",
        "saf_storage",
        "game_saf_storage",
        "library",
        "network_storage",
        "network_storage_secure"
    )

    fun exportSettings(context: Context, outputStream: OutputStream): Boolean {
        return try {
            ZipOutputStream(outputStream).use { zos ->
                // 1. Export SharedPreferences to settings.json
                val rootJson = JSONObject()
                rootJson.put("version", 1)
                rootJson.put("app", "ContinuumExplorer")
                rootJson.put("exported_at", System.currentTimeMillis())

                val prefsSet = KNOWN_PREF_FILES.toMutableSet()
                try {
                    val dataDir = context.applicationInfo.dataDir
                    val sharedPrefsDir = File(dataDir, "shared_prefs")
                    if (sharedPrefsDir.exists() && sharedPrefsDir.isDirectory) {
                        sharedPrefsDir.listFiles()?.forEach { file ->
                            if (file.name.endsWith(".xml")) {
                                prefsSet.add(file.name.removeSuffix(".xml"))
                            }
                        }
                    }
                } catch (_: Exception) {}

                val preferencesRoot = JSONObject()
                for (prefName in prefsSet) {
                    val prefs = if (prefName == "network_storage_secure") {
                        try {
                            SecurePrefs.get(context)
                        } catch (_: Exception) {
                            context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                        }
                    } else {
                        context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                    }

                    val allEntries = prefs.all
                    if (allEntries.isNotEmpty()) {
                        val prefObj = JSONObject()
                        allEntries.forEach { (key, value) ->
                            if (value != null) {
                                val itemObj = JSONObject()
                                when (value) {
                                    is Boolean -> {
                                        itemObj.put("type", "boolean")
                                        itemObj.put("value", value)
                                    }
                                    is Int -> {
                                        itemObj.put("type", "int")
                                        itemObj.put("value", value)
                                    }
                                    is Long -> {
                                        itemObj.put("type", "long")
                                        itemObj.put("value", value)
                                    }
                                    is Float -> {
                                        itemObj.put("type", "float")
                                        itemObj.put("value", value.toDouble())
                                    }
                                    is Double -> {
                                        itemObj.put("type", "float")
                                        itemObj.put("value", value)
                                    }
                                    is String -> {
                                        itemObj.put("type", "string")
                                        itemObj.put("value", value)
                                    }
                                    is Set<*> -> {
                                        itemObj.put("type", "string_set")
                                        val arr = JSONArray()
                                        value.forEach { item -> arr.put(item.toString()) }
                                        itemObj.put("value", arr)
                                    }
                                }
                                prefObj.put(key, itemObj)
                            }
                        }
                        preferencesRoot.put(prefName, prefObj)
                    }
                }

                rootJson.put("preferences", preferencesRoot)

                // Write settings.json entry
                val jsonBytes = rootJson.toString(2).toByteArray(Charsets.UTF_8)
                val jsonEntry = ZipEntry("settings.json")
                zos.putNextEntry(jsonEntry)
                zos.write(jsonBytes)
                zos.closeEntry()

                // 2. Export active theme media files
                val activeThemeDir = File(context.filesDir, "active_theme")
                if (activeThemeDir.exists() && activeThemeDir.isDirectory) {
                    activeThemeDir.walkTopDown().forEach { file ->
                        if (file.isFile) {
                            val relPath = file.relativeTo(activeThemeDir).path.replace('\\', '/')
                            val entryName = "themes_media/active_theme/$relPath"
                            zos.putNextEntry(ZipEntry(entryName))
                            file.inputStream().use { it.copyTo(zos) }
                            zos.closeEntry()
                        }
                    }
                }

                // 3. Export active theme pack zip if stored on disk
                val activePackPath = context.getSharedPreferences("explorer_settings", Context.MODE_PRIVATE)
                    .getString("active_theme_pack", null)
                if (activePackPath != null) {
                    val packFile = File(activePackPath)
                    if (packFile.exists() && packFile.isFile) {
                        zos.putNextEntry(ZipEntry("themes_media/active_theme_pack.zip"))
                        packFile.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }

                // 4. Export tab bar background image if set
                val tabBarBgUriStr = SettingsManager.tabBarBackgroundUri.value
                if (!tabBarBgUriStr.isNullOrEmpty()) {
                    try {
                        val uri = Uri.parse(tabBarBgUriStr)
                        context.contentResolver.openInputStream(uri)?.use { inputStream ->
                            zos.putNextEntry(ZipEntry("themes_media/tab_bar_background_image"))
                            inputStream.copyTo(zos)
                            zos.closeEntry()
                        }
                    } catch (_: Exception) {}
                }
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun importSettings(context: Context, inputStream: InputStream): Boolean {
        return try {
            var jsonString: String? = null
            var restoredTabBarImage = false

            ZipInputStream(inputStream).use { zis ->
                var entry: ZipEntry? = zis.nextEntry
                while (entry != null) {
                    val entryName = entry.name.replace('\\', '/')
                    if (entryName == "settings.json") {
                        jsonString = zis.bufferedReader(Charsets.UTF_8).readText()
                    } else if (entryName.startsWith("themes_media/active_theme/")) {
                        val relPath = entryName.removePrefix("themes_media/active_theme/")
                        val outFile = File(File(context.filesDir, "active_theme"), relPath)
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            zis.copyTo(fos)
                        }
                    } else if (entryName == "themes_media/active_theme_pack.zip") {
                        val outFile = File(context.filesDir, "active_theme_pack.zip")
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            zis.copyTo(fos)
                        }
                    } else if (entryName == "themes_media/tab_bar_background_image") {
                        val outFile = File(context.filesDir, "tab_bar_background_image.png")
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            zis.copyTo(fos)
                        }
                        restoredTabBarImage = true
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            if (jsonString.isNullOrEmpty()) {
                return false
            }

            val rootJson = JSONObject(jsonString)
            if (!rootJson.has("preferences")) {
                return false
            }

            val preferencesRoot = rootJson.getJSONObject("preferences")
            val keys = preferencesRoot.keys()
            while (keys.hasNext()) {
                val prefName = keys.next()
                val prefObj = preferencesRoot.getJSONObject(prefName)

                val prefs = if (prefName == "network_storage_secure") {
                    try {
                        SecurePrefs.get(context)
                    } catch (_: Exception) {
                        context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                    }
                } else {
                    context.getSharedPreferences(prefName, Context.MODE_PRIVATE)
                }

                val editor = prefs.edit()
                editor.clear()

                val itemKeys = prefObj.keys()
                while (itemKeys.hasNext()) {
                    val key = itemKeys.next()
                    val item = prefObj.get(key)

                    if (item is JSONObject && item.has("type") && item.has("value")) {
                        val type = item.getString("type")
                        when (type) {
                            "boolean" -> editor.putBoolean(key, item.getBoolean("value"))
                            "int" -> editor.putInt(key, item.getInt("value"))
                            "long" -> editor.putLong(key, item.getLong("value"))
                            "float" -> editor.putFloat(key, item.getDouble("value").toFloat())
                            "string" -> editor.putString(key, item.getString("value"))
                            "string_set" -> {
                                val arr = item.getJSONArray("value")
                                val set = mutableSetOf<String>()
                                for (i in 0 until arr.length()) {
                                    set.add(arr.getString(i))
                                }
                                editor.putStringSet(key, set)
                            }
                        }
                    } else {
                        when (item) {
                            is Boolean -> editor.putBoolean(key, item)
                            is Int -> editor.putInt(key, item)
                            is Long -> editor.putLong(key, item)
                            is Double -> editor.putFloat(key, item.toFloat())
                            is Float -> editor.putFloat(key, item)
                            is String -> editor.putString(key, item)
                            is JSONArray -> {
                                val set = mutableSetOf<String>()
                                for (i in 0 until item.length()) {
                                    set.add(item.getString(i))
                                }
                                editor.putStringSet(key, set)
                            }
                        }
                    }
                }
                editor.apply()
            }

            if (restoredTabBarImage) {
                val imageFile = File(context.filesDir, "tab_bar_background_image.png")
                if (imageFile.exists()) {
                    val uri = Uri.fromFile(imageFile).toString()
                    context.getSharedPreferences("explorer_settings", Context.MODE_PRIVATE)
                        .edit().putString("tab_bar_background_uri", uri).apply()
                }
            }

            val importedPackFile = File(context.filesDir, "active_theme_pack.zip")
            if (importedPackFile.exists()) {
                context.getSharedPreferences("explorer_settings", Context.MODE_PRIVATE)
                    .edit().putString("active_theme_pack", importedPackFile.absolutePath).apply()
            }

            // Reload all in-memory managers
            SettingsManager.reload(context)
            ThemePackManager.init(context)
            AppConfigurations(context).reload()
            GlobalEvents.triggerConfigUpdate()

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }
}
