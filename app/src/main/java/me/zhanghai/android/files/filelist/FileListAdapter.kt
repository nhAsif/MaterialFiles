/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.content.ClipData
import android.content.res.ColorStateList
import android.graphics.Outline
import android.os.Build
import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import coil.dispose
import coil.load
import java8.nio.file.Path
import me.zhanghai.android.fastscroll.PopupTextProvider
import me.zhanghai.android.files.R
import me.zhanghai.android.files.coil.AppIconPackageName
import me.zhanghai.android.files.compat.getDrawableCompat
import me.zhanghai.android.files.compat.isSingleLineCompat
import me.zhanghai.android.files.databinding.FileItemColumnBinding
import me.zhanghai.android.files.databinding.FileItemDetailedListBinding
import me.zhanghai.android.files.databinding.FileItemGalleryBinding
import me.zhanghai.android.files.databinding.FileItemGridBinding
import me.zhanghai.android.files.databinding.FileItemListBinding
import me.zhanghai.android.files.file.FileItem
import me.zhanghai.android.files.file.MimeTypeIcon
import me.zhanghai.android.files.file.fileSize
import me.zhanghai.android.files.file.formatShort
import me.zhanghai.android.files.file.icon
import me.zhanghai.android.files.file.iconRes
import me.zhanghai.android.files.file.isApk
import me.zhanghai.android.files.provider.archive.isArchivePath
import me.zhanghai.android.files.provider.common.isEncrypted
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.theme.custom.CustomThemeHelper
import me.zhanghai.android.files.theme.custom.IconPackHelper
import me.zhanghai.android.files.theme.custom.IconPackStyle
import me.zhanghai.android.files.ui.AnimatedListAdapter
import me.zhanghai.android.files.ui.CheckableForegroundLinearLayout
import me.zhanghai.android.files.ui.M3eMotion
import me.zhanghai.android.files.ui.SegmentedCardHelper
import me.zhanghai.android.files.util.dpToDimension
import me.zhanghai.android.files.util.dpToDimensionPixelSize
import me.zhanghai.android.files.util.getColorByAttr
import me.zhanghai.android.files.util.layoutInflater
import me.zhanghai.android.files.util.valueCompat
import java.util.Locale

