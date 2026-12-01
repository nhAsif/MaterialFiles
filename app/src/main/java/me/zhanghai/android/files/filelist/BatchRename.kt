/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.util.asFileNameOrNull
import java.time.DateTimeException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class BatchRenameCase { KEEP, LOWER, UPPER, TITLE }

class BatchRenameRules(
    val search: String,
    val replacement: String,
    val useRegex: Boolean,
    val ignoreCase: Boolean,
    val case: BatchRenameCase,
    val insertTemplate: String,
    val insertAtStart: Boolean,
    val numberStart: Long,
    val numberStep: Long,
    val baseNameOnly: Boolean
)

enum class BatchRenameProblem { EMPTY, INVALID, DUPLICATE, EXISTS }

class BatchRenameItem(val file: FileItem, val newName: String, val problem: BatchRenameProblem?)

private val NUMBER_TOKEN = Regex("""\{n(?::(\d+))?\}""")
private val DATE_TOKEN = Regex("""\{(now|mod)(?::([^}]+))?\}""")
private val TITLE_WORD_START = Regex("""(?<=^|[\s_\-.])\p{L}""")

/**
 * Computes new names for [files] (in the given order).
 *
 * Template tokens for insertion: `{n}` / `{n:3}` for the running number (optionally zero-padded),
 * `{now:pattern}` for the current time and `{mod:pattern}` for the modification time, where
 * pattern is a [DateTimeFormatter] pattern (default `yyyyMMdd`).
 *
 * @throws IllegalArgumentException if the search regex or a date pattern is invalid.
 */
fun computeBatchRename(
    files: List<FileItem>,
    rules: BatchRenameRules,
    existsOutside: (String) -> Boolean
): List<BatchRenameItem> {
    val searchRegex = if (rules.search.isEmpty()) {
        null
    } else {
        val options = if (rules.ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet()
        Regex(if (rules.useRegex) rules.search else Regex.escape(rules.search), options)
    }
    val replacement = if (rules.useRegex) rules.replacement else
        Regex.escapeReplacement(rules.replacement)
    val now = Instant.now()
    val zone = ZoneId.systemDefault()

    val newNames = files.mapIndexed { index, file ->
        val isDirectory = file.attributesNoFollowLinks.isDirectory
        val (baseName, extension) = if (rules.baseNameOnly && !isDirectory) {
            splitExtension(file.name)
        } else {
            file.name to ""
        }
        var newBaseName = searchRegex?.replace(baseName, replacement) ?: baseName
        newBaseName = when (rules.case) {
            BatchRenameCase.KEEP -> newBaseName
            BatchRenameCase.LOWER -> newBaseName.lowercase()
            BatchRenameCase.UPPER -> newBaseName.uppercase()
            BatchRenameCase.TITLE -> newBaseName.lowercase()
                .replace(TITLE_WORD_START) { it.value.uppercase() }
        }
        if (rules.insertTemplate.isNotEmpty()) {
            val inserted = expandInsertTemplate(rules, index, file, now, zone)
            newBaseName = if (rules.insertAtStart) {
                inserted + newBaseName
            } else {
                newBaseName + inserted
            }
        }
        newBaseName + extension
    }

    val unchangedNames = files.indices.filter { newNames[it] == files[it].name }
        .mapTo(mutableSetOf()) { files[it].name }
    val counts = newNames.groupingBy { it }.eachCount()
    return files.mapIndexed { index, file ->
        val newName = newNames[index]
        val problem = when {
            newName.isEmpty() -> BatchRenameProblem.EMPTY
            newName.asFileNameOrNull() == null -> BatchRenameProblem.INVALID
            counts[newName]!! > 1 -> BatchRenameProblem.DUPLICATE
            newName != file.name && (newName in unchangedNames || existsOutside(newName)) ->
                BatchRenameProblem.EXISTS
            else -> null
        }
        BatchRenameItem(file, newName, problem)
    }
}

private fun splitExtension(name: String): Pair<String, String> {
    val index = name.lastIndexOf('.')
    return if (index <= 0) name to "" else name.substring(0, index) to name.substring(index)
}

private fun expandInsertTemplate(
    rules: BatchRenameRules,
    index: Int,
    file: FileItem,
    now: Instant,
    zone: ZoneId
): String {
    val numbered = rules.insertTemplate.replace(NUMBER_TOKEN) { match ->
        val number = rules.numberStart + index * rules.numberStep
        val width = match.groupValues[1].toIntOrNull() ?: 0
        number.toString().padStart(width, '0')
    }
    return numbered.replace(DATE_TOKEN) { match ->
        val instant = if (match.groupValues[1] == "now") {
            now
        } else {
            file.attributes.lastModifiedTime().toInstant()
        }
        val pattern = match.groupValues[2].ifEmpty { "yyyyMMdd" }
        try {
            DateTimeFormatter.ofPattern(pattern, Locale.ROOT).withZone(zone).format(instant)
        } catch (e: DateTimeException) {
            throw IllegalArgumentException(e)
        }
    }
}
