/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.os.Environment
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.shape.CornerFamily
import com.google.android.material.shape.MaterialShapeDrawable
import com.google.android.material.shape.ShapeAppearanceModel
import java8.nio.file.Path
import java8.nio.file.Paths
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.databinding.FileListHostFragmentBinding
import me.zhanghai.android.files.file.JavaFile
import me.zhanghai.android.files.file.asFileSize
import me.zhanghai.android.files.filelist.FileSortOptions.By
import me.zhanghai.android.files.filelist.FileSortOptions.Order
import me.zhanghai.android.files.ftpserver.FtpServerActivity
import me.zhanghai.android.files.navigation.MediaCategory
import me.zhanghai.android.files.navigation.NavigationFragment
import me.zhanghai.android.files.navigation.NavigationRootMapLiveData
import me.zhanghai.android.files.provider.linux.isLinuxPath
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.settings.SettingsActivity
import me.zhanghai.android.files.storage.AddStorageDialogActivity
import me.zhanghai.android.files.storage.FileSystemRoot
import me.zhanghai.android.files.theme.custom.ActivePalette
import me.zhanghai.android.files.theme.custom.CustomThemeHelper
import me.zhanghai.android.files.theme.custom.ThemeCustomizationActivity
import me.zhanghai.android.files.ui.M3eMotion
import me.zhanghai.android.files.ui.M3ePopoverMenu
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.createIntent
import me.zhanghai.android.files.util.dpToDimension
import me.zhanghai.android.files.util.dpToDimensionPixelSize
import me.zhanghai.android.files.util.extraPath
import me.zhanghai.android.files.util.getColorByAttr
import me.zhanghai.android.files.util.getColorStateListByAttr
import me.zhanghai.android.files.util.getDrawableByAttr
import me.zhanghai.android.files.util.putArgs
import me.zhanghai.android.files.util.showToast
import me.zhanghai.android.files.util.startActivitySafe
import me.zhanghai.android.files.util.valueCompat
import kotlin.math.roundToInt

