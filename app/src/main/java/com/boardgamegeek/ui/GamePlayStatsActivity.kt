@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.boardgamegeek.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.annotation.ColorInt
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import com.boardgamegeek.R
import com.boardgamegeek.extensions.AccountPreferences
import com.boardgamegeek.extensions.get
import com.boardgamegeek.extensions.preferences
import com.boardgamegeek.extensions.startActivity
import com.boardgamegeek.provider.BggContract
import com.boardgamegeek.ui.compose.UpAppBarAction
import com.boardgamegeek.ui.game.GamePlayStatsScreen as GamePlayStatsContent
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.GamePlayStatsViewModel
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GamePlayStatsActivity : BaseActivity() {

    private val gameId by lazy { intent.getIntExtra(KEY_GAME_ID, BggContract.INVALID_ID) }
    private val gameName by lazy { intent.getStringExtra(KEY_GAME_NAME).orEmpty() }
    private val headerColorInt by lazy {
        intent.getIntExtra(KEY_HEADER_COLOR, ContextCompat.getColor(this, R.color.accent))
    }

    private val viewModel by viewModels<GamePlayStatsViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            logViewItemEvent()
        }

        viewModel.setGameId(gameId)

        setContent {
            BggAppTheme {
                GamePlayStatsScreen(
                    gameName = gameName,
                    headerColorInt = headerColorInt,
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
            param(FirebaseAnalytics.Param.CONTENT_TYPE, this::class.java.simpleName)
            param(FirebaseAnalytics.Param.ITEM_ID, gameId.toString())
            param(FirebaseAnalytics.Param.ITEM_NAME, gameName)
        }
    }

    @Composable
    private fun GamePlayStatsScreen(
        gameName: String,
        headerColorInt: Int,
        onUpClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val uiState by viewModel.uiState.collectAsState()
        val prefs = remember { preferences() }
        val username = remember { prefs[AccountPreferences.KEY_USERNAME, ""] ?: "" }

        Scaffold(
            modifier = modifier,
            topBar = {
                TopAppBar(
                    title = { Text(stringResource(R.string.title_play_stats)) },
                    subtitle = {
                        if (gameName.isNotBlank()) {
                            Text(text = gameName)
                        }
                    },
                    navigationIcon = { UpAppBarAction(onUpClick) }
                )
            }
        ) { contentPadding ->
            // TODO view model should use game's color
            val composeHeaderColor = if (headerColorInt != android.graphics.Color.TRANSPARENT) {
                Color(headerColorInt)
            } else {
                MaterialTheme.colorScheme.primary
            }

            // TODO find a better source of colors
            val playCountColors = listOf(
                colorResource(R.color.orange),
                colorResource(R.color.dark_blue),
                colorResource(R.color.light_blue)
            )

            GamePlayStatsContent(
                uiState = uiState,
                headerColor = composeHeaderColor,
                playCountColors = playCountColors,
                username = username,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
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
