package com.boardgamegeek.repository

import android.content.Context
import androidx.annotation.IntRange
import com.boardgamegeek.db.CollectionDao
import com.boardgamegeek.db.DesignerDao
import com.boardgamegeek.export.Constants.INVALID_IMAGE_ID
import com.boardgamegeek.extensions.*
import com.boardgamegeek.io.BggService
import com.boardgamegeek.io.safeApiCall
import com.boardgamegeek.mappers.mapDesignerForUpsert
import com.boardgamegeek.mappers.mapToModel
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionItem.Companion.applySort
import com.boardgamegeek.model.CollectionItem.Companion.filterBySyncedStatues
import com.boardgamegeek.model.Person
import com.boardgamegeek.model.Person.Companion.applySort
import com.boardgamegeek.model.PersonStats
import com.boardgamegeek.provider.BggContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.Date
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

class DesignerRepository(
    val context: Context,
    private val api: BggService,
    private val designerDao: DesignerDao,
    private val collectionDao: CollectionDao,
    private val imageRepository: ImageRepository,
) {
    fun loadDesignersFlow(sortBy: Person.SortType): Flow<List<Person>> {
        return designerDao.loadDesignersFlow()
            .map { list -> list.map { entity -> entity.mapToModel() }.applySort(sortBy) }
            .flowOn(Dispatchers.Default)
            .conflate()
    }

    fun loadDesignerFlow(designerId: Int): Flow<Person?> {
        return designerDao.loadDesignerFlow(designerId)
            .map { it?.mapToModel() }
            .flowOn(Dispatchers.Default)
    }

    fun loadCollectionFlow(id: Int, sortBy: CollectionItem.SortType): Flow<List<CollectionItem>> {
        return collectionDao.loadForDesignerAsLiveData(id)
            .map { list ->
                list.map { entity -> entity.mapToModel() }
                    .filter { it.deleteTimestamp == 0L && it.filterBySyncedStatues(context) }
                    .applySort(sortBy)
            }
            .flowOn(Dispatchers.Default)
            .conflate()
    }

    suspend fun deleteAll() = designerDao.deleteAll()

    suspend fun refreshMissingImages(
        @IntRange(from = 0) daysOld: Int = 14,
        @IntRange(from = 1, to = 25) limit: Int = 10,
        onProgress: ((Float) -> Unit)? = null,
    ) = withContext(Dispatchers.Default) {
        onProgress?.invoke(0.0f)
        val filteredList = designerDao.loadDesigners()
            .filter {
                it.designerThumbnailUrl.isNullOrBlank() &&
                        (it.imagesUpdatedTimestamp == null || it.imagesUpdatedTimestamp.time.isOlderThan(daysOld.days))
            }
            .sortedByDescending { it.whitmoreScore }
            .take(limit)
            .map { it.mapToModel() }

        if (filteredList.isEmpty()) {
            onProgress?.invoke(1.0f)
            return@withContext
        }

        filteredList.forEachIndexed { index, person ->
            Timber.d("Refreshing missing images for designer $person (${index + 1}/${filteredList.size})")
            onProgress?.invoke((index + 1).toFloat() / filteredList.size)
            refreshImages(person)
            delay(2.seconds)
        }
        onProgress?.invoke(1.0f)
    }

    suspend fun refreshMissingImagesForGame(gameId: Int, daysOld: Int = 14, limit: Int = 10) = withContext(Dispatchers.Default) {
        Timber.i("Refreshing up to $limit designer images from game $gameId missing for more than $daysOld days")
        designerDao.loadDesignersForGame(gameId)
            .asSequence()
            .filter {
                it.designerThumbnailUrl.isNullOrBlank() &&
                        (it.imagesUpdatedTimestamp == null || it.imagesUpdatedTimestamp.time.isOlderThan(daysOld.days))
            }
            .sortedByDescending { it.whitmoreScore }
            .take(limit.coerceIn(0, 25))
            .map { it.mapToModel() }.toList()
            .forEach {
                Timber.i("Refreshing missing images for designer $it")
                refreshImages(it)
                delay(2.seconds)
            }
    }

    suspend fun refreshDesigner(designerId: Int, age: Duration? = null) = withContext(Dispatchers.IO) {
        if (designerId == BggContract.INVALID_ID) return@withContext
        if (age != null) {
            val designer = designerDao.loadDesigner(designerId)
            if (!designer?.updatedTimestamp?.time.isOlderThan(age)) return@withContext
        }
        val timestamp = Date()
        val response = safeApiCall(context) { api.person(BggService.PersonType.DESIGNER, designerId) }
        if (response.isSuccess) {
            response.getOrNull()?.mapToModel(designerId, timestamp)?.let { person ->
                val designer = designerDao.loadDesigner(person.id)
                if (designer == null) {
                    designerDao.insert(person.mapDesignerForUpsert())
                } else {
                    designerDao.update(person.mapDesignerForUpsert(designer.internalId))
                }
                refreshImages(person)
            }
        }
    }

    private suspend fun refreshImages(designer: Person) = withContext(Dispatchers.IO) {
        val updateTimestamp = Date()
        val response = safeApiCall(context) { api.person(designer.id) }
        if (response.isSuccess) {
            response.getOrNull()?.items?.firstOrNull()?.mapToModel(designer, updateTimestamp)?.let { person ->
                designerDao.updateImageUrls(designer.id, person.imageUrl, person.thumbnailUrl, person.imagesUpdatedTimestamp ?: updateTimestamp)
                val thumbnailId = person.thumbnailUrl.getImageId()
                if (thumbnailId != designer.heroImageUrl.getImageId()) {
                    Timber.d("Designer $designer's hero URL=${designer.heroImageUrl} doesn't match thumbnail ID $thumbnailId")
                    if (thumbnailId == INVALID_IMAGE_ID) {
                        Timber.d("Updating designer $designer with blank hero URL")
                        designerDao.updateHeroImageUrl(designer.id, "")
                    } else {
                        val urlMap = imageRepository.getImageUrls(thumbnailId)
                        urlMap[ImageRepository.ImageType.HERO]?.firstOrNull()?.let { heroUrl ->
                            Timber.d("Updating designer $designer with hero URL $heroUrl")
                            designerDao.updateHeroImageUrl(designer.id, heroUrl)
                        }
                    }
                }
                Timber.i("Updated images for designer $designer")
            }
        } else {
            Timber.w("Unable to refresh images for designer $designer")
        }
    }

    suspend fun calculateStats(onProgress: ((Float) -> Unit)? = null) = withContext(Dispatchers.Default) {
        onProgress?.invoke(0.0f)
        val designers = designerDao.loadDesignersWithItemCount()
            .map { it.mapToModel() }
            .sortedWith(
                compareBy<Person> { it.statsUpdatedTimestamp }
                    .thenByDescending { it.itemCount }
            )
        val maxProgress = designers.size
        if (maxProgress == 0) {
            onProgress?.invoke(1.0f)
            return@withContext
        }

        designers.forEachIndexed { i, person ->
            onProgress?.invoke(i.toFloat() / maxProgress)
            calculateStats(person.id, person.whitmoreScore)
            Timber.d("Updated stats for designer $person")
        }
        context.preferences()[PREFERENCES_KEY_STATS_CALCULATED_TIMESTAMP_DESIGNERS] = System.currentTimeMillis()
        onProgress?.invoke(1.0f)
    }

    suspend fun calculateStats(designerId: Int, whitmoreScore: Int? = null): PersonStats? = withContext(Dispatchers.Default) {
        if (designerId == BggContract.INVALID_ID) return@withContext null
        val timestamp = Date()
        val collection = collectionDao.loadForDesigner(designerId).map { it.mapToModel() }
        val stats = PersonStats.fromLinkedCollection(collection, context)
        val currentWhitmoreScore = (whitmoreScore ?: designerDao.loadDesigner(designerId)?.whitmoreScore ?: 0).coerceAtLeast(0)
        if (stats.whitmoreScore != currentWhitmoreScore) {
            designerDao.updateWhitmoreScore(designerId, stats.whitmoreScore, timestamp)
        }
        stats
    }
}