package com.boardgamegeek.ui.dialog

import android.content.res.Configuration
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentActivity
import androidx.fragment.app.activityViewModels
import com.boardgamegeek.R
import com.boardgamegeek.extensions.showAndSurvive
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.NewPlayViewModel
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.android.awaitFrame

@AndroidEntryPoint
class TeamPickerDialogFragment : DialogFragment() {
    private val viewModel by activityViewModels<NewPlayViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val requestCode = arguments?.getInt(KEY_REQUEST_CODE) ?: 0
        val playerName = arguments?.getString(KEY_PLAYER_NAME).orEmpty()
        val playerTeam = arguments?.getString(KEY_PLAYER_TEAM).orEmpty()

        val title = if (playerName.isBlank()) {
            getString(R.string.team_color)
        } else {
            getString(R.string.team_color_prefix, playerName)
        }

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val gameColors by viewModel.gameColors.observeAsState(emptyList())
                val selectedColors by viewModel.selectedColors.observeAsState(emptyList())

                BggAppTheme {
                    TeamPickerDialog(
                        title = title,
                        teams = gameColors,
                        playerTeam = playerTeam,
                        selectedColors = selectedColors,
                        onDismissRequest = { dismiss() },
                        onTeamSelected = { team ->
                            viewModel.addColorToPlayer(requestCode, team)
                            dismiss()
                        },
                        onAddTeamColor = { newTeamColor ->
                            viewModel.addColorToPlayer(requestCode, newTeamColor)
                            dismiss()
                        },
                    )
                }
            }
        }
    }

    companion object {
        private const val KEY_REQUEST_CODE = "request_code"
        private const val KEY_PLAYER_NAME = "player_name"
        private const val KEY_PLAYER_TEAM = "player_team"

        fun launch(activity: FragmentActivity, playerIndex: Int, playerName: String, playerTeam: String) {
            val df = TeamPickerDialogFragment().apply {
                arguments = Bundle().apply {
                    putInt(KEY_REQUEST_CODE, playerIndex)
                    putString(KEY_PLAYER_NAME, playerName)
                    putString(KEY_PLAYER_TEAM, playerTeam)
                }
            }
            activity.showAndSurvive(df)
        }
    }
}

@Composable
fun TeamPickerDialog(
    title: String,
    teams: List<String>,
    playerTeam: String,
    onDismissRequest: () -> Unit,
    onTeamSelected: (String) -> Unit,
    onAddTeamColor: (String) -> Unit,
    modifier: Modifier = Modifier,
    selectedColors: List<String>? = null,
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismissRequest) {
        TeamPickerDialogContent(
            title = title,
            teams = teams,
            playerTeam = playerTeam,
            selectedColors = selectedColors,
            onTeamSelected = onTeamSelected,
            onAddClick = { showAddDialog = true },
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
fun TeamPickerDialogContent(
    title: String,
    teams: List<String>,
    playerTeam: String,
    onTeamSelected: (String) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedColors: List<String>? = null,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth(0.9f)
            .widthIn(min = 280.dp, max = 560.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
        ) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 16.dp),
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .heightIn(max = 300.dp),
            ) {
                items(
                    items = teams,
                    key = { it },
                ) { team ->
                    val isSelected = team == playerTeam
                    val isDisabled = !isSelected && selectedColors?.contains(team) == true
                    TeamRow(
                        team = team,
                        isSelected = isSelected,
                        isDisabled = isDisabled,
                        onClick = { onTeamSelected(team) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onAddClick,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.add_24px),
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text(text = stringResource(R.string.title_add_team_color))
            }
        }
    }
}

@Composable
private fun TeamRow(
    team: String,
    isSelected: Boolean,
    isDisabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onSurface
        isDisabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = team,
            style = MaterialTheme.typography.bodyLarge,
            color = textColor,
            fontWeight = fontWeight,
        )
    }
}

@Composable
fun AddTeamColorDialog(
    onDismissRequest: () -> Unit,
    onAddColor: (String) -> Unit,
    modifier: Modifier = Modifier,
    initialText: String = "",
) {
    val textFieldState = rememberTextFieldState(initialText)
    AddTeamColorDialogContent(
        textFieldState = textFieldState,
        onDismissRequest = onDismissRequest,
        onAddColor = onAddColor,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTeamColorDialogContent(
    textFieldState: TextFieldState,
    onDismissRequest: () -> Unit,
    onAddColor: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val isInspection = LocalInspectionMode.current

    if (!isInspection) {
        LaunchedEffect(Unit) {
            awaitFrame()
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    val content = @Composable {
        Surface(
            shape = AlertDialogDefaults.shape,
            color = AlertDialogDefaults.containerColor,
            tonalElevation = AlertDialogDefaults.TonalElevation,
            modifier = modifier,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
            ) {
                Text(
                    text = stringResource(R.string.title_add_team_color),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    state = textFieldState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    lineLimits = TextFieldLineLimits.SingleLine,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    onKeyboardAction = {
                        val text = textFieldState.text.toString().trim()
                        if (text.isNotBlank()) {
                            onAddColor(text)
                            onDismissRequest()
                        }
                    },
                    shape = MaterialTheme.shapes.small,
                    label = { Text(stringResource(R.string.team_color)) },
                    trailingIcon = {
                        if (textFieldState.text.isNotEmpty()) {
                            IconButton(onClick = { textFieldState.clearText() }) {
                                Icon(
                                    painter = painterResource(R.drawable.clear_24px),
                                    contentDescription = stringResource(R.string.clear),
                                )
                            }
                        }
                    },
                )
                Spacer(modifier = Modifier.height(24.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text(stringResource(R.string.cancel))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = {
                            val text = textFieldState.text.toString().trim()
                            if (text.isNotBlank()) {
                                onAddColor(text)
                            }
                            onDismissRequest()
                        },
                        enabled = textFieldState.text.isNotBlank(),
                    ) {
                        Text(stringResource(R.string.ok))
                    }
                }
            }
        }
    }

    if (isInspection) {
        content()
    } else {
        BasicAlertDialog(
            onDismissRequest = onDismissRequest,
            content = content,
        )
    }
}

@Preview(name = "Light Mode", showBackground = true)
@Preview(name = "Dark Mode", uiMode = Configuration.UI_MODE_NIGHT_YES, showBackground = true)
@Composable
private fun TeamPickerDialogContentPreview() {
    BggAppTheme {
        TeamPickerDialogContent(
            title = "Team/Color for Player 1",
            teams = listOf("Red", "Blue", "Green", "Yellow"),
            playerTeam = "Red",
            selectedColors = listOf("Blue"),
            onTeamSelected = {},
            onAddClick = {},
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
