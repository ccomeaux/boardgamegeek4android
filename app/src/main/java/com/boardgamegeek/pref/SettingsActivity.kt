package com.boardgamegeek.pref

import android.content.SharedPreferences
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.boardgamegeek.R
import com.boardgamegeek.extensions.get
import com.boardgamegeek.extensions.set
import com.boardgamegeek.pref.SyncPrefs.Companion.TIMESTAMP_COLLECTION_COMPLETE
import com.boardgamegeek.pref.SyncPrefs.Companion.TIMESTAMP_COLLECTION_COMPLETE_CURRENT
import com.boardgamegeek.ui.BaseActivity
import com.boardgamegeek.ui.compose.Drawer
import com.boardgamegeek.ui.compose.DrawerItem
import com.boardgamegeek.ui.compose.MenuAppBarAction
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.work.SyncCollectionWorker
import com.boardgamegeek.work.SyncPlaysWorker
import com.boardgamegeek.work.SyncUsersWorker
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class SettingsActivity : BaseActivity() {
    private val syncPrefs: SharedPreferences by lazy { SyncPrefs.getPrefs(this) }
    private var needsCollectionSync = false
    private var needsPlaysSync = false
    private var needsUsersSync = false

    public override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            Firebase.analytics.logEvent(FirebaseAnalytics.Event.SCREEN_VIEW) {
                param(FirebaseAnalytics.Param.SCREEN_CLASS, this::class.java.simpleName)
            }
        }

        setContent {
            val coroutineScope = rememberCoroutineScope()
            val drawerState = rememberDrawerState(DrawerValue.Closed)

            BggAppTheme {
                Drawer(
                    drawerState = drawerState,
                    selectedItem = DrawerItem.Settings,
                ) {
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                title = { Text(stringResource(R.string.title_settings)) },
                                scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState()),
                                navigationIcon = { MenuAppBarAction { coroutineScope.launch { drawerState.open() } } },
                            )
                        },
                    ) { contentPadding ->
                        SettingsScreen(
                            modifier = Modifier.padding(contentPadding),
                            onBack = { finish() },
                            onSyncStatusChanged = ::onSyncStatusChanged,
                            onPlaysSyncChanged = ::onPlaysSyncChanged,
                            onBuddiesSyncChanged = ::onBuddiesSyncChanged,
                        )
                    }
                }
            }
        }
    }

    private fun onSyncStatusChanged() {
        syncPrefs[TIMESTAMP_COLLECTION_COMPLETE_CURRENT] = (syncPrefs[TIMESTAMP_COLLECTION_COMPLETE, 0L] ?: 0L)
        needsCollectionSync = true
    }

    private fun onPlaysSyncChanged() {
        syncPrefs.clearPlaysTimestamps()
        needsPlaysSync = true
    }

    private fun onBuddiesSyncChanged() {
        syncPrefs.clearBuddyListTimestamps()
        needsUsersSync = true
    }

    override fun onStop() {
        super.onStop()
        triggerSyncsIfNeeded()
    }

    private fun triggerSyncsIfNeeded() {
        if (needsCollectionSync) SyncCollectionWorker.requestSync(this)
        if (needsPlaysSync) SyncPlaysWorker.requestSync(this)
        if (needsUsersSync) SyncUsersWorker.requestSync(this)
    }
}
