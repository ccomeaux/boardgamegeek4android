package com.boardgamegeek.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import coil3.ImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.size.Scale
import com.boardgamegeek.db.ImageDao
import com.boardgamegeek.io.GeekdoApi
import com.boardgamegeek.io.safeApiCall
import com.boardgamegeek.util.FileUtils
import com.boardgamegeek.util.RemoteConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import timber.log.Timber
import java.io.File

class ImageRepository(
    val context: Context,
    private val geekdoApi: GeekdoApi,
) {
    private val imageDao = ImageDao(context)

    /** Get a bitmap for the given URL, either from disk or from the network. */
    suspend fun fetchThumbnail(thumbnailUrl: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (thumbnailUrl == null)
            null
        else
            FileUtils.getFile(context, FileUtils.Type.THUMBNAILS, thumbnailUrl)?.let { file ->
                if (file.exists()) {
                    BitmapFactory.decodeFile(file.absolutePath)
                } else {
                    saveImagePermanently(context, thumbnailUrl, file.path.toString())
                    BitmapFactory.decodeFile(file.absolutePath)
                }
            }
    }

    suspend fun saveImagePermanently(
        context: Context,
        imageUrl: String,
        fileName: String
    ) = withContext(Dispatchers.IO) {
        val imageLoader = ImageLoader.Builder(context).build()

        // 1. Ensure the image is downloaded and cached on disk
        val request = ImageRequest.Builder(context)
            .data(imageUrl)
            .size(48) // this doesn't appear to do anything to the image that is cached
            .scale(Scale.FILL)
            .diskCachePolicy(CachePolicy.ENABLED)
            .build()

        val result = imageLoader.execute(request)
        if (result !is SuccessResult) return@withContext

        // 2. Open the snapshot from Coil's disk cache using the cache key
        val cacheKey = result.diskCacheKey ?: imageUrl
        val snapshot = imageLoader.diskCache?.openSnapshot(cacheKey) ?: return@withContext

        // 3. Copy the cached file to permanent internal storage (filesDir)
        snapshot.use { snap ->
            FileSystem.SYSTEM.copy(snap.data, File(fileName).toOkioPath())
        }
    }

    enum class ImageType {
        THUMBNAIL,
        HERO,
    }

    /***
     * Based on the image ID, returns a list of URLs that could be a valid thumbnail or hero image, in order of validity.
     */
    suspend fun getImageUrls(imageId: Int): Map<ImageType, List<String>> {
        val fallbackList = if (imageId > 0) {
            val imageUrlPrefix = "https://cf.geekdo-images.com/images/pic"
            listOf("$imageUrlPrefix$imageId.jpg", "$imageUrlPrefix$imageId.png")
        } else emptyList()

        val urls = fetchImageUrls(imageId)
        val list = urls.mapValues { it.value + fallbackList }
        Timber.d(list.toString())
        return list
    }

    private suspend fun fetchImageUrls(imageId: Int): Map<ImageType, List<String>> = withContext(Dispatchers.IO) {
        if (imageId > 0 && RemoteConfig.getBoolean(RemoteConfig.KEY_FETCH_IMAGE_WITH_API)) {
            val result = safeApiCall(context) { geekdoApi.image(imageId) }
            if (result.isSuccess) {
                result.getOrNull()?.let {
                    return@withContext mapOf(
                        ImageType.THUMBNAIL to listOf(it.images.small.url),
                        ImageType.HERO to listOf(it.images.medium.url, it.images.small.url),
                    )
                }
            } else {
                result.exceptionOrNull()?.let {
                    Timber.w(it, "Couldn't resolve image ID $imageId")
                }
            }
        }
        emptyMap()
    }

    suspend fun deleteAll() = withContext(Dispatchers.IO) {
        imageDao.deleteThumbnails()
        imageDao.deleteAvatars()
    }

    suspend fun deleteThumbnail(fileName: String) = withContext(Dispatchers.IO) {
        imageDao.deleteFile(fileName, FileUtils.Type.THUMBNAILS)
    }
}
