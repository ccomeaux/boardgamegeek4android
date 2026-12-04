package com.boardgamegeek.ui

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.palette.graphics.Palette
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.boardgamegeek.extensions.startActivity
import com.boardgamegeek.ui.compose.BggLoadingIndicator
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint
import me.saket.telephoto.zoomable.coil3.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import timber.log.Timber

@AndroidEntryPoint
class ImageActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val imageUrl = intent.getStringExtra(KEY_IMAGE_URL)
        if (imageUrl.isNullOrBlank()) {
            Timber.w("Received an empty imageUrl")
            finish()
            return
        }

        val cacheKey = intent.getStringExtra(KEY_CACHE_KEY)
        val gameName = intent.getStringExtra(KEY_GAME_NAME)

        if (savedInstanceState == null) {
            Firebase.analytics.logEvent(FirebaseAnalytics.Event.VIEW_ITEM) {
                param(FirebaseAnalytics.Param.CONTENT_TYPE, "Image")
                param(FirebaseAnalytics.Param.ITEM_ID, imageUrl.toUri().lastPathSegment.orEmpty())
            }
        }

        setContent {
            ImageScreen(imageUrl, cacheKey, gameName)
        }
    }

    companion object {
        private const val KEY_IMAGE_URL = "IMAGE_URL"
        private const val KEY_CACHE_KEY = "CACHE_KEY"
        private const val KEY_GAME_NAME = "GAME_NAME"
        private const val ANIMATION_DURATION = 500

        fun start(context: Context, imageUrl: String?, cacheKey: String? = null, gameName: String? = null) {
            if (imageUrl.isNullOrBlank()) {
                Timber.w("Missing the required image URL.")
                return
            }
            context.startActivity<ImageActivity>(
                KEY_IMAGE_URL to imageUrl,
                KEY_CACHE_KEY to cacheKey,
                KEY_GAME_NAME to gameName,
            )
        }
    }

    @Composable
    private fun ImageScreen(imageUrl: String, cacheKey: String? = null, contentDescription: String? = null) {
        val defaultBackgroundColor = Color.Transparent
        var backgroundColor by remember { mutableStateOf(defaultBackgroundColor) }
        val animatedBackgroundColor by animateColorAsState(
            targetValue = backgroundColor,
            animationSpec = tween(
                durationMillis = ANIMATION_DURATION,
                easing = LinearEasing,
            ),
            label = "Background Color"
        )

        val context = LocalContext.current
        val request = remember(imageUrl, cacheKey) {
            ImageRequest.Builder(context)
                .data(imageUrl)
                .allowHardware(false)
                .placeholderMemoryCacheKey(cacheKey)
                .crossfade(ANIMATION_DURATION)
                .listener(
                    onSuccess = { _, result ->
                        val bitmap = result.image.toBitmap()
                        Palette.Builder(bitmap).generate { palette ->
                            val swatch = palette?.run {
                                darkMutedSwatch ?: darkVibrantSwatch ?: mutedSwatch
                            }
                            backgroundColor = swatch?.rgb?.let { Color(it) } ?: defaultBackgroundColor
                        }
                        Timber.d("Successfully loaded image: $imageUrl")
                    },
                    onError = { _, _ ->
                        Timber.w("Failed to load image: $imageUrl")
                    },
                )
                .build()
        }

        val imageState = rememberZoomableImageState()
        val showLoadingIndicator = !imageState.isImageDisplayed

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(animatedBackgroundColor),
            contentAlignment = Alignment.Center,
        ) {
            ZoomableAsyncImage(
                model = request,
                contentDescription = contentDescription,
                state = imageState,
                modifier = Modifier.fillMaxSize()
            )
            AnimatedVisibility(visible = showLoadingIndicator) {
                BggLoadingIndicator()
            }
        }
    }
}
