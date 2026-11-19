package com.boardgamegeek.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.extensions.formatDateTime
import com.boardgamegeek.extensions.fromLocalToUtc
import com.boardgamegeek.ui.theme.BggAppTheme
import java.util.Calendar

@Composable
fun NewPlayDateScreen(
    selectedDate: Long?,
    lastPlayDate: Long?,
    onSelectDate: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val earlierDate = remember {
        Calendar.getInstance().apply { add(Calendar.DATE, -2) }.timeInMillis
    }
    val showLastPlayButton = (lastPlayDate != null) && (lastPlayDate < earlierDate)
    val formattedLastPlayDate = remember(lastPlayDate, context) {
        lastPlayDate?.formatDateTime(context)?.toString().orEmpty()
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = {
                    onSelectDate(Calendar.getInstance().timeInMillis)
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.today),
                    contentDescription = null,
                    modifier = Modifier.size(ButtonDefaults.IconSize),
                )
                Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                Text(stringResource(R.string.today))
            }

            OutlinedButton(
                onClick = {
                    onSelectDate(
                        Calendar.getInstance().apply { add(Calendar.DATE, -1) }.timeInMillis,
                    )
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.yesterday))
            }

            if (showLastPlayButton) {
                OutlinedButton(
                    onClick = {
                        onSelectDate(lastPlayDate)
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(formattedLastPlayDate)
                }
            }

            FilledTonalButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.other_date))
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate?.fromLocalToUtc()
                ?: System.currentTimeMillis().fromLocalToUtc(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { timestamp ->
                            onSelectDate(timestamp.fromLocalToUtc())
                        }
                        showDatePicker = false
                    },
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@PreviewLightDark
@Composable
private fun NewPlayDateScreenPreview() {
    BggAppTheme {
        NewPlayDateScreen(
            selectedDate = System.currentTimeMillis(),
            lastPlayDate = null,
            onSelectDate = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun NewPlayDateScreenWithLastPlayDatePreview() {
    val fiveDaysAgo = Calendar.getInstance().apply { add(Calendar.DATE, -5) }.timeInMillis
    BggAppTheme {
        NewPlayDateScreen(
            selectedDate = System.currentTimeMillis(),
            lastPlayDate = fiveDaysAgo,
            onSelectDate = {},
        )
    }
}
