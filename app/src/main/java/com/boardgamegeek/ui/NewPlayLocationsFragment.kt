package com.boardgamegeek.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import com.boardgamegeek.R
import com.boardgamegeek.model.Location
import com.boardgamegeek.ui.compose.ListItemPrimaryText
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.NewPlayViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class NewPlayLocationsFragment : Fragment() {
    private val viewModel by activityViewModels<NewPlayViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val locations by viewModel.locations.observeAsState(emptyList())

                BggAppTheme {
                    NewPlayLocationsScreen(
                        locations = locations,
                        onFilterChanged = { filter ->
                            viewModel.filterLocations(filter)
                        },
                        onLocationSelected = { locationName ->
                            viewModel.setLocation(locationName)
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? AppCompatActivity)?.supportActionBar?.setSubtitle(R.string.title_location)
    }
}

@Composable
fun NewPlayLocationsScreen(
    locations: List<Location>,
    onFilterChanged: (String) -> Unit,
    onLocationSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val filterState = rememberTextFieldState()

    LaunchedEffect(filterState.text) {
        onFilterChanged(filterState.text.toString())
    }

    val filterText = filterState.text.toString()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    state = filterState,
                    label = { Text(stringResource(R.string.new_play_location_hint)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.location_24px),
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (filterState.text.isNotEmpty()) {
                            IconButton(onClick = { filterState.clearText() }) {
                                Icon(
                                    painter = painterResource(R.drawable.clear_24px),
                                    contentDescription = stringResource(R.string.clear),
                                )
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next,
                    ),
                    onKeyboardAction = {
                        onLocationSelected(filterText)
                        filterState.clearText()
                    },
                )

                IconButton(
                    onClick = {
                        onLocationSelected(filterText)
                        filterState.clearText()
                    },
                ) {
                    Icon(
                        painter = painterResource(R.drawable.check_circle),
                        contentDescription = stringResource(R.string.next),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            HorizontalDivider()

            if (locations.isEmpty()) {
                val emptyMessageRes = if (filterText.isBlank()) {
                    R.string.empty_new_play_locations
                } else {
                    R.string.empty_new_play_locations_filter
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(emptyMessageRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(
                        items = locations,
                        key = { it.name },
                    ) { location ->
                        LocationListItem(
                            location = location,
                            onClick = {
                                onLocationSelected(location.name)
                                filterState.clearText()
                            },
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationListItem(
    location: Location,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        ListItemPrimaryText(text = location.name)
    }
}

@PreviewLightDark
@Composable
private fun NewPlayLocationsScreenPreview() {
    BggAppTheme {
        NewPlayLocationsScreen(
            locations = listOf(
                Location("Home", 10),
                Location("Board Game Cafe", 5),
                Location("Friend's House", 2),
            ),
            onFilterChanged = {},
            onLocationSelected = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun NewPlayLocationsScreenEmptyPreview() {
    BggAppTheme {
        NewPlayLocationsScreen(
            locations = emptyList(),
            onFilterChanged = {},
            onLocationSelected = {},
        )
    }
}
