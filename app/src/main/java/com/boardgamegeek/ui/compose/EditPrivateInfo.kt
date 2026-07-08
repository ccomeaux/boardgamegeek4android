@file:OptIn(ExperimentalMaterial3Api::class)

package com.boardgamegeek.ui.compose

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import com.boardgamegeek.R
import com.boardgamegeek.extensions.formatDateTime
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.PrivateInfo
import kotlinx.coroutines.android.awaitFrame
import java.text.DecimalFormat
import java.util.TimeZone

@Composable
fun EditPrivateInfo(
    item: CollectionItem,
    modifier: Modifier = Modifier,
    acquiredFromList: List<String> = emptyList(),
    onDismiss: () -> Unit = {},
    onConfirmation: (info: PrivateInfo) -> Unit = {},
) {
    var pricePaidCurrency by remember(item) { mutableStateOf(item.pricePaidCurrency.ifEmpty { "USD" }) }
    var pricePaid by remember(item) { mutableStateOf(item.pricePaid) }
    var currentValueCurrency by remember(item) { mutableStateOf(item.currentValueCurrency.ifEmpty { "USD" }) }
    var currentValue by remember(item) { mutableStateOf(item.currentValue) }
    var quantity by remember(item) { mutableStateOf<Int?>(item.quantity) }
    var acquisitionDate by remember(item) { mutableLongStateOf(item.acquisitionDate) }
    var acquiredFrom by remember(item) { mutableStateOf(item.acquiredFrom) }

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.private_info),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(dimensionResource(R.dimen.material_margin_horizontal))
        )
        Box(modifier = Modifier.weight(1f, fill = false)) {
            EditPrivateInfoForm(
                pricePaidCurrency = pricePaidCurrency,
                onPricePaidCurrencyChange = { pricePaidCurrency = it },
                pricePaid = pricePaid,
                onPricePaidChange = { pricePaid = it },
                currentValueCurrency = currentValueCurrency,
                onCurrentValueCurrencyChange = { currentValueCurrency = it },
                currentValue = currentValue,
                onCurrentValueChange = { currentValue = it },
                quantity = quantity,
                onQuantityChange = { quantity = it },
                acquisitionDate = acquisitionDate,
                onAcquisitionDateChange = { acquisitionDate = it },
                acquiredFrom = acquiredFrom,
                onAcquiredFromChange = { acquiredFrom = it },
                acquiredFromList = acquiredFromList,
                focusRequester = focusRequester
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp, end = 16.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Button(onClick = {
                onConfirmation(
                    PrivateInfo(
                        priceCurrency = pricePaidCurrency,
                        pricePaid = pricePaid,
                        currentValueCurrency = currentValueCurrency,
                        currentValue = currentValue,
                        quantity = quantity,
                        acquisitionDate = acquisitionDate,
                        acquiredFrom = acquiredFrom,
                        inventoryLocation = item.inventoryLocation
                    )
                )
            }) {
                Text(stringResource(R.string.ok))
            }
        }
    }
    LaunchedEffect(Unit) {
        awaitFrame()
        focusRequester.requestFocus()
        keyboardController?.show()
    }
}

