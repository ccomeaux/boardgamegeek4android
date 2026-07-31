package com.boardgamegeek.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.extensions.toggle
import com.boardgamegeek.model.CollectionStatus
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun AddCollectionItemDialog(
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit = {},
    onConfirmation: (selectedStatuses: Set<CollectionStatus>, wishlistPriority: Int) -> Unit = { _, _ -> },
) {
    val statuses = remember { mutableStateSetOf<CollectionStatus>() }
    var wishlistPriority by remember { mutableIntStateOf(0) }

    AlertDialog(
        modifier = modifier,
        onDismissRequest = { onDismissRequest() },
        confirmButton = {
            TextButton(onClick = {
                onConfirmation(statuses, wishlistPriority)
                onDismissRequest()
            }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = { onDismissRequest() }) { Text(stringResource(R.string.cancel)) }
        },
        title = { Text(text = stringResource(R.string.title_add_a_copy)) },
        text = {
            AddCollectionItemDialogContent(
                statuses = statuses,
                onStatusToggle = { status, checked ->
                    statuses.toggle(status, checked)
                },
                wishlistPriority = wishlistPriority,
                onWishlistPriorityChange = { wishlistPriority = it }
            )
        }
    )
}

@Composable
private fun AddCollectionItemDialogContent(
    statuses: Set<CollectionStatus>,
    onStatusToggle: (CollectionStatus, Boolean) -> Unit,
    wishlistPriority: Int,
    onWishlistPriorityChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        CheckboxRow(
            text = stringResource(R.string.collection_status_own),
            checked = statuses.contains(CollectionStatus.Own),
            onCheckedChange = { onStatusToggle(CollectionStatus.Own, it) }
        )
        CheckboxRow(
            text = stringResource(R.string.collection_status_prev_owned),
            checked = statuses.contains(CollectionStatus.PreviouslyOwned),
            onCheckedChange = { onStatusToggle(CollectionStatus.PreviouslyOwned, it) }
        )
        CheckboxRow(
            text = stringResource(R.string.collection_status_for_trade),
            checked = statuses.contains(CollectionStatus.ForTrade),
            onCheckedChange = { onStatusToggle(CollectionStatus.ForTrade, it) }
        )
        CheckboxRow(
            text = stringResource(R.string.collection_status_want_to_play),
            checked = statuses.contains(CollectionStatus.WantToPlay),
            onCheckedChange = { onStatusToggle(CollectionStatus.WantToPlay, it) }
        )
        CheckboxRow(
            text = stringResource(R.string.collection_status_want_in_trade),
            checked = statuses.contains(CollectionStatus.WantInTrade),
            onCheckedChange = { onStatusToggle(CollectionStatus.WantInTrade, it) }
        )
        CheckboxRow(
            text = stringResource(R.string.collection_status_want_to_buy),
            checked = statuses.contains(CollectionStatus.WantToBuy),
            onCheckedChange = { onStatusToggle(CollectionStatus.WantToBuy, it) }
        )
        CheckboxRow(
            text = stringResource(R.string.collection_status_preordered),
            checked = statuses.contains(CollectionStatus.Preordered),
            onCheckedChange = { onStatusToggle(CollectionStatus.Preordered, it) }
        )
        CheckboxRow(
            text = stringResource(R.string.collection_status_wishlist),
            checked = statuses.contains(CollectionStatus.Wishlist),
            onCheckedChange = { onStatusToggle(CollectionStatus.Wishlist, it) }
        )
        AnimatedVisibility(statuses.contains(CollectionStatus.Wishlist)) {
            Column(modifier = Modifier.selectableGroup()) {
                val wishlistPriorities = stringArrayResource(R.array.wishlist_priority_finite)
                wishlistPriorities.forEachIndexed { index, description ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.heightIn(40.dp)
                    ) {
                        RadioButton(
                            selected = ((index + 1) == wishlistPriority),
                            onClick = { onWishlistPriorityChange(index + 1) },
                            modifier = Modifier.padding(start = 40.dp, end = 8.dp),
                        )
                        Text(description)
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckboxRow(
    text: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.heightIn(40.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.padding(end = 8.dp),
        )
        Text(text)
    }
}

@Preview(showBackground = true)
@Composable
private fun AddCollectionItemDialogContentPreview() {
    BggAppTheme {
        AddCollectionItemDialogContent(
            statuses = setOf(CollectionStatus.Own, CollectionStatus.Wishlist),
            onStatusToggle = { _, _ -> },
            wishlistPriority = 2,
            onWishlistPriorityChange = {}
        )
    }
}
