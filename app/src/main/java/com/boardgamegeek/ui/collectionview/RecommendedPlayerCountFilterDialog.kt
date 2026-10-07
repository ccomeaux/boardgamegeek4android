@file:OptIn(ExperimentalMaterial3Api::class)

package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.filterer.RecommendedPlayerCountFilterer
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlin.math.roundToInt

@Composable
fun RecommendedPlayerCountFilterDialog(
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.menu_recommended_player_count),
    playerCount: Int = 4,
    recommendation: Int = RecommendedPlayerCountFilterer.RECOMMENDED,
    onSetFilter: (playerCount: Int, recommendation: Int) -> Unit = { _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentPlayerCount by remember(playerCount) {
        mutableIntStateOf(playerCount.coerceIn(1, 10))
    }
    var currentRecommendation by remember(recommendation) {
        mutableIntStateOf(recommendation)
    }

    FilterDialog(
        title = title,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        buttons = {
            TextButton(
                onClick = {
                    onClearFilter()
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.clear))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    onSetFilter(currentPlayerCount, currentRecommendation)
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.menu_filter))
            }
        }
    ) {
        RecommendedPlayerCountFilterDialogContent(
            playerCount = currentPlayerCount,
            recommendation = currentRecommendation,
            onPlayerCountChange = { currentPlayerCount = it },
            onRecommendationChange = { currentRecommendation = it }
        )
    }
}

@Composable
private fun RecommendedPlayerCountFilterDialogContent(
    playerCount: Int,
    recommendation: Int,
    onPlayerCountChange: (Int) -> Unit,
    onRecommendationChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }

    val goodString = stringResource(R.string.good)
    val bestString = stringResource(R.string.best)

    val selectedRecommendationText = if (recommendation == RecommendedPlayerCountFilterer.BEST) bestString else goodString

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExposedDropdownMenuBox(
                expanded = isExpanded,
                onExpandedChange = { isExpanded = it },
            ) {
                OutlinedTextField(
                    value = selectedRecommendationText,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier
                        .width(130.dp)
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                )
                ExposedDropdownMenu(
                    expanded = isExpanded,
                    onDismissRequest = { isExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(goodString) },
                        onClick = {
                            onRecommendationChange(RecommendedPlayerCountFilterer.RECOMMENDED)
                            isExpanded = false
                        }
                    )
                    DropdownMenuItem(
                        text = { Text(bestString) },
                        onClick = {
                            onRecommendationChange(RecommendedPlayerCountFilterer.BEST)
                            isExpanded = false
                        }
                    )
                }
            }

            Text(
                text = stringResource(R.string.with),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Text(
                text = playerCount.toString(),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            Text(
                text = stringResource(R.string.players),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        Slider(
            value = playerCount.toFloat(),
            onValueChange = { onPlayerCountChange(it.roundToInt()) },
            valueRange = 1f..10f,
            steps = 8,
            modifier = Modifier.fillMaxWidth()
        )

        SingleStepperButtons(
            value = playerCount,
            lowerBound = 1,
            upperBound = 10,
            onValueChange = onPlayerCountChange
        )
    }
}

@Preview(showBackground = true, name = "Recommended Player Count Content")
@Composable
private fun RecommendedPlayerCountFilterDialogContentPreview() {
    BggAppTheme {
        RecommendedPlayerCountFilterDialogContent(
            playerCount = 3,
            recommendation = RecommendedPlayerCountFilterer.BEST,
            onPlayerCountChange = {},
            onRecommendationChange = {}
        )
    }
}

@Preview(name = "Recommended Player Count Preview")
@Composable
private fun RecommendedPlayerCountFilterDialogPreview() {
    BggAppTheme {
        RecommendedPlayerCountFilterDialog(
            playerCount = 4,
            recommendation = RecommendedPlayerCountFilterer.RECOMMENDED
        )
    }
}
