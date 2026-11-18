package com.boardgamegeek.ui.dialog

import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.activityViewModels
import com.boardgamegeek.extensions.BggColors
import com.boardgamegeek.extensions.showAndSurvive
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.NewPlayViewModel
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class NewPlayPlayerColorPickerDialogFragment : DialogFragment() {
    private val viewModel by activityViewModels<NewPlayViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)

        @StringRes val titleResId = arguments?.getInt(KEY_TITLE_ID) ?: 0
        val title = if (titleResId != 0) getString(titleResId) else arguments?.getString(KEY_TITLE).orEmpty()
        val playerIndex = arguments?.getInt(KEY_REQUEST_CODE) ?: 0
        val selectedColor = arguments?.getString(KEY_SELECTED_COLOR)
        val disabledColors = arguments?.getStringArrayList(KEY_DISABLED_COLORS)
        val featuredColors = arguments?.getStringArrayList(KEY_FEATURED_COLORS)
        val hiddenColors = arguments?.getStringArrayList(KEY_HIDDEN_COLORS)
        val columns = arguments?.getInt(KEY_COLUMNS, DEFAULT_NUMBER_OF_COLUMNS) ?: DEFAULT_NUMBER_OF_COLUMNS
        val showAddButton = arguments?.getBoolean(KEY_SHOW_ADD_BUTTON, true) ?: true

        val colorCount = arguments?.getInt(KEY_COLOR_COUNT) ?: 0
        val colors = if (colorCount > 0) {
            (0 until colorCount).map { i ->
                val name = arguments?.getString(KEY_COLORS_DESCRIPTION + i).orEmpty()
                val color = arguments?.getInt(KEY_COLORS + i) ?: android.graphics.Color.TRANSPARENT
                name to color
            }
        } else {
            BggColors.colorList
        }

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                BggAppTheme {
                    NewPlayPlayerColorPickerDialog(
                        title = title,
                        colors = colors,
                        featuredColors = featuredColors,
                        selectedColor = selectedColor,
                        disabledColors = disabledColors,
                        hiddenColors = hiddenColors,
                        columns = columns,
                        showAddButton = showAddButton,
                        onDismissRequest = { dismiss() },
                        onColorSelected = { item ->
                            FirebaseAnalytics.getInstance(requireContext()).logEvent("DataManipulation") {
                                param(FirebaseAnalytics.Param.CONTENT_TYPE, "PlayerColors")
                                param("Action", "Add")
                                param("Color", item.first)
                            }
                            viewModel.addColorToPlayer(playerIndex, item.first)
                            dismiss()
                        },
                        onAddTeamColor = { color ->
                            FirebaseAnalytics.getInstance(requireContext()).logEvent("DataManipulation") {
                                param(FirebaseAnalytics.Param.CONTENT_TYPE, "PlayerColors")
                                param("Action", "Add")
                                param("Color", color)
                            }
                            viewModel.addColorToPlayer(playerIndex, color)
                            dismiss()
                        },
                    )
                }
            }
        }
    }

    companion object {
        private const val KEY_TITLE_ID = "title_id"
        private const val KEY_TITLE = "title"
        private const val KEY_COLOR_COUNT = "color_count"
        private const val KEY_COLORS_DESCRIPTION = "colors_desc"
        private const val KEY_COLORS = "colors"
        private const val KEY_SELECTED_COLOR = "selected_color"
        private const val KEY_DISABLED_COLORS = "disabled_colors"
        private const val KEY_HIDDEN_COLORS = "hidden_colors"
        private const val KEY_FEATURED_COLORS = "featured_colors"
        private const val KEY_COLUMNS = "columns"
        private const val KEY_REQUEST_CODE = "request_code"
        private const val KEY_SHOW_ADD_BUTTON = "show_add_button"

        private const val DEFAULT_NUMBER_OF_COLUMNS = 4

        fun createBundle(
            title: String,
            colors: List<Pair<String, Int>>,
            featuredColors: ArrayList<String>? = null,
            selectedColor: String? = null,
            disabledColors: ArrayList<String>? = null,
            columns: Int = DEFAULT_NUMBER_OF_COLUMNS,
            requestCode: Int = 0,
            hiddenColors: ArrayList<String>? = null,
            showAddButton: Boolean = true,
        ): Bundle {
            return Bundle().apply {
                putString(KEY_TITLE, title)
                buildBundle(colors, featuredColors, selectedColor, disabledColors, hiddenColors, columns, requestCode, showAddButton)
            }
        }

        @Suppress("unused")
        fun createBundle(
            @StringRes titleResId: Int,
            colors: List<Pair<String, Int>>,
            featuredColors: ArrayList<String>? = null,
            selectedColor: String? = null,
            disabledColors: ArrayList<String>? = null,
            columns: Int = DEFAULT_NUMBER_OF_COLUMNS,
            requestCode: Int = 0,
            hiddenColors: ArrayList<String>? = null,
            showAddButton: Boolean = true,
        ): Bundle {
            return Bundle().apply {
                putInt(KEY_TITLE_ID, titleResId)
                buildBundle(colors, featuredColors, selectedColor, disabledColors, hiddenColors, columns, requestCode, showAddButton)
            }
        }

        private fun Bundle.buildBundle(
            colors: List<Pair<String, Int>>,
            featuredColors: ArrayList<String>?,
            selectedColor: String?,
            disabledColors: ArrayList<String>?,
            hiddenColors: ArrayList<String>?,
            columns: Int,
            requestCode: Int,
            showAddButton: Boolean,
        ) {
            putInt(KEY_COLOR_COUNT, colors.size)
            for (i in colors.indices) {
                val color = colors[i]
                putString(KEY_COLORS_DESCRIPTION + i, color.first)
                putInt(KEY_COLORS + i, color.second)
            }
            putStringArrayList(KEY_FEATURED_COLORS, featuredColors)
            putString(KEY_SELECTED_COLOR, selectedColor)
            putStringArrayList(KEY_DISABLED_COLORS, disabledColors)
            putStringArrayList(KEY_HIDDEN_COLORS, hiddenColors)
            putInt(KEY_COLUMNS, columns)
            putInt(KEY_REQUEST_CODE, requestCode)
            putBoolean(KEY_SHOW_ADD_BUTTON, showAddButton)
        }

        fun launch(
            activity: FragmentActivity,
            playerDescription: String,
            featuredColors: List<String>,
            selectedColor: String?,
            disabledColors: List<String>,
            playerIndex: Int,
        ) {
            val df = NewPlayPlayerColorPickerDialogFragment().apply {
                arguments = createBundle(
                    title = playerDescription,
                    colors = BggColors.colorList,
                    featuredColors = ArrayList(featuredColors),
                    selectedColor = selectedColor,
                    disabledColors = ArrayList(disabledColors),
                    requestCode = playerIndex,
                    showAddButton = true,
                )
            }
            activity.showAndSurvive(df)
        }
    }
}

