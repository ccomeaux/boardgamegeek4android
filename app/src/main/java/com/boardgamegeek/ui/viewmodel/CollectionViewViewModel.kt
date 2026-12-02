package com.boardgamegeek.ui.viewmodel

import android.app.Application
import android.content.SharedPreferences
import android.os.Bundle
import androidx.lifecycle.*
import com.boardgamegeek.BggApplication
import com.boardgamegeek.R
import com.boardgamegeek.extensions.CollectionViewPrefs
import com.boardgamegeek.extensions.PREFERENCES_KEY_SYNC_PLAYS
import com.boardgamegeek.extensions.isStatusSetToSync
import com.boardgamegeek.extensions.preferences
import com.boardgamegeek.filterer.CollectionFilterer
import com.boardgamegeek.livedata.Event
import com.boardgamegeek.livedata.LiveSharedPreference
import com.boardgamegeek.livedata.ThrottledLiveData
import com.boardgamegeek.model.*
import com.boardgamegeek.provider.BggContract
import com.boardgamegeek.repository.CollectionViewRepository
import com.boardgamegeek.repository.GameCollectionRepository
import com.boardgamegeek.repository.PlayRepository
import com.boardgamegeek.sorter.CollectionSorter
import com.boardgamegeek.sorter.CollectionSorterFactory
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class CollectionViewViewModel @Inject constructor(
    application: Application,
    private val viewRepository: CollectionViewRepository,
    private val playRepository: PlayRepository,
    private val gameCollectionRepository: GameCollectionRepository,
) : AndroidViewModel(application) {
    private val firebaseAnalytics = FirebaseAnalytics.getInstance(getApplication())

    private val prefs: SharedPreferences by lazy { application.preferences() }
    val syncPlays = LiveSharedPreference(getApplication(), PREFERENCES_KEY_SYNC_PLAYS, defaultValue = false)

    val defaultViewId: LiveSharedPreference<Int> =
        LiveSharedPreference(getApplication(), CollectionViewPrefs.PREFERENCES_KEY_DEFAULT_ID, defaultValue = CollectionViewPrefs.DEFAULT_DEFAULT_ID)

    private val collectionSorterFactory: CollectionSorterFactory by lazy { CollectionSorterFactory(application) }

    private val _sortType = MutableLiveData<CollectionViewSortType>()
    private val _addedFilters = MutableLiveData<List<CollectionFilterer>>()
    private val _removedFilterTypes = MutableLiveData<List<CollectionViewFilterType>>()







    val effectiveSort: LiveData<Pair<CollectionSorter, Boolean>>
        field = MediatorLiveData<Pair<CollectionSorter, Boolean>>()

    val effectiveFilters: LiveData<List<CollectionFilterer>>
        field = MediatorLiveData<List<CollectionFilterer>>()

    private val _items = MediatorLiveData<List<CollectionItem>>()
    val items: LiveData<List<CollectionItem>>
        get() = ThrottledLiveData(_items, 500)

    val errorMessage: LiveData<Event<String>>
        field = MediatorLiveData<Event<String>>()

    val toastMessage: LiveData<Event<String>>
        field = MediatorLiveData<Event<String>>()

    val loggedPlayResult: LiveData<Event<PlayUploadResult>>
        field = MutableLiveData<Event<PlayUploadResult>>()

    val isFiltering: LiveData<Boolean>
        field = MediatorLiveData<Boolean>()

    val isRefreshing = gameCollectionRepository.getWorkInfosLiveData(getApplication()).map { list ->
        list.any { workInfo -> !workInfo.state.isFinished }
    }

    private val _allItems: LiveData<List<CollectionItem>> =
        liveData(viewModelScope.coroutineContext + Dispatchers.IO) {
            try {
                emitSource(gameCollectionRepository.loadAllAsFlow().distinctUntilChanged().asLiveData())
            } catch (e: Exception) {
                errorMessage.postValue(Event(e.localizedMessage.ifEmpty { "Error loading collection" }))
            }
        }

    val selectedViewId: LiveData<Int>
        field = MutableLiveData<Int>()

    val views: LiveData<List<CollectionView>> =
        liveData {
            emitSource(viewRepository.loadViewsWithoutFiltersFlow().distinctUntilChanged().asLiveData())
        }

    private val selectedView: LiveData<CollectionView> = selectedViewId.switchMap {
        liveData {
            _sortType.postValue(CollectionSorterFactory.TYPE_DEFAULT)
            _addedFilters.postValue(emptyList())
            _removedFilterTypes.postValue(emptyList())
            if (it == CollectionViewPrefs.DEFAULT_DEFAULT_ID)
                emit(viewRepository.defaultView)
            else
                emitSource(viewRepository.loadViewFlow(it).distinctUntilChanged().asLiveData())
        }
    }

    val selectedViewName: LiveData<String> = selectedView.map {
        it.name
    }

    init {
        viewModelScope.launch { initMediators() }
        selectedViewId.value = defaultViewId.value
    }

    private suspend fun initMediators() = withContext(Dispatchers.Default) {
        effectiveSort.addSource(selectedView) {
            // TODO java.lang.IllegalStateException: Cannot invoke observeForever on a background thread
            createEffectiveSort(it, _sortType.value)
        }
        effectiveSort.addSource(_sortType) {
            createEffectiveSort(selectedView.value, it)
        }

        effectiveFilters.addSource(selectedView) {
            createEffectiveFilters(
                it,
                _addedFilters.value.orEmpty(),
                _removedFilterTypes.value.orEmpty()
            )
        }
        effectiveFilters.addSource(_addedFilters) {
            createEffectiveFilters(
                selectedView.value,
                it,
                _removedFilterTypes.value.orEmpty()
            )
        }
        effectiveFilters.addSource(_removedFilterTypes) {
            createEffectiveFilters(
                selectedView.value,
                _addedFilters.value.orEmpty(),
                it
            )
        }

        _items.addSource(effectiveFilters) {
            filterAndSortItems(filters = it)
        }
        _items.addSource(effectiveSort) {
            filterAndSortItems(sortType = it)
        }
        _items.addSource(_allItems) {
            it?.let { filterAndSortItems(itemList = it) }
        }
    }

    fun selectView(viewId: Int) {
        if (selectedViewId.value != viewId) {
            isFiltering.postValue(true)
            viewModelScope.launch { viewRepository.updateShortcuts(viewId) }
            selectedViewId.value = viewId
        }
    }

    fun findViewId(viewName: String) = views.value?.find { it.name == viewName }?.id ?: BggContract.INVALID_ID

    fun setSort(sortType: CollectionViewSortType) {
        Timber.d("Sort by $sortType")
        firebaseAnalytics.logEvent("Sort") {
            param(FirebaseAnalytics.Param.CONTENT_TYPE, "Collection")
            param("SortBy", sortType.toString())
        }
        if (_sortType.value != sortType) {
            isFiltering.postValue(true)
            _sortType.value = sortType
        }
    }

    fun reverseSort() {
        _sortType.value?.let { type ->
            collectionSorterFactory.reverse(type)?.let { reversedSortType ->
                setSort(reversedSortType)
            }
        }
    }

    fun addFilter(filter: CollectionFilterer) {
        viewModelScope.launch(Dispatchers.Default) {
            isFiltering.postValue(true)
            if (filter.isValid) {
                val removedFilters = _removedFilterTypes.value.orEmpty().toMutableList()
                if (removedFilters.remove(filter.type)) {
                    _removedFilterTypes.postValue(removedFilters)
                }

                val filters = _addedFilters.value.orEmpty().toMutableList()
                filters.apply {
                    find { it.type == filter.type }?.let {
                        remove(it)
                    }
                    add(filter)
                }
                firebaseAnalytics.logEvent(
                    "Filter",
                    Bundle().apply {
                        putString(FirebaseAnalytics.Param.CONTENT_TYPE, "Collection")
                        putString("FilterBy", filter.type.toString())
                    }
                )
                _addedFilters.postValue(filters.toList())
            }
        }
    }

    fun removeFilter(type: CollectionViewFilterType) {
        viewModelScope.launch(Dispatchers.Default) {
            isFiltering.postValue(true)

            val filters = _addedFilters.value.orEmpty().toMutableList()
            filters.find { it.type == type }?.let {
                if (filters.remove(it)) {
                    _addedFilters.postValue(filters)
                }
            }

            val removedFilters = _removedFilterTypes.value.orEmpty().toMutableList()
            removedFilters.apply {
                remove(type)
                add(type)
            }
            _removedFilterTypes.postValue(removedFilters)
        }
    }

    val acquiredFrom = liveData {
        emit(gameCollectionRepository.loadAcquiredFrom())
    }

    val inventoryLocation = liveData {
        emit(gameCollectionRepository.loadInventoryLocation())
    }

    private fun createEffectiveFilters(
        loadedView: CollectionView?,
        addedFilters: List<CollectionFilterer>,
        removedFilterTypes: List<CollectionViewFilterType>
    ) {
        viewModelScope.launch(Dispatchers.Default) {
            val addedTypes = addedFilters.map { it.type }
            val filters = loadedView?.filters.orEmpty().filter { !addedTypes.contains(it.type) && !removedFilterTypes.contains(it.type) } +
                    addedFilters.filter { !removedFilterTypes.contains(it.type) }
            effectiveFilters.postValue(filters)
        }
    }

    private fun createEffectiveSort(loadedView: CollectionView?, sortType: CollectionViewSortType?) {
        val type = sortType ?: (loadedView?.sortType ?: CollectionSorterFactory.TYPE_DEFAULT)
        effectiveSort.postValue(collectionSorterFactory.create(type))
    }

    private fun filterAndSortItems(
        itemList: List<CollectionItem>? = _allItems.value,
        filters: List<CollectionFilterer> = effectiveFilters.value.orEmpty(),
        sortType: Pair<CollectionSorter, Boolean>? = effectiveSort.value,
    ) {
        if (itemList == null) return
        viewModelScope.launch(Dispatchers.Default) {
            var list = itemList.asSequence()
            if (selectedViewId.value == CollectionViewPrefs.DEFAULT_DEFAULT_ID &&
                filters.none { it.type == CollectionViewFilterType.CollectionStatus }
            ) {
                list = filterDefaultView(list)
            }
            filters.forEach { f ->
                list = list.filter { f.filter(it) }
            }
            sortType?.let {
                _items.postValue(it.first.sort(list.toList(), it.second))
            } ?: _items.postValue(list.toList())
            isFiltering.postValue(false)
        }
    }


    private fun filterDefaultView(list: Sequence<CollectionItem>) = list.filter {
        (prefs.isStatusSetToSync(CollectionStatus.Own) && it.own) ||
                (prefs.isStatusSetToSync(CollectionStatus.PreviouslyOwned) && it.previouslyOwned) ||
                (prefs.isStatusSetToSync(CollectionStatus.ForTrade) && it.forTrade) ||
                (prefs.isStatusSetToSync(CollectionStatus.WantInTrade) && it.wantInTrade) ||
                (prefs.isStatusSetToSync(CollectionStatus.WantToPlay) && it.wantToPlay) ||
                (prefs.isStatusSetToSync(CollectionStatus.Wishlist) && it.wishList) ||
                (prefs.isStatusSetToSync(CollectionStatus.WantToPlay) && it.wantToPlay) ||
                (prefs.isStatusSetToSync(CollectionStatus.Preordered) && it.preOrdered) ||
                (prefs.isStatusSetToSync(CollectionStatus.Played) && it.numberOfPlays > 0) ||
                (prefs.isStatusSetToSync(CollectionStatus.Rated) && it.rating > 0.0) ||
                (prefs.isStatusSetToSync(CollectionStatus.Commented) && it.comment.isNotBlank()) ||
                (prefs.isStatusSetToSync(CollectionStatus.HasParts) && it.hasPartsList.isNotBlank()) ||
                (prefs.isStatusSetToSync(CollectionStatus.WantParts) && it.wantPartsList.isNotBlank())
    }

    fun refresh() {
        if (isRefreshing.value == false) {
            gameCollectionRepository.enqueueRefreshRequest()
        }
    }

    fun insert(name: String, isDefault: Boolean) {
        viewModelScope.launch {
            val view = constructView(0, name, isDefault)
            val viewId = viewRepository.insertView(view)
            logAction("Insert", name)
            postToastMessage(R.string.msg_collection_view_updated, name)
            selectView(viewId)
        }
    }

    fun update(name: String, isDefault: Boolean) {
        viewModelScope.launch {
            selectedViewId.value?.let { viewId ->
                if (viewId != BggContract.INVALID_ID) {
                    val view = constructView(viewId, name, isDefault)
                    viewRepository.updateView(view)
                    logAction("Update", name)
                    postToastMessage(R.string.msg_collection_view_updated, name)
                }
            }
        }
    }

    private fun constructView(viewId: Int, name: String, isDefault: Boolean): CollectionView {
        return CollectionView(
            id = viewId,
            name = name,
            sortType = effectiveSort.value?.let { it.first.getType(it.second) } ?: CollectionSorterFactory.TYPE_DEFAULT,
            starred = isDefault,
            filters = effectiveFilters.value,
        )
    }

    fun deleteView(viewId: Int, name: String) {
        if (viewId <= 0) return
        viewModelScope.launch {
            if (viewRepository.deleteView(viewId)) {
                logAction("Delete", name)
                postToastMessage(R.string.msg_collection_view_deleted, name)
                if (viewId == selectedViewId.value) {
                    defaultViewId.value?.let { selectView(it) }
                }
            }
        }
    }

    private fun logAction(action: String, name: String) {
        firebaseAnalytics.logEvent("DataManipulation") {
            param(FirebaseAnalytics.Param.CONTENT_TYPE, "CollectionView")
            param("Action", action)
            param("Name", name)
        }
    }

    fun logQuickPlay(gameId: Int, gameName: String) {
        viewModelScope.launch {
            val result = playRepository.logQuickPlay(gameId, gameName)
            if (result.isFailure)
                postError(result.exceptionOrNull())
            else {
                result.getOrNull()?.let {
                    if (it.play.playId != BggContract.INVALID_ID)
                        loggedPlayResult.value = Event(it)
                }
            }
        }
    }

    private fun postError(t: Throwable?) {
        errorMessage.postValue(Event(t?.localizedMessage?.ifEmpty { "Unknown error" } ?: "Unknown error"))
    }

    private fun postToastMessage(resId: Int, name: String) {
        toastMessage.value = Event(getApplication<BggApplication>().getString(resId, name))
    }

    fun createShortcut() {
        selectedViewId.value?.let { viewId ->
            viewModelScope.launch {
                viewRepository.createViewShortcut(getApplication<BggApplication>().applicationContext, viewId, selectedViewName.value.orEmpty())
            }
        }
    }
}