class FileListHostFragment : Fragment(), NavigationFragment.Listener,
    FileListFragment.HostListener, FileListTabFragment.HostCallback {
    private val args by args<Args>()

    private lateinit var binding: FileListHostFragmentBinding
    private lateinit var navigationFragment: NavigationFragment
    private lateinit var pagerAdapter: TabPagerAdapter

    private val tabs = mutableListOf<TabInfo>()
    private val currentPathLiveData = MutableLiveData<Path>()
    private val homeCountPerTab = mutableMapOf<Long, Int>()
    private var focusedSecondaryPane = false
    private var isSearchBarOpen = false

    private val isPickMode: Boolean
        get() = when (args.intent.action) {
            Intent.ACTION_OPEN_DOCUMENT,
            Intent.ACTION_CREATE_DOCUMENT,
            Intent.ACTION_OPEN_DOCUMENT_TREE -> true
            else -> false
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View =
        FileListHostFragmentBinding.inflate(inflater, container, false)
            .also { binding = it }
            .root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.drawerLayout.setScrimColor(0x99000000.toInt())

        if (savedInstanceState == null) {
            navigationFragment = NavigationFragment()
            childFragmentManager.commit { add(R.id.navigationFragment, navigationFragment) }
        } else {
            navigationFragment = childFragmentManager.findFragmentById(R.id.navigationFragment)
                as NavigationFragment
        }
        navigationFragment.listener = this

        initTabs(savedInstanceState)

        pagerAdapter = TabPagerAdapter(this)
        binding.viewPager.adapter = pagerAdapter
        binding.viewPager.isUserInputEnabled = !isPickMode
        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                super.onPageSelected(position)
                renderPillTabs()
                updateHeaderAndDock()
                activeFileListFragment()?.let { currentPathLiveData.value = it.currentPath }
            }
        })

        binding.m3eHeaderLayout.isVisible = !isPickMode
        binding.menuButton.setOnClickListener { openNavigationDrawer() }
        binding.headerTitleButton.setOnClickListener { showLocationSwitcherMenu(it) }
        binding.overflowMenuButton.setOnClickListener { showOverflowPopover(it) }
        binding.tabSwitcherButton.setOnClickListener { showTabSwitcherPopover(it) }
        binding.tabOptionsButton.setOnClickListener { showTabOptionsPopover(it) }
        binding.telemetryHomeButton.setOnClickListener { navigateToHome() }
        binding.telemetryPillLayout.setOnClickListener { showBreadcrumbPopover(it) }

        binding.m3eSearchEdit.doAfterTextChanged { text ->
            val query = text?.toString() ?: ""
            activeFileListFragment()?.applyQuickFilterQuery(query)
        }
        binding.m3eSearchEdit.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH ||
                (event != null && event.keyCode == KeyEvent.KEYCODE_ENTER &&
                    event.action == KeyEvent.ACTION_DOWN)) {
                val query = binding.m3eSearchEdit.text.toString().trim()
                activeFileListFragment()?.submitDeepSearch(query)
                true
            } else {
                false
            }
        }
        binding.m3eSearchClearButton.setOnClickListener {
            if (binding.m3eSearchEdit.text.isNotEmpty()) {
                binding.m3eSearchEdit.setText("")
                activeFileListFragment()?.stopSearchExternal()
            } else {
                closeInlineSearch()
            }
        }

        binding.dockSearchButton.setOnClickListener { onDockSearchClicked() }
        binding.dockViewModeButton.setOnClickListener { showViewModePopover(it) }
        binding.dockRefreshButton.setOnClickListener { onDockRefreshClicked() }
        binding.dockSortButton.setOnClickListener { showSortPopover(it) }
        binding.dockSelectAllButton.setOnClickListener { onDockSelectAllClicked() }
        binding.m3eSquircleFab.setOnClickListener { showCreateFabPopover(it) }

        Settings.DUAL_PANE_ENABLED.observe(viewLifecycleOwner) { enabled ->
            updateDualPaneState(enabled && !isPickMode)
        }
        Settings.THEME_SKIN.observe(viewLifecycleOwner) { applyM3eSkin() }
        Settings.CUSTOM_PALETTE.observe(viewLifecycleOwner) { applyM3eSkin() }
        Settings.CUSTOM_FOLDER_COLOR.observe(viewLifecycleOwner) { applyM3eSkin() }
        applyM3eSkin()
        renderPillTabs()
        updateHeaderAndDock()

        val backCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    return
                }
                if (isSearchBarOpen) {
                    closeInlineSearch()
                    return
                }
                if (focusedSecondaryPane && binding.rightPaneContainer.isVisible) {
                    if (secondaryFragment()?.handleBackPressed() == true) {
                        return
                    }
                }
                if (currentTabFragment()?.handleBackPressed() == true) {
                    return
                }
                isEnabled = false
                requireActivity().onBackPressedDispatcher.onBackPressed()
                isEnabled = true
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, backCallback)
    }

    private fun applyM3eSkin() {
        val context = context ?: return
        val palette = CustomThemeHelper.getActivePalette()
        val surfaceColor = palette?.surfaceColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorSurface
        )
        val surfaceLowColor = palette?.surfaceContainerLowColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorSurfaceContainerLow
        )
        val surfaceHighColor = palette?.surfaceContainerHighColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorSurfaceContainerHigh
        )
        val primaryColor = palette?.primaryColor ?: context.getColorByAttr(
            androidx.appcompat.R.attr.colorPrimary
        )
        val primaryContainerColor = palette?.primaryContainerColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorPrimaryContainer
        )
        val onPrimaryContainerColor = palette?.onPrimaryContainerColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnPrimaryContainer
        )
        val onSurfaceColor = palette?.onSurfaceColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnSurface
        )
        val onSurfaceVariantColor = palette?.onSurfaceVariantColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnSurfaceVariant
        )

        binding.m3eHeaderLayout.setBackgroundColor(surfaceColor)
        binding.headerTitleText.setTextColor(onSurfaceColor)
        binding.headerTitleDropDownIcon.imageTintList = ColorStateList.valueOf(onSurfaceVariantColor)
        binding.headerSubtitleIcon.imageTintList = ColorStateList.valueOf(onSurfaceVariantColor)
        binding.headerSubtitleText.setTextColor(onSurfaceVariantColor)

        val iconTint = ColorStateList.valueOf(onSurfaceColor)
        val variantTint = ColorStateList.valueOf(onSurfaceVariantColor)
        binding.menuButton.imageTintList = iconTint
        binding.overflowMenuButton.imageTintList = iconTint
        binding.tabSwitcherButton.imageTintList = variantTint
        binding.tabOptionsButton.imageTintList = variantTint

        applyCircleRipple(binding.menuButton, Color.TRANSPARENT, palette)
        applyCircleRipple(binding.overflowMenuButton, Color.TRANSPARENT, palette)
        applyCircleRipple(binding.tabSwitcherButton, Color.TRANSPARENT, palette)
        applyCircleRipple(binding.tabOptionsButton, Color.TRANSPARENT, palette)
        applyRoundedSurface(binding.headerTitleButton, Color.TRANSPARENT, 16f, palette)

        applyRoundedSurface(binding.telemetryPillLayout, surfaceLowColor, 999f, palette)
        binding.telemetryHomeButton.imageTintList = ColorStateList.valueOf(primaryColor)
        binding.telemetryText.setTextColor(onSurfaceVariantColor)
        binding.telemetryPercentText.setTextColor(primaryColor)

        applyRoundedSurface(binding.m3eSearchBarLayout, surfaceHighColor, 999f, palette, ripple = false)
        binding.m3eSearchIcon.imageTintList = variantTint
        binding.m3eSearchEdit.setTextColor(onSurfaceColor)
        binding.m3eSearchEdit.setHintTextColor(onSurfaceVariantColor)
        binding.m3eSearchClearButton.imageTintList = variantTint

        // Floating Bottom Bar Pill + Squircle FAB
        applyRoundedSurface(binding.m3eBottomBarPill, surfaceHighColor, 999f, palette, ripple = false)
        listOf(
            binding.dockSearchButton,
            binding.dockViewModeButton,
            binding.dockRefreshButton,
            binding.dockSortButton,
            binding.dockSelectAllButton
        ).forEach { btn ->
            btn.imageTintList = iconTint
            applyCircleRipple(btn, Color.TRANSPARENT, palette)
        }

        applyRoundedSurface(
            binding.m3eSquircleFab,
            primaryContainerColor,
            16f,
            palette
        )
        binding.m3eSquircleFabIcon.imageTintList = ColorStateList.valueOf(onPrimaryContainerColor)

        if (palette != null) {
            binding.dualPaneDivider.setBackgroundColor(palette.dividerColor)
        } else {
            binding.dualPaneDivider.background = context.getDrawableByAttr(
                android.R.attr.listDivider
            )
        }
        binding.navigationFragment.applyPalette(palette)
        renderPillTabs()
    }

    private fun initTabs(savedInstanceState: Bundle?) {
        tabs.clear()
        val restoredTabs = savedInstanceState?.getParcelableArrayList<TabInfo>(STATE_TABS)
        if (!restoredTabs.isNullOrEmpty()) {
            tabs.addAll(restoredTabs)
            return
        }
        val extraPath = args.intent.extraPath
        if (extraPath != null || isPickMode) {
            val path = extraPath ?: Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat
            tabs.add(TabInfo(path = path, isHome = false))
            return
        }
        val defaultTabs = Settings.DEFAULT_TABS.valueCompat
        if (defaultTabs.isNotEmpty()) {
            tabs.addAll(defaultTabs.map { TabInfo(path = it.path, title = it.title, isHome = it.isHome) })
        } else {
            tabs.add(TabInfo(path = Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat, isHome = true))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList(STATE_TABS, ArrayList(tabs))
    }

    private fun getTabTitle(tab: TabInfo): String {
        val context = context
        if (tab.isHome) {
            return context?.getString(R.string.home_title) ?: "Home"
        }
        tab.title?.let { return it }
        if (context != null) {
            val navRoot = NavigationRootMapLiveData.value?.get(tab.path)
            if (navRoot != null) {
                return navRoot.getName(context)
            }
        }
        val fileName = tab.path.fileName?.toString()
        return if (!fileName.isNullOrEmpty()) fileName else "/"
    }

    private fun renderPillTabs() {
        val context = context ?: return
        val palette = CustomThemeHelper.getActivePalette()
        val selectedIndex = binding.viewPager.currentItem.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
        binding.pillTabsContainer.removeAllViews()

        val activeBg = palette?.secondaryContainerColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorSecondaryContainer
        )
        val activeFg = palette?.onSecondaryContainerColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnSecondaryContainer
        )
        val inactiveFg = palette?.onSurfaceVariantColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnSurfaceVariant
        )
        val inactiveBg = Color.TRANSPARENT

        tabs.forEachIndexed { index, tab ->
            val isSelected = index == selectedIndex
            val pill = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                val hPad = context.dpToDimensionPixelSize(16)
                val vPad = context.dpToDimensionPixelSize(6)
                setPadding(hPad, vPad, hPad, vPad)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    if (index < tabs.lastIndex) {
                        marginEnd = context.dpToDimensionPixelSize(6)
                    }
                }
                isClickable = true
                isFocusable = true
            }
            applyRoundedSurface(
                pill,
                if (isSelected) activeBg else inactiveBg,
                999f,
                palette
            )

            if (tab.isHome) {
                val homeIcon = ImageView(context).apply {
                    setImageResource(R.drawable.m3e_home_icon_24dp)
                    imageTintList = ColorStateList.valueOf(if (isSelected) activeFg else inactiveFg)
                    val iconSize = context.dpToDimensionPixelSize(16)
                    layoutParams = LinearLayout.LayoutParams(iconSize, iconSize).apply {
                        marginEnd = context.dpToDimensionPixelSize(6)
                    }
                }
                pill.addView(homeIcon)
            }

            val label = TextView(context).apply {
                text = getTabTitle(tab)
                setTextColor(if (isSelected) activeFg else inactiveFg)
                textSize = 14f
                typeface = if (isSelected) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                maxLines = 1
            }
            pill.addView(label)

            pill.setOnClickListener {
                if (binding.viewPager.currentItem != index) {
                    binding.viewPager.setCurrentItem(index, true)
                }
            }
            pill.setOnLongClickListener {
                showTabContextMenu(pill, index)
                true
            }
            binding.pillTabsContainer.addView(pill)
        }
    }

    private fun updateHeaderAndDock() {
        val context = context ?: return
        val tabIndex = binding.viewPager.currentItem
        val tab = tabs.getOrNull(tabIndex)
        val tabFrag = currentTabFragment()
        val isHome = tabFrag?.isShowingHome ?: tab?.isHome ?: false
        val filesFrag = tabFrag?.fileListFragment

        if (isHome) {
            binding.headerTitleText.setText(R.string.home_title)
            val count = homeCountPerTab[tab?.id] ?: (6 + Settings.BOOKMARK_DIRECTORIES.valueCompat.size)
            binding.headerSubtitleText.text = getString(R.string.home_subtitle_folders_format, count)
            binding.telemetryPillLayout.isVisible = false
            binding.dockSortButton.setImageResource(R.drawable.m3e_extension_24dp)
            if (isSearchBarOpen) {
                closeInlineSearch()
            }
        } else {
            val title = filesFrag?.getHeaderTitle() ?: tab?.let { getTabTitle(it) } ?: ""
            binding.headerTitleText.text = title
            binding.headerSubtitleText.text = filesFrag?.getHeaderSubtitle().orEmpty()
            binding.telemetryPillLayout.isVisible = !isPickMode
            binding.dockSortButton.setImageResource(R.drawable.m3e_sort_by_alpha_24dp)
            updateTelemetryPill(filesFrag)
        }

        val dualPane = Settings.DUAL_PANE_ENABLED.valueCompat && !isPickMode
        val bottomBarActive = activeFileListFragment()?.isBottomActionBarActive() == true
        val overlayActive = activeFileListFragment()?.isOverlayActionBarActive() == true
        binding.m3eBottomDock.isVisible = !isPickMode && !dualPane && !bottomBarActive
        binding.m3eHeaderLayout.isVisible = !isPickMode
        binding.m3eTopBar.isVisible = !overlayActive || dualPane
    }

    private fun updateTelemetryPill(filesFrag: FileListFragment?) {
        val context = context ?: return
        val path = filesFrag?.currentPath ?: return
        val breadcrumbData = filesFrag.getBreadcrumbData()
        val isRootOfStorage = breadcrumbData == null || breadcrumbData.paths.size <= 1

        val linuxPath = if (path.isLinuxPath) path.toFile().path else null
        val (usedBytes, totalBytes) = if (linuxPath != null) {
            var total = JavaFile.getTotalSpace(linuxPath)
            var free = JavaFile.getFreeSpace(linuxPath)
            if (total == 0L) {
                val rootPath = Environment.getExternalStorageDirectory().path
                total = JavaFile.getTotalSpace(rootPath)
                free = JavaFile.getFreeSpace(rootPath)
            }
            ((total - free).coerceAtLeast(0L)) to total
        } else {
            val rootPath = Environment.getExternalStorageDirectory().path
            val total = JavaFile.getTotalSpace(rootPath)
            val free = JavaFile.getFreeSpace(rootPath)
            ((total - free).coerceAtLeast(0L)) to total
        }

        val percent = if (totalBytes > 0L) {
            ((usedBytes * 100.0) / totalBytes).roundToInt().coerceIn(0, 100)
        } else 0

        if (isRootOfStorage) {
            binding.telemetryText.text =
                "${usedBytes.asFileSize().formatIec()} / ${totalBytes.asFileSize().formatIec()}"
        } else {
            val trail = breadcrumbData!!.nameProducers.joinToString(" › ") { it(context) }
            binding.telemetryText.text = trail
        }
        binding.telemetryPercentText.text = "$percent%"
    }

    private fun showLocationSwitcherMenu(anchor: View) {
        val context = requireContext()
        val entries = mutableListOf<M3ePopoverMenu.Entry>()
        val isHome = currentTabFragment()?.isShowingHome == true
        entries.add(
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.home_title),
                iconRes = R.drawable.m3e_home_icon_24dp,
                isChecked = isHome
            ) {
                navigateToHome()
            }
        )
        @Suppress("DEPRECATION")
        val internalPath = Paths.get(Environment.getExternalStorageDirectory().absolutePath)
        val current = activeFileListFragment()?.currentPath
        entries.add(
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.storage_internal_storage_title),
                iconRes = R.drawable.device_icon_white_24dp,
                isChecked = !isHome && current == internalPath
            ) {
                navigateToRoot(internalPath)
            }
        )
        entries.add(
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.storage_file_system_root_title),
                iconRes = R.drawable.m3e_tag_24dp,
                isChecked = !isHome && current == Paths.get(FileSystemRoot.LINUX_PATH)
            ) {
                navigateToRoot(Paths.get(FileSystemRoot.LINUX_PATH))
            }
        )
        val bookmarks = Settings.BOOKMARK_DIRECTORIES.valueCompat
        if (bookmarks.isNotEmpty()) {
            entries.add(M3ePopoverMenu.Entry.Divider)
            for (bookmark in bookmarks) {
                entries.add(
                    M3ePopoverMenu.Entry.Item(
                        title = bookmark.name,
                        iconRes = R.drawable.m3e_bookmark_icon_24dp,
                        isChecked = !isHome && current == bookmark.path
                    ) {
                        navigateTo(bookmark.path)
                    }
                )
            }
        }
        if (!isHome) {
            entries.add(M3ePopoverMenu.Entry.Divider)
            entries.add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.file_list_action_navigate_to),
                    isAccentAction = true
                ) {
                    activeFileListFragment()?.showNavigateToExternal()
                }
            )
        }
        M3ePopoverMenu.showBelow(anchor, entries, widthDp = 240, alignEnd = false)
    }

    private fun showBreadcrumbPopover(anchor: View) {
        val filesFrag = activeFileListFragment() ?: return
        val data = filesFrag.getBreadcrumbData() ?: return
        val context = requireContext()
        val entries = data.paths.mapIndexed { index, path ->
            M3ePopoverMenu.Entry.Item(
                title = data.nameProducers[index](context),
                iconRes = R.drawable.m3e_folder_filled_24dp,
                isChecked = index == data.selectedIndex
            ) {
                if (index != data.selectedIndex) {
                    filesFrag.navigateToBreadcrumb(path)
                }
            }
        }
        if (entries.isNotEmpty()) {
            M3ePopoverMenu.showBelow(anchor, entries, widthDp = 240, alignEnd = false)
        }
    }

    private fun showOverflowPopover(anchor: View) {
        val palette = CustomThemeHelper.getActivePalette()
        val context = requireContext()
        val activeBg = palette?.secondaryContainerColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorSecondaryContainer
        )
        val activeFg = palette?.onSecondaryContainerColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnSecondaryContainer
        )
        val defaultFg = palette?.onSurfaceColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnSurface
        )
        applyCircleRipple(binding.overflowMenuButton, activeBg, palette)
        binding.overflowMenuButton.imageTintList = ColorStateList.valueOf(activeFg)

        val isHome = currentTabFragment()?.isShowingHome == true
        val filesFrag = activeFileListFragment()
        val entries = buildList {
            if (!isHome && filesFrag != null) {
                add(
                    M3ePopoverMenu.Entry.Item(
                        title = getString(R.string.file_list_action_quick_filter),
                        iconRes = R.drawable.filter_list_icon_control_normal_24dp
                    ) { filesFrag.toggleQuickFilter() }
                )
                add(
                    M3ePopoverMenu.Entry.Item(
                        title = getString(R.string.file_list_action_show_hidden_files),
                        isChecked = Settings.FILE_LIST_SHOW_HIDDEN_FILES.valueCompat
                    ) { filesFrag.toggleShowHiddenFilesExternal() }
                )
                add(
                    M3ePopoverMenu.Entry.Item(
                        title = getString(R.string.file_list_action_navigate_to)
                    ) { filesFrag.showNavigateToExternal() }
                )
                add(
                    M3ePopoverMenu.Entry.Item(
                        title = getString(R.string.file_list_action_add_bookmark)
                    ) { filesFrag.addCurrentBookmarkExternal() }
                )
                add(
                    M3ePopoverMenu.Entry.Item(
                        title = getString(R.string.file_list_action_open_in_terminal),
                        iconRes = R.drawable.m3e_terminal_24dp
                    ) { filesFrag.openCurrentInTerminalExternal() }
                )
                add(
                    M3ePopoverMenu.Entry.Item(
                        title = getString(R.string.file_list_action_new_task)
                    ) { filesFrag.newTaskExternal() }
                )
            }
            add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.m3e_menu_servers),
                    iconRes = R.drawable.shared_directory_icon_white_24dp
                ) { startActivitySafe(FtpServerActivity::class.createIntent()) }
            )
            add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.dual_pane_toggle),
                    iconRes = R.drawable.splitscreen_icon_control_normal_24dp,
                    isChecked = Settings.DUAL_PANE_ENABLED.valueCompat
                ) {
                    Settings.DUAL_PANE_ENABLED.putValue(!Settings.DUAL_PANE_ENABLED.valueCompat)
                }
            )
            add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.m3e_menu_theme_studio)
                ) { startActivitySafe(ThemeCustomizationActivity::class.createIntent()) }
            )
            add(M3ePopoverMenu.Entry.Divider)
            add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.navigation_settings),
                    iconRes = R.drawable.settings_icon_white_24dp
                ) { startActivitySafe(SettingsActivity::class.createIntent()) }
            )
        }

        M3ePopoverMenu.showBelow(anchor, entries, widthDp = 224, alignEnd = true) {
            applyCircleRipple(binding.overflowMenuButton, Color.TRANSPARENT, palette)
            binding.overflowMenuButton.imageTintList = ColorStateList.valueOf(defaultFg)
        }
    }

    private fun showViewModePopover(anchor: View) {
        val filesFrag = activeFileListFragment() ?: run {
            @Suppress("DEPRECATION")
            val internal = Paths.get(Environment.getExternalStorageDirectory().absolutePath)
            navigateToRoot(internal)
            return
        }
        val palette = CustomThemeHelper.getActivePalette()
        val context = requireContext()
        highlightDockButton(binding.dockViewModeButton, true, palette, context)

        val currentViewType = filesFrag.getCurrentViewType()
        val entries = listOf(
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_view_list),
                iconRes = R.drawable.m3e_view_list_24dp,
                isChecked = currentViewType == FileViewType.LIST
            ) { filesFrag.setCurrentViewType(FileViewType.LIST) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_view_columns),
                iconRes = R.drawable.m3e_view_column_24dp,
                isChecked = currentViewType == FileViewType.COLUMNS
            ) { filesFrag.setCurrentViewType(FileViewType.COLUMNS) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_view_detailed),
                iconRes = R.drawable.m3e_view_list_24dp,
                isChecked = currentViewType == FileViewType.DETAILED_LIST
            ) { filesFrag.setCurrentViewType(FileViewType.DETAILED_LIST) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_view_grid),
                iconRes = R.drawable.m3e_grid_on_24dp,
                isChecked = currentViewType == FileViewType.GRID
            ) { filesFrag.setCurrentViewType(FileViewType.GRID) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_view_gallery),
                iconRes = R.drawable.m3e_grid_view_24dp,
                isChecked = currentViewType == FileViewType.GALLERY
            ) { filesFrag.setCurrentViewType(FileViewType.GALLERY) },
            M3ePopoverMenu.Entry.Divider,
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_options),
                isAccentAction = true
            ) { showViewSortOptionsDialog(filesFrag) }
        )

        M3ePopoverMenu.showAbove(anchor, entries, widthDp = 224, alignEnd = false) {
            highlightDockButton(binding.dockViewModeButton, false, palette, context)
        }
    }

    private fun showSortPopover(anchor: View) {
        val filesFrag = activeFileListFragment() ?: run {
            showToast(R.string.home_title)
            return
        }
        val palette = CustomThemeHelper.getActivePalette()
        val context = requireContext()
        highlightDockButton(binding.dockSortButton, true, palette, context)

        val sortOptions = filesFrag.getCurrentSortOptions()
        val by = sortOptions.by
        val order = sortOptions.order

        fun applySort(targetBy: By, targetOrder: Order) {
            filesFrag.setSortByExternal(targetBy)
            filesFrag.setSortOrderExternal(targetOrder)
        }

        val entries = listOf(
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_sort_name_asc),
                iconRes = R.drawable.m3e_sort_by_alpha_24dp,
                isChecked = by == By.NAME && order == Order.ASCENDING
            ) { applySort(By.NAME, Order.ASCENDING) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_sort_name_desc),
                iconRes = R.drawable.m3e_sort_by_alpha_24dp,
                isChecked = by == By.NAME && order == Order.DESCENDING
            ) { applySort(By.NAME, Order.DESCENDING) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_sort_size_asc),
                iconRes = R.drawable.m3e_size_asc_24dp,
                isChecked = by == By.SIZE && order == Order.ASCENDING
            ) { applySort(By.SIZE, Order.ASCENDING) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_sort_size_desc),
                iconRes = R.drawable.m3e_size_desc_24dp,
                isChecked = by == By.SIZE && order == Order.DESCENDING
            ) { applySort(By.SIZE, Order.DESCENDING) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_sort_date_asc),
                iconRes = R.drawable.m3e_history_24dp,
                isChecked = by == By.LAST_MODIFIED && order == Order.ASCENDING
            ) { applySort(By.LAST_MODIFIED, Order.ASCENDING) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_sort_date_desc),
                iconRes = R.drawable.m3e_update_24dp,
                isChecked = by == By.LAST_MODIFIED && order == Order.DESCENDING
            ) { applySort(By.LAST_MODIFIED, Order.DESCENDING) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_sort_type_asc),
                iconRes = R.drawable.m3e_extension_24dp,
                isChecked = by == By.TYPE && order == Order.ASCENDING
            ) { applySort(By.TYPE, Order.ASCENDING) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_sort_type_desc),
                iconRes = R.drawable.m3e_extension_24dp,
                isChecked = by == By.TYPE && order == Order.DESCENDING
            ) { applySort(By.TYPE, Order.DESCENDING) },
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_sort_custom),
                iconRes = R.drawable.m3e_shuffle_24dp,
                isChecked = by == By.CUSTOM
            ) { filesFrag.setSortByExternal(By.CUSTOM) },
            M3ePopoverMenu.Entry.Divider,
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.m3e_menu_options),
                isAccentAction = true
            ) { showViewSortOptionsDialog(filesFrag) }
        )

        M3ePopoverMenu.showAbove(anchor, entries, widthDp = 256, alignEnd = true) {
            highlightDockButton(binding.dockSortButton, false, palette, context)
        }
    }

    private fun showViewSortOptionsDialog(filesFrag: FileListFragment) {
        val context = requireContext()
        val labels = arrayOf(
            getString(R.string.file_list_action_sort_directories_first),
            getString(R.string.file_list_action_view_sort_path_specific)
        )
        val checked = booleanArrayOf(
            filesFrag.getCurrentSortOptions().isDirectoriesFirst,
            filesFrag.isViewSortPathSpecificExternal()
        )
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.m3e_menu_options)
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton(android.R.string.ok) { _, _ ->
                filesFrag.setSortDirectoriesFirstExternal(checked[0])
                filesFrag.setViewSortPathSpecificExternal(checked[1])
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showCreateFabPopover(anchor: View) {
        M3eMotion.performSegmentTickHaptic(anchor)
        val tabFrag = currentTabFragment()
        val isHome = tabFrag?.isShowingHome == true
        val filesFrag = tabFrag?.fileListFragment
        val entries = buildList {
            if (!isHome && filesFrag != null) {
                add(
                    M3ePopoverMenu.Entry.Item(
                        title = getString(R.string.file_list_action_create_directory),
                        iconRes = R.drawable.m3e_folder_filled_24dp
                    ) { filesFrag.showCreateFolderExternal() }
                )
                add(
                    M3ePopoverMenu.Entry.Item(
                        title = getString(R.string.file_list_action_create_file),
                        iconRes = R.drawable.text_file_icon_white_24dp
                    ) { filesFrag.showCreateFileExternal() }
                )
                add(M3ePopoverMenu.Entry.Divider)
            } else {
                add(
                    M3ePopoverMenu.Entry.Item(
                        title = getString(R.string.navigation_add_storage),
                        iconRes = R.drawable.add_icon_white_24dp
                    ) { startActivitySafe(AddStorageDialogActivity::class.createIntent()) }
                )
            }
            add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.tab_new),
                    iconRes = R.drawable.add_icon_white_24dp
                ) {
                    val basePath = filesFrag?.currentPath ?: Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat
                    addTab(basePath, isHome = true)
                }
            )
        }
        M3ePopoverMenu.showAbove(anchor, entries, widthDp = 220, alignEnd = true)
    }

    private fun showTabSwitcherPopover(anchor: View) {
        val currentIndex = binding.viewPager.currentItem
        val entries = mutableListOf<M3ePopoverMenu.Entry>()
        tabs.forEachIndexed { index, tab ->
            entries.add(
                M3ePopoverMenu.Entry.Item(
                    title = getTabTitle(tab),
                    iconRes = if (tab.isHome) R.drawable.m3e_home_icon_24dp else R.drawable.m3e_folder_filled_24dp,
                    isChecked = index == currentIndex
                ) {
                    binding.viewPager.setCurrentItem(index, true)
                }
            )
        }
        entries.add(M3ePopoverMenu.Entry.Divider)
        entries.add(
            M3ePopoverMenu.Entry.Item(
                title = getString(R.string.tab_new),
                iconRes = R.drawable.add_icon_white_24dp,
                isAccentAction = true
            ) {
                val basePath = activeFileListFragment()?.currentPath ?: Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat
                addTab(basePath, isHome = false)
            }
        )
        M3ePopoverMenu.showBelow(anchor, entries, widthDp = 232, alignEnd = false)
    }

    private fun showTabOptionsPopover(anchor: View) {
        val currentIndex = binding.viewPager.currentItem
        val entries = buildList {
            add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.tab_new),
                    iconRes = R.drawable.add_icon_white_24dp
                ) {
                    val basePath = activeFileListFragment()?.currentPath ?: Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat
                    addTab(basePath, isHome = false)
                }
            )
            add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.tab_duplicate)
                ) {
                    tabs.getOrNull(currentIndex)?.let { addTab(it.path, isHome = it.isHome) }
                }
            )
            if (tabs.size > 1) {
                add(
                    M3ePopoverMenu.Entry.Item(
                        title = getString(R.string.tab_close)
                    ) { closeTab(currentIndex) }
                )
                add(
                    M3ePopoverMenu.Entry.Item(
                        title = getString(R.string.tab_close_others)
                    ) { closeOtherTabs(currentIndex) }
                )
            }
            add(M3ePopoverMenu.Entry.Divider)
            add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.dual_pane_toggle),
                    iconRes = R.drawable.splitscreen_icon_control_normal_24dp,
                    isChecked = Settings.DUAL_PANE_ENABLED.valueCompat
                ) {
                    Settings.DUAL_PANE_ENABLED.putValue(!Settings.DUAL_PANE_ENABLED.valueCompat)
                }
            )
            add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.tab_set_default)
                ) {
                    Settings.DEFAULT_TABS.putValue(
                        tabs.map { TabInfo(path = it.path, title = it.title, isHome = it.isHome) }
                    )
                    showToast(R.string.tab_default_saved)
                }
            )
            add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.tab_save_layout)
                ) { showSaveTabLayoutDialog() }
            )
            add(
                M3ePopoverMenu.Entry.Item(
                    title = getString(R.string.tab_load_layout)
                ) { showLoadTabLayoutDialog() }
            )
        }
        M3ePopoverMenu.showBelow(anchor, entries, widthDp = 236, alignEnd = true)
    }

    private fun showTabContextMenu(anchor: View, index: Int) {
        val entries = buildList {
            add(
                M3ePopoverMenu.Entry.Item(title = getString(R.string.tab_duplicate)) {
                    tabs.getOrNull(index)?.let { addTab(it.path, isHome = it.isHome) }
                }
            )
            if (tabs.size > 1) {
                add(
                    M3ePopoverMenu.Entry.Item(title = getString(R.string.tab_close)) {
                        closeTab(index)
                    }
                )
                add(
                    M3ePopoverMenu.Entry.Item(title = getString(R.string.tab_close_others)) {
                        closeOtherTabs(index)
                    }
                )
            }
        }
        M3ePopoverMenu.showBelow(anchor, entries, widthDp = 200, alignEnd = false)
    }

    private fun onDockSearchClicked() {
        val tabFrag = currentTabFragment()
        if (tabFrag?.isShowingHome == true) {
            @Suppress("DEPRECATION")
            val internal = Paths.get(Environment.getExternalStorageDirectory().absolutePath)
            tabFrag.navigateTo(internal, isRoot = true)
            binding.root.post { openInlineSearch() }
            return
        }
        if (isSearchBarOpen) {
            closeInlineSearch()
        } else {
            openInlineSearch()
        }
    }

    private fun openInlineSearch() {
        isSearchBarOpen = true
        binding.m3eSearchBarLayout.isVisible = true
        binding.m3eSearchEdit.requestFocus()
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.showSoftInput(binding.m3eSearchEdit, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun closeInlineSearch() {
        isSearchBarOpen = false
        binding.m3eSearchBarLayout.isVisible = false
        if (binding.m3eSearchEdit.text.isNotEmpty()) {
            binding.m3eSearchEdit.setText("")
        }
        activeFileListFragment()?.stopSearchExternal()
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.hideSoftInputFromWindow(binding.m3eSearchEdit.windowToken, 0)
    }

    private fun onDockRefreshClicked() {
        val tabFrag = currentTabFragment()
        if (tabFrag?.isShowingHome == true) {
            tabFrag.homeFragment?.refresh()
        } else {
            activeFileListFragment()?.refreshList()
        }
    }

    private fun onDockSelectAllClicked() {
        val filesFrag = activeFileListFragment()
        if (filesFrag != null && currentTabFragment()?.isShowingHome != true) {
            filesFrag.selectAllExternal()
        } else {
            showToast(R.string.home_title)
        }
    }

    private fun highlightDockButton(
        button: ImageView,
        active: Boolean,
        palette: ActivePalette?,
        context: Context
    ) {
        val bg = if (active) {
            palette?.secondaryContainerColor ?: context.getColorByAttr(
                com.google.android.material.R.attr.colorSecondaryContainer
            )
        } else {
            Color.TRANSPARENT
        }
        val fg = if (active) {
            palette?.onSecondaryContainerColor ?: context.getColorByAttr(
                com.google.android.material.R.attr.colorOnSecondaryContainer
            )
        } else {
            palette?.onSurfaceColor ?: context.getColorByAttr(
                com.google.android.material.R.attr.colorOnSurface
            )
        }
        applyCircleRipple(button, bg, palette)
        button.imageTintList = ColorStateList.valueOf(fg)
    }

    private fun applyCircleRipple(
        view: View,
        @ColorInt fillColorInt: Int,
        palette: ActivePalette?
    ) {
        val context = view.context
        val radius = context.dpToDimension(999f)
        val shape = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, radius)
            .build()
        view.background = MaterialShapeDrawable(shape).apply {
            fillColor = ColorStateList.valueOf(fillColorInt)
        }
        val mask = MaterialShapeDrawable(shape).apply {
            fillColor = ColorStateList.valueOf(Color.WHITE)
        }
        val rippleColor = if (palette != null) {
            ColorStateList.valueOf(palette.rippleColor)
        } else {
            context.getColorStateListByAttr(androidx.appcompat.R.attr.colorControlHighlight)
        }
        view.foreground = RippleDrawable(rippleColor, null, mask)
    }

    private fun applyRoundedSurface(
        view: View,
        @ColorInt fillColorInt: Int,
        radiusDp: Float,
        palette: ActivePalette?,
        ripple: Boolean = true
    ) {
        val context = view.context
        val radius = context.dpToDimension(radiusDp)
        val shape = ShapeAppearanceModel.builder()
            .setAllCorners(CornerFamily.ROUNDED, radius)
            .build()
        view.background = MaterialShapeDrawable(shape).apply {
            fillColor = ColorStateList.valueOf(fillColorInt)
        }
        if (ripple) {
            val mask = MaterialShapeDrawable(shape).apply {
                fillColor = ColorStateList.valueOf(Color.WHITE)
            }
            val rippleColor = if (palette != null) {
                ColorStateList.valueOf(palette.rippleColor)
            } else {
                context.getColorStateListByAttr(androidx.appcompat.R.attr.colorControlHighlight)
            }
            view.foreground = RippleDrawable(rippleColor, null, mask)
        }
    }

    private fun addTab(path: Path, isHome: Boolean = false) {
        val newTab = TabInfo(path = path, isHome = isHome)
        tabs.add(newTab)
        pagerAdapter.notifyItemInserted(tabs.size - 1)
        binding.viewPager.setCurrentItem(tabs.size - 1, true)
        renderPillTabs()
        updateHeaderAndDock()
        navigationFragment.notifyCheckedChanged()
    }

    private fun closeTab(index: Int) {
        if (tabs.size <= 1 || index !in tabs.indices) return
        tabs.removeAt(index)
        pagerAdapter.notifyItemRemoved(index)
        renderPillTabs()
        updateHeaderAndDock()
        navigationFragment.notifyCheckedChanged()
    }

    private fun closeOtherTabs(keepIndex: Int) {
        if (tabs.size <= 1 || keepIndex !in tabs.indices) return
        val kept = tabs[keepIndex]
        tabs.clear()
        tabs.add(kept)
        pagerAdapter.notifyDataSetChanged()
        binding.viewPager.setCurrentItem(0, false)
        renderPillTabs()
        updateHeaderAndDock()
        navigationFragment.notifyCheckedChanged()
    }

    private fun showSaveTabLayoutDialog() {
        val context = requireContext()
        val editText = EditText(context).apply {
            setHint(R.string.tab_layout_name_hint)
        }
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.tab_save_layout)
            .setView(editText)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                val name = editText.text.toString().trim()
                if (name.isNotEmpty()) {
                    val currentLayouts = Settings.SAVED_TAB_LAYOUTS.valueCompat.toMutableList()
                    currentLayouts.add(
                        TabLayoutPreset(
                            name = name,
                            tabs = tabs.map { TabInfo(path = it.path, title = it.title, isHome = it.isHome) }
                        )
                    )
                    Settings.SAVED_TAB_LAYOUTS.putValue(currentLayouts)
                    showToast(R.string.tab_layout_saved)
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showLoadTabLayoutDialog() {
        val context = requireContext()
        val layouts = Settings.SAVED_TAB_LAYOUTS.valueCompat
        if (layouts.isEmpty()) {
            showToast(R.string.tab_no_saved_layouts)
            return
        }
        val names = layouts.map { it.name }.toTypedArray()
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.tab_load_layout)
            .setItems(names) { _, which ->
                val preset = layouts[which]
                if (preset.tabs.isNotEmpty()) {
                    tabs.clear()
                    tabs.addAll(preset.tabs.map { TabInfo(path = it.path, title = it.title, isHome = it.isHome) })
                    pagerAdapter.notifyDataSetChanged()
                    binding.viewPager.setCurrentItem(0, false)
                    renderPillTabs()
                    updateHeaderAndDock()
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun updateDualPaneState(enabled: Boolean) {
        binding.dualPaneDivider.isVisible = enabled
        binding.rightPaneContainer.isVisible = enabled
        if (enabled) {
            var secondary = childFragmentManager.findFragmentByTag(TAG_SECONDARY_PANE)
                as? FileListFragment
            if (secondary == null) {
                val secondPath = tabs.getOrNull(1)?.path
                    ?: Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat
                val intent = FileListActivity.createViewIntent(secondPath)
                secondary = FileListFragment().putArgs(FileListFragment.Args(intent, isEmbedded = true))
                childFragmentManager.commit {
                    replace(R.id.rightPaneContainer, secondary, TAG_SECONDARY_PANE)
                }
            }
            secondary.setDualPaneEnabled(true)
        } else {
            focusedSecondaryPane = false
        }
        for (fragment in childFragmentManager.fragments) {
            if (fragment is FileListTabFragment) {
                fragment.setDualPaneEnabled(enabled)
            } else if (fragment is FileListFragment) {
                fragment.setDualPaneEnabled(enabled)
                if (!enabled) {
                    fragment.setPaneActive(true)
                }
            }
        }
        updateHeaderAndDock()
        navigationFragment.notifyCheckedChanged()
    }

    private fun currentTabFragment(): FileListTabFragment? {
        val currentId = tabs.getOrNull(binding.viewPager.currentItem)?.id ?: return null
        return childFragmentManager.findFragmentByTag("f$currentId") as? FileListTabFragment
    }

    private fun primaryFileListFragment(): FileListFragment? =
        currentTabFragment()?.fileListFragment

    private fun secondaryFragment(): FileListFragment? =
        childFragmentManager.findFragmentByTag(TAG_SECONDARY_PANE) as? FileListFragment

    private fun activeFileListFragment(): FileListFragment? =
        if (focusedSecondaryPane && binding.rightPaneContainer.isVisible) {
            secondaryFragment() ?: primaryFileListFragment()
        } else {
            primaryFileListFragment()
        }

    fun onKeyShortcut(keyCode: Int, event: KeyEvent): Boolean =
        activeFileListFragment()?.onKeyShortcut(keyCode, event) == true

    // FileListTabFragment.HostCallback
    override fun onTabHomeStateChanged(tabFragment: FileListTabFragment, isHome: Boolean) {
        val tag = tabFragment.tag ?: return
        if (tag.startsWith("f")) {
            val id = tag.removePrefix("f").toLongOrNull() ?: return
            val index = tabs.indexOfFirst { it.id == id }
            if (index >= 0) {
                tabs[index].isHome = isHome
                if (isHome) {
                    tabs[index].title = null
                }
                renderPillTabs()
            }
        }
        if (tabFragment === currentTabFragment()) {
            updateHeaderAndDock()
            navigationFragment.notifyCheckedChanged()
        }
    }

    override fun onHomeCountUpdated(tabFragment: FileListTabFragment, count: Int) {
        val tag = tabFragment.tag ?: return
        if (tag.startsWith("f")) {
            val id = tag.removePrefix("f").toLongOrNull() ?: return
            homeCountPerTab[id] = count
        }
        if (tabFragment === currentTabFragment()) {
            updateHeaderAndDock()
            navigationFragment.notifyCheckedChanged()
        }
    }

    // FileListFragment.HostListener
    override fun openNavigationDrawer() {
        binding.drawerLayout.openDrawer(GravityCompat.START)
    }

    override fun onTabPathChanged(fragment: FileListFragment, path: Path) {
        if (fragment === primaryFileListFragment()) {
            currentPathLiveData.value = path
        }
        val parentTab = fragment.parentFragment as? FileListTabFragment ?: return
        val tag = parentTab.tag ?: return
        if (tag.startsWith("f")) {
            val id = tag.removePrefix("f").toLongOrNull() ?: return
            val index = tabs.indexOfFirst { it.id == id }
            if (index >= 0) {
                tabs[index].path = path
                tabs[index].title = null
                tabs[index].isHome = false
                renderPillTabs()
            }
        }
        updateHeaderAndDock()
        navigationFragment.notifyCheckedChanged()
    }

    override fun onPaneFocused(fragment: FileListFragment) {
        if (!binding.rightPaneContainer.isVisible) return
        val isSecondary = fragment === secondaryFragment()
        if (focusedSecondaryPane != isSecondary) {
            focusedSecondaryPane = isSecondary
            primaryFileListFragment()?.setPaneActive(!isSecondary)
            secondaryFragment()?.setPaneActive(isSecondary)
            currentPathLiveData.value = fragment.currentPath
            updateHeaderAndDock()
        }
    }

    override fun onHeaderMetadataChanged(fragment: FileListFragment) {
        if (fragment === activeFileListFragment()) {
            val parentTab = fragment.parentFragment as? FileListTabFragment
            val tag = parentTab?.tag
            if (tag != null && tag.startsWith("f")) {
                val id = tag.removePrefix("f").toLongOrNull()
                val index = id?.let { tabId -> tabs.indexOfFirst { it.id == tabId } } ?: -1
                if (index >= 0) {
                    tabs[index].title = fragment.getHeaderTitle()
                    renderPillTabs()
                }
            }
            updateHeaderAndDock()
        }
    }

    override fun onBottomBarActiveChanged(fragment: FileListFragment, active: Boolean) {
        if (fragment === activeFileListFragment()) {
            updateHeaderAndDock()
        }
    }

    override fun onOverlayActionModeChanged(fragment: FileListFragment, active: Boolean) {
        if (fragment === activeFileListFragment()) {
            updateHeaderAndDock()
        }
    }

    // NavigationFragment.Listener
    override val currentPath: Path
        get() = activeFileListFragment()?.currentPath ?: Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat

    override val currentMediaCategory: MediaCategory?
        get() = activeFileListFragment()?.currentMediaCategory

    override val isAtHome: Boolean
        get() = !focusedSecondaryPane && currentTabFragment()?.isShowingHome == true

    override fun navigateToHome() {
        if (focusedSecondaryPane && binding.rightPaneContainer.isVisible) {
            focusedSecondaryPane = false
        }
        currentTabFragment()?.showHome()
        updateHeaderAndDock()
        navigationFragment.notifyCheckedChanged()
    }

    override fun navigateTo(path: Path) {
        if (focusedSecondaryPane && binding.rightPaneContainer.isVisible) {
            secondaryFragment()?.navigateToExternal(path, isRoot = false)
        } else {
            currentTabFragment()?.navigateTo(path, isRoot = false)
        }
    }

    override fun navigateToRoot(path: Path) {
        if (focusedSecondaryPane && binding.rightPaneContainer.isVisible) {
            secondaryFragment()?.navigateToExternal(path, isRoot = true)
        } else {
            currentTabFragment()?.navigateTo(path, isRoot = true)
        }
    }

    override fun openMediaCategory(category: MediaCategory) {
        if (focusedSecondaryPane && binding.rightPaneContainer.isVisible) {
            secondaryFragment()?.openMediaCategoryExternal(category)
        } else {
            currentTabFragment()?.openMediaCategory(category)
        }
    }

    override fun navigateToDefaultRoot() {
        navigateToRoot(Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat)
    }

    override fun observeCurrentPath(owner: LifecycleOwner, observer: (Path) -> Unit) {
        currentPathLiveData.observe(owner, observer)
    }

    override fun closeNavigationDrawer() {
        binding.drawerLayout.closeDrawer(GravityCompat.START)
    }

    private inner class TabPagerAdapter(fragment: Fragment) : FragmentStateAdapter(fragment) {
        override fun getItemCount(): Int = tabs.size

        override fun getItemId(position: Int): Long = tabs[position].id

        override fun containsItem(itemId: Long): Boolean = tabs.any { it.id == itemId }

        override fun createFragment(position: Int): Fragment {
            val tab = tabs[position]
            val useArgIntent = (position == 0 && args.intent.extraPath != null) || isPickMode
            return FileListTabFragment().putArgs(
                FileListTabFragment.Args(
                    tabId = tab.id,
                    intent = if (useArgIntent) args.intent else FileListActivity.createViewIntent(tab.path),
                    initialPath = tab.path,
                    startAtHome = tab.isHome && !useArgIntent,
                    useArgIntent = useArgIntent,
                    isPickMode = isPickMode
                )
            ).also {
                it.setDualPaneEnabled(Settings.DUAL_PANE_ENABLED.valueCompat && !isPickMode)
            }
        }
    }

    @Parcelize
    class Args(val intent: Intent) : ParcelableArgs

    companion object {
        private const val STATE_TABS = "tabs"
        private const val TAG_SECONDARY_PANE = "secondary_pane"
    }
}