@Composable
fun NewPlayPlayerColorPickerDialog(
    title: String,
    onDismissRequest: () -> Unit,
    onColorSelected: (Pair<String, Int>) -> Unit,
    onAddTeamColor: (String) -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Pair<String, Int>> = BggColors.colorList,
    featuredColors: List<String>? = null,
    selectedColor: String? = null,
    disabledColors: List<String>? = null,
    hiddenColors: List<String>? = null,
    columns: Int = 4,
    showAddButton: Boolean = true,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismissRequest) {
        NewPlayPlayerColorPickerDialogContent(
            title = title,
            colors = colors,
            featuredColors = featuredColors,
            selectedColor = selectedColor,
            disabledColors = disabledColors,
            hiddenColors = hiddenColors,
            columns = columns,
            showAddButton = showAddButton,
            onAddClicked = { showAddDialog = true },
            onColorSelected = onColorSelected,
            modifier = modifier,
        )
    }

    if (showAddDialog) {
        AddTeamColorDialog(
            onDismissRequest = { showAddDialog = false },
            onAddColor = { color ->
                showAddDialog = false
                onAddTeamColor(color)
            },
        )
    }
}

@Composable
fun NewPlayPlayerColorPickerDialogContent(
    title: String,
    onColorSelected: (Pair<String, Int>) -> Unit,
    modifier: Modifier = Modifier,
    colors: List<Pair<String, Int>> = BggColors.colorList,
    featuredColors: List<String>? = null,
    selectedColor: String? = null,
    disabledColors: List<String>? = null,
    hiddenColors: List<String>? = null,
    columns: Int = 4,
    showAddButton: Boolean = true,
    onAddClicked: () -> Unit = {},
) {
    LogPlayPlayerColorPickerDialogContent(
        title = title,
        colors = colors,
        featuredColors = featuredColors,
        selectedColor = selectedColor,
        disabledColors = disabledColors,
        hiddenColors = hiddenColors,
        columns = columns,
        showAddButton = showAddButton,
        onAddClicked = onAddClicked,
        onColorSelected = onColorSelected,
        modifier = modifier,
    )
}

@Preview(name = "Light Mode", showBackground = true)
@Preview(name = "Dark Mode", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun NewPlayPlayerColorPickerDialogContentPreview() {
    BggAppTheme {
        NewPlayPlayerColorPickerDialogContent(
            title = "Player 1",
            featuredColors = listOf("Red", "Blue"),
            selectedColor = "Red",
            disabledColors = listOf("Yellow"),
            showAddButton = true,
            onColorSelected = {},
            onAddClicked = {},
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Preview(name = "Dark Mode", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun AddTeamColorDialogPreview() {
    BggAppTheme {
        AddTeamColorDialogContent(
            textFieldState = rememberTextFieldState("Purple"),
            onDismissRequest = {},
            onAddColor = {},
        )
    }
}
