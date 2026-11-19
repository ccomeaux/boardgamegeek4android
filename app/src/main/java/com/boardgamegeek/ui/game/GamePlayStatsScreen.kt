package com.boardgamegeek.ui.game

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.window.core.layout.WindowSizeClass.Companion.WIDTH_DP_MEDIUM_LOWER_BOUND
import com.boardgamegeek.R
import com.boardgamegeek.extensions.*
import com.boardgamegeek.model.Game
import com.boardgamegeek.model.Play
import com.boardgamegeek.model.PlayPlayer
import com.boardgamegeek.ui.compose.BggLoadingIndicatorBox
import com.boardgamegeek.ui.compose.EmptyContent
import com.boardgamegeek.ui.compose.ScoreHelpDialog
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.GamePlayStats
import com.boardgamegeek.ui.viewmodel.GamePlayStatsUiState
import com.boardgamegeek.ui.viewmodel.GamePlayerStats
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.charts.HorizontalBarChart
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import java.text.DecimalFormat
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.ceil

private val SCORE_FORMAT = DecimalFormat("0.##")
private val DOUBLE_FORMAT = DecimalFormat("0.00")
private val TICK_FORMAT = DecimalFormat("0")

@Composable
fun GamePlayStatsScreen(
    uiState: GamePlayStatsUiState,
    headerColor: Color,
    playCountColors: List<Color>,
    username: String,
    modifier: Modifier = Modifier
) {
    if (uiState.isLoading) {
        BggLoadingIndicatorBox(modifier = modifier.fillMaxSize())
        return
    }

    val stats = uiState.stats
    if (stats == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyContent(text = stringResource(R.string.empty_play_stats), iconPainter = painterResource(R.drawable.play_stats_24px))
        }
        return
    }

    val windowSizeClass = currentWindowAdaptiveInfo(supportLargeAndXLargeWidth = true).windowSizeClass
    if (windowSizeClass.isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)) {
        Row(modifier = modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { PlayCountSection(stats, headerColor, playCountColors, username) }
                item { ScoresSection(stats, headerColor) }
                item { DatesSection(stats, headerColor) }
                item { PlayTimeSection(stats, headerColor) }
                item { LocationsSection(stats, headerColor) }
                item { AdvancedSection(stats, headerColor, uiState.isGameOwned) }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item { PlayersSection(stats, headerColor) }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { PlayCountSection(stats, headerColor, playCountColors, username) }
            item { ScoresSection(stats, headerColor) }
            item { PlayersSection(stats, headerColor) }
            item { DatesSection(stats, headerColor) }
            item { PlayTimeSection(stats, headerColor) }
            item { LocationsSection(stats, headerColor) }
            item { AdvancedSection(stats, headerColor, uiState.isGameOwned) }
        }
    }
}

@Composable
private fun PlayCountSection(
    stats: GamePlayStats,
    headerColor: Color,
    playCountColors: List<Color>,
    username: String
) {
    StatsCard(title = stringResource(R.string.title_play_count), titleColor = headerColor) {
        Column {
            val playCount = stats.playCountSince()
            val playCountIncomplete = stats.playCountSince(includeIncomplete = true) - playCount

            val dollarLabelRes = remember(stats) {
                when {
                    stats.getDateForPlayNumber(100).isNotEmpty() -> R.string.play_stat_dollar
                    stats.getDateForPlayNumber(50).isNotEmpty() -> R.string.play_stat_half_dollar
                    stats.getDateForPlayNumber(25).isNotEmpty() -> R.string.play_stat_quarter
                    stats.getDateForPlayNumber(10).isNotEmpty() -> R.string.play_stat_dime
                    stats.getDateForPlayNumber(5).isNotEmpty() -> R.string.play_stat_nickel
                    else -> null
                }
            }

            dollarLabelRes?.let {
                StatRow(value = stringResource(it), label = "")
            }
            val numberFormat = NumberFormat.getInstance()
            StatRow(value = numberFormat.format(playCount), label = stringResource(R.string.play_stat_play_count))
            if (playCountIncomplete > 0) {
                StatRow(value = playCountIncomplete.toString(), label = stringResource(R.string.play_stat_play_count_incomplete))
            }
            StatRow(value = numberFormat.format(stats.getMonthsPlayed()), label = stringResource(R.string.play_stat_months_played))
            val playsPerMonth = stats.playsPerMonth()
            if (playsPerMonth > 0.0) {
                StatRow(value = DOUBLE_FORMAT.format(playsPerMonth), label = stringResource(R.string.play_stat_play_rate))
            }

            if (username.isNotBlank()) {
                PlayCountChart(stats, playCountColors, username)
            }
        }
    }
}