@Composable
private fun EditPrivateInfoForm(
    pricePaidCurrency: String,
    onPricePaidCurrencyChange: (String) -> Unit,
    pricePaid: Double?,
    onPricePaidChange: (Double?) -> Unit,
    currentValueCurrency: String,
    onCurrentValueCurrencyChange: (String) -> Unit,
    currentValue: Double?,
    onCurrentValueChange: (Double?) -> Unit,
    quantity: Int?,
    onQuantityChange: (Int?) -> Unit,
    acquisitionDate: Long,
    onAcquisitionDateChange: (Long) -> Unit,
    acquiredFrom: String,
    onAcquiredFromChange: (String) -> Unit,
    acquiredFromList: List<String> = emptyList(),
    focusRequester: FocusRequester = remember { FocusRequester() },
) {
    var quantityText by remember { mutableStateOf(quantity?.toString() ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = dimensionResource(R.dimen.material_margin_horizontal),
                vertical = dimensionResource(R.dimen.material_margin_vertical)
            ),
        verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.material_margin_vertical))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.material_margin_vertical))
        ) {
            CurrencyDropDown(
                currency = pricePaidCurrency,
                onCurrencyChange = onPricePaidCurrencyChange
            )
            CurrencyTextField(
                label = stringResource(R.string.price),
                value = pricePaid,
                onValueChange = onPricePaidChange,
                modifier = Modifier.focusRequester(focusRequester)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.material_margin_vertical))
        ) {
            CurrencyDropDown(
                currency = currentValueCurrency,
                onCurrencyChange = onCurrentValueCurrencyChange
            )
            CurrencyTextField(
                label = stringResource(R.string.current_value),
                value = currentValue,
                onValueChange = onCurrentValueChange,
            )
        }

        OutlinedTextField(
            value = quantityText,
            onValueChange = { input ->
                quantityText = input.filter { it.isDigit() }
                onQuantityChange(quantityText.toIntOrNull())
            },
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = MaterialTheme.shapes.small,
            label = { Text(stringResource(R.string.quantity)) },
            trailingIcon = {
                if (quantityText.isNotEmpty()) {
                    IconButton(onClick = {
                        quantityText = ""
                        onQuantityChange(null)
                    }) {
                        Icon(painterResource(R.drawable.clear_24px), contentDescription = null)
                    }
                }
            }
        )
        OutlinedButton(
            onClick = {
                showDatePicker = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
            shape = MaterialTheme.shapes.small,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline
            ),
            contentPadding = PaddingValues(horizontal = 16.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (acquisitionDate == 0L)
                        stringResource(R.string.acquisition_date)
                    else
                        acquisitionDate.formatDateTime(
                            LocalContext.current,
                            ResourcesCompat.ID_NULL,
                            DateUtils.FORMAT_SHOW_DATE
                        ).toString(),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (acquisitionDate == 0L) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    painter = painterResource(R.drawable.ic_baseline_calendar_today_24),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        var isAcquiredFromExpanded by remember { mutableStateOf(false) }
        val acquiredFromFilteredList = remember(acquiredFrom, acquiredFromList) {
            acquiredFromList.filter { it.contains(acquiredFrom, true) }
        }
        ExposedDropdownMenuBox(
            expanded = isAcquiredFromExpanded,
            onExpandedChange = { isAcquiredFromExpanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = acquiredFrom,
                onValueChange = onAcquiredFromChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryEditable),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = MaterialTheme.shapes.small,
                label = { Text(stringResource(R.string.acquired_from)) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                trailingIcon = {
                    if (acquiredFrom.isNotEmpty()) {
                        IconButton(onClick = { onAcquiredFromChange("") }) {
                            Icon(painterResource(R.drawable.clear_24px), contentDescription = null)
                        }
                    }
                }
            )
            ExposedDropdownMenu(
                expanded = isAcquiredFromExpanded,
                onDismissRequest = { isAcquiredFromExpanded = false },
                modifier = Modifier
                    .exposedDropdownSize()
                    .requiredSizeIn(maxHeight = 200.dp)
            ) {
                acquiredFromFilteredList.forEach { label ->
                    DropdownMenuItem(
                        text = { Text(text = label) },
                        onClick = {
                            onAcquiredFromChange(label)
                            isAcquiredFromExpanded = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = if (acquisitionDate == 0L) {
                null
            } else {
                acquisitionDate + TimeZone.getDefault().getOffset(acquisitionDate)
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { timestamp ->
                        val timeZone = TimeZone.getDefault()
                        onAcquisitionDateChange(timestamp - timeZone.getOffset(timestamp))
                    }
                    showDatePicker = false
                }) {
                    Text(stringResource(R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showDatePicker = false
                }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun CurrencyTextField(
    label: String,
    value: Double?,
    onValueChange: (Double?) -> Unit,
    modifier: Modifier = Modifier
) {
    val currencyFormat = remember { DecimalFormat("0.00") }
    var text by remember { mutableStateOf(value?.let { currencyFormat.format(it) } ?: "") }
    OutlinedTextField(
        value = text,
        onValueChange = { input ->
            if (input.isEmpty() || input == "." || input == "," || input.toDoubleOrNull() != null) {
                text = input
                onValueChange(input.toDoubleOrNull())
            }
        },
        modifier = modifier,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = MaterialTheme.shapes.small,
        label = { Text(label) },
        trailingIcon = {
            if (text.isNotEmpty()) {
                IconButton(onClick = {
                    text = ""
                    onValueChange(null)
                }) {
                    Icon(painterResource(R.drawable.clear_24px), contentDescription = null)
                }
            }
        }
    )
}

@Composable
private fun CurrencyDropDown(
    currency: String,
    onCurrencyChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = stringArrayResource(R.array.currency)
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
            .widthIn(100.dp)
            .fillMaxWidth(0.25f)
    ) {
        OutlinedTextField(
            value = currency,
            onValueChange = onCurrencyChange,
            readOnly = true,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .wrapContentSize(),
            label = { Text(stringResource(R.string.currency)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
            shape = MaterialTheme.shapes.small
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { label ->
                DropdownMenuItem(
                    text = { Text(text = label) },
                    onClick = {
                        onCurrencyChange(label)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditPrivateInfoFormPreview() {
    EditPrivateInfoForm(
        pricePaidCurrency = "USD",
        onPricePaidCurrencyChange = {},
        pricePaid = 24.99,
        onPricePaidChange = {},
        currentValueCurrency = "CAD",
        onCurrentValueCurrencyChange = {},
        currentValue = 28.00,
        onCurrentValueChange = {},
        quantity = 1,
        onQuantityChange = {},
        acquisitionDate = 0L,
        onAcquisitionDateChange = {},
        acquiredFrom = "Store",
        onAcquiredFromChange = {},
    )
}
