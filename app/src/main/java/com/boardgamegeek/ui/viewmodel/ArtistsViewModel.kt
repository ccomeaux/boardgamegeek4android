package com.boardgamegeek.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.boardgamegeek.BggApplication
import com.boardgamegeek.extensions.*
import com.boardgamegeek.model.CollectionStatus
import com.boardgamegeek.model.Person
import com.boardgamegeek.repository.ArtistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ArtistsViewModel @Inject constructor(
    application: Application,
    private val artistRepository: ArtistRepository,
) : AndroidViewModel(application) {

    sealed interface UiState {
        data object Loading : UiState
        data class Success(
            val sortType: Person.SortType,
            val artistsByHeader: Map<String, List<Person>>,
            val imageProgress: Float = 0f,
            val statsCalculationProgress: Float = 0f,
        ) : UiState
        data class Error(val message: String) : UiState
    }

    private val initialSort = if (application.preferences().isStatusSetToSync(CollectionStatus.Rated))
        Person.SortType.WhitmoreScore
    else
        Person.SortType.ItemCount

    private val _sort = MutableStateFlow(initialSort)
    private val _imageProgress = MutableStateFlow(0f)
    private val _statsCalculationProgress = MutableStateFlow(0f)
    private var isCalculatingStats = AtomicBoolean()

    private val artistsByHeaderFlow = _sort.flatMapLatest { sortType ->
        artistRepository.loadArtistsFlow(sortType)
            .distinctUntilChanged()
            .map { list ->
                list.groupBy { person -> getSectionHeader(person, sortType) }
            }
    }

    val uiState: StateFlow<UiState> = combine(
        _sort,
        artistsByHeaderFlow,
        _imageProgress,
        _statsCalculationProgress,
    ) { sort, artistsByHeader, imageProgress, statsCalculationProgress ->
        UiState.Success(
            sortType = sort,
            artistsByHeader = artistsByHeader,
            imageProgress = imageProgress,
            statsCalculationProgress = statsCalculationProgress,
        ) as UiState
    }.catch { throwable ->
        emit(UiState.Error(throwable.localizedMessage ?: "Unknown error"))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState.Loading,
    )

    init {
        refreshMissingImages()

        val lastCalculation = getApplication<BggApplication>().preferences()[PREFERENCES_KEY_STATS_CALCULATED_TIMESTAMP_ARTISTS, 0L] ?: 0L
        if (lastCalculation.isOlderThan(1.hours)) {
            calculateStats()
        }
    }

    private fun refreshMissingImages() {
        viewModelScope.launch {
            artistRepository.refreshMissingImages { progress ->
                _imageProgress.value = progress
            }
        }
    }

    fun calculateStats() {
        viewModelScope.launch {
            if (isCalculatingStats.compareAndSet(false, true)) {
                artistRepository.calculateStats { progress ->
                    _statsCalculationProgress.value = progress
                }
                isCalculatingStats.set(false)
            }
        }
    }

    fun sort(sortType: Person.SortType) {
        _sort.value = sortType
    }

    private fun getSectionHeader(artist: Person?, sortType: Person.SortType): String {
        return when (sortType) {
            Person.SortType.Name -> if (artist?.name == "(Uncredited)") DEFAULT_HEADER else artist?.name.firstChar()
            Person.SortType.ItemCount -> (artist?.itemCount ?: 0).orderOfMagnitude()
            Person.SortType.WhitmoreScore -> (artist?.whitmoreScore ?: 0).orderOfMagnitude()
        }
    }

    companion object {
        private const val DEFAULT_HEADER = "-"
    }
}