@Composable
private fun PlayCountChart(stats: GamePlayStats, playCountColors: List<Color>, username: String) {
    val barEntries = remember(stats, username) {
        val entries = mutableListOf<BarEntry>()
        for (i in stats.minPlayerCount..stats.maxPlayerCount) {
            val playerStat = stats.getPlayerStats(username)
            val winnablePlayCount = playerStat?.getWinnablePlayCountByPlayerCount(i) ?: 0
            val wins = playerStat?.getWinCountByPlayerCount(i) ?: 0
            val playCountPerPlayer = stats.getPlayCountByPlayerCount(i)
            entries.add(
                BarEntry(
                    i.toFloat(),
                    floatArrayOf(
                        wins.toFloat(),
                        winnablePlayCount - wins.toFloat(),
                        playCountPerPlayer - winnablePlayCount.toFloat(),
                    )
                )
            )
        }
        entries
    }

    if (barEntries.isNotEmpty()) {
        val titlePlays = stringResource(R.string.title_plays)
        val titleWins = stringResource(R.string.title_wins)
        val titleWinnable = stringResource(R.string.winnable)
        val titleAll = stringResource(R.string.all)

        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .padding(8.dp),
            factory = { context ->
                HorizontalBarChart(context).apply {
                    description = null
                    setDrawGridBackground(false)
                    axisLeft.isEnabled = false
                    axisRight.granularity = 1.0f
                    xAxis.granularity = 1.0f
                    xAxis.setDrawGridLines(false)
                }
            },
            update = { chart ->
                val playCountDataSet = BarDataSet(barEntries, titlePlays).apply {
                    setDrawValues(false)
                    isHighlightEnabled = false
                    colors = playCountColors.map { it.toArgb() }
                    stackLabels = arrayOf(titleWins, titleWinnable, titleAll)
                }
                chart.data = BarData(listOf(playCountDataSet))
                chart.animateY(1000, Easing.EaseInOutBack)
                chart.invalidate()
            }
        )
    }
}

@Composable
private fun ScoresSection(stats: GamePlayStats, headerColor: Color) {
    if (!stats.hasScores()) return

    var showHelpDialog by remember { mutableStateOf(false) }

    StatsCard(
        title = stringResource(R.string.title_scores),
        titleColor = headerColor,
        onInfoClick = { showHelpDialog = true },
    ) {
        ScoreRow(stats.lowScore, stats.averageScore, stats.averageWinningScore, stats.highScore, stats.lowScorers, stats.highScorers)
        if ((stats.highScore != GamePlayStats.INVALID_SCORE) &&
            (stats.lowScore != GamePlayStats.INVALID_SCORE) && (stats.highScore > stats.lowScore)
        ) {
            ScoreGraph(
                lowScore = stats.lowScore,
                highScore = stats.highScore,
                averageScore = stats.averageScore,
                averageWinScore = stats.averageWinningScore,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(top = 8.dp)
            )
        }
    }

    if (showHelpDialog) {
        ScoreHelpDialog(onDismissRequest = { showHelpDialog = false })
    }
}

