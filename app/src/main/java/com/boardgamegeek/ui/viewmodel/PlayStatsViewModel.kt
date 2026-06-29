package com.boardgamegeek.ui.viewmodel

import android.app.Application
import androidx.lifecycle.*
import com.boardgamegeek.BggApplication
import com.boardgamegeek.extensions.*
import com.boardgamegeek.extensions.PlayStatPrefs.LOG_PLAY_STATS_ACCESSORIES
import com.boardgamegeek.extensions.PlayStatPrefs.LOG_PLAY_STATS_EXPANSIONS
import com.boardgamegeek.extensions.PlayStatPrefs.LOG_PLAY_STATS_INCOMPLETE
import com.boardgamegeek.livedata.LiveSharedPreference
import com.boardgamegeek.model.CollectionStatus
import com.boardgamegeek.model.PlayStats
import com.boardgamegeek.model.PlayerStats
import com.boardgamegeek.repository.PlayRepository
import com.boardgamegeek.work.SyncCollectionWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class PlayStatsViewModel @Inject constructor(
    application: Application,
    private val playRepository: PlayRepository,
) : AndroidViewModel(application) {
    private val prefs by lazy { getApplication<BggApplication>().preferences() }

    val includeIncomplete = LiveSharedPreference(application, LOG_PLAY_STATS_INCOMPLETE, defaultValue = null)
    val includeExpansions = LiveSharedPreference(application, LOG_PLAY_STATS_EXPANSIONS, defaultValue = null)
    val includeAccessories = LiveSharedPreference(application, LOG_PLAY_STATS_ACCESSORIES, defaultValue = null)

    val syncCollectionStatuses = collectionStatusLiveData(getApplication())
    val isOwnedSynced = syncCollectionStatuses.map { it?.contains(CollectionStatus.Own) == true }
    val isPlaySynced = syncCollectionStatuses.map { it?.contains(CollectionStatus.Played) == true }

    // Trigger re-calculation when any setting changes
    private val statsTrigger = MediatorLiveData<Unit>().apply {
        val observer = Observer<Any?> { value = Unit }
        addSource(includeIncomplete, observer)
        addSource(includeExpansions, observer)
        addSource(includeAccessories, observer)
    }

    val plays: LiveData<PlayStats> = statsTrigger.switchMap {
        liveData {
            emit(playRepository.calculatePlayStats())
        }
    }

    val players: LiveData<PlayerStats> = statsTrigger.switchMap {
        liveData {
            emit(playRepository.calculatePlayerStats())
        }
    }

    fun updateCollectionStatus() {
        prefs.addSyncStatus(CollectionStatus.Own)
        prefs.addSyncStatus(CollectionStatus.Played)
        SyncCollectionWorker.requestSync(getApplication())
    }

    fun updateSettings(incomplete: Boolean, expansions: Boolean, accessories: Boolean) {
        prefs[LOG_PLAY_STATS_INCOMPLETE] = incomplete
        prefs[LOG_PLAY_STATS_EXPANSIONS] = expansions
        prefs[LOG_PLAY_STATS_ACCESSORIES] = accessories
    }
}
