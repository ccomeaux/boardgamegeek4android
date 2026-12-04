package com.boardgamegeek.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun NewPlayCommentsScreen(
    initialComments: String,
    onDone: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val commentsState = rememberTextFieldState(initialComments)

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
        ) {
            OutlinedTextField(
                state = commentsState,
                label = { Text(stringResource(R.string.comments)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                onKeyboardAction = {
                    onDone(commentsState.text.toString())
                },
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { onDone(commentsState.text.toString()) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.check_24px),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.done))
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun NewPlayCommentsScreenPreview() {
    BggAppTheme {
        NewPlayCommentsScreen(
            initialComments = "Great game! Came down to the last turn.",
            onDone = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun NewPlayCommentsScreenEmptyPreview() {
    BggAppTheme {
        NewPlayCommentsScreen(
            initialComments = "",
            onDone = {},
        )
    }
}
