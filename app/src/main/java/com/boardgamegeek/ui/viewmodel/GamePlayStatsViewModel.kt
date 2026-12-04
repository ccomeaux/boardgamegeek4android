package com.boardgamegeek.ui.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.boardgamegeek.extensions.cdf
import com.boardgamegeek.extensions.formatList
import com.boardgamegeek.extensions.get
import com.boardgamegeek.extensions.isOlderThan
import com.boardgamegeek.extensions.preferences
import com.boardgamegeek.extensions.PlayStatPrefs
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.Game
import com.boardgamegeek.model.Play
import com.boardgamegeek.model.PlayPlayer
import com.boardgamegeek.provider.BggContract
import com.boardgamegeek.repository.GameCollectionRepository
import com.boardgamegeek.repository.GameRepository
import com.boardgamegeek.repository.PlayRepository
import com.boardgamegeek.util.RemoteConfig
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlin.math.absoluteValue
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GamePlayStatsViewModel @Inject constructor(
    application: Application,
    private val gameRepository: GameRepository,
    private val gameCollectionRepository: GameCollectionRepository,
    private val playRepository: PlayRepository,
) : AndroidViewModel(application) {
    private val arePlaysRefreshing = AtomicBoolean(false)
    private val areItemsRefreshing = AtomicBoolean(false)
    private val refreshItemsMinutes = RemoteConfig.getInt(RemoteConfig.KEY_REFRESH_GAME_COLLECTION_MINUTES)
    private val prefs = application.preferences()

    private val _gameId = MutableStateFlow(BggContract.INVALID_ID)
    fun setGameId(gameId: Int) {
        if (_gameId.value != gameId) _gameId.value = gameId
    }

    val uiState: StateFlow<GamePlayStatsUiState> = _gameId
        .flatMapLatest { gameId ->
            if (gameId == BggContract.INVALID_ID) {
                flowOf(GamePlayStatsUiState(isLoading = false))
            } else {
                combine(
                    gameCollectionRepository.loadCollectionItemsForGameFlow(gameId),
                    playRepository.loadPlaysByGameFlow(gameId),
                    playRepository.loadPlayersByGameFlow(gameId)
                ) { collectionItems, plays, players ->
                    if (plays.isEmpty()) {
                        GamePlayStatsUiState(isLoading = false)
                    } else {
                        val publishedPlayingTime = collectionItems.firstOrNull()?.playingTime ?: 0
                        val personalRating = collectionItems.filter { it.rating > 0.0 }.map { it.rating }.average().let { if (it.isNaN()) Game.UNRATED else it }
                        val isGameOwned = collectionItems.any { it.own }
                        val modifiedWhitmoreScore = collectionItems.filter { it.rating > 0.0 }.map { it.modifiedWhitmoreScore }.average().let { if (it.isNaN()) 0.0 else it }

                        // Trigger refreshes if needed
                        triggerRefreshes(gameId, collectionItems)

                        // TODO load as flow
                        val hIndex = prefs[PlayStatPrefs.KEY_GAME_H_INDEX, 0] ?: 0
                        val stats = GamePlayStats(
                            plays,
                            players,
                            publishedPlayingTime,
                            personalRating,
                            hIndex,
                            modifiedWhitmoreScore
                        ).apply { calculate() }

                        GamePlayStatsUiState(
                            isLoading = false,
                            stats = stats,
                            isGameOwned = isGameOwned
                        )
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GamePlayStatsUiState())

    private fun triggerRefreshes(gameId: Int, collectionItems: List<CollectionItem>) {
        if (areItemsRefreshing.compareAndSet(false, true)) {
            val lastUpdated = collectionItems.minOfOrNull { it.syncTimestamp } ?: 0L
            if (lastUpdated.isOlderThan(refreshItemsMinutes.minutes)) {
                viewModelScope.launch {
                    gameCollectionRepository.refreshCollectionItems(gameId)
                    areItemsRefreshing.set(false)
                }
            } else {
                areItemsRefreshing.set(false)
            }
        }
        if (arePlaysRefreshing.compareAndSet(false, true)) {
            viewModelScope.launch {
                val game = gameRepository.loadGame(gameId)
                if (game == null || game.updatedPlays.isOlderThan(10.minutes)) {
                    playRepository.refreshPlaysForGame(gameId)
                }
                arePlaysRefreshing.set(false)
            }
        }
    }
}

data class GamePlayStatsUiState(
    val isLoading: Boolean = true,
    val stats: GamePlayStats? = null,
    val isGameOwned: Boolean = false
)

class GamePlayStats(
    val plays: List<Play>,
    val players: List<PlayPlayer>,
    val publishedPlayingTime: Int,
    val personalRating: Double,
    var hIndex: Int,
    val modifiedWhitmoreScore: Double,
) {
    var playCountByPlayerCount = mapOf<Int, Int>()
        private set
    var playCountByLocation = mapOf<String, Int>()
        private set
    val playerStats = mutableMapOf<String, GamePlayerStats>()
    private val sortedPlaysWithPlayers = mutableListOf<Play>()
    private val playDates = mutableListOf<String>()
    private val filteredPlayers = mutableListOf<Pair<Play, PlayPlayer>>()
    private val sortedPlays = plays.sortedBy { it.dateInMillis }

    private val Play.date: String
        get() = simpleDateFormat.format(this.dateInMillis)

    private val Play.yearAndMonth: String
        get() = this.date.substring(0, 7)

    fun calculate() {
        // reset values
        playerStats.clear()

        // set values
        playCountByPlayerCount = plays.filter { it.playerCount > 0 }.groupingBy { it.playerCount }.fold(0) { playCount, play ->
            playCount + play.quantity
        }
        playCountByLocation = plays.filter { it.location.isNotBlank() }.groupingBy { it.location }.fold(0) { playCount, play ->
            playCount + play.quantity
        }

        for (play in sortedPlays) {
            sortedPlaysWithPlayers += play.copy(_players = players.filter { it.playInternalId == play.internalId })
            filteredPlayers += players.filter { it.playInternalId == play.internalId }.map { play to it }
            repeat(play.quantity) {
                playDates += play.date
            }
        }

        filteredPlayers.groupBy(
            keySelector = { it.second.id },
        ).forEach { (key, value) ->
            playerStats[key] = GamePlayerStats(value)
        }
    }

    private fun getPlaysSince(dateInMillis: Long?) = dateInMillis?.let { plays.filter { it.dateInMillis > dateInMillis } } ?: plays

    // region DATE

    fun getDateForPlayNumber(number: Int) = playDates.getOrNull(number - 1) ?: ""

    fun getMonthsPlayed() = plays.map { it.yearAndMonth }.toSet().size

    private fun calculateFlash(): Long {
        return if (sortedPlays.size < 2)
            0L
        else
            daysBetweenDates(sortedPlays.first().dateInMillis, sortedPlays.last().dateInMillis)
    }

    fun calculateLag(): Long {
        return if (sortedPlays.isEmpty())
            0L
        else
            daysBetweenDates(sortedPlays.last().dateInMillis)
    }

    private fun daysBetweenDates(from: Long, to: Long = System.currentTimeMillis()): Long {
        return (to - from).absoluteValue.milliseconds.inWholeDays
    }

    // endregion DATE

    // region QUANTITY

    fun playCountSince(dateInMillis: Long? = null, includeIncomplete: Boolean = false): Int =
        getPlaysSince(dateInMillis).filter { includeIncomplete || !it.incomplete }.sumOf { it.quantity }

    // endregion QUANTITY

    // region PLAYING TIME

    fun hoursPlayedSince(dateInMillis: Long? = null): Double {
        val (estimatedPlays, timedPlays) = getPlaysSince(dateInMillis).partition { it.length == 0 }
        return (estimatedPlays.sumOf { publishedPlayingTime * it.quantity } + timedPlays.sumOf { it.length }) / 60.0
    }

    val averagePlayTime: Int
        get() {
            val timedPlays = plays.filter { it.length > 0 }
            return if (timedPlays.isEmpty())
                0
            else
                timedPlays.sumOf { it.length } / timedPlays.sumOf { it.quantity }
        }

    val averagePlayTimePerPlayer: Int
        get() {
            val timedPlaysWithPlayers = plays.filter { it.length > 0 && it.playerCount > 0 }
            return if (timedPlaysWithPlayers.isEmpty())
                0
            else
                timedPlaysWithPlayers.sumOf { it.length / it.playerCount } / timedPlaysWithPlayers.sumOf { it.quantity }
        }

    // endregion PLAYING TIME

    // region PLAYER COUNT

    val minPlayerCount: Int
        get() = playCountByPlayerCount.keys.minOrNull() ?: 0

    val maxPlayerCount: Int
        get() = playCountByPlayerCount.keys.maxOrNull() ?: 0

    fun getPlayCountByPlayerCount(playerCount: Int) = playCountByPlayerCount[playerCount] ?: 0

    // endregion PLAYER COUNT

    // region PLAYERS

    fun getPlayerStatsList(): List<GamePlayerStats> {
        return playerStats.values.toList().sortedByDescending { it.numberOfPlays }
    }

    fun getPlayerStats(username: String): GamePlayerStats? {
        return playerStats.values.find { it.username == username }
    }

    // endregion PLAYERS

    // region SCORE

    fun hasScores() = filteredPlayers.any { it.second.numericScore != null }

    val lowScore: Double get() = filteredPlayers.mapNotNull { it.second.numericScore }.minOrNull() ?: INVALID_SCORE

    val highScore: Double get() = filteredPlayers.mapNotNull { it.second.numericScore }.maxOrNull() ?: INVALID_SCORE

    val averageScore: Double get() = filteredPlayers.mapNotNull { it.second.numericScore }.average()

    val averageWinningScore: Double get() = filteredPlayers.filter { it.second.isWin }.mapNotNull { it.second.numericScore }.average()

    val lowScorers: String
        get() = if (lowScore == INVALID_SCORE) "" else
            filteredPlayers.filter { it.second.numericScore == lowScore }.map { it.second.description }.formatList()

    val highScorers: String
        get() = if (highScore == INVALID_SCORE) "" else
            filteredPlayers.filter { it.second.numericScore == highScore }.map { it.second.description }.formatList()

    // endregion SCORE

    // region LOCATION

    val playsPerLocation: List<Map.Entry<String, Int>>
        get() = playCountByLocation.entries.toList().sortedBy { it.key }.sortedByDescending { it.value }

    // endregion LOCATION

    // region METRICS

    fun playsPerMonth(): Double {
        val flash = calculateFlash()
        val playCount = playCountSince().toDouble()
        return if (flash == 0L)
            playCount
        else
            (((playCount * 365.25) / flash) / 12).coerceAtMost(playCount)
    }

    fun calculateUtilization(): Double {
        return playCountSince().toDouble().cdf(lambda)
    }

    fun calculateFriendlessHappinessMetric(): Int {
        return if (personalRating == Game.UNRATED)
            0
        else
            ((personalRating * 5) + playCountSince() + (4 * getMonthsPlayed()) + hoursPlayedSince()).toInt()
    }

    fun calculateHuberHappinessMetricSince(dateInMillis: Long? = null): Int {
        if (personalRating == Game.UNRATED) return 0
        return ((personalRating - 4.5) * hoursPlayedSince(dateInMillis)).toInt()
    }

    fun calculateRandyCoxNotUnhappinessMetric(): Double {
        if (personalRating == Game.UNRATED) return 0.0
        val lag = calculateLag().coerceAtLeast(1)
        val raw = ((calculateFlash().toDouble()) / lag) * getMonthsPlayed() * personalRating
        return if (raw < 1.0) 0.0 else ln(raw)
    }

    val playCountShortOfHIndex: Int
        get() = (hIndex - playCountSince()).coerceAtLeast(0)

    fun calculateHuberHeat(): Double {
        val lastYear = Calendar.getInstance().apply {
            add(Calendar.YEAR, -1)
        }.timeInMillis
        return calculateGrayHotness(lastYear)
    }

    fun calculateZefquaaviusHeat(): Double {
        val lastYear = Calendar.getInstance().apply {
            add(Calendar.YEAR, -1)
        }.timeInMillis
        return calculateZefquaaviusHotness(lastYear)
    }

    private fun calculateZefquaaviusHotness(sinceDateInMillis: Long): Double {
        return calculateGrayHotness(sinceDateInMillis) * modifiedWhitmoreScore
    }

    private fun calculateGrayHotness(sinceDateInMillis: Long): Double {
        val intervalPlayCount = playCountSince(sinceDateInMillis)
        val s = 1 + (intervalPlayCount.toDouble() / playCountSince())
        return s * s * sqrt(intervalPlayCount.toDouble()) * calculateHuberHappinessMetricSince(sinceDateInMillis)
    }

    // endregion METRICS

    companion object {
        private val simpleDateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        private val lambda = ln(0.1) / -10
        const val INVALID_SCORE = Int.MIN_VALUE.toDouble()
    }
}

class GamePlayerStats(val plays: List<Pair<Play, PlayPlayer>>) {
    private val Play.isWinnable: Boolean
        get() {
            return when {
                noWinStats -> false
                playerCount == 0 -> false
                deleteTimestamp > 0L -> false
                updateTimestamp > 0L -> true
                else -> playId > 0
            }
        }

    val username: String
        get() = plays.first().second.username

    val description: String
        get() = plays.first().second.description

    val numberOfPlays: Int
        get() = plays.sumOf { it.first.quantity }

    val numberOfWinnablePlays: Int
        get() = plays.filter { it.first.isWinnable }.sumOf { it.first.quantity }

    val numberOfPlaysWon: Int
        get() = plays.filter { it.second.isWin }.sumOf { it.first.quantity }

    val lowScore: Double
        get() = plays.mapNotNull { it.second.numericScore }.minOrNull() ?: GamePlayStats.INVALID_SCORE

    val highScore: Double
        get() = plays.mapNotNull { it.second.numericScore }.maxOrNull() ?: GamePlayStats.INVALID_SCORE

    fun getWinCountByPlayerCount(playerCount: Int): Int {
        return plays.filter { it.second.isWin && it.first.playerCount == playerCount }.sumOf { it.first.quantity }
    }

    fun getWinnablePlayCountByPlayerCount(playerCount: Int): Int {
        return plays.filter { it.first.isWinnable && it.first.playerCount == playerCount }.sumOf { it.first.quantity }
    }

    val winSkill: Int
        get() = ((plays.filter { it.second.isWin }.sumOf { it.first.quantity * it.first.playerCount }
            .toDouble() / plays.filter { it.first.isWinnable }
            .sumOf { it.first.quantity }) * 100).toInt()
            .coerceIn(-1000, 100)

    val averageScore: Double
        get() = plays.mapNotNull { it.second.numericScore }.let {
            if (it.isEmpty()) GamePlayStats.INVALID_SCORE else it.average()
        }

    val averageWinScore: Double
        get() = plays.filter { it.second.isWin }.mapNotNull { it.second.numericScore }.let {
            if (it.isEmpty()) GamePlayStats.INVALID_SCORE else it.average()
        }
}
