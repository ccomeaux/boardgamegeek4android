package com.boardgamegeek.ui.dialog

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.boardgamegeek.R
import com.boardgamegeek.extensions.asColorRgb
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.NewPlayViewModel
import dagger.hilt.android.AndroidEntryPoint
import android.graphics.Color as AndroidColor

@AndroidEntryPoint
class NewPlayerScoreNumberPadDialogFragment : DialogFragment() {
    private val viewModel by activityViewModels<NewPlayViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val playerId = arguments?.getString(KEY_PLAYER_ID).orEmpty()
        val initialValue = arguments?.getString(KEY_INITIAL_VALUE).orEmpty()
        val colorDescription = arguments?.getString(KEY_COLOR_DESCRIPTION)
        val subtitle = arguments?.getString(KEY_SUBTITLE)

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                BggAppTheme {
                    NewPlayerScoreNumberPadDialog(
                        playerId = playerId,
                        initialValue = initialValue,
                        colorDescription = colorDescription,
                        subtitle = subtitle,
                        onDismissRequest = { dismiss() },
                        onScoreEntered = { id, score ->
                            viewModel.addScoreToPlayer(id, score)
                        },
                    )
                }
            }
        }
    }

    companion object {
        private const val KEY_PLAYER_ID = "PLAYER_ID"
        private const val KEY_INITIAL_VALUE = "INITIAL_VALUE"
        private const val KEY_COLOR_DESCRIPTION = "COLOR_DESCRIPTION"
        private const val KEY_SUBTITLE = "SUBTITLE"

        fun newInstance(
            playerId: String,
            initialValue: String,
            colorDescription: String? = null,
            subtitle: String? = null,
        ) = NewPlayerScoreNumberPadDialogFragment().apply {
            arguments = Bundle().apply {
                putString(KEY_PLAYER_ID, playerId)
                putString(KEY_INITIAL_VALUE, initialValue)
                putString(KEY_COLOR_DESCRIPTION, colorDescription)
                putString(KEY_SUBTITLE, subtitle)
            }
        }
    }
}

@Composable
fun NewPlayerScoreNumberPadDialog(
    playerId: String,
    initialValue: String,
    onDismissRequest: () -> Unit,
    onScoreEntered: (playerId: String, score: Double) -> Unit,
    modifier: Modifier = Modifier,
    colorDescription: String? = null,
    subtitle: String? = null,
) {
    val headerColor = remember(colorDescription) {
        val colorInt = colorDescription.asColorRgb()
        if (colorInt != AndroidColor.TRANSPARENT) Color(colorInt) else null
    }

    NumberPadDialog(
        title = stringResource(R.string.score),
        subtitle = subtitle,
        headerColor = headerColor,
        initialValue = initialValue,
        onDismissRequest = onDismissRequest,
        onDone = { score ->
            onScoreEntered(playerId, score)
        },
        modifier = modifier,
    )
}
