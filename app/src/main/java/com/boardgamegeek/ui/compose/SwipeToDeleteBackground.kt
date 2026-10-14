package com.boardgamegeek.ui.compose

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun SwipeToDeleteBackground() {
    val isDark = isSystemInDarkTheme()
    val backgroundColor = if (isDark) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.error
    val iconColor = if (isDark) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onError

    Box(
        Modifier
            .fillMaxSize()
            .background(backgroundColor)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Icon(
            painter = painterResource(R.drawable.delete_24px),
            contentDescription = stringResource(R.string.delete),
            tint = iconColor,
        )
    }
}

@Preview(widthDp = 200, heightDp = 64)
@Preview(widthDp = 200, heightDp = 64, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun SwipeToDeleteBackgroundPreview() {
    BggAppTheme {
        SwipeToDeleteBackground()
    }
}
