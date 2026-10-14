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
import com.boardgamegeek.ui.viewmodel.LogPlayViewModel
import dagger.hilt.android.AndroidEntryPoint
import android.graphics.Color as AndroidColor

@AndroidEntryPoint
class LogPlayPlayerRatingNumberPadDialogFragment : DialogFragment() {
    private val viewModel by activityViewModels<LogPlayViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val requestCode = arguments?.getInt(KEY_REQUEST_CODE) ?: 0
        val initialValue = arguments?.getString(KEY_INITIAL_VALUE).orEmpty()
        val colorDescription = arguments?.getString(KEY_COLOR_DESCRIPTION)
        val subtitle = arguments?.getString(KEY_SUBTITLE)

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                BggAppTheme {
                    LogPlayPlayerRatingNumberPadDialog(
                        playerIndex = requestCode,
                        initialValue = initialValue,
                        colorDescription = colorDescription,
                        subtitle = subtitle,
                        onDismissRequest = { dismiss() },
                        onRatingEntered = { playerIndex, rating ->
                            viewModel.addRatingToPlayer(playerIndex, rating)
                        },
                    )
                }
            }
        }
    }

    companion object {
        private const val KEY_REQUEST_CODE = "REQUEST_CODE"
        private const val KEY_INITIAL_VALUE = "INITIAL_VALUE"
        private const val KEY_COLOR_DESCRIPTION = "COLOR_DESCRIPTION"
        private const val KEY_SUBTITLE = "SUBTITLE"

        fun newInstance(
            requestCode: Int,
            initialValue: String,
            colorDescription: String? = null,
            subtitle: String? = null,
        ) = LogPlayPlayerRatingNumberPadDialogFragment().apply {
            arguments = Bundle().apply {
                putInt(KEY_REQUEST_CODE, requestCode)
                putString(KEY_INITIAL_VALUE, initialValue)
                putString(KEY_COLOR_DESCRIPTION, colorDescription)
                putString(KEY_SUBTITLE, subtitle)
            }
        }
    }
}

@Composable
fun LogPlayPlayerRatingNumberPadDialog(
    playerIndex: Int,
    initialValue: String,
    onDismissRequest: () -> Unit,
    onRatingEntered: (playerIndex: Int, rating: Double) -> Unit,
    modifier: Modifier = Modifier,
    colorDescription: String? = null,
    subtitle: String? = null,
) {
    val headerColor = remember(colorDescription) {
        val colorInt = colorDescription.asColorRgb()
        if (colorInt != AndroidColor.TRANSPARENT) Color(colorInt) else null
    }

    NumberPadDialog(
        title = stringResource(R.string.rating),
        subtitle = subtitle,
        headerColor = headerColor,
        initialValue = initialValue,
        minValue = 1.0,
        maxValue = 10.0,
        maxMantissa = 6,
        onDismissRequest = onDismissRequest,
        onDone = { rating ->
            onRatingEntered(playerIndex, rating)
        },
        modifier = modifier,
    )
}
