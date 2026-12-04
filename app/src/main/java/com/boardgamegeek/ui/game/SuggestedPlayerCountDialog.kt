package com.boardgamegeek.ui.game

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.model.GamePlayerPollResults
import com.boardgamegeek.ui.compose.InfoDialog
import com.boardgamegeek.ui.theme.BggAppTheme
import java.text.NumberFormat

@Composable
fun SuggestedPlayerCountDialog(
    totalVoteCount: Int,
    pollItems: List<GamePlayerPollResults>,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit,
) {
    InfoDialog(
        stringResource(R.string.suggested_numplayers),
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        SuggestedPlayerCountPollContent(totalVoteCount, pollItems)
    }
}

@Composable
private fun SuggestedPlayerCountPollContent(
    totalVoteCount: Int,
    pollItems: List<GamePlayerPollResults>
) {
    var selectedPlayerCount by remember { mutableStateOf<String?>(null) }
    var showNoVotes by remember { mutableStateOf(false) }

    val selectedItem = pollItems.find { it.playerCount == selectedPlayerCount }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = dimensionResource(id = R.dimen.material_margin_vertical))
    ) {
        if (totalVoteCount > 0) {
            Text(
                text = pluralStringResource(R.plurals.votes_suffix, totalVoteCount, totalVoteCount),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelLarge,
            )

            Spacer(modifier = Modifier.height(8.dp))

            pollItems.forEach { item ->
                PlayerNumberRow(
                    playerCount = item.playerCount,
                    bestVotes = item.bestVoteCount,
                    recommendedVotes = item.recommendedVoteCount,
                    notRecommendedVotes = item.notRecommendedVoteCount,
                    totalVotes = totalVoteCount,
                    showNoVotes = showNoVotes,
                    isHighlighted = selectedPlayerCount == item.playerCount,
                    onClick = {
                        selectedPlayerCount = if (selectedPlayerCount == item.playerCount) null else item.playerCount
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            PollKeyRow(R.color.best, R.string.best, selectedItem?.bestVoteCount)
            PollKeyRow(R.color.recommended, R.string.recommended, selectedItem?.recommendedVoteCount)
            PollKeyRow(R.color.not_recommended, R.string.not_recommended, selectedItem?.notRecommendedVoteCount)

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.show_missing_votes),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.width(24.dp))
                Switch(
                    checked = showNoVotes,
                    onCheckedChange = { showNoVotes = it }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SuggestedPlayerCountPollContentPreview() {
    BggAppTheme {
        SuggestedPlayerCountPollContent(
            107,
            listOf(
                GamePlayerPollResults("1", 6, 31, 61),
                GamePlayerPollResults("2", 20, 21, 42),
            )
        )
    }
}

@Composable
private fun PollKeyRow(
    @ColorRes colorResId: Int,
    @StringRes textResId: Int,
    votes: Int?
) {
    val numberFormat = remember { NumberFormat.getNumberInstance() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(dimensionResource(id = R.dimen.poll_key_height))
                .background(colorResource(id = colorResId))
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = stringResource(id = textResId),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium,
        )
        votes?.let {
            Text(
                text = numberFormat.format(votes),
                modifier = Modifier.padding(horizontal = 4.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PollKeyRowPreview() {
    BggAppTheme {
        PollKeyRow(
            R.color.best,
            R.string.best,
            1342,
        )
    }
}

@Composable
private fun PlayerNumberRow(
    playerCount: String,
    bestVotes: Int,
    recommendedVotes: Int,
    notRecommendedVotes: Int,
    totalVotes: Int,
    showNoVotes: Boolean = false,
    isHighlighted: Boolean = false,
    onClick: () -> Unit = {},
) {
    val actualVotes = bestVotes + recommendedVotes + notRecommendedVotes
    val missingVotes = (totalVotes - actualVotes).coerceAtLeast(0)

    val targetMissingWeight = when {
        actualVotes == 0 -> 1f
        showNoVotes -> missingVotes.toFloat()
        else -> 0f
    }
    val durationMillis = 500
    val animMissingWeight by animateFloatAsState(
        targetValue = targetMissingWeight,
        animationSpec = tween(
            durationMillis = durationMillis
        ),
        label = "missingWeight"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(32.dp)
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = playerCount,
            modifier = Modifier
                .width(28.dp)
                .padding(horizontal = 4.dp)
                .then(
                    if (isHighlighted) {
                        Modifier
                            .background(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.tertiary,
                                shape = MaterialTheme.shapes.extraSmall
                            )
                    } else Modifier
                ),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleSmall,
        )

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(MaterialTheme.shapes.small)
                .padding(vertical = dimensionResource(id = R.dimen.padding_half))
                .animateContentSize(
                    animationSpec = tween(durationMillis)
                )
        ) {
            if (bestVotes > 0) {
                Box(
                    modifier = Modifier
                        .weight(bestVotes.toFloat())
                        .fillMaxHeight()
                        .background(colorResource(id = R.color.best))
                )
            }
            if (recommendedVotes > 0) {
                Box(
                    modifier = Modifier
                        .weight(recommendedVotes.toFloat())
                        .fillMaxHeight()
                        .background(colorResource(id = R.color.recommended))
                )
            }
            if (animMissingWeight > 0f) {
                Box(
                    modifier = Modifier
                        .weight(animMissingWeight)
                        .fillMaxHeight()
                        .background(colorResource(id = R.color.no_votes))
                )
            }
            if (notRecommendedVotes > 0) {
                Box(
                    modifier = Modifier
                        .weight(notRecommendedVotes.toFloat())
                        .fillMaxHeight()
                        .background(colorResource(id = R.color.not_recommended))
                )
            }
        }

        if (!showNoVotes) {
            Text(
                text = actualVotes.toString(),
                modifier = Modifier
                    .width(32.dp)
                    .padding(horizontal = 4.dp),
                textAlign = TextAlign.End,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PlayerNumberRowPreview() {
    BggAppTheme {
        PlayerNumberRow(
            playerCount = "3",
            bestVotes = 10,
            recommendedVotes = 5,
            notRecommendedVotes = 2,
            totalVotes = 20
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PlayerNumberRowNoVotesPreview() {
    BggAppTheme {
        PlayerNumberRow(
            playerCount = "4",
            bestVotes = 0,
            recommendedVotes = 0,
            notRecommendedVotes = 0,
            totalVotes = 20
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun PlayerNumberRowHighlightedPreview() {
    BggAppTheme {
        PlayerNumberRow(
            playerCount = "5+",
            bestVotes = 8,
            recommendedVotes = 12,
            notRecommendedVotes = 1,
            totalVotes = 30,
            isHighlighted = true
        )
    }
}
