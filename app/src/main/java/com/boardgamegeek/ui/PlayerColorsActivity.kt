package com.boardgamegeek.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.boardgamegeek.ui.dialog.PlayerColorPickerDialogFragment
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.PlayerColorsViewModel
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent
import com.boardgamegeek.extensions.*
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber

@AndroidEntryPoint
class PlayerColorsActivity : BaseActivity() {
    private var username: String? = null
    private var playerName: String? = null

    private val viewModel by viewModels<PlayerColorsViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        username = intent.getStringExtra(KEY_USERNAME)
        playerName = intent.getStringExtra(KEY_PLAYER_NAME)

        if (username.isNullOrBlank() && playerName.isNullOrBlank()) {
            Timber.w("Can't launch - missing both buddy name and username.")
            finish()
            return
        }

        if (username.isNullOrEmpty()) {
            viewModel.setPlayerName(playerName)
        } else {
            viewModel.setUsername(username)
        }

        if (savedInstanceState == null) {
            firebaseAnalytics.logEvent(FirebaseAnalytics.Event.VIEW_ITEM) {
                param(FirebaseAnalytics.Param.CONTENT_TYPE, "PlayerColors")
                param(FirebaseAnalytics.Param.ITEM_ID, username.orEmpty())
                param(FirebaseAnalytics.Param.ITEM_NAME, playerName.orEmpty())
            }
        }

        setContent {
            BggAppTheme {
                PlayerColorsScreen(
                    viewModel = viewModel,
                    username = username,
                    playerName = playerName,
                    onBack = {
                        BuddyActivity.startUp(this, username, playerName)
                        finish()
                    },
                    onShowColorPicker = {
                        PlayerColorPickerDialogFragment.launch(this, ArrayList(viewModel.colors.value.orEmpty()))
                    }
                )
            }
        }
    }

    override fun onStop() {
        viewModel.save()
        super.onStop()
    }

    companion object {
        private const val KEY_USERNAME = "USERNAME"
        private const val KEY_PLAYER_NAME = "PLAYER_NAME"

        fun start(context: Context, username: String?, playerName: String?) {
            context.startActivity<PlayerColorsActivity>(
                KEY_USERNAME to username,
                KEY_PLAYER_NAME to playerName,
            )
        }
    }
}