class FileListAdapter(
    private val listener: Listener
) : AnimatedListAdapter<FileItem, FileListAdapter.ViewHolder>(CALLBACK), PopupTextProvider {
    private var isSearching = false

    private lateinit var _viewType: FileViewType
    var viewType: FileViewType
        get() = _viewType
        set(value) {
            _viewType = value
            if (!isSearching) {
                super.replace(list, true)
            }
        }

    var customOrder: List<String> = emptyList()
        set(value) {
            if (field == value) {
                return
            }
            field = value
            if (!isSearching && this::_sortOptions.isInitialized &&
                _sortOptions.by == FileSortOptions.By.CUSTOM) {
                val sortedList = list.sortedWith(_sortOptions.createComparator(value))
                super.replace(sortedList, true)
                rebuildFilePositionMap()
            }
        }

    private lateinit var _sortOptions: FileSortOptions
    var sortOptions: FileSortOptions
        get() = _sortOptions
        set(value) {
            _sortOptions = value
            if (!isSearching) {
                val sortedList = list.sortedWith(value.createComparator(customOrder))
                super.replace(sortedList, true)
                rebuildFilePositionMap()
            }
        }

    var pickOptions: PickOptions? = null
        set(value) {
            field = value
            notifyItemRangeChanged(0, itemCount, PAYLOAD_STATE_CHANGED)
        }

    var isDualPaneDragEnabled: Boolean = false
    var currentDirectoryPath: Path? = null

    private val selectedFiles = fileItemSetOf()

    private val filePositionMap = mutableMapOf<Path, Int>()

    private lateinit var _nameEllipsize: TextUtils.TruncateAt
    var nameEllipsize: TextUtils.TruncateAt
        get() = _nameEllipsize
        set(value) {
            _nameEllipsize = value
            notifyItemRangeChanged(0, itemCount, PAYLOAD_STATE_CHANGED)
        }

    fun replaceSelectedFiles(files: FileItemSet) {
        val changedFiles = fileItemSetOf()
        val iterator = selectedFiles.iterator()
        while (iterator.hasNext()) {
            val file = iterator.next()
            if (file !in files) {
                iterator.remove()
                changedFiles.add(file)
            }
        }
        for (file in files) {
            if (file !in selectedFiles) {
                selectedFiles.add(file)
                changedFiles.add(file)
            }
        }
        for (file in changedFiles) {
            val position = filePositionMap[file.path]
            position?.let { notifyItemChanged(it, PAYLOAD_STATE_CHANGED) }
        }
    }

    private fun selectFile(file: FileItem) {
        if (!isFileSelectable(file)) {
            return
        }
        val selected = file in selectedFiles
        val pickOptions = pickOptions
        if (!selected && pickOptions != null && !pickOptions.allowMultiple) {
            listener.clearSelectedFiles()
        }
        listener.selectFile(file, !selected)
    }

    fun selectAllFiles() {
        val files = fileItemSetOf()
        for (index in 0..<itemCount) {
            val file = getItem(index)
            if (isFileSelectable(file)) {
                files.add(file)
            }
        }
        listener.selectFiles(files, true)
    }

    private fun isFileSelectable(file: FileItem): Boolean {
        val pickOptions = pickOptions ?: return true
        return when (pickOptions.mode) {
            PickOptions.Mode.OPEN_FILE, PickOptions.Mode.CREATE_FILE ->
                !file.attributes.isDirectory &&
                    pickOptions.mimeTypes.any { it.match(file.mimeType) }
            PickOptions.Mode.OPEN_DIRECTORY -> file.attributes.isDirectory
        }
    }

    override fun clear() {
        super.clear()

        rebuildFilePositionMap()
    }

    @Deprecated("", ReplaceWith("replaceListAndSearching(list, searching)"))
    override fun replace(list: List<FileItem>, clear: Boolean) {
        throw UnsupportedOperationException()
    }

    fun replaceListAndIsSearching(list: List<FileItem>, isSearching: Boolean) {
        val clear = this.isSearching != isSearching
        this.isSearching = isSearching
        val sortedList = if (!isSearching) {
            list.sortedWith(sortOptions.createComparator(customOrder))
        } else {
            list
        }
        super.replace(sortedList, clear)
        rebuildFilePositionMap()
    }

    fun moveItem(fromPosition: Int, toPosition: Int): List<String>? {
        if (fromPosition < 0 || toPosition < 0 ||
            fromPosition >= itemCount || toPosition >= itemCount ||
            fromPosition == toPosition) {
            return null
        }
        val mutableList = list.toMutableList()
        val item = mutableList.removeAt(fromPosition)
        mutableList.add(toPosition, item)
        super.replace(mutableList, true)
        rebuildFilePositionMap()
        return mutableList.map { it.name }
    }

    private fun rebuildFilePositionMap() {
        filePositionMap.clear()
        for (index in 0..<itemCount) {
            val file = getItem(index)
            filePositionMap[file.path] = index
        }
    }

    override fun getItemViewType(position: Int): Int = viewType.ordinal

    private fun isListLikeViewType(viewType: FileViewType): Boolean =
        viewType == FileViewType.LIST ||
            viewType == FileViewType.DETAILED_LIST ||
            viewType == FileViewType.COLUMNS

    private fun isGridLikeViewType(viewType: FileViewType): Boolean =
        viewType == FileViewType.GRID || viewType == FileViewType.GALLERY

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val viewType = FileViewType.entries[viewType]
        val inflater = parent.context.layoutInflater
        val holder = when (viewType) {
            FileViewType.LIST -> ViewHolder(FileItemListBinding.inflate(inflater, parent, false))
            FileViewType.DETAILED_LIST ->
                ViewHolder(FileItemDetailedListBinding.inflate(inflater, parent, false))
            FileViewType.GRID -> ViewHolder(FileItemGridBinding.inflate(inflater, parent, false))
            FileViewType.GALLERY ->
                ViewHolder(FileItemGalleryBinding.inflate(inflater, parent, false))
            FileViewType.COLUMNS ->
                ViewHolder(FileItemColumnBinding.inflate(inflater, parent, false))
        }
        return holder.apply {
            val context = itemLayout.context
            if (isListLikeViewType(viewType)) {
                checkableBadgeImage?.isVisible = false
                selectionCheckImage?.background =
                    SegmentedCardHelper.createSelectionCheckBackground(context)
                thumbnailImage.apply {
                    clipToOutline = true
                    outlineProvider = object : ViewOutlineProvider() {
                        override fun getOutline(view: View, outline: Outline) {
                            val radius = context.dpToDimension(12f)
                            outline.setRoundRect(0, 0, view.width, view.height, radius)
                        }
                    }
                }
            } else {
                // M3E Grid / Gallery view
                itemLayout.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                    val margin = context.dpToDimensionPixelSize(4)
                    setMargins(margin, margin, margin, margin)
                }
            }
            thumbnailOutlineView?.apply {
                background = context.getDrawableCompat(
                    R.drawable.file_item_grid_thumbnail_outline_material3
                )
            }
            popupMenu = PopupMenu(menuButton.context, menuButton)
                .apply { inflate(R.menu.file_item) }
            menuButton.setOnClickListener { popupMenu.show() }
        }
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        throw UnsupportedOperationException()
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int, payloads: List<Any>) {
        val file = getItem(position)
        val isDirectory = file.attributes.isDirectory
        val isEnabled = isFileSelectable(file) || isDirectory
        holder.itemLayout.isEnabled = isEnabled
        holder.menuButton.isEnabled = isEnabled
        val menu = holder.popupMenu.menu
        val path = file.path
        val hasPickOptions = pickOptions != null
        val isReadOnly = path.fileSystem.isReadOnly
        menu.findItem(R.id.action_cut).isVisible = !hasPickOptions && !isReadOnly
        menu.findItem(R.id.action_copy).isVisible = !hasPickOptions
        val checked = file in selectedFiles
        val wasChecked = holder.itemLayout.isChecked
        holder.itemLayout.isChecked = checked
        val context = holder.itemLayout.context
        val palette = CustomThemeHelper.getActivePalette()
        val iconPackStyle = Settings.ICON_PACK_STYLE.valueCompat
        val isListLike = isListLikeViewType(viewType)
        if (isListLike) {
            val groupPosition = getGroupPosition(position, isDirectory)
            SegmentedCardHelper.updateListCardBackground(
                holder.itemLayout, groupPosition, checked, palette
            )
            SegmentedCardHelper.applyTonalBadge(
                holder.iconLayout,
                holder.iconImage,
                file.mimeType.icon,
                checked,
                palette,
                applyIconTint = iconPackStyle == IconPackStyle.DEFAULT
            )
            holder.selectionCheckImage?.let { checkView ->
                SegmentedCardHelper.updateSelectionCheckView(checkView, palette)
                if (checked) {
                    checkView.isVisible = true
                    if (!wasChecked && payloads.isNotEmpty()) {
                        checkView.scaleX = 0.5f
                        checkView.scaleY = 0.5f
                        M3eMotion.springScale(checkView, 1f)
                    } else {
                        checkView.scaleX = 1f
                        checkView.scaleY = 1f
                    }
                } else {
                    checkView.isVisible = false
                }
            }
        } else {
            SegmentedCardHelper.updateGridCardBackground(holder.itemLayout, checked, palette)
        }
        val targetScale = if (checked) 0.985f else 1f
        if (payloads.isNotEmpty() && checked != wasChecked) {
            M3eMotion.springScale(holder.itemLayout, targetScale)
        } else {
            holder.itemLayout.scaleX = targetScale
            holder.itemLayout.scaleY = targetScale
        }
        val primaryTextColor = if (palette != null) {
            if (checked) palette.onSecondaryContainerColor else palette.onSurfaceColor
        } else {
            context.getColorByAttr(
                if (checked) {
                    com.google.android.material.R.attr.colorOnSecondaryContainer
                } else {
                    com.google.android.material.R.attr.colorOnSurface
                }
            )
        }
        val secondaryTextColor = if (palette != null) {
            if (checked) palette.onSecondaryContainerColor else palette.onSurfaceVariantColor
        } else {
            context.getColorByAttr(
                if (checked) {
                    com.google.android.material.R.attr.colorOnSecondaryContainer
                } else {
                    com.google.android.material.R.attr.colorOnSurfaceVariant
                }
            )
        }
        holder.nameText.setTextColor(primaryTextColor)
        holder.descriptionText?.setTextColor(secondaryTextColor)
        holder.extraDetailsText?.setTextColor(secondaryTextColor)
        holder.menuButton.imageTintList = ColorStateList.valueOf(
            if (checked) {
                primaryTextColor
            } else {
                palette?.onSurfaceVariantColor
                    ?: context.getColorByAttr(androidx.appcompat.R.attr.colorControlNormal)
            }
        )
        holder.nameText.apply {
            if (isSingleLineCompat) {
                val nameEllipsize = nameEllipsize
                ellipsize = nameEllipsize
                isSelected = nameEllipsize == TextUtils.TruncateAt.MARQUEE
            }
        }
        if (payloads.isNotEmpty()) {
            return
        }
        bindViewHolderAnimation(holder)
        holder.itemLayout.apply {
            setOnClickListener {
                if (selectedFiles.isEmpty()) {
                    listener.openFile(file)
                } else {
                    M3eMotion.performSegmentTickHaptic(this)
                    selectFile(file)
                }
            }
            setOnLongClickListener {
                if (selectedFiles.isEmpty()) {
                    M3eMotion.performLongPressHaptic(this)
                    selectFile(file)
                } else {
                    listener.openFile(file)
                }
                true
            }
        }
        holder.iconLayout.setOnClickListener {
            M3eMotion.performSegmentTickHaptic(it)
            selectFile(file)
        }
        holder.iconLayout.setOnLongClickListener { view ->
            if (!isDualPaneDragEnabled) {
                return@setOnLongClickListener false
            }
            val filesToDrag = if (file in selectedFiles) selectedFiles.toList() else listOf(file)
            val clipData = ClipData.newPlainText("files", filesToDrag.joinToString("\n") { it.name })
            val dragData = DragTransferData(currentDirectoryPath, filesToDrag)
            val shadow = View.DragShadowBuilder(holder.itemLayout)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                view.startDragAndDrop(clipData, shadow, dragData, 0)
            } else {
                @Suppress("DEPRECATION")
                view.startDrag(clipData, shadow, dragData, 0)
            }
            true
        }
        val iconRes = if (isDirectory && isListLike && iconPackStyle == IconPackStyle.DEFAULT) {
            R.drawable.m3e_folder_filled_24dp
        } else {
            file.mimeType.iconRes
        }
        holder.iconImage.apply {
            isVisible = true
            if (iconPackStyle != IconPackStyle.DEFAULT) {
                IconPackHelper.applyFileIcon(
                    this, file.mimeType.icon, imageTintList, palette, iconPackStyle
                )
            } else {
                dispose()
                setImageResource(iconRes)
                if (!isListLike) {
                    imageTintList = if (isDirectory) {
                        ColorStateList.valueOf(
                            IconPackHelper.getDirectoryTint(context, palette, iconPackStyle)
                        )
                    } else {
                        null
                    }
                }
            }
        }
        holder.directoryThumbnailImage?.apply {
            isVisible = isDirectory
            if (isDirectory) {
                IconPackHelper.applyDirectoryThumbnail(this, palette, iconPackStyle)
            } else {
                dispose()
                setImageDrawable(null)
            }
        }
        holder.thumbnailOutlineView?.isVisible = !isDirectory
        val supportsThumbnail = file.supportsThumbnail
        val shouldLoadThumbnailIcon = supportsThumbnail && holder.thumbnailIconImage != null &&
            file.mimeType.isApk
        val attributes = file.attributes
        holder.thumbnailIconImage?.apply {
            dispose()
            isVisible = !isDirectory
            if (iconPackStyle != IconPackStyle.DEFAULT) {
                IconPackHelper.applyFileIcon(
                    this, file.mimeType.icon, null, palette, iconPackStyle
                )
            } else {
                setImageResource(iconRes)
                imageTintList = null
            }
            if (shouldLoadThumbnailIcon) {
                load(path to attributes)
            }
        }
        holder.thumbnailImage.apply {
            dispose()
            setImageDrawable(null)
            val shouldLoadThumbnail = supportsThumbnail && !shouldLoadThumbnailIcon
            isVisible = shouldLoadThumbnail
            if (shouldLoadThumbnail) {
                load(path to attributes) {
                    listener { _, _ ->
                        val iconImage = holder.thumbnailIconImage ?: holder.iconImage
                        iconImage.isVisible = false
                    }
                }
            }
        }
        val hasAppIconBadge = file.appDirectoryPackageName != null
        holder.appIconBadgeImage.apply {
            dispose()
            setImageDrawable(null)
            val appDirectoryPackageName = file.appDirectoryPackageName
            isVisible = hasAppIconBadge
            if (hasAppIconBadge) {
                load(AppIconPackageName(appDirectoryPackageName!!))
            }
        }
        holder.badgeImage.apply {
            val badgeIconRes = if (file.attributesNoFollowLinks.isSymbolicLink) {
                if (file.isSymbolicLinkBroken) {
                    R.drawable.error_badge_icon_18dp
                } else {
                    R.drawable.symbolic_link_badge_icon_18dp
                }
            } else if (file.attributesNoFollowLinks.isEncrypted()) {
                R.drawable.encrypted_badge_icon_18dp
            } else {
                null
            }
            val folderBadgeSpec = if (badgeIconRes == null && !hasAppIconBadge && isDirectory && isListLike) {
                SegmentedCardHelper.resolveFolderCategoryBadge(file.name)
            } else {
                null
            }
            when {
                badgeIconRes != null -> {
                    isVisible = true
                    setPadding(0, 0, 0, 0)
                    setBackgroundResource(R.drawable.badge_background_18dp)
                    imageTintList = null
                    setImageResource(badgeIconRes)
                }
                folderBadgeSpec != null -> {
                    isVisible = true
                    SegmentedCardHelper.applyFolderCategoryBadge(this, folderBadgeSpec)
                }
                else -> {
                    isVisible = false
                    setImageDrawable(null)
                }
            }
        }
        holder.nameText.text = file.name
        holder.descriptionText?.text = if (isDirectory) {
            val context = holder.descriptionText!!.context
            attributes.lastModifiedTime().toInstant().formatShort(context)
        } else {
            val context = holder.descriptionText!!.context
            val lastModificationTime = attributes.lastModifiedTime().toInstant()
                .formatShort(context)
            val size = attributes.fileSize.formatIec()
            val descriptionSeparator = context.getString(R.string.file_item_description_separator)
            listOf(lastModificationTime, size).joinToString(descriptionSeparator)
        }
        holder.itemCountText?.apply {
            val count = file.directoryItemCount
            if (isDirectory && count != null && !checked) {
                isVisible = true
                text = "($count)"
                setTextColor(
                    palette?.outlineColor ?: context.getColorByAttr(
                        com.google.android.material.R.attr.colorOutline
                    )
                )
            } else {
                isVisible = false
            }
        }
        holder.extraDetailsText?.text = if (viewType == FileViewType.DETAILED_LIST && !isDirectory) {
            val context = holder.extraDetailsText!!.context
            val descriptionSeparator = context.getString(R.string.file_item_description_separator)
            val exactBytes = "${attributes.size()} B"
            listOf(file.mimeType.value, exactBytes).joinToString(descriptionSeparator)
        } else {
            null
        }
        val isArchivePath = path.isArchivePath
        menu.findItem(R.id.action_copy)
            .setTitle(if (isArchivePath) R.string.file_item_action_extract else R.string.copy)
        menu.findItem(R.id.action_delete).isVisible = !isReadOnly
        menu.findItem(R.id.action_rename).isVisible = !isReadOnly
        menu.findItem(R.id.action_extract).isVisible = file.isArchiveFile
        menu.findItem(R.id.action_archive).isVisible = !isArchivePath
        menu.findItem(R.id.action_add_bookmark).isVisible = isDirectory
        holder.popupMenu.setOnMenuItemClickListener {
            when (it.itemId) {
                R.id.action_open_with -> {
                    listener.openFileWith(file)
                    true
                }
                R.id.action_cut -> {
                    listener.cutFile(file)
                    true
                }
                R.id.action_copy -> {
                    listener.copyFile(file)
                    true
                }
                R.id.action_delete -> {
                    listener.confirmDeleteFile(file)
                    true
                }
                R.id.action_rename -> {
                    listener.showRenameFileDialog(file)
                    true
                }
                R.id.action_extract -> {
                    listener.extractFile(file)
                    true
                }
                R.id.action_archive -> {
                    listener.showCreateArchiveDialog(file)
                    true
                }
                R.id.action_share -> {
                    listener.shareFile(file)
                    true
                }
                R.id.action_copy_path -> {
                    listener.copyPath(file)
                    true
                }
                R.id.action_add_bookmark -> {
                    listener.addBookmark(file)
                    true
                }
                R.id.action_create_shortcut -> {
                    listener.createShortcut(file)
                    true
                }
                R.id.action_properties -> {
                    listener.showPropertiesDialog(file)
                    true
                }
                else -> false
            }
        }
    }

    override fun getPopupText(view: View, position: Int): CharSequence {
        val file = getItem(position)
        return when (sortOptions.by) {
            FileSortOptions.By.NAME -> file.name.take(1).uppercase(Locale.getDefault())
            FileSortOptions.By.TYPE -> file.extension.uppercase(Locale.getDefault())
            FileSortOptions.By.SIZE -> file.attributes.fileSize.formatHumanReadable(view.context)
            FileSortOptions.By.LAST_MODIFIED ->
                file.attributes.lastModifiedTime().toInstant().formatShort(view.context)
            FileSortOptions.By.CUSTOM -> file.name.take(1).uppercase(Locale.getDefault())
        }
    }

    private fun getGroupPosition(
        position: Int,
        isDirectory: Boolean
    ): SegmentedCardHelper.GroupPosition {
        val hasPrevSameGroup = position > 0 &&
            getItem(position - 1).attributes.isDirectory == isDirectory
        val hasNextSameGroup = position < itemCount - 1 &&
            getItem(position + 1).attributes.isDirectory == isDirectory
        return when {
            !hasPrevSameGroup && !hasNextSameGroup -> SegmentedCardHelper.GroupPosition.SINGLE
            !hasPrevSameGroup -> SegmentedCardHelper.GroupPosition.TOP
            !hasNextSameGroup -> SegmentedCardHelper.GroupPosition.BOTTOM
            else -> SegmentedCardHelper.GroupPosition.MIDDLE
        }
    }

    override val isAnimationEnabled: Boolean
        get() = Settings.FILE_LIST_ANIMATION.valueCompat

    companion object {
        private val PAYLOAD_STATE_CHANGED = Any()

        private val CALLBACK = object : DiffUtil.ItemCallback<FileItem>() {
            override fun areItemsTheSame(oldItem: FileItem, newItem: FileItem): Boolean =
                oldItem.path == newItem.path

            override fun areContentsTheSame(oldItem: FileItem, newItem: FileItem): Boolean =
                oldItem == newItem
        }
    }

    class ViewHolder private constructor(
        root: View,
        val itemLayout: CheckableForegroundLinearLayout,
        val iconLayout: View,
        val iconImage: ImageView,
        val directoryThumbnailImage: ImageView?,
        val thumbnailOutlineView: View?,
        val thumbnailIconImage: ImageView?,
        val thumbnailImage: ImageView,
        val appIconBadgeImage: ImageView,
        val badgeImage: ImageView,
        val checkableBadgeImage: ImageView?,
        val selectionCheckImage: ImageView?,
        val itemCountText: TextView?,
        val nameText: TextView,
        val descriptionText: TextView?,
        val extraDetailsText: TextView?,
        val menuButton: ImageButton
    ) : RecyclerView.ViewHolder(root) {
        constructor(binding: FileItemListBinding) : this(
            binding.root,
            binding.itemLayout,
            binding.iconLayout,
            binding.iconImage,
            null,
            null,
            null,
            binding.thumbnailImage,
            binding.appIconBadgeImage,
            binding.badgeImage,
            binding.checkableBadgeImage,
            binding.selectionCheckImage,
            binding.itemCountText,
            binding.nameText,
            binding.descriptionText,
            null,
            binding.menuButton
        )

        constructor(binding: FileItemDetailedListBinding) : this(
            binding.root,
            binding.itemLayout,
            binding.iconLayout,
            binding.iconImage,
            null,
            null,
            null,
            binding.thumbnailImage,
            binding.appIconBadgeImage,
            binding.badgeImage,
            binding.checkableBadgeImage,
            binding.selectionCheckImage,
            binding.itemCountText,
            binding.nameText,
            binding.descriptionText,
            binding.extraDetailsText,
            binding.menuButton
        )

        constructor(binding: FileItemGridBinding) : this(
            binding.root,
            binding.itemLayout,
            binding.iconLayout,
            binding.iconImage,
            binding.directoryThumbnailImage,
            binding.thumbnailOutlineView,
            binding.thumbnailIconImage,
            binding.thumbnailImage,
            binding.appIconBadgeImage,
            binding.badgeImage,
            null,
            null,
            null,
            binding.nameText,
            null,
            null,
            binding.menuButton
        )

        constructor(binding: FileItemGalleryBinding) : this(
            binding.root,
            binding.itemLayout,
            binding.iconLayout,
            binding.iconImage,
            binding.directoryThumbnailImage,
            binding.thumbnailOutlineView,
            binding.thumbnailIconImage,
            binding.thumbnailImage,
            binding.appIconBadgeImage,
            binding.badgeImage,
            null,
            null,
            null,
            binding.nameText,
            null,
            null,
            binding.menuButton
        )

        constructor(binding: FileItemColumnBinding) : this(
            binding.root,
            binding.itemLayout,
            binding.iconLayout,
            binding.iconImage,
            null,
            null,
            null,
            binding.thumbnailImage,
            binding.appIconBadgeImage,
            binding.badgeImage,
            binding.checkableBadgeImage,
            binding.selectionCheckImage,
            null,
            binding.nameText,
            null,
            null,
            binding.menuButton
        )

        lateinit var popupMenu: PopupMenu
    }

    interface Listener {
        fun clearSelectedFiles()
        fun selectFile(file: FileItem, selected: Boolean)
        fun selectFiles(files: FileItemSet, selected: Boolean)
        fun openFile(file: FileItem)
        fun openFileWith(file: FileItem)
        fun cutFile(file: FileItem)
        fun copyFile(file: FileItem)
        fun confirmDeleteFile(file: FileItem)
        fun showRenameFileDialog(file: FileItem)
        fun extractFile(file: FileItem)
        fun showCreateArchiveDialog(file: FileItem)
        fun shareFile(file: FileItem)
        fun copyPath(file: FileItem)
        fun addBookmark(file: FileItem)
        fun createShortcut(file: FileItem)
        fun showPropertiesDialog(file: FileItem)
    }

    data class DragTransferData(
        val sourcePath: Path?,
        val files: List<FileItem>
    )
}
