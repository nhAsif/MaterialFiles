/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDialogFragment
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import java8.nio.file.Path
import me.zhanghai.android.files.databinding.BatchRenameDialogBinding
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.layoutInflater
import me.zhanghai.android.files.util.putArgs
import me.zhanghai.android.files.util.show

class BatchRenameDialogFragment : AppCompatDialogFragment() {
    private val args by args<Args>()

    private lateinit var binding: BatchRenameDialogBinding

    private val listener: Listener
        get() = requireParentFragment() as Listener

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        binding = BatchRenameDialogBinding.inflate(requireContext().layoutInflater)
        binding.caseSpinner.adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_dropdown_item,
            listOf(
                getString(R.string.batch_rename_case_keep),
                getString(R.string.batch_rename_case_lower),
                getString(R.string.batch_rename_case_upper),
                getString(R.string.batch_rename_case_title)
            )
        )
        val editTexts = listOf(
            binding.searchEdit, binding.replaceEdit, binding.insertEdit,
            binding.numberStartEdit, binding.numberStepEdit
        )
        editTexts.forEach { it.doAfterTextChanged { updatePreview() } }
        listOf(
            binding.regexCheck, binding.ignoreCaseCheck, binding.baseNameOnlyCheck,
            binding.insertAtStartCheck
        ).forEach { it.setOnCheckedChangeListener { _, _ -> updatePreview() } }
        binding.caseSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) =
                updatePreview()

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        val dialog = MaterialAlertDialogBuilder(requireContext(), theme)
            .setTitle(R.string.batch_rename_title)
            .setView(binding.root)
            .setPositiveButton(android.R.string.ok, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { onOk(dialog) }
            updatePreview()
        }
        return dialog
    }

    private fun buildRules(): BatchRenameRules? {
        val numberStart = binding.numberStartEdit.text.toString().toLongOrNull() ?: return null
        val numberStep = binding.numberStepEdit.text.toString().toLongOrNull() ?: return null
        val case = BatchRenameCase.values()[binding.caseSpinner.selectedItemPosition]
        return BatchRenameRules(
            search = binding.searchEdit.text.toString(),
            replacement = binding.replaceEdit.text.toString(),
            useRegex = binding.regexCheck.isChecked,
            ignoreCase = binding.ignoreCaseCheck.isChecked,
            case = case,
            insertTemplate = binding.insertEdit.text.toString(),
            insertAtStart = binding.insertAtStartCheck.isChecked,
            numberStart = numberStart,
            numberStep = numberStep,
            baseNameOnly = binding.baseNameOnlyCheck.isChecked
        )
    }

    private fun computeItems(): Pair<List<BatchRenameItem>?, String?> {
        val rules = buildRules() ?: return null to getString(R.string.batch_rename_error_number)
        val files = args.files.toList()
        val selectedNames = files.mapTo(mutableSetOf()) { it.name }
        return try {
            val items = computeBatchRename(files, rules) { name ->
                name !in selectedNames && listener.hasFileWithName(name)
            }
            items to null
        } catch (e: IllegalArgumentException) {
            null to getString(R.string.batch_rename_error_pattern)
        }
    }

    private fun updatePreview() {
        val (items, error) = computeItems()
        val dialog = dialog as? AlertDialog
        val positive = dialog?.getButton(AlertDialog.BUTTON_POSITIVE)
        if (items == null) {
            binding.previewText.text = error
            positive?.isEnabled = false
            return
        }
        val hasProblem = items.any { it.problem != null }
        val changed = items.filter { it.newName != it.file.name }
        binding.previewText.text = if (changed.isEmpty()) {
            getString(R.string.batch_rename_preview_none)
        } else {
            changed.take(PREVIEW_LIMIT).joinToString("\n") { item ->
                val suffix = item.problem?.let { " (${getString(problemRes(it))})" }.orEmpty()
                "${item.file.name} → ${item.newName}$suffix"
            }
        }
        positive?.isEnabled = !hasProblem && changed.isNotEmpty()
    }

    private fun onOk(dialog: AlertDialog) {
        val (items, _) = computeItems()
        if (items == null || items.any { it.problem != null }) {
            return
        }
        val renames = items.filter { it.newName != it.file.name }
        if (renames.isEmpty()) {
            return
        }
        listener.batchRenameFiles(renames.map { it.file.path to it.newName })
        dialog.dismiss()
    }

    private fun problemRes(problem: BatchRenameProblem): Int = when (problem) {
        BatchRenameProblem.EMPTY -> R.string.file_name_error_empty
        BatchRenameProblem.INVALID -> R.string.file_name_error_invalid
        BatchRenameProblem.DUPLICATE -> R.string.batch_rename_error_duplicate
        BatchRenameProblem.EXISTS -> R.string.file_name_error_already_exists
    }

    companion object {
        private const val PREVIEW_LIMIT = 20

        fun show(files: FileItemSet, fragment: Fragment) {
            BatchRenameDialogFragment().putArgs(Args(files)).show(fragment)
        }
    }

    @Parcelize
    class Args(val files: FileItemSet) : ParcelableArgs

    interface Listener {
        fun hasFileWithName(name: String): Boolean
        fun batchRenameFiles(renames: List<Pair<Path, String>>)
    }
}
