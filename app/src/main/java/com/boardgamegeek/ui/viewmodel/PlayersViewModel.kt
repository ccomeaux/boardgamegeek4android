package com.boardgamegeek.ui.viewmodel

import androidx.lifecycle.*
import com.boardgamegeek.extensions.firstChar
import com.boardgamegeek.extensions.orderOfMagnitude
import com.boardgamegeek.model.Player
import com.boardgamegeek.repository.PlayRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import javax.inject.Inject

@HiltViewModel
class PlayersViewModel @Inject constructor(
    private val playRepository: PlayRepository,
) : ViewModel() {
    private val _sortType = MutableLiveData(Player.SortType.Name)
    val sortType: LiveData<Player.SortType> = _sortType

    private val _filter = MutableLiveData("")
    val filter: LiveData<String> = _filter

    private val _sortedPlayers: LiveData<List<Player>> = _sortType.switchMap { type ->
        playRepository.loadPlayersFlow(type)
            .distinctUntilChanged()
            .asLiveData(viewModelScope.coroutineContext + Dispatchers.Default)
    }

    private val players = MediatorLiveData<List<Player>>().apply {
        addSource(_sortedPlayers) { sorted ->
            value = assembleAvailablePlayers(sortedPlayers = sorted)
        }
        addSource(_filter) { query ->
            value = assembleAvailablePlayers(filter = query)
        }
    }

    val playersMap: LiveData<Map<String, List<Player>>> = players.map { list ->
        list.groupBy { player -> getSectionHeader(player) }
    }

    fun sort(sortType: Player.SortType) {
        if (_sortType.value != sortType) {
            _sortType.value = sortType
        }
    }

    fun filter(filter: String) {
        if (_filter.value != filter) {
            _filter.value = filter
        }
    }

    private fun getSectionHeader(player: Player?): String {
        return when (_sortType.value) {
            Player.SortType.Name -> player?.name.firstChar()
            Player.SortType.PlayCount -> (player?.playCount ?: 0).orderOfMagnitude()
            Player.SortType.WinCount -> (player?.winCount ?: 0).orderOfMagnitude()
            else -> ""
        }
    }

    private fun assembleAvailablePlayers(
        sortedPlayers: List<Player>? = _sortedPlayers.value,
        filter: String? = _filter.value,
    ): List<Player> {
        val players = sortedPlayers ?: return emptyList()
        val query = filter ?: ""

        if (query.isBlank()) return players

        return players.filter {
            it.name.contains(query, ignoreCase = true) ||
                    it.username.contains(query, ignoreCase = true) ||
                    (it.userFullName?.contains(query, ignoreCase = true) == true)
        }
    }
}
