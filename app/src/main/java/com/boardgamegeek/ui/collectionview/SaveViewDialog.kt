package com.boardgamegeek.ui.collectionview

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.provider.BggContract
import com.boardgamegeek.ui.theme.BggAppTheme
import kotlinx.coroutines.android.awaitFrame

@Composable
fun SaveViewDialog(
    initialName: String,
    description: String,
    isDefault: Boolean,
    modifier: Modifier = Modifier,
    findViewId: (String) -> Int = { BggContract.INVALID_ID },
    onSave: (name: String, isDefault: Boolean) -> Unit = { _, _ -> },
    onUpdate: (name: String, isDefault: Boolean) -> Unit = { _, _ -> },
    onDismissRequest: () -> Unit = {},
) {
    var nameValue by remember(initialName) {
        mutableStateOf(
            TextFieldValue(
                text = initialName,
                selection = TextRange(0, initialName.length)
            )
        )
    }
    var isDefaultChecked by remember(isDefault) { mutableStateOf(isDefault) }
    var showNameInUseConfirmation by remember { mutableStateOf(false) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val isInspectionMode = LocalInspectionMode.current

    if (!isInspectionMode) {
        LaunchedEffect(Unit) {
            awaitFrame()
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    FilterDialog(
        title = stringResource(R.string.title_save_view),
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        buttons = {
            TextButton(onClick = onDismissRequest) {
                Text(stringResource(R.string.cancel))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                enabled = nameValue.text.trim().isNotEmpty(),
                onClick = {
                    val trimmedName = nameValue.text.trim()
                    if (findViewId(trimmedName) != BggContract.INVALID_ID) {
                        showNameInUseConfirmation = true
                    } else {
                        onSave(trimmedName, isDefaultChecked)
                        onDismissRequest()
                    }
                }
            ) {
                Text(stringResource(R.string.save))
            }
        }
    ) {
        SaveViewDialogContent(
            nameValue = nameValue,
            onNameValueChange = { nameValue = it },
            isDefaultChecked = isDefaultChecked,
            onDefaultCheckedChange = { isDefaultChecked = it },
            description = description,
            focusRequester = focusRequester,
        )
    }

    if (showNameInUseConfirmation) {
        AlertDialog(
            onDismissRequest = { showNameInUseConfirmation = false },
            title = { Text(stringResource(R.string.title_collection_view_name_in_use)) },
            text = { Text(stringResource(R.string.msg_collection_view_name_in_use)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNameInUseConfirmation = false
                        onUpdate(nameValue.text.trim(), isDefaultChecked)
                        onDismissRequest()
                    }
                ) {
                    Text(stringResource(R.string.update))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNameInUseConfirmation = false
                        onSave(nameValue.text.trim(), isDefaultChecked)
                        onDismissRequest()
                    }
                ) {
                    Text(stringResource(R.string.create))
                }
            }
        )
    }
}

@Composable
private fun SaveViewDialogContent(
    nameValue: TextFieldValue,
    onNameValueChange: (TextFieldValue) -> Unit,
    isDefaultChecked: Boolean,
    onDefaultCheckedChange: (Boolean) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        OutlinedTextField(
            value = nameValue,
            onValueChange = onNameValueChange,
            label = { Text(stringResource(R.string.name)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (focusRequester != null) Modifier.focusRequester(focusRequester)
                    else Modifier
                ),
            trailingIcon = {
                if (nameValue.text.isNotEmpty()) {
                    IconButton(onClick = { onNameValueChange(TextFieldValue("")) }) {
                        Icon(
                            painter = painterResource(R.drawable.clear_24px),
                            contentDescription = stringResource(R.string.clear)
                        )
                    }
                }
            }
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    role = Role.Checkbox,
                    onClick = { onDefaultCheckedChange(!isDefaultChecked) }
                )
                .padding(vertical = 4.dp)
        ) {
            Checkbox(
                checked = isDefaultChecked,
                onCheckedChange = null,
                modifier = Modifier.padding(end = 8.dp)
            )
            Text(text = stringResource(R.string.set_as_default))
        }

        if (description.isNotBlank()) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@PreviewLightDark
@Preview(showBackground = true, name = "Save View Dialog Content Preview")
@Composable
private fun SaveViewDialogContentPreview() {
    BggAppTheme {
        Surface(
            modifier = Modifier.padding(16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = stringResource(R.string.title_save_view),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                SaveViewDialogContent(
                    nameValue = TextFieldValue("2-Player Games"),
                    onNameValueChange = {},
                    isDefaultChecked = false,
                    onDefaultCheckedChange = {},
                    description = "Filtered by:\n• 2 Players\n\nSorted by: Rating"
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Save View Dialog Preview")
@Composable
private fun SaveViewDialogPreview() {
    BggAppTheme {
        SaveViewDialog(
            initialName = "2-Player Games",
            description = "Filtered by:\n• 2 Players\n\nSorted by: Rating",
            isDefault = false,
            findViewId = { BggContract.INVALID_ID }
        )
    }
}
