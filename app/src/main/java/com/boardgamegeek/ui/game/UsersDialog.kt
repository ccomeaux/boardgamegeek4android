package com.boardgamegeek.ui.game

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.boardgamegeek.R
import com.boardgamegeek.model.Game
import com.boardgamegeek.ui.compose.StatsBar
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun UsersDialog(
    game: Game,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit = {},
) {
    val numberOfUsersOwned by remember { derivedStateOf { game.numberOfUsersOwned } }
    val numberOfUsersTrading by remember { derivedStateOf { game.numberOfUsersTrading } }
    val numberOfUsersWanting by remember { derivedStateOf { game.numberOfUsersWanting } }
    val numberOfUsersWishListing by remember { derivedStateOf { game.numberOfUsersWishListing } }
    val totalUsers by remember { derivedStateOf { game.maxUsers } }
    val barColor by remember { derivedStateOf { game.darkColor } }

    Dialog(onDismissRequest = onDismissRequest) {
        Surface(
            modifier = modifier,
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.title_users),
                    style = MaterialTheme.typography.headlineSmall
                )

                UsersDialogContent(
                    numberOfUsersOwned,
                    numberOfUsersTrading,
                    numberOfUsersWanting,
                    numberOfUsersWishListing,
                    totalUsers,
                    barColor = Color(barColor),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismissRequest) {
                        Text(stringResource(R.string.close))
                    }
                }
            }
        }
    }
}

@Composable
private fun UsersDialogContent(
    numberOfUsersOwned: Int,
    numberOfUsersTrading: Int,
    numberOfUsersWanting: Int,
    numberOfUsersWishListing: Int,
    totalUsers: Int,
    modifier: Modifier = Modifier,
    barColor: Color = MaterialTheme.colorScheme.primary,
) {
    Column(
        modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        StatsBar(
            R.string.owning_meter_text,
            numberOfUsersOwned,
            totalUsers,
            barColor = barColor,
        )
        StatsBar(
            R.string.trading_meter_text,
            numberOfUsersTrading,
            totalUsers,
            barColor = barColor,
        )
        StatsBar(
            R.string.wanting_meter_text,
            numberOfUsersWanting,
            totalUsers,
            barColor = barColor,
        )
        StatsBar(
            R.string.wishing_meter_text,
            numberOfUsersWishListing,
            totalUsers,
            barColor = barColor,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun UsersDialogPreview() {
    BggAppTheme {
        // We use a Box to simulate the dialog's background if needed, 
        // but for previewing the custom layout, we just show the Surface.
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = stringResource(R.string.title_users),
                    style = MaterialTheme.typography.headlineSmall
                )

                UsersDialogContent(
                    numberOfUsersOwned = 97,
                    numberOfUsersTrading = 7,
                    numberOfUsersWanting = 10,
                    numberOfUsersWishListing = 13,
                    totalUsers = 110,
                    barColor = Color(0xFFD32F2F.toInt()),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = {}) {
                        Text(stringResource(R.string.close))
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun UsersDialogContentPreview() {
    BggAppTheme {
        UsersDialogContent(
            97,
            7,
            10,
            13,
            110,
            barColor = Color.Red,
        )
    }
}
