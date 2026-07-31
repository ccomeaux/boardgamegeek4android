package com.boardgamegeek.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = {
                onConfirmation(statuses, wishlistPriority)
                onDismissRequest()
            }) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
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

private val StatusResourceMap = mapOf(
    CollectionStatus.Own to R.string.collection_status_own,
    CollectionStatus.PreviouslyOwned to R.string.collection_status_prev_owned,
    CollectionStatus.ForTrade to R.string.collection_status_for_trade,
    CollectionStatus.WantToPlay to R.string.collection_status_want_to_play,
    CollectionStatus.WantInTrade to R.string.collection_status_want_in_trade,
    CollectionStatus.WantToBuy to R.string.collection_status_want_to_buy,
    CollectionStatus.Preordered to R.string.collection_status_preordered,
    CollectionStatus.Wishlist to R.string.collection_status_wishlist
)

@Composable
private fun AddCollectionItemDialogContent(
    statuses: Set<CollectionStatus>,
    onStatusToggle: (CollectionStatus, Boolean) -> Unit,
    wishlistPriority: Int,
    onWishlistPriorityChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.verticalScroll(rememberScrollState())) {
        StatusResourceMap.forEach { (status, stringRes) ->
            CheckboxRow(
                text = stringResource(stringRes),
                checked = statuses.contains(status),
                onCheckedChange = { onStatusToggle(status, it) }
            )
        }

        AnimatedVisibility(statuses.contains(CollectionStatus.Wishlist)) {
            Column(modifier = Modifier.selectableGroup()) {
                val wishlistPriorities = stringArrayResource(R.array.wishlist_priority_finite)
                wishlistPriorities.forEachIndexed { index, description ->
                    val priority = index + 1
                    WishlistPriorityRow(
                        text = description,
                        selected = priority == wishlistPriority,
                        onClick = { onWishlistPriorityChange(priority) }
                    )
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
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                onValueChange = onCheckedChange,
                role = Role.Checkbox
            )
            .padding(horizontal = 8.dp)
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null, // Handled by Row toggleable
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(text = text)
    }
}

@Composable
private fun WishlistPriorityRow(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton
            )
            .padding(start = 48.dp, end = 8.dp)
    ) {
        RadioButton(
            selected = selected,
            onClick = null, // Handled by Row selectable
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(text = text)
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