@Composable
private fun ScoreRow(
    lowScore: Double,
    averageScore: Double,
    averageWinningScore: Double,
    highScore: Double,
    lowScorers: String? = null,
    highScorers: String? = null,
) {
    Column(modifier = Modifier.padding(top = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            var showLowScorers by remember { mutableStateOf(false) }
            ScoreItem(
                value = SCORE_FORMAT.format(lowScore),
                icon = R.drawable.thumb_down,
                contentDescription = stringResource(R.string.low_score),
                color = colorResource(R.color.score_low),
                onClick = { if (!lowScorers.isNullOrBlank()) showLowScorers = true }
            )
            if (showLowScorers && !lowScorers.isNullOrBlank()) {
                AlertDialog(
                    onDismissRequest = { showLowScorers = false },
                    title = { Text(stringResource(R.string.title_low_scorers)) },
                    text = { Text(lowScorers) },
                    confirmButton = {
                        TextButton(onClick = { showLowScorers = false }) {
                            Text(stringResource(R.string.close))
                        }
                    }
                )
            }

            ScoreItem(
                value = SCORE_FORMAT.format(averageScore),
                icon = R.drawable.thumbs_up_down,
                contentDescription = stringResource(R.string.average_score),
                color = colorResource(R.color.score_average)
            )
            ScoreItem(
                value = SCORE_FORMAT.format(averageWinningScore),
                icon = R.drawable.trophy_24px,
                contentDescription = stringResource(R.string.average_winning_score),
                color = colorResource(R.color.score_average_win)
            )

            var showHighScorers by remember { mutableStateOf(false) }
            ScoreItem(
                value = SCORE_FORMAT.format(highScore),
                icon = R.drawable.thumb_up,
                contentDescription = stringResource(R.string.high_score),
                color = colorResource(R.color.score_high),
                onClick = { if (!highScorers.isNullOrBlank()) showHighScorers = true },
            )
            if (showHighScorers && !highScorers.isNullOrBlank()) {
                AlertDialog(
                    onDismissRequest = { showHighScorers = false },
                    title = { Text(stringResource(R.string.title_high_scorers)) },
                    text = { Text(highScorers) },
                    confirmButton = {
                        TextButton(onClick = { showHighScorers = false }) {
                            Text(stringResource(R.string.close))
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ScoreItem(
    value: String,
    @DrawableRes icon: Int,
    contentDescription: String? = null,
    color: Color,
    onClick: (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(4.dp)
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = color,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun PlayersSection(stats: GamePlayStats, headerColor: Color) {
    val playerStats = stats.getPlayerStatsList()
    if (playerStats.isEmpty()) return

    StatsCard(
        title = stringResource(R.string.title_players),
        titleColor = headerColor,
        infoText = stringResource(R.string.player_skill_info),
        infoTitle = stringResource(R.string.title_players_skill)
    ) {
        val selectedItems = remember { mutableStateMapOf<Int, Boolean>() }
        Column {
            playerStats.forEachIndexed { index, playerStat ->
                PlayerStatItem(
                    stat = playerStat,
                    overallLowScore = stats.lowScore,
                    overallHighScore = stats.highScore,
                    overallAverageScore = stats.averageScore,
                    overallAverageWinScore = stats.averageWinningScore,
                    hasScores = stats.hasScores(),
                    isExpanded = selectedItems[index] ?: false,
                    onToggleExpand = { selectedItems[index] = !(selectedItems[index] ?: false) }
                )
                if (index < playerStats.size - 1) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
            }
        }
    }
}

@Composable
private fun PlayerStatItem(
    stat: GamePlayerStats,
    overallLowScore: Double,
    overallHighScore: Double,
    overallAverageScore: Double,
    overallAverageWinScore: Double,
    hasScores: Boolean,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (hasScores) Modifier.clickable(onClick = onToggleExpand) else Modifier)
            .padding(vertical = 8.dp)
            .animateContentSize()
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = stat.description,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(0.6f)
            )
            val wins = stat.numberOfPlaysWon
            val winnable = stat.numberOfWinnablePlays
            val winPercentage = if (winnable > 0) (wins.toDouble() / winnable * 100).toInt() else 0
            Text(
                text = stringResource(R.string.play_stat_win_percentage, wins, winnable, winPercentage),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.3f),
            )
            Text(
                text = stat.winSkill.toString(),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.2f)
            )
        }

        if (isExpanded && hasScores) {
            Text(stringResource(R.string.title_scores))
            ScoreRow(
                stat.lowScore,
                stat.averageScore,
                stat.averageWinScore,
                stat.highScore,
            )
            ScoreGraph(
                lowScore = overallLowScore,
                highScore = overallHighScore,
                averageScore = overallAverageScore,
                averageWinScore = overallAverageWinScore,
                personalLowScore = stat.lowScore,
                personalHighScore = stat.highScore,
                personalAverageScore = stat.averageScore,
                personalAverageWinScore = stat.averageWinScore,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun DatesSection(stats: GamePlayStats, headerColor: Color) {
    StatsCard(title = stringResource(R.string.title_dates), titleColor = headerColor) {
        val context = LocalContext.current
        Column {
            DateStatRow(R.string.play_stat_first_play, stats.getDateForPlayNumber(1), context)
            DateStatRow(R.string.play_stat_nickel, stats.getDateForPlayNumber(5), context)
            DateStatRow(R.string.play_stat_dime, stats.getDateForPlayNumber(10), context)
            DateStatRow(R.string.play_stat_quarter, stats.getDateForPlayNumber(25), context)
            DateStatRow(R.string.play_stat_half_dollar, stats.getDateForPlayNumber(50), context)
            DateStatRow(R.string.play_stat_dollar, stats.getDateForPlayNumber(100), context)
            DateStatRow(R.string.play_stat_last_play, stats.getDateForPlayNumber(stats.playCountSince()), context)
        }
    }
}

@Composable
private fun DateStatRow(@StringRes labelRes: Int, date: String, context: android.content.Context) {
    if (date.isEmpty()) return
    val formattedDate = remember(date) {
        try {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US) // Move to Play object
            date.toMillis(format).formatDateTime(
                context,
                flags = android.text.format.DateUtils.FORMAT_SHOW_YEAR or android.text.format.DateUtils.FORMAT_ABBREV_MONTH
            )
        } catch (_: Exception) {
            date
        }
    }
    StatRow(value = formattedDate, label = stringResource(labelRes), valueMinWidth = 84.dp)
}

@Composable
private fun PlayTimeSection(stats: GamePlayStats, headerColor: Color) {
    StatsCard(title = stringResource(R.string.title_play_time), titleColor = headerColor) {
        Column {
            StatRow(value = stats.hoursPlayedSince().toInt().toString(), label = stringResource(R.string.play_stat_hours_played))
            val average = stats.averagePlayTime
            if (average > 0) {
                StatRow(value = average.asTime(), label = stringResource(R.string.play_stat_average_play_time))
                if (stats.publishedPlayingTime > 0) {
                    if (average > stats.publishedPlayingTime) {
                        StatRow(
                            value = (average - stats.publishedPlayingTime).asTime(),
                            label = stringResource(R.string.play_stat_average_play_time_slower)
                        )
                    } else if (stats.publishedPlayingTime > average) {
                        StatRow(
                            value = (stats.publishedPlayingTime - average).asTime(),
                            label = stringResource(R.string.play_stat_average_play_time_faster)
                        )
                    }
                }
            }
            if (stats.averagePlayTimePerPlayer > 0) {
                StatRow(value = stats.averagePlayTimePerPlayer.asTime(), label = stringResource(R.string.play_stat_average_play_time_per_player))
            }
        }
    }
}

@Composable
private fun LocationsSection(stats: GamePlayStats, headerColor: Color) {
    if (stats.playsPerLocation.isEmpty()) return
    StatsCard(title = stringResource(R.string.title_locations), titleColor = headerColor) {
        Column {
            stats.playsPerLocation.forEach { location ->
                StatRow(value = location.value.toString(), label = location.key)
            }
        }
    }
}

@Composable
private fun AdvancedSection(stats: GamePlayStats, headerColor: Color, isOwned: Boolean) {
    StatsCard(title = stringResource(R.string.title_advanced), titleColor = headerColor) {
        Column {
            if (stats.personalRating != Game.UNRATED) {
                StatRow(
                    value = stats.calculateFriendlessHappinessMetric().toString(),
                    label = stringResource(R.string.play_stat_fhm),
                    infoText = stringResource(R.string.play_stat_fhm_info)
                )
                StatRow(
                    value = stats.calculateHuberHappinessMetricSince().toString(),
                    label = stringResource(R.string.play_stat_hhm),
                    infoText = stringResource(R.string.play_stat_hhm_info)
                )
                StatRow(
                    value = DOUBLE_FORMAT.format(stats.calculateHuberHeat()),
                    label = stringResource(R.string.play_stat_huber_heat),
                    infoText = stringResource(R.string.play_stat_huber_heat_info)
                )
                StatRow(
                    value = DOUBLE_FORMAT.format(stats.calculateZefquaaviusHeat()),
                    label = stringResource(R.string.play_stat_zefquaavius_heat),
                    infoText = stringResource(R.string.play_stat_zefquaavius_heat_info)
                )
                StatRow(
                    value = DOUBLE_FORMAT.format(stats.calculateRandyCoxNotUnhappinessMetric()),
                    label = stringResource(R.string.play_stat_ruhm),
                    infoText = stringResource(R.string.play_stat_ruhm_info)
                )
            }
            if (isOwned) {
                StatRow(
                    value = stats.calculateUtilization().asPercentage(),
                    label = stringResource(R.string.play_stat_utilization),
                    infoText = stringResource(R.string.play_stat_utilization_info)
                )
            }
            if (stats.playCountShortOfHIndex > 0) {
                StatRow(value = stats.playCountShortOfHIndex.toString(), label = stringResource(R.string.play_stat_game_h_index_offset_out))
            } else {
                StatRow(value = "", label = stringResource(R.string.play_stat_game_h_index_offset_in))
            }
        }
    }
}

@Composable
private fun StatsCard(
    title: String,
    titleColor: Color,
    infoText: String? = null,
    infoTitle: String? = null,
    onInfoClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = titleColor,
                    fontWeight = FontWeight.Bold
                )
                if (onInfoClick != null) {
                    IconButton(onClick = onInfoClick) {
                        Icon(
                            painter = painterResource(R.drawable.help_24px),
                            contentDescription = stringResource(R.string.help_title),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else infoText?.let {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.End),
                        tooltip = {
                            infoTitle?.let { title ->
                                RichTooltip(title = { Text(title) }) { }
                            } ?: PlainTooltip { Text(infoText) }
                        },
                        state = rememberTooltipState(isPersistent = true)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.help_24px),
                            contentDescription = stringResource(R.string.help_title),
                            modifier = Modifier
                                .padding(vertical = 4.dp)
                                .padding(start = 8.dp)
                                .size(20.dp)
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
private fun StatRow(
    value: CharSequence,
    label: String,
    infoText: String? = null,
    valueMinWidth: Dp = 56.dp,
) {
    var showInfo by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (infoText != null) Modifier.clickable { showInfo = true } else Modifier)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .padding(end = 16.dp)
                    .widthIn(min = valueMinWidth)
            )
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            infoText?.let { text ->
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.End),
                    tooltip = {
                        PlainTooltip { Text(text) }
                    },
                    state = rememberTooltipState(isPersistent = true)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.help_24px),
                        contentDescription = stringResource(R.string.help_title),
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .padding(start = 8.dp)
                            .size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreGraph(
    lowScore: Double,
    highScore: Double,
    averageScore: Double,
    averageWinScore: Double,
    modifier: Modifier = Modifier,
    personalLowScore: Double? = null,
    personalHighScore: Double? = null,
    personalAverageScore: Double? = null,
    personalAverageWinScore: Double? = null,
) {
    val scoreRadius = with(LocalDensity.current) { 6.dp.toPx() }
    val scoreStrokeWidth = with(LocalDensity.current) { 2.dp.toPx() }
    val smallTickHeight = with(LocalDensity.current) { 4.dp.toPx() }
    val largeTickHeight = with(LocalDensity.current) { 6.dp.toPx() }

    val lowScoreColor = colorResource(R.color.score_low)
    val averageScoreColor = colorResource(R.color.score_average)
    val averageWinScoreColor = colorResource(R.color.score_average_win)
    val highScoreColor = colorResource(R.color.score_high)
    val barColor = MaterialTheme.colorScheme.onSurface
    val textColor = MaterialTheme.colorScheme.onSurfaceVariant

    val textPaint = remember(textColor) {
        android.graphics.Paint().apply {
            color = textColor.toArgb()
            textSize = 24f // approx 8sp
            isAntiAlias = true
        }
    }

    Canvas(modifier = modifier) {
        val y = size.height / 2
        val left = scoreRadius + scoreStrokeWidth
        val right = size.width - left

        // Horizontal bar
        drawLine(color = barColor, start = Offset(left, y), end = Offset(right, y), strokeWidth = 1.dp.toPx())

        // Ticks
        val scoreSpread = highScore - lowScore
        if (scoreSpread > 0) {
            val tickSpacing = when {
                scoreSpread <= 20 -> 1
                scoreSpread <= 50 -> 5
                scoreSpread <= 200 -> 10
                scoreSpread <= 500 -> 20
                else -> (ceil(scoreSpread / 100) * 10).toInt().significantDigits(2)
            }
            var tickScore = ceil(lowScore / tickSpacing) * tickSpacing
            while (tickScore <= highScore) {
                val x = ((tickScore - lowScore) / scoreSpread * (right - left) + left).toFloat()
                if (tickScore % (5 * tickSpacing) == 0.0) {
                    drawLine(color = barColor, start = Offset(x, y - largeTickHeight), end = Offset(x, y + largeTickHeight))
                    val label = TICK_FORMAT.format(tickScore)
                    val labelWidth = textPaint.measureText(label)
                    val labelX = (x - labelWidth / 2).coerceIn(0f, size.width - labelWidth)
                    drawContext.canvas.nativeCanvas.drawText(label, labelX, size.height, textPaint)
                } else {
                    drawLine(color = barColor, start = Offset(x, y - smallTickHeight), end = Offset(x, y + smallTickHeight))
                }
                tickScore += tickSpacing.toDouble()
            }
        }

        val hasPersonalScores = personalLowScore != null

        // Global dots
        fun drawDot(score: Double, color: Color, isPersonal: Boolean) {
            val x = ((score - lowScore) / (highScore - lowScore) * (right - left) + left).toFloat()
            drawCircle(
                color = color,
                radius = scoreRadius,
                center = Offset(x, y),
                style = if (isPersonal) Fill else Stroke(scoreStrokeWidth)
            )
        }

        // Draw global as rings if personal scores exist, else as filled dots
        drawDot(lowScore, lowScoreColor, !hasPersonalScores)
        drawDot(highScore, highScoreColor, !hasPersonalScores)
        drawDot(averageScore, averageScoreColor, !hasPersonalScores)
        drawDot(averageWinScore, averageWinScoreColor, !hasPersonalScores)

        // Personal dots
        personalLowScore?.let { drawDot(it, lowScoreColor, true) }
        personalHighScore?.let { drawDot(it, highScoreColor, true) }
        personalAverageScore?.let { drawDot(it, averageScoreColor, true) }
        personalAverageWinScore?.let { drawDot(it, averageWinScoreColor, true) }
    }
}

@Preview(showBackground = true)
@Composable
private fun GamePlayStatsScreenPreview() {
    val players = listOf(
        PlayPlayer(name = "Chris", username = "ccomeaux", score = "42", isWin = true),
        PlayPlayer(name = "Anna", score = "38", isWin = false),
        PlayPlayer(name = "Bob", score = "35", isWin = false)
    )
    val plays = listOf(
        Play(
            dateInMillis = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("2026-01-01")!!.time,
            gameId = 1,
            gameName = "Catan",
            quantity = 1,
            length = 60,
            _players = players
        ),
        Play(
            dateInMillis = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("2026-02-01")!!.time,
            gameId = 1,
            gameName = "Catan",
            quantity = 1,
            length = 90,
            _players = players
        )
    )
    val stats = GamePlayStats(
        plays = plays,
        players = players,
        publishedPlayingTime = 60,
        personalRating = 8.5,
        hIndex = 2,
        modifiedWhitmoreScore = 7.2
    ).apply { calculate() }

    val uiState = GamePlayStatsUiState(
        isLoading = false,
        stats = stats,
        isGameOwned = true
    )

    BggAppTheme {
        GamePlayStatsScreen(
            uiState = uiState,
            headerColor = colorResource(R.color.accent),
            playCountColors = listOf(
                colorResource(R.color.orange),
                colorResource(R.color.dark_blue),
                colorResource(R.color.light_blue)
            ),
            username = "ccomeaux"
        )
    }
}
