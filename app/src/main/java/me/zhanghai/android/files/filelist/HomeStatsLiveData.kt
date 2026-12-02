/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.os.AsyncTask
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.lifecycle.LiveData
import java8.nio.file.Path
import java8.nio.file.Paths
import me.zhanghai.android.files.R
import me.zhanghai.android.files.app.application
import me.zhanghai.android.files.compat.getDescriptionCompat
import me.zhanghai.android.files.compat.isPrimaryCompat
import me.zhanghai.android.files.compat.pathCompat
import me.zhanghai.android.files.file.JavaFile
import me.zhanghai.android.files.file.asFileSize
import me.zhanghai.android.files.navigation.MediaCategory
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.storage.StorageVolumeListLiveData
import me.zhanghai.android.files.util.isMounted
import me.zhanghai.android.files.util.valueCompat
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future
import kotlin.math.roundToInt

data class HomeStorageEntry(
    val title: String,
    val path: Path,
    val usedBytes: Long,
    val totalBytes: Long,
    val isPrimary: Boolean
) {
    val usedPercent: Int
        get() = if (totalBytes > 0L) {
            ((usedBytes * 100.0) / totalBytes).roundToInt().coerceIn(0, 100)
        } else 0
}

data class HomeCategoryEntry(
    val category: MediaCategory,
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    @ColorRes val colorRes: Int,
    val totalBytes: Long,
    val count: Int
)

data class HomeShortcutEntry(
    val title: String,
    val path: Path,
    val totalBytes: Long?,
    val itemCount: Int?
)

data class HomeStats(
    val storages: List<HomeStorageEntry>,
    val categories: List<HomeCategoryEntry>,
    val shortcuts: List<HomeShortcutEntry>,
    val isLoading: Boolean = false
)

class HomeStatsLiveData : LiveData<HomeStats>() {
    private var future: Future<Unit>? = null

    init {
        value = buildPlaceholderStats()
        reload()
    }

    fun reload() {
        future?.cancel(true)
        future = (AsyncTask.THREAD_POOL_EXECUTOR as ExecutorService).submit<Unit> {
            val storages = loadStorages()
            val categories = loadCategories()
            val shortcuts = loadShortcuts()
            postValue(HomeStats(storages, categories, shortcuts, isLoading = false))
        }
    }

    private fun buildPlaceholderStats(): HomeStats {
        val storages = loadStorages()
        val categories = CATEGORY_SPECS.map { spec ->
            HomeCategoryEntry(spec.category, spec.labelRes, spec.iconRes, spec.colorRes, 0L, 0)
        }
        val shortcuts = buildShortcutList().map { (title, path) ->
            HomeShortcutEntry(title, path, null, null)
        }
        return HomeStats(storages, categories, shortcuts, isLoading = true)
    }

    private fun loadStorages(): List<HomeStorageEntry> {
        val entries = mutableListOf<HomeStorageEntry>()
        @Suppress("DEPRECATION")
        val primaryDir = Environment.getExternalStorageDirectory()
        val primaryPath = primaryDir.path
        val total = JavaFile.getTotalSpace(primaryPath)
        val free = JavaFile.getFreeSpace(primaryPath)
        entries.add(
            HomeStorageEntry(
                title = application.getString(R.string.storage_internal_storage_title),
                path = Paths.get(primaryPath),
                usedBytes = (total - free).coerceAtLeast(0L),
                totalBytes = total,
                isPrimary = true
            )
        )
        val volumes = StorageVolumeListLiveData.value ?: emptyList()
        for (volume in volumes) {
            if (!volume.isPrimaryCompat && volume.isMounted) {
                val volPath = volume.pathCompat
                val volTotal = JavaFile.getTotalSpace(volPath)
                val volFree = JavaFile.getFreeSpace(volPath)
                entries.add(
                    HomeStorageEntry(
                        title = volume.getDescriptionCompat(application),
                        path = Paths.get(volPath),
                        usedBytes = (volTotal - volFree).coerceAtLeast(0L),
                        totalBytes = volTotal,
                        isPrimary = false
                    )
                )
            }
        }
        return entries
    }

    private fun loadCategories(): List<HomeCategoryEntry> {
        return CATEGORY_SPECS.map { spec ->
            val (bytes, count) = queryCategoryStats(spec.category)
            HomeCategoryEntry(spec.category, spec.labelRes, spec.iconRes, spec.colorRes, bytes, count)
        }
    }

