package com.boardgamegeek.mappers

import com.boardgamegeek.db.model.CollectionViewEntity
import com.boardgamegeek.db.model.CollectionViewFilterEntity
import com.boardgamegeek.export.model.CollectionViewFilterForExport
import com.boardgamegeek.export.model.CollectionViewForExport
import com.boardgamegeek.filterer.CollectionFilterer
import com.boardgamegeek.filterer.CollectionFiltererFactory
import com.boardgamegeek.model.CollectionView
import com.boardgamegeek.provider.BggContract
import com.boardgamegeek.sorter.CollectionSorterFactory

fun CollectionViewEntity.mapToModel(filters: List<CollectionViewFilterEntity>? = null): CollectionView {
    return CollectionView(
        id = id,
        name = name.orEmpty(),
        sortType = CollectionSorterFactory.findByType(sortType),
        count = selectedCount ?: 0,
        timestamp = selectedTimestamp ?: 0L,
        starred = starred == true,
        filters = filters?.let { list ->
            list.mapNotNull {
                it.type?.let { type ->
                    CollectionFiltererFactory().create(type, it.data.orEmpty())
                }
            }
        }
    )
}

fun CollectionView.mapForExport() = CollectionViewForExport(
    name = this.name,
    sortType = this.sortType.key,
    starred = this.starred,
    filters = this.filters?.map { CollectionViewFilterForExport(it.type.key, it.deflate()) }.orEmpty(),
)

fun CollectionViewForExport.mapToModel(): CollectionView {
    return CollectionView(
        id = BggContract.INVALID_ID,
        name = name,
        sortType = CollectionSorterFactory.findByType(sortType),
        count = 0,
        timestamp = 0L,
        starred = starred,
        filters = filters.mapNotNull { filter ->
            CollectionFiltererFactory().create(filter.type, filter.data)
        }
    )
}

fun CollectionView.mapToEntity() = CollectionViewEntity(
    id = if (id == BggContract.INVALID_ID) 0 else id,
    name = name,
    sortType = sortType.key,
    selectedCount = count,
    selectedTimestamp = timestamp,
    starred = starred,
)

fun CollectionFilterer.mapToEntity(viewId: Int) = CollectionViewFilterEntity(
    id = 0, // This works because filters are always deleted and re-crated on upsert
    viewId = viewId,
    type = type.key,
    data = deflate(),
)
