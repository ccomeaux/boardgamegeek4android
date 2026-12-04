@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.boardgamegeek.ui.game

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.extensions.*
import com.boardgamegeek.provider.BggContract
import com.boardgamegeek.ui.theme.BggAppTheme

@Composable
fun GameLinksScreen(
    gameId: Int,
    gameName: String,
    modifier: Modifier = Modifier,
    iconColor: Int = Color.Transparent.toArgb(),
) {
    val context = LocalContext.current
    val defaultColor = LocalContentColor.current
    val tint = remember(iconColor) {
        if (iconColor == Color.Transparent.toArgb()) defaultColor else Color(iconColor)
    }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (gameId != BggContract.INVALID_ID) {
            LinkButton(
                textResId = R.string.link_geekbuddy_analysis,
                icon = painterResource(R.drawable.geekbuddy_24px),
                tint = tint,
                onClick = { context.linkToBgg("geekbuddy/analyze/thing", gameId) },
            )
            LinkButton(
                textResId = R.string.link_bgg,
                icon = painterResource(R.drawable.open_in_browser_24px),
                tint = tint,
                onClick = { context.linkBgg(gameId) },
            )
        }
        if (gameName.isNotBlank()) {
            Text(
                text = stringResource(R.string.title_acquire),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 24.dp, bottom = 4.dp),
                color = tint,
            )
            LinkButton(
                textResId = R.string.link_bg_prices,
                icon = painterResource(R.drawable.shopping_cart_24px),
                tint = tint,
                onClick = { context.linkBgPrices(gameName) },
            )
            val amazonIcon = painterResource(R.drawable.amazon_24px)
            listOf(
                R.string.link_amazon to LINK_AMAZON_COM,
                R.string.link_amazon_uk to LINK_AMAZON_UK,
                R.string.link_amazon_de to LINK_AMAZON_DE
            ).forEach { (resId, region) ->
                LinkButton(
                    textResId = resId,
                    icon = amazonIcon,
                    tint = tint,
                    onClick = { context.linkAmazon(gameName, region) },
                )
            }
            LinkButton(
                textResId = R.string.link_ebay,
                icon = painterResource(R.drawable.ebay_24px),
                tint = tint,
                onClick = { context.linkEbay(gameName) },
            )
        }
    }
}

@Composable
private fun LinkButton(
    textResId: Int,
    icon: Painter,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
) {
    val size = ButtonDefaults.MediumContainerHeight
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(size),
        shape = ButtonDefaults.shapesFor(size).shape,
        contentPadding = ButtonDefaults.contentPaddingFor(size, true),
    ) {
        Icon(
            icon,
            contentDescription = null,
            modifier = Modifier.size(ButtonDefaults.iconSizeFor(size)),
            tint = tint,
        )
        Spacer(Modifier.size(ButtonDefaults.iconSpacingFor(size)))
        Text(
            stringResource(textResId),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun GameLinksScreenPreview() {
    BggAppTheme {
        GameLinksScreen(13, "Terra Mystica", iconColor = -14667640)
    }
}