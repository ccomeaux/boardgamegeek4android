package com.boardgamegeek.ui.game

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.boardgamegeek.R
import com.boardgamegeek.extensions.BggColors
import com.boardgamegeek.model.GameLanguagePoll
import com.boardgamegeek.ui.compose.InfoDialog
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.widget.IntegerValueFormatter
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.charts.PieChart
import com.github.mikephil.charting.components.Legend
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.highlight.Highlight
import com.github.mikephil.charting.listener.OnChartValueSelectedListener
import java.text.DecimalFormat

@Composable
fun GameLanguagePollDialog(
    poll: GameLanguagePoll,
    onDismissRequest: () -> Unit
) {
    InfoDialog(
        title = stringResource(R.string.language_dependence),
        onDismissRequest = onDismissRequest
    ) {
        GameLanguagePollDialogContent(poll)
    }
}

@Composable
private fun GameLanguagePollDialogContent(poll: GameLanguagePoll) {
    var detailMessage by remember { mutableStateOf<String?>(null) }

    AndroidView(
        factory = { context ->
            PieChart(context).apply {
                setDrawEntryLabels(false)
                isRotationEnabled = false
                legend.horizontalAlignment = Legend.LegendHorizontalAlignment.LEFT
                legend.verticalAlignment = Legend.LegendVerticalAlignment.BOTTOM
                legend.isWordWrapEnabled = true
                description = null

                setOnChartValueSelectedListener(object : OnChartValueSelectedListener {
                    override fun onValueSelected(e: Entry, h: Highlight) {
                        detailMessage = (e as? PieEntry)?.let { pieEntry ->
                            context.resources.getQuantityString(
                                R.plurals.pie_chart_click_description,
                                pieEntry.y.toInt(),
                                FORMAT.format(pieEntry.y),
                                pieEntry.label
                            )
                        }
                    }

                    override fun onNothingSelected() {
                        detailMessage = null
                    }
                })
            }
        },
        update = { chart ->
            val totalVoteCount = poll.totalVotes
            if (totalVoteCount > 0) {
                val entries = poll.results.sortedBy { it.level }.mapNotNull {
                    it.level?.let { level ->
                        val resId = when (level) {
                            GameLanguagePoll.Level.NONE -> R.string.language_dependence_level_1
                            GameLanguagePoll.Level.SOME -> R.string.language_dependence_level_2
                            GameLanguagePoll.Level.MODERATE -> R.string.language_dependence_level_3
                            GameLanguagePoll.Level.EXTENSIVE -> R.string.language_dependence_level_4
                            GameLanguagePoll.Level.UNPLAYABLE -> R.string.language_dependence_level_5
                        }
                        PieEntry(it.numberOfVotes.toFloat(), chart.resources.getString(resId))
                    }
                }
                val dataSet = PieDataSet(entries, "").apply {
                    valueFormatter = IntegerValueFormatter(true)
                    setColors(*BggColors.fiveStageColors.toIntArray())
                }

                chart.data = PieData(dataSet)
                chart.centerText = chart.resources.getQuantityString(
                    R.plurals.votes_suffix,
                    totalVoteCount,
                    totalVoteCount
                )
                chart.animateY(1000, Easing.EaseOutCubic)
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(300.dp)
    )

    AnimatedVisibility(
        visible = detailMessage != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        detailMessage?.let { message ->
            Column {
                HorizontalDivider(Modifier.fillMaxWidth())
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}

private val FORMAT = DecimalFormat("#0")

@Preview(showBackground = true)
@Composable
private fun GameLanguagePollDialogPreview() {
    val languagePoll = GameLanguagePoll(
        listOf(
            GameLanguagePoll.Result(GameLanguagePoll.Level.NONE, 5),
            GameLanguagePoll.Result(GameLanguagePoll.Level.SOME, 15),
            GameLanguagePoll.Result(GameLanguagePoll.Level.MODERATE, 30),
            GameLanguagePoll.Result(GameLanguagePoll.Level.EXTENSIVE, 10),
            GameLanguagePoll.Result(GameLanguagePoll.Level.UNPLAYABLE, 2),
        )
    )
    BggAppTheme {
        GameLanguagePollDialogContent(
            poll = languagePoll,
        )
    }
}