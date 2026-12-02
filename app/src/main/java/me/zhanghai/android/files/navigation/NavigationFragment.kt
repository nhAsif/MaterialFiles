/*
 * Copyright (c) 2018 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.navigation

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java8.nio.file.Path
import me.zhanghai.android.files.R
import me.zhanghai.android.files.databinding.NavigationFragmentBinding
import me.zhanghai.android.files.settings.Settings
import me.zhanghai.android.files.theme.custom.CustomThemeHelper
import me.zhanghai.android.files.util.getColorByAttr
import me.zhanghai.android.files.util.startActivitySafe
import me.zhanghai.android.files.util.valueCompat

class NavigationFragment : Fragment(), NavigationItem.Listener {
    private lateinit var binding: NavigationFragmentBinding

    private lateinit var adapter: NavigationListAdapter

    lateinit var listener: Listener

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View =
        NavigationFragmentBinding.inflate(inflater, container, false)
            .also { binding = it }
            .root

    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        binding.recyclerView.setHasFixedSize(true)
        // TODO: Needed?
        //binding.recyclerView.setItemAnimator(new NoChangeAnimationItemAnimator())
        val context = requireContext()
        binding.recyclerView.layoutManager = LinearLayoutManager(context)
        adapter = NavigationListAdapter(this, context)
        binding.recyclerView.adapter = adapter

        binding.drawerTitleButton.setOnClickListener { showCustomizeDrawer() }
        binding.drawerCustomizeButton.setOnClickListener { showCustomizeDrawer() }

        val viewLifecycleOwner = viewLifecycleOwner
        NavigationItemListLiveData.observe(viewLifecycleOwner) { onNavigationItemsChanged(it) }
        listener.observeCurrentPath(viewLifecycleOwner) { onCurrentPathChanged(it) }
        Settings.THEME_SKIN.observe(viewLifecycleOwner) { updatePalette() }
        Settings.CUSTOM_PALETTE.observe(viewLifecycleOwner) { updatePalette() }
        Settings.CUSTOM_FOLDER_COLOR.observe(viewLifecycleOwner) { updatePalette() }
        updatePalette()
    }

    private fun updatePalette() {
        val context = context ?: return
        val palette = CustomThemeHelper.getActivePalette()
        adapter.updatePalette(palette)
        val surfaceLow = palette?.surfaceContainerLowColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorSurfaceContainerLow
        )
        binding.drawerContainer.setBackgroundColor(surfaceLow)
        binding.recyclerView.setBackgroundColor(android.graphics.Color.TRANSPARENT)
        val onSurface = palette?.onSurfaceColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnSurface
        )
        val onSurfaceVariant = palette?.onSurfaceVariantColor ?: context.getColorByAttr(
            com.google.android.material.R.attr.colorOnSurfaceVariant
        )
        binding.drawerTitleText.setTextColor(onSurface)
        val variantTint = android.content.res.ColorStateList.valueOf(onSurfaceVariant)
        binding.drawerDropDownIcon.imageTintList = variantTint
        binding.drawerCustomizeButton.imageTintList = variantTint
    }

    private fun onNavigationItemsChanged(navigationItems: List<NavigationItem?>) {
        adapter.replace(navigationItems)
    }

    private fun onCurrentPathChanged(path: Path) {
        adapter.notifyCheckedChanged()
    }

    fun notifyCheckedChanged() {
        if (this::adapter.isInitialized) {
            adapter.notifyCheckedChanged()
        }
    }

    override val currentPath: Path
        get() = listener.currentPath

    override val currentMediaCategory: MediaCategory?
        get() = listener.currentMediaCategory

    override val isAtHome: Boolean
        get() = listener.isAtHome

    override fun navigateToHome() {
        listener.navigateToHome()
    }

    override fun navigateTo(path: Path) {
        listener.navigateTo(path)
    }

    override fun navigateToRoot(path: Path) {
        listener.navigateToRoot(path)
    }

    override fun openMediaCategory(category: MediaCategory) {
        listener.openMediaCategory(category)
    }

    override fun showCustomizeDrawer() {
        val context = requireContext()
        val config = Settings.DRAWER_CONFIG.valueCompat
        val labels = arrayOf(
            context.getString(R.string.navigation_drawer_section_storages),
            context.getString(R.string.navigation_drawer_section_volumes),
            context.getString(R.string.navigation_drawer_section_media),
            context.getString(R.string.navigation_drawer_section_standard),
            context.getString(R.string.navigation_drawer_section_bookmarks)
        )
        val checked = booleanArrayOf(
            config.showStorages,
            config.showStorageVolumes,
            config.showMediaCategories,
            config.showStandardDirectories,
            config.showBookmarks
        )
        MaterialAlertDialogBuilder(context)
            .setTitle(R.string.navigation_customize_drawer)
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton(android.R.string.ok) { _, _ ->
                Settings.DRAWER_CONFIG.putValue(
                    config.copy(
                        showStorages = checked[0],
                        showStorageVolumes = checked[1],
                        showMediaCategories = checked[2],
                        showStandardDirectories = checked[3],
                        showBookmarks = checked[4]
                    )
                )
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun launchIntent(intent: Intent) {
        startActivitySafe(intent)
    }

    override fun closeNavigationDrawer() {
        listener.closeNavigationDrawer()
    }

    interface Listener {
        val currentPath: Path
        val currentMediaCategory: MediaCategory?
            get() = null
        val isAtHome: Boolean
            get() = false
        fun navigateToHome() {}
        fun navigateTo(path: Path)
        fun navigateToRoot(path: Path)
        fun openMediaCategory(category: MediaCategory) {}
        fun navigateToDefaultRoot()
        fun observeCurrentPath(owner: LifecycleOwner, observer: (Path) -> Unit)
        fun closeNavigationDrawer()
    }
}