    private fun queryCategoryStats(category: MediaCategory): Pair<Long, Int> {
        return try {
            val resolver = application.contentResolver
            val uri = when (category) {
                MediaCategory.IMAGES -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                MediaCategory.VIDEOS -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                MediaCategory.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                MediaCategory.DOCUMENTS, MediaCategory.APKS, MediaCategory.RECENT ->
                    MediaStore.Files.getContentUri("external")
            }
            val projection = arrayOf(MediaStore.MediaColumns.SIZE)
            val selection = when (category) {
                MediaCategory.DOCUMENTS -> {
                    val exts = listOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "rtf", "odt", "epub")
                    exts.joinToString(" OR ") { "${MediaStore.MediaColumns.DATA} LIKE '%.$it'" }
                }
                MediaCategory.APKS -> "${MediaStore.MediaColumns.DATA} LIKE '%.apk'"
                MediaCategory.RECENT -> "${MediaStore.MediaColumns.SIZE} > 0"
                else -> null
            }
            var totalBytes = 0L
            var count = 0
            val maxItems = if (category == MediaCategory.RECENT) 500 else Int.MAX_VALUE
            val sortOrder = if (category == MediaCategory.RECENT) "${MediaStore.MediaColumns.DATE_MODIFIED} DESC" else null
            resolver.query(uri, projection, selection, null, sortOrder)?.use { cursor ->
                val sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE)
                while (cursor.moveToNext() && count < maxItems) {
                    val size = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    totalBytes += size
                    count++
                }
            }
            totalBytes to count
        } catch (_: Exception) {
            0L to 0
        }
    }

    private fun buildShortcutList(): List<Pair<String, Path>> {
        val list = mutableListOf<Pair<String, Path>>()
        val seen = HashSet<String>()
        val bookmarks = Settings.BOOKMARK_DIRECTORIES.valueCompat
        for (bookmark in bookmarks) {
            val pathStr = bookmark.path.toString()
            if (seen.add(pathStr)) {
                list.add(bookmark.name to bookmark.path)
            }
        }
        @Suppress("DEPRECATION")
        val downloadDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (seen.add(downloadDir.absolutePath)) {
            list.add(
                application.getString(R.string.navigation_standard_directory_downloads) to
                    Paths.get(downloadDir.absolutePath)
            )
        }
        return list
    }

    private fun loadShortcuts(): List<HomeShortcutEntry> {
        return buildShortcutList().map { (title, path) ->
            var itemCount: Int? = null
            var totalBytes: Long? = null
            try {
                val file = File(path.toString())
                if (file.isDirectory) {
                    val children = file.listFiles()
                    if (children != null) {
                        itemCount = children.size
                        var bytes = 0L
                        var hasFile = false
                        for (child in children) {
                            if (child.isFile) {
                                bytes += child.length()
                                hasFile = true
                            }
                        }
                        if (hasFile) {
                            totalBytes = bytes
                        }
                    }
                }
            } catch (_: Exception) {
            }
            HomeShortcutEntry(title, path, totalBytes, itemCount)
        }
    }

    override fun onInactive() {
        super.onInactive()
    }

    private data class CategorySpec(
        val category: MediaCategory,
        @StringRes val labelRes: Int,
        @DrawableRes val iconRes: Int,
        @ColorRes val colorRes: Int
    )

    companion object {
        private val CATEGORY_SPECS = listOf(
            CategorySpec(
                MediaCategory.APKS,
                R.string.home_category_app,
                R.drawable.m3e_apps_icon_24dp,
                R.color.m3e_cat_app
            ),
            CategorySpec(
                MediaCategory.AUDIO,
                R.string.home_category_audio,
                R.drawable.audio_icon_white_24dp,
                R.color.m3e_cat_audio
            ),
            CategorySpec(
                MediaCategory.DOCUMENTS,
                R.string.home_category_document,
                R.drawable.document_icon_white_24dp,
                R.color.m3e_cat_document
            ),
            CategorySpec(
                MediaCategory.IMAGES,
                R.string.home_category_image,
                R.drawable.image_icon_white_24dp,
                R.color.m3e_cat_image
            ),
            CategorySpec(
                MediaCategory.RECENT,
                R.string.home_category_recent,
                R.drawable.m3e_schedule_icon_24dp,
                R.color.m3e_cat_recent
            ),
            CategorySpec(
                MediaCategory.VIDEOS,
                R.string.home_category_video,
                R.drawable.m3e_play_arrow_24dp,
                R.color.m3e_cat_video
            )
        )

        fun formatCategoryMeta(bytes: Long, count: Int): String =
            "${bytes.asFileSize().formatIec()} | $count"
    }
}
