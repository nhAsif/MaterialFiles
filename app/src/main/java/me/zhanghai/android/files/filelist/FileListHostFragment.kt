/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.GravityCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.MutableLiveData
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.tabs.TabLayoutMediator
import java8.nio.file.Path
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.databinding.FileListHostFragmentBinding
import me.zhanghai.android.files.navigation.MediaCategory
import me.zhanghai.android.files.navigation.NavigationFragment
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.theme.custom.CustomThemeHelper
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.extraPath
import me.zhanghai.android.files.util.getColorByAttr
import me.zhanghai.android.files.util.getDrawableByAttr
import me.zhanghai.android.files.util.putArgs
import me.zhanghai.android.files.util.showToast
import me.zhanghai.android.files.util.valueCompat

class FileListHostFragment : Fragment(), NavigationFragment.Listener,
    FileListFragment.HostListener {
    private val args by args<Args>()

    private lateinit var binding: FileListHostFragmentBinding
    private lateinit var navigationFragment: NavigationFragment
    private lateinit var pagerAdapter: TabPagerAdapter
    private var tabMediator: TabLayoutMediator? = null

    private val tabs = mutableListOf<TabInfo>()
    private val currentPathLiveData = MutableLiveData<Path>()
    private var focusedSecondaryPane = false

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
        tabMediator = TabLayoutMediator(binding.tabLayout, binding.viewPager) { tab, position ->
            val info = tabs.getOrNull(position)
            tab.text = info?.let { getTabTitle(it) } ?: ""
        }.also { it.attach() }

        binding.tabBarLayout.isVisible = !isPickMode
        binding.addTabButton.setOnClickListener {
            val basePath = activeFragment()?.currentPath ?: Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat
            addTab(basePath)
        }
        binding.dualPaneButton.setOnClickListener {
            Settings.DUAL_PANE_ENABLED.putValue(!Settings.DUAL_PANE_ENABLED.valueCompat)
        }
        binding.tabMenuButton.setOnClickListener { showTabMenu(it) }

        Settings.DUAL_PANE_ENABLED.observe(viewLifecycleOwner) { enabled ->
            updateDualPaneState(enabled && !isPickMode)
        }
        Settings.THEME_SKIN.observe(viewLifecycleOwner) { applySkinToTabBar() }
        Settings.CUSTOM_PALETTE.observe(viewLifecycleOwner) { applySkinToTabBar() }
        Settings.CUSTOM_FOLDER_COLOR.observe(viewLifecycleOwner) { applySkinToTabBar() }
        applySkinToTabBar()

        val backCallback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    return
                }
                if (activeFragment()?.handleBackPressed() == true) {
                    return
                }
                isEnabled = false
                requireActivity().onBackPressedDispatcher.onBackPressed()
                isEnabled = true
            }
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, backCallback)
    }

    private fun applySkinToTabBar() {
        val context = context ?: return
        val palette = CustomThemeHelper.getActivePalette()
        if (palette != null) {
            binding.tabBarLayout.setBackgroundColor(palette.surfaceColor)
            binding.tabLayout.setTabTextColors(palette.onSurfaceVariantColor, palette.primaryColor)
            binding.tabLayout.setSelectedTabIndicatorColor(palette.primaryColor)
            val buttonTint = ColorStateList.valueOf(palette.onSurfaceVariantColor)
            binding.addTabButton.imageTintList = buttonTint
            binding.dualPaneButton.imageTintList = buttonTint
            binding.tabMenuButton.imageTintList = buttonTint
            binding.dualPaneDivider.setBackgroundColor(palette.dividerColor)
        } else {
            binding.tabBarLayout.setBackgroundColor(context.getColorByAttr(R.attr.colorAppBarSurface))
            val normalTextColor = context.getColorByAttr(android.R.attr.textColorSecondary)
            val primaryColor = context.getColorByAttr(androidx.appcompat.R.attr.colorPrimary)
            binding.tabLayout.setTabTextColors(normalTextColor, primaryColor)
            binding.tabLayout.setSelectedTabIndicatorColor(primaryColor)
            val buttonTint = ColorStateList.valueOf(
                context.getColorByAttr(androidx.appcompat.R.attr.colorControlNormal)
            )
            binding.addTabButton.imageTintList = buttonTint
            binding.dualPaneButton.imageTintList = buttonTint
            binding.tabMenuButton.imageTintList = buttonTint
            binding.dualPaneDivider.background = context.getDrawableByAttr(
                android.R.attr.listDivider
            )
        }
        binding.navigationFragment.applyPalette(palette)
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
            tabs.add(TabInfo(path = path))
            return
        }
        val defaultTabs = Settings.DEFAULT_TABS.valueCompat
        if (defaultTabs.isNotEmpty()) {
            tabs.addAll(defaultTabs.map { TabInfo(path = it.path, title = it.title) })
        } else {
            tabs.add(TabInfo(path = Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelableArrayList(STATE_TABS, ArrayList(tabs))
    }

    private fun getTabTitle(tab: TabInfo): String {
        tab.title?.let { return it }
        val fileName = tab.path.fileName?.toString()
        return if (!fileName.isNullOrEmpty()) fileName else "/"
    }

    private fun addTab(path: Path) {
        val newTab = TabInfo(path = path)
        tabs.add(newTab)
        pagerAdapter.notifyItemInserted(tabs.size - 1)
        binding.viewPager.setCurrentItem(tabs.size - 1, true)
    }

    private fun closeTab(index: Int) {
        if (tabs.size <= 1 || index !in tabs.indices) return
        tabs.removeAt(index)
        pagerAdapter.notifyItemRemoved(index)
    }

    private fun closeOtherTabs(keepIndex: Int) {
        if (tabs.size <= 1 || keepIndex !in tabs.indices) return
        val kept = tabs[keepIndex]
        tabs.clear()
        tabs.add(kept)
        pagerAdapter.notifyDataSetChanged()
        binding.viewPager.setCurrentItem(0, false)
    }

    private fun showTabMenu(anchor: View) {
        val popup = PopupMenu(requireContext(), anchor)
        val menu = popup.menu
        val currentIndex = binding.viewPager.currentItem
        if (tabs.size > 1) {
            menu.add(0, MENU_CLOSE_TAB, 0, R.string.tab_close)
            menu.add(0, MENU_CLOSE_OTHER_TABS, 1, R.string.tab_close_others)
        }
        menu.add(0, MENU_DUPLICATE_TAB, 2, R.string.tab_duplicate)
        menu.add(0, MENU_SET_DEFAULT_TABS, 3, R.string.tab_set_default)
        menu.add(0, MENU_SAVE_TAB_LAYOUT, 4, R.string.tab_save_layout)
        menu.add(0, MENU_LOAD_TAB_LAYOUT, 5, R.string.tab_load_layout)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                MENU_CLOSE_TAB -> {
                    closeTab(currentIndex)
                    true
                }
                MENU_CLOSE_OTHER_TABS -> {
                    closeOtherTabs(currentIndex)
                    true
                }
                MENU_DUPLICATE_TAB -> {
                    tabs.getOrNull(currentIndex)?.let { addTab(it.path) }
                    true
                }
                MENU_SET_DEFAULT_TABS -> {
                    Settings.DEFAULT_TABS.putValue(tabs.map { TabInfo(path = it.path, title = it.title) })
                    showToast(R.string.tab_default_saved)
                    true
                }
                MENU_SAVE_TAB_LAYOUT -> {
                    showSaveTabLayoutDialog()
                    true
                }
                MENU_LOAD_TAB_LAYOUT -> {
                    showLoadTabLayoutDialog()
                    true
                }
                else -> false
            }
        }
        popup.show()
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
                            tabs = tabs.map { TabInfo(path = it.path, title = it.title) }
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
                    tabs.addAll(preset.tabs.map { TabInfo(path = it.path, title = it.title) })
                    pagerAdapter.notifyDataSetChanged()
                    binding.viewPager.setCurrentItem(0, false)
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
            if (fragment is FileListFragment) {
                fragment.setDualPaneEnabled(enabled)
                if (!enabled) {
                    fragment.setPaneActive(true)
                }
            }
        }
    }

    private fun primaryFragment(): FileListFragment? {
        val currentId = tabs.getOrNull(binding.viewPager.currentItem)?.id ?: return null
        return childFragmentManager.findFragmentByTag("f$currentId") as? FileListFragment
    }

    private fun secondaryFragment(): FileListFragment? =
        childFragmentManager.findFragmentByTag(TAG_SECONDARY_PANE) as? FileListFragment

    private fun activeFragment(): FileListFragment? =
        if (focusedSecondaryPane && binding.rightPaneContainer.isVisible) {
            secondaryFragment() ?: primaryFragment()
        } else {
            primaryFragment()
        }

    fun onKeyShortcut(keyCode: Int, event: KeyEvent): Boolean =
        activeFragment()?.onKeyShortcut(keyCode, event) == true

    // HostListener
    override fun openNavigationDrawer() {
        binding.drawerLayout.openDrawer(GravityCompat.START)
    }

    override fun onTabPathChanged(fragment: FileListFragment, path: Path) {
        if (fragment === primaryFragment()) {
            currentPathLiveData.value = path
        }
        val tag = fragment.tag ?: return
        if (tag.startsWith("f")) {
            val id = tag.removePrefix("f").toLongOrNull() ?: return
            val index = tabs.indexOfFirst { it.id == id }
            if (index >= 0) {
                tabs[index].path = path
                tabs[index].title = null
                binding.tabLayout.getTabAt(index)?.text = getTabTitle(tabs[index])
            }
        }
    }

    override fun onPaneFocused(fragment: FileListFragment) {
        if (!binding.rightPaneContainer.isVisible) return
        val isSecondary = fragment === secondaryFragment()
        if (focusedSecondaryPane != isSecondary) {
            focusedSecondaryPane = isSecondary
            primaryFragment()?.setPaneActive(!isSecondary)
            secondaryFragment()?.setPaneActive(isSecondary)
            currentPathLiveData.value = fragment.currentPath
        }
    }

    // NavigationFragment.Listener
    override val currentPath: Path
        get() = activeFragment()?.currentPath ?: Settings.FILE_LIST_DEFAULT_DIRECTORY.valueCompat

    override val currentMediaCategory: MediaCategory?
        get() = activeFragment()?.currentMediaCategory

    override fun navigateTo(path: Path) {
        activeFragment()?.navigateToExternal(path, isRoot = false)
    }

    override fun navigateToRoot(path: Path) {
        activeFragment()?.navigateToExternal(path, isRoot = true)
    }

    override fun openMediaCategory(category: MediaCategory) {
        activeFragment()?.openMediaCategoryExternal(category)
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
            val intent = if (position == 0 && args.intent.extraPath != null || isPickMode) {
                args.intent
            } else {
                FileListActivity.createViewIntent(tab.path)
            }
            return FileListFragment().putArgs(FileListFragment.Args(intent, isEmbedded = true))
                .also {
                    it.setDualPaneEnabled(Settings.DUAL_PANE_ENABLED.valueCompat && !isPickMode)
                }
        }
    }

    @Parcelize
    class Args(val intent: Intent) : ParcelableArgs

    companion object {
        private const val STATE_TABS = "tabs"
        private const val TAG_SECONDARY_PANE = "secondary_pane"
        private const val MENU_CLOSE_TAB = 1
        private const val MENU_CLOSE_OTHER_TABS = 2
        private const val MENU_DUPLICATE_TAB = 3
        private const val MENU_SET_DEFAULT_TABS = 4
        private const val MENU_SAVE_TAB_LAYOUT = 5
        private const val MENU_LOAD_TAB_LAYOUT = 6
    }
}
