package com.boardgamegeek.ui.game

import android.view.ViewGroup
import androidx.compose.animation.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.boardgamegeek.R
import com.boardgamegeek.extensions.BggColors
import com.boardgamegeek.model.GameAgePoll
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
fun GameAgePollDialog(
    poll: GameAgePoll,
    onDismissRequest: () -> Unit
) {
    InfoDialog(
        title = stringResource(R.string.suggested_playerage),
        onDismissRequest = onDismissRequest
    ) {
        GameAgePollDialogContent(poll)
    }
}

@Composable
private fun GameAgePollDialogContent(
    poll: GameAgePoll,
    modifier: Modifier = Modifier,
) {
    var detailMessage by remember { mutableStateOf<String?>(null) }
    val format = remember { DecimalFormat("#0") }

    AndroidView(
        factory = { context ->
            PieChart(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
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
                                format.format(pieEntry.y),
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
                val entries = poll.results.map {
                    PieEntry(it.numberOfVotes.toFloat(), it.value)
                }
                val dataSet = PieDataSet(entries, "").apply {
                    valueFormatter = IntegerValueFormatter(true)
                    setColors(*BggColors.twelveStageColors.toIntArray())
                }

                chart.data = PieData(dataSet)
                chart.centerText = chart.resources.getQuantityString(
                    R.plurals.votes_suffix,
                    totalVoteCount,
                    totalVoteCount
                )
                chart.animateY(1000, Easing.EaseOutCubic)
            }
            chart.invalidate()
        },
        modifier = modifier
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

@Preview(showBackground = true)
@Composable
private fun GameAgePollDialogPreview() {
    val mockPoll = GameAgePoll(
        results = listOf(
            GameAgePoll.Result("2+", 10),
            GameAgePoll.Result("4+", 20),
            GameAgePoll.Result("6+", 30),
            GameAgePoll.Result("8+", 40),
            GameAgePoll.Result("10+", 50)
        )
    )
    BggAppTheme {
        GameAgePollDialogContent(
            poll = mockPoll,
        )
    }
}
