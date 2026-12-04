package com.boardgamegeek.util

import android.content.Context
import android.graphics.Bitmap
import androidx.annotation.MainThread
import androidx.annotation.WorkerThread
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Scale
import coil3.toBitmap
import com.boardgamegeek.extensions.ensureHttpsScheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import timber.log.Timber
import java.util.LinkedList
import java.util.Queue

class LargeIconLoader(
    private val context: Context,
    vararg urls: String,
    private val callback: Callback?
) {
    private val imageUrls: Queue<String> = LinkedList()
    private var currentImageUrl: String? = null

    private val imageLoader: ImageLoader by lazy {
        SingletonImageLoader.get(context)
    }

    init {
        imageUrls.addAll(urls)
    }

    @WorkerThread
    fun executeInBackground() {
        runBlocking {
            loadNextImage()
        }
    }

    @MainThread
    fun executeOnMainThread() {
        CoroutineScope(Dispatchers.Main.immediate).launch {
            loadNextImage()
        }
    }

    private suspend fun loadNextImage() {
        if (imageUrls.isEmpty()) {
            callback?.onFailedIconLoad()
            return
        }

        while (imageUrls.isNotEmpty()) {
            currentImageUrl = imageUrls.poll()
            if (currentImageUrl.isNullOrBlank()) {
                continue
            }

            try {
                val request = ImageRequest.Builder(context)
                    .data(currentImageUrl.ensureHttpsScheme())
                    .size(WEARABLE_ICON_SIZE, WEARABLE_ICON_SIZE)
                    .scale(Scale.FILL)
                    .allowHardware(false)
                    .build()

                val result = imageLoader.execute(request)
                if (result is SuccessResult) {
                    val bitmap = result.image.toBitmap()
                    Timber.d("Found an image at %s", currentImageUrl)
                    callback?.onSuccessfulIconLoad(bitmap)
                    return
                } else {
                    Timber.i("Didn't find an image at %s", currentImageUrl)
                }
            } catch (e: Exception) {
                Timber.i(e, "Didn't find an image at %s", currentImageUrl)
            }
        }

        Timber.d("Didn't find an image at %s", currentImageUrl)
        callback?.onFailedIconLoad()
    }

    interface Callback {
        fun onSuccessfulIconLoad(bitmap: Bitmap)

        fun onFailedIconLoad()
    }

    companion object {
        private const val WEARABLE_ICON_SIZE = 400
    }
}

