package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun CollectionNameFilterDialog(
    modifier: Modifier = Modifier,
    title: String = stringResource(R.string.menu_collection_name),
    filterText: String = "",
    startsWith: Boolean = false,
    onSetFilter: (filterText: String, startsWith: Boolean) -> Unit = { _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentFilterText by remember(filterText) { mutableStateOf(filterText) }
    var currentStartsWith by remember(startsWith) { mutableStateOf(startsWith) }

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
                    onSetFilter(currentFilterText, currentStartsWith)
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.menu_filter))
            }
        }
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = currentFilterText,
                onValueChange = { currentFilterText = it },
                label = { Text(stringResource(R.string.name)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                trailingIcon = {
                    if (currentFilterText.isNotEmpty()) {
                        IconButton(onClick = { currentFilterText = "" }) {
                            Icon(
                                painterResource(R.drawable.clear_24px),
                                contentDescription = stringResource(R.string.clear)
                            )
                        }
                    }
                }
            )

            FilterCheckboxRow(
                text = stringResource(R.string.starts_with),
                checked = currentStartsWith,
                onCheckedChange = { currentStartsWith = it }
            )
        }
    }
}

@Preview(showBackground = true, name = "Collection Name Filter Dialog Preview")
@Composable
private fun CollectionNameFilterDialogPreview() {
    BggAppTheme {
        CollectionNameFilterDialog(
            filterText = "Catan",
            startsWith = true
        )
    }
}
