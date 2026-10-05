@file:OptIn(ExperimentalMaterial3Api::class)

package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.filterer.TextOperator
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun TextFilterDialog(
    title: String,
    modifier: Modifier = Modifier,
    textOperator: TextOperator = TextOperator.default,
    filterText: String = "",
    ignoreCase: Boolean = true,
    suggestions: List<String> = emptyList(),
    onSetFilter: (textOperator: TextOperator, filterText: String, ignoreCase: Boolean) -> Unit = { _, _, _ -> },
    onClearFilter: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    var currentOperator by remember(textOperator) { mutableStateOf(textOperator) }
    var currentFilterText by remember(filterText) { mutableStateOf(filterText) }
    var currentIgnoreCase by remember(ignoreCase) { mutableStateOf(ignoreCase) }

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
                    onSetFilter(currentOperator, currentFilterText, currentIgnoreCase)
                    onDismissRequest()
                }
            ) {
                Text(stringResource(R.string.menu_filter))
            }
        }
    ) {
        TextFilterDialogContent(
            title = title,
            textOperator = currentOperator,
            filterText = currentFilterText,
            ignoreCase = currentIgnoreCase,
            suggestions = suggestions,
            onOperatorChange = { currentOperator = it },
            onFilterTextChange = { currentFilterText = it },
            onIgnoreCaseChange = { currentIgnoreCase = it }
        )
    }
}

@Composable
private fun TextFilterDialogContent(
    title: String,
    textOperator: TextOperator,
    filterText: String,
    ignoreCase: Boolean,
    suggestions: List<String>,
    onOperatorChange: (TextOperator) -> Unit,
    onFilterTextChange: (String) -> Unit,
    onIgnoreCaseChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val operatorLabels = stringArrayResource(R.array.text_operator)
    var isOperatorExpanded by remember { mutableStateOf(false) }
    var isTextExpanded by remember { mutableStateOf(false) }

    val isInputEnabled = !(textOperator == TextOperator.IsEmpty || textOperator == TextOperator.IsNotEmpty)

    val filteredSuggestions = remember(filterText, suggestions) {
        if (filterText.isEmpty()) {
            suggestions
        } else {
            suggestions.filter { it.contains(filterText, ignoreCase = true) }
        }
    }

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ExposedDropdownMenuBox(
            expanded = isOperatorExpanded,
            onExpandedChange = { isOperatorExpanded = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            OutlinedTextField(
                value = operatorLabels.getOrElse(textOperator.key - 1) { textOperator.name },
                onValueChange = {},
                readOnly = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isOperatorExpanded) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
            )
            ExposedDropdownMenu(
                expanded = isOperatorExpanded,
                onDismissRequest = { isOperatorExpanded = false }
            ) {
                TextOperator.entries.forEach { operator ->
                    DropdownMenuItem(
                        text = { Text(operatorLabels.getOrElse(operator.key - 1) { operator.name }) },
                        onClick = {
                            onOperatorChange(operator)
                            isOperatorExpanded = false
                        }
                    )
                }
            }
        }

        if (suggestions.isNotEmpty()) {
            ExposedDropdownMenuBox(
                expanded = isTextExpanded && isInputEnabled && filteredSuggestions.isNotEmpty(),
                onExpandedChange = { isTextExpanded = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                OutlinedTextField(
                    value = filterText,
                    onValueChange = {
                        onFilterTextChange(it)
                        isTextExpanded = true
                    },
                    label = { Text(title) },
                    enabled = isInputEnabled,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
                    trailingIcon = {
                        if (filterText.isNotEmpty() && isInputEnabled) {
                            IconButton(onClick = { onFilterTextChange("") }) {
                                Icon(
                                    painterResource(R.drawable.clear_24px),
                                    contentDescription = stringResource(R.string.clear)
                                )
                            }
                        }
                    },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors()
                )
                if (filteredSuggestions.isNotEmpty()) {
                    ExposedDropdownMenu(
                        expanded = isTextExpanded && isInputEnabled,
                        onDismissRequest = { isTextExpanded = false }
                    ) {
                        filteredSuggestions.forEach { suggestion ->
                            DropdownMenuItem(
                                text = { Text(suggestion) },
                                onClick = {
                                    onFilterTextChange(suggestion)
                                    isTextExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = filterText,
                onValueChange = onFilterTextChange,
                label = { Text(title) },
                enabled = isInputEnabled,
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                trailingIcon = {
                    if (filterText.isNotEmpty() && isInputEnabled) {
                        IconButton(onClick = { onFilterTextChange("") }) {
                            Icon(
                                painterResource(R.drawable.clear_24px),
                                contentDescription = stringResource(R.string.clear)
                            )
                        }
                    }
                }
            )
        }

        FilterCheckboxRow(
            text = stringResource(R.string.match_case),
            checked = !ignoreCase,
            enabled = isInputEnabled,
            onCheckedChange = { matchCase -> onIgnoreCaseChange(!matchCase) }
        )
    }
}

@Preview(showBackground = true, name = "Text Filter Dialog Content")
@Composable
private fun TextFilterDialogContentPreview() {
    BggAppTheme {
        TextFilterDialogContent(
            title = "Comment",
            textOperator = TextOperator.Contains,
            filterText = "awesome",
            ignoreCase = true,
            suggestions = emptyList(),
            onOperatorChange = {},
            onFilterTextChange = {},
            onIgnoreCaseChange = {}
        )
    }
}

@Preview(name = "Text Filter Dialog Preview")
@Composable
private fun TextFilterDialogPreview() {
    BggAppTheme {
        TextFilterDialog(
            title = "Comment",
            filterText = "favorite"
        )
    }
}
