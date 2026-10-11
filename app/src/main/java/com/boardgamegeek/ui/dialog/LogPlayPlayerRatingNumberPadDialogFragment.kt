package com.boardgamegeek.ui.dialog

import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.activityViewModels
import com.boardgamegeek.R
import com.boardgamegeek.extensions.KEY_HAPTIC_FEEDBACK
import com.boardgamegeek.extensions.asColorRgb
import com.boardgamegeek.extensions.get
import com.boardgamegeek.extensions.preferences
import com.boardgamegeek.ui.compose.getSurfaceTextColor
import com.boardgamegeek.ui.compose.getSurfaceVariantTextColor
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.theme.extendedColorScheme
import com.boardgamegeek.ui.viewmodel.LogPlayViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import android.graphics.Color as AndroidColor

@AndroidEntryPoint
class LogPlayPlayerRatingNumberPadDialogFragment : DialogFragment() {
    private val viewModel by activityViewModels<LogPlayViewModel>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        dialog?.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val requestCode = arguments?.getInt(KEY_REQUEST_CODE) ?: 0
        val initialValue = arguments?.getString(KEY_INITIAL_VALUE).orEmpty()
        val colorDescription = arguments?.getString(KEY_COLOR_DESCRIPTION)
        val subtitle = arguments?.getString(KEY_SUBTITLE)

        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                BggAppTheme {
                    LogPlayPlayerRatingNumberPadDialog(
                        playerIndex = requestCode,
                        initialValue = initialValue,
                        colorDescription = colorDescription,
                        subtitle = subtitle,
                        onDismissRequest = { dismiss() },
                        onRatingEntered = { playerIndex, rating ->
                            viewModel.addRatingToPlayer(playerIndex, rating)
                        }
                    )
                }
            }
        }
    }

    companion object {
        private const val KEY_REQUEST_CODE = "REQUEST_CODE"
        private const val KEY_INITIAL_VALUE = "INITIAL_VALUE"
        private const val KEY_COLOR_DESCRIPTION = "COLOR_DESCRIPTION"
        private const val KEY_SUBTITLE = "SUBTITLE"

        fun newInstance(
            requestCode: Int,
            initialValue: String,
            colorDescription: String? = null,
            subtitle: String? = null,
        ) = LogPlayPlayerRatingNumberPadDialogFragment().apply {
            arguments = Bundle().apply {
                putInt(KEY_REQUEST_CODE, requestCode)
                putString(KEY_INITIAL_VALUE, initialValue)
                putString(KEY_COLOR_DESCRIPTION, colorDescription)
                putString(KEY_SUBTITLE, subtitle)
            }
        }
    }
}

@Composable
fun LogPlayPlayerRatingNumberPadDialog(
    playerIndex: Int,
    initialValue: String,
    onDismissRequest: () -> Unit,
    onRatingEntered: (playerIndex: Int, rating: Double) -> Unit,
    modifier: Modifier = Modifier,
    colorDescription: String? = null,
    subtitle: String? = null,
) {
    val headerColor = remember(colorDescription) {
        val colorInt = colorDescription.asColorRgb()
        if (colorInt != AndroidColor.TRANSPARENT) Color(colorInt) else null
    }

    NumberPadDialog(
        title = stringResource(R.string.rating),
        subtitle = subtitle,
        headerColor = headerColor,
        initialValue = initialValue,
        minValue = 1.0,
        maxValue = 10.0,
        maxMantissa = 6,
        onDismissRequest = onDismissRequest,
        onDone = { rating ->
            onRatingEntered(playerIndex, rating)
        },
        modifier = modifier,
    )
}

@Composable
fun NumberPadDialog(
    title: String,
    onDismissRequest: () -> Unit,
    onDone: (Double) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    headerColor: Color? = null,
    initialValue: String = "",
    minValue: Double = -Double.MAX_VALUE,
    maxValue: Double = Double.MAX_VALUE,
    maxMantissa: Int = 10,
) {
    Dialog(onDismissRequest = onDismissRequest) {
        NumberPadDialogContent(
            title = title,
            onDismissRequest = onDismissRequest,
            onDone = onDone,
            modifier = modifier,
            subtitle = subtitle,
            headerColor = headerColor,
            initialValue = initialValue,
            minValue = minValue,
            maxValue = maxValue,
            maxMantissa = maxMantissa,
        )
    }
}

