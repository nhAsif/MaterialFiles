/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.os.AsyncTask
import android.provider.MediaStore
import java8.nio.file.Paths
import me.zhanghai.android.files.app.application
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.file.loadFileItem
import me.zhanghai.android.files.navigation.MediaCategory
import me.zhanghai.android.files.util.CloseableLiveData
import me.zhanghai.android.files.util.Failure
import me.zhanghai.android.files.util.Loading
import me.zhanghai.android.files.util.Stateful
import me.zhanghai.android.files.util.Success
import me.zhanghai.android.files.util.valueCompat
import java.io.File
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future

class MediaCategoryFileListLiveData(
    private val category: MediaCategory
) : CloseableLiveData<Stateful<List<FileItem>>>() {
    private var future: Future<Unit>? = null

    init {
        loadValue()
    }

    fun loadValue() {
        future?.cancel(true)
        value = Loading(value?.value)
        future = (AsyncTask.THREAD_POOL_EXECUTOR as ExecutorService).submit<Unit> {
            val result = try {
                val files = queryMediaStore(category)
                Success(files)
            } catch (e: Exception) {
                Failure(valueCompat.value, e)
            }
            postValue(result)
        }
    }

    private fun queryMediaStore(category: MediaCategory): List<FileItem> {
        val resolver = application.contentResolver
        val uri = when (category) {
            MediaCategory.IMAGES -> MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            MediaCategory.VIDEOS -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            MediaCategory.AUDIO -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
            MediaCategory.DOCUMENTS, MediaCategory.APKS, MediaCategory.RECENT ->
                MediaStore.Files.getContentUri("external")
        }
        val projection = arrayOf(MediaStore.MediaColumns.DATA)
        val selection = when (category) {
            MediaCategory.DOCUMENTS -> {
                val exts = listOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "rtf", "odt", "epub")
                exts.joinToString(" OR ") { "${MediaStore.MediaColumns.DATA} LIKE '%.$it'" }
            }
            MediaCategory.APKS -> "${MediaStore.MediaColumns.DATA} LIKE '%.apk'"
            MediaCategory.RECENT -> "${MediaStore.MediaColumns.SIZE} > 0"
            else -> null
        }
        val maxItems = if (category == MediaCategory.RECENT) 500 else Int.MAX_VALUE
        val fileList = mutableListOf<FileItem>()
        val seenPaths = HashSet<String>()
        resolver.query(uri, projection, selection, null, "${MediaStore.MediaColumns.DATE_MODIFIED} DESC")?.use { cursor ->
            val dataCol = cursor.getColumnIndex(MediaStore.MediaColumns.DATA)
            if (dataCol < 0) return emptyList()
            while (cursor.moveToNext() && fileList.size < maxItems) {
                val filePath = cursor.getString(dataCol) ?: continue
                if (!seenPaths.add(filePath)) continue
                val file = File(filePath)
                if (!file.exists() || (category == MediaCategory.RECENT && !file.isFile)) continue
                try {
                    fileList.add(Paths.get(filePath).loadFileItem())
                } catch (_: Exception) {
                }
            }
        }
        return fileList
    }

    override fun close() {
        future?.cancel(true)
    }
}
