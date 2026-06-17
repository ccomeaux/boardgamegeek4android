package com.boardgamegeek.ui.compose

import androidx.compose.foundation.background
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

@Composable
fun SwipeToDeleteBackground() {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.error)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Icon(
            painterResource(R.drawable.delete_24px),
            contentDescription = stringResource(R.string.delete),
            tint = MaterialTheme.colorScheme.onError,
        )
    }
}

@Preview(widthDp = 200, heightDp = 64)
@Composable
private fun SwipeToDeleteBackgroundPreview() {
    SwipeToDeleteBackground()
}