@Composable
fun NumberPadDialogContent(
    title: String,
    onDismissRequest: () -> Unit,
    onDone: (Double) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    headerColor: Color? = null,
    initialValue: String = "",
    minValue: Double = -Double.MAX_VALUE,
    maxValue: Double = Double.MAX_VALUE,
    maxMantissa: Int = 10,
) {
    var outputText by remember(initialValue) { mutableStateOf(initialValue) }
    val decimalSeparator = remember { DecimalFormatSymbols.getInstance().decimalSeparator.toString() }
    val context = LocalContext.current
    val view = LocalView.current
    val useHapticFeedback = remember(context) {
        context.preferences().get<Boolean>(KEY_HAPTIC_FEEDBACK, defaultValue = true) ?: true
    }

    fun updateOutput(newOutput: String) {
        if (isWithinLength(newOutput, maxMantissa, decimalSeparator) &&
            isWithinRange(newOutput, minValue, maxValue, decimalSeparator)
        ) {
            if (useHapticFeedback) {
                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            }
            outputText = newOutput
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 360.dp),
        shape = MaterialTheme.shapes.extraLarge,
        tonalElevation = 6.dp,
        color = MaterialTheme.colorScheme.surface
    ) {
        val extendedColorScheme = MaterialTheme.extendedColorScheme.current
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            val headerBgColor = headerColor ?: MaterialTheme.colorScheme.surface
            val titleColor = headerColor.getSurfaceTextColor(extendedColorScheme)
            val subtitleColor = headerColor.getSurfaceVariantTextColor(extendedColorScheme)

            Surface(
                color = headerBgColor,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Output / Readout Bar
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (minValue < 0.0) {
                        TextButton(
                            onClick = {
                                val signedOutput = if (outputText.startsWith("-")) {
                                    outputText.substring(1)
                                } else {
                                    "-$outputText"
                                }
                                updateOutput(signedOutput)
                            },
                            modifier = Modifier.width(48.dp)
                        ) {
                            Text(
                                text = "±",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.width(48.dp))
                    }

                    Text(
                        text = outputText,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )

                    val isDeleteEnabled = outputText.isNotEmpty()
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .combinedClickable(
                                enabled = isDeleteEnabled,
                                onClick = {
                                    if (outputText.isNotEmpty()) {
                                        updateOutput(outputText.dropLast(1))
                                    }
                                },
                                onLongClick = {
                                    updateOutput("")
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_baseline_backspace_18),
                            contentDescription = stringResource(R.string.delete),
                            tint = if (isDeleteEnabled) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                            }
                        )
                    }
                }
            }

            // Number Pad Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("0", decimalSeparator, "done")
                )
                for (row in rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (key in row) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(52.dp),
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surface,
                                onClick = {
                                    when (key) {
                                        "done" -> {
                                            val doubleVal = parseDouble(outputText, decimalSeparator)
                                            onDone(doubleVal)
                                            onDismissRequest()
                                        }
                                        else -> {
                                            updateOutput(outputText + key)
                                        }
                                    }
                                }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    if (key == "done") {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_baseline_check_24),
                                            contentDescription = stringResource(R.string.done),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    } else {
                                        Text(
                                            text = key,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun getMantissaLength(text: String, decimalSeparator: String): Int {
    if (!text.contains(decimalSeparator)) return 0
    val parts = text.trim().split(decimalSeparator).toTypedArray()
    return if (parts.size > 1) parts[1].length else 0
}

private fun isWithinLength(text: String, maxMantissa: Int, decimalSeparator: String): Boolean {
    return text.isEmpty() || ((text.length <= NumberPadDialogFragment.DEFAULT_MAX_MANTISSA) &&
            (getMantissaLength(text, decimalSeparator) <= maxMantissa))
}

private fun hasTwoDecimalPoints(text: String, decimalSeparator: String): Boolean {
    val firstIndex = text.indexOf(decimalSeparator)
    return (firstIndex >= 0) && (text.indexOf(decimalSeparator, firstIndex + 1) >= 0)
}

private fun parseDouble(text: String, decimalSeparator: String): Double {
    val parsableText = when {
        text.isEmpty() || decimalSeparator == text || "-" == text || "-$decimalSeparator" == text -> ""
        text.endsWith(decimalSeparator) -> "${text}0"
        text.startsWith(decimalSeparator) -> "0$text"
        text.startsWith("-$decimalSeparator") -> "-0${text.substring(1)}"
        else -> text
    }
    return try {
        NumberFormat.getNumberInstance().parse(parsableText)?.toDouble() ?: 0.0
    } catch (_: Exception) {
        0.0
    }
}

private fun isWithinRange(text: String, minValue: Double, maxValue: Double, decimalSeparator: String): Boolean {
    if (text.isEmpty() || decimalSeparator == text || "-$decimalSeparator" == text) {
        return true
    }
    if (hasTwoDecimalPoints(text, decimalSeparator)) {
        return false
    }
    val value = parseDouble(text, decimalSeparator)
    return value in minValue..maxValue
}

@PreviewLightDark
@Composable
private fun LogPlayPlayerRatingNumberPadDialogPreview() {
    BggAppTheme {
        NumberPadDialogContent(
            title = stringResource(R.string.rating),
            subtitle = "Chris (ccomeaux)",
            initialValue = "8.5",
            headerColor = Color(0xFFE59400),
            minValue = 1.0,
            maxValue = 10.0,
            maxMantissa = 6,
            onDismissRequest = {},
            onDone = {}
        )
    }
}

@PreviewLightDark
@Composable
private fun NumberPadDialogContentDefaultPreview() {
    BggAppTheme {
        NumberPadDialogContent(
            title = stringResource(R.string.score),
            subtitle = "Player 1",
            initialValue = "124",
            onDismissRequest = {},
            onDone = {}
        )
    }
}

