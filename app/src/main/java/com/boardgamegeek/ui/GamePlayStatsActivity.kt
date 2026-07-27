@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.boardgamegeek.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.annotation.ColorInt
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.fragment.compose.AndroidFragment
import com.boardgamegeek.R
import com.boardgamegeek.extensions.startActivity
import com.boardgamegeek.provider.BggContract
import com.boardgamegeek.ui.compose.UpAppBarAction
import com.boardgamegeek.ui.theme.BggAppTheme
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GamePlayStatsActivity : BaseActivity() {

    private val gameId by lazy { intent.getIntExtra(KEY_GAME_ID, BggContract.INVALID_ID) }
    private val gameName by lazy { intent.getStringExtra(KEY_GAME_NAME).orEmpty() }
    private val headerColor by lazy {
        intent.getIntExtra(KEY_HEADER_COLOR, ContextCompat.getColor(this, R.color.accent))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            logViewItemEvent()
        }

        setContent {
            BggAppTheme {
                GamePlayStatsScreen(
                    gameId = gameId,
                    gameName = gameName,
                    headerColor = headerColor,
                    onUpClick = {
                        GameActivity.startUp(this, gameId, gameName)
                        finish()
                    }
                )
            }
        }
    }

    private fun logViewItemEvent() {
        Firebase.analytics.logEvent(FirebaseAnalytics.Event.VIEW_ITEM) {
            param(FirebaseAnalytics.Param.CONTENT_TYPE, "GamePlayStats")
            param(FirebaseAnalytics.Param.ITEM_ID, gameId.toString())
            param(FirebaseAnalytics.Param.ITEM_NAME, gameName)
        }
    }

    @Composable
    private fun GamePlayStatsScreen(
        gameId: Int,
        gameName: String,
        headerColor: Int,
        onUpClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        Scaffold(
            modifier = modifier,
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.title_play_stats)) },
                    subtitle = {
                        if (gameName.isNotBlank()) {
                            Text(
                                text = gameName,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    },
                    navigationIcon = {
                        UpAppBarAction(onUpClick)
                    }
                )
            }
        ) { contentPadding ->
            val fragmentArgs = remember(gameId, headerColor) {
                GamePlayStatsFragment.createArguments(gameId, headerColor)
            }
            AndroidFragment<GamePlayStatsFragment>(
                modifier = Modifier.padding(contentPadding),
                arguments = fragmentArgs,
            )
        }
    }

    companion object {
        private const val KEY_GAME_ID = "GAME_ID"
        private const val KEY_GAME_NAME = "GAME_NAME"
        private const val KEY_HEADER_COLOR = "HEADER_COLOR"

        fun start(context: Context, gameId: Int, gameName: String, @ColorInt headerColor: Int) {
            context.startActivity<GamePlayStatsActivity>(
                KEY_GAME_ID to gameId,
                KEY_GAME_NAME to gameName,
                KEY_HEADER_COLOR to headerColor,
            )
        }
    }
}
