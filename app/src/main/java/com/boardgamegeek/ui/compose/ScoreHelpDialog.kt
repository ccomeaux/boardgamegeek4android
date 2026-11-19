package com.boardgamegeek.ui.compose

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun ScoreHelpDialog(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    InfoDialog(
        title = stringResource(R.string.title_scores),
        onDismissRequest = onDismissRequest,
        modifier = modifier,
    ) {
        ScoreHelpDialogContent()
    }
}

@Composable
fun ScoreHelpDialogContent(
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        ScoreHelpItem(
            icon = painterResource(R.drawable.thumb_down),
            tint = colorResource(R.color.score_low),
            text = stringResource(R.string.low_score),
        )
        ScoreHelpItem(
            icon = painterResource(R.drawable.thumbs_up_down),
            tint = colorResource(R.color.score_average),
            text = stringResource(R.string.average_score),
        )
        ScoreHelpItem(
            icon = painterResource(R.drawable.trophy_24px),
            tint = colorResource(R.color.score_average_win),
            text = stringResource(R.string.average_winning_score),
        )
        ScoreHelpItem(
            icon = painterResource(R.drawable.thumb_up),
            tint = colorResource(R.color.score_high),
            text = stringResource(R.string.high_score),
        )
    }
}

@Composable
private fun ScoreHelpItem(
    icon: Painter,
    tint: Color,
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.padding_standard)),
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ScoreHelpDialogContentPreview() {
    BggAppTheme {
        Surface {
            ScoreHelpDialogContent(modifier = Modifier.padding(16.dp))
        }
    }
}
