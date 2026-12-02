/*
 * Copyright (c) 2026 Hai Zhang <dreaming.in.code.zh@gmail.com>
 * All Rights Reserved.
 */

package me.zhanghai.android.files.filelist

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import java8.nio.file.Path
import kotlinx.parcelize.Parcelize
import me.zhanghai.android.files.R
import me.zhanghai.android.files.databinding.FileListTabFragmentBinding
import me.zhanghai.android.files.navigation.MediaCategory
import me.zhanghai.android.files.util.ParcelableArgs
import me.zhanghai.android.files.util.ParcelableParceler
import kotlinx.parcelize.WriteWith
import me.zhanghai.android.files.util.args
import me.zhanghai.android.files.util.extraPath
import me.zhanghai.android.files.util.putArgs

class FileListTabFragment : Fragment(), HomeFragment.Listener {
    private val args by args<Args>()
    private lateinit var binding: FileListTabFragmentBinding

    var isShowingHome: Boolean = false
        private set
    private var canReturnHome: Boolean = false
    private var dualPaneEnabled: Boolean = false

    val homeFragment: HomeFragment?
        get() = if (isAdded) {
            childFragmentManager.findFragmentByTag(TAG_HOME) as? HomeFragment
        } else null

    val fileListFragment: FileListFragment?
        get() = if (isAdded) {
            childFragmentManager.findFragmentByTag(TAG_FILES) as? FileListFragment
        } else null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            isShowingHome = savedInstanceState.getBoolean(STATE_SHOWING_HOME, args.startAtHome)
            canReturnHome = savedInstanceState.getBoolean(STATE_CAN_RETURN_HOME, args.startAtHome)
        } else {
            isShowingHome = args.startAtHome
            canReturnHome = args.startAtHome
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = FileListTabFragmentBinding.inflate(inflater, container, false)
        .also { binding = it }
        .root

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (savedInstanceState == null) {
            if (isShowingHome) {
                showHomeFragment()
            } else {
                showFileListFragment(args.initialPath, isRoot = true, pendingCategory = null)
            }
        } else {
            homeFragment?.listener = this
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_SHOWING_HOME, isShowingHome)
        outState.putBoolean(STATE_CAN_RETURN_HOME, canReturnHome)
    }

    private fun showHomeFragment() {
        isShowingHome = true
        val fragment = HomeFragment().apply { listener = this@FileListTabFragment }
        childFragmentManager.commit {
            replace(R.id.tabContainer, fragment, TAG_HOME)
        }
        (parentFragment as? HostCallback)?.onTabHomeStateChanged(this, true)
    }

    private fun showFileListFragment(
        path: Path,
        isRoot: Boolean,
        pendingCategory: MediaCategory?
    ) {
        isShowingHome = false
        val existing = fileListFragment
        if (existing != null && existing.isAdded) {
            if (pendingCategory != null) {
                existing.openMediaCategoryExternal(pendingCategory)
            } else {
                existing.navigateToExternal(path, isRoot)
            }
            existing.setDualPaneEnabled(dualPaneEnabled)
        } else {
            val intent = if (args.useArgIntent && pendingCategory == null) {
                args.intent
            } else {
                FileListActivity.createViewIntent(path)
            }
            val fragment = FileListFragment().putArgs(
                FileListFragment.Args(intent, isEmbedded = true, initialMediaCategory = pendingCategory)
            ).also {
                it.setDualPaneEnabled(dualPaneEnabled)
            }
            childFragmentManager.commit {
                replace(R.id.tabContainer, fragment, TAG_FILES)
            }
        }
        (parentFragment as? HostCallback)?.onTabHomeStateChanged(this, false)
    }

    fun showHome() {
        canReturnHome = true
        if (!isShowingHome) {
            showHomeFragment()
        } else {
            homeFragment?.refresh()
        }
    }

    fun navigateTo(path: Path, isRoot: Boolean = false) {
        if (isShowingHome) {
            canReturnHome = true
            showFileListFragment(path, isRoot = isRoot, pendingCategory = null)
        } else {
            fileListFragment?.navigateToExternal(path, isRoot = isRoot)
        }
    }

    fun openMediaCategory(category: MediaCategory) {
        if (isShowingHome) {
            canReturnHome = true
            showFileListFragment(args.initialPath, isRoot = true, pendingCategory = category)
        } else {
            fileListFragment?.openMediaCategoryExternal(category)
        }
    }

    fun setDualPaneEnabled(enabled: Boolean) {
        dualPaneEnabled = enabled
        fileListFragment?.setDualPaneEnabled(enabled)
    }

    fun handleBackPressed(): Boolean {
        if (isShowingHome) {
            return false
        }
        if (fileListFragment?.handleBackPressed() == true) {
            return true
        }
        if (canReturnHome && !args.isPickMode) {
            showHome()
            return true
        }
        return false
    }

    override fun onOpenStorage(path: Path) {
        navigateTo(path, isRoot = true)
    }

    override fun onOpenCategory(category: MediaCategory) {
        openMediaCategory(category)
    }

    override fun onHomeFolderCountChanged(count: Int) {
        (parentFragment as? HostCallback)?.onHomeCountUpdated(this, count)
    }

    interface HostCallback {
        fun onTabHomeStateChanged(tabFragment: FileListTabFragment, isHome: Boolean)
        fun onHomeCountUpdated(tabFragment: FileListTabFragment, count: Int)
    }

    @Parcelize
    class Args(
        val tabId: Long,
        val intent: Intent,
        val initialPath: @WriteWith<ParcelableParceler> Path,
        val startAtHome: Boolean,
        val useArgIntent: Boolean,
        val isPickMode: Boolean
    ) : ParcelableArgs

    companion object {
        private const val TAG_HOME = "home"
        private const val TAG_FILES = "files"
        private const val STATE_SHOWING_HOME = "showing_home"
        private const val STATE_CAN_RETURN_HOME = "can_return_home"
    }
}
