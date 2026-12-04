@file:OptIn(ExperimentalCoilApi::class)

package com.boardgamegeek.ui.compose

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.palette.graphics.Palette
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImage
import coil3.compose.useExistingImageAsPlaceholder
import coil3.memory.MemoryCache
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import com.boardgamegeek.R
import com.boardgamegeek.extensions.asWishListPriority
import com.boardgamegeek.extensions.formatList
import com.boardgamegeek.extensions.formatTimestamp
import com.boardgamegeek.model.CollectionItem
import com.boardgamegeek.model.CollectionStatus
import com.boardgamegeek.ui.ImageActivity
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.util.XmlApiMarkupConverter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.seconds

@Composable
fun GameCollectionItemScreen(
    item: CollectionItem?,
    isEditMode: Boolean,
    isRefreshing: Boolean,
    iconColorInt: Int?,
    thumbnailUrl: String?,
    heroImageUrl: String?,
    contentPadding: PaddingValues = PaddingValues(),
    onRefresh: () -> Unit,
    onEditStatus: (CollectionStatus) -> Unit,
    onEditComment: () -> Unit,
    onEditPrivateComment: (String) -> Unit,
    onEditWishlistPriority: (Int) -> Unit,
    onEditWishlistComment: (String) -> Unit,
    onEditCondition: (String) -> Unit,
    onEditWantParts: (String) -> Unit,
    onEditHasParts: (String) -> Unit,
    onEditPrivateInfo: (CollectionItem) -> Unit,
    onEditRating: (Double) -> Unit,
    onPaletteGenerated: (Palette) -> Unit,
) {
    val iconColor = iconColorInt?.let { Color(it) } ?: MaterialTheme.colorScheme.primary

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        enabled = !isEditMode,
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
    ) {
        if (item == null) {
            if (isRefreshing) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(R.string.invalid_collection_status),
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
        } else {
            GameCollectionItemContent(
                item = item,
                isEditMode = isEditMode,
                iconColor = iconColor,
                thumbnailUrl = thumbnailUrl,
                heroImageUrl = heroImageUrl,
                onEditStatus = onEditStatus,
                onEditRating = onEditRating,
                onEditComment = onEditComment,
                onEditPrivateComment = { onEditPrivateComment(item.privateComment) },
                onEditWishlistPriority = onEditWishlistPriority,
                onEditWishlistComment = { onEditWishlistComment(item.wishListComment) },
                onEditCondition = { onEditCondition(item.conditionText) },
                onEditWantParts = { onEditWantParts(item.wantPartsList) },
                onEditHasParts = { onEditHasParts(item.hasPartsList) },
                onEditPrivateInfo = { onEditPrivateInfo(item) },
                onPaletteGenerated = onPaletteGenerated,
            )
        }
    }
}

@Composable
private fun GameCollectionItemContent(
    item: CollectionItem,
    isEditMode: Boolean,
    iconColor: Color,
    thumbnailUrl: String? = null,
    heroImageUrl: String? = null,
    contentPadding: PaddingValues = PaddingValues(),
    onEditStatus: (CollectionStatus) -> Unit = { },
    onEditRating: (Double) -> Unit = {},
    onEditComment: () -> Unit = {},
    onEditPrivateComment: () -> Unit = {},
    onEditWishlistPriority: (Int) -> Unit = {},
    onEditWishlistComment: () -> Unit = {},
    onEditCondition: () -> Unit = {},
    onEditWantParts: () -> Unit = {},
    onEditHasParts: () -> Unit = {},
    onEditPrivateInfo: () -> Unit = {},
    onPaletteGenerated: (Palette) -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val context = LocalContext.current
        val coroutineScope = rememberCoroutineScope()
        var memoryCacheKey by remember { mutableStateOf<MemoryCache.Key?>(null) }
        val imageUrl = remember(item, heroImageUrl, thumbnailUrl) {
            item.robustHeroImageUrl.ifBlank { heroImageUrl }?.ifBlank { thumbnailUrl } ?: thumbnailUrl
        }
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(imageUrl)
                .useExistingImageAsPlaceholder(true)
                .crossfade(true)
                .allowHardware(false)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            error = painterResource(id = R.drawable.thumbnail_image_empty),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 128.dp)
                .clip(MaterialTheme.shapes.medium)
                .clickable {
                    ImageActivity.start(
                        context,
                        item.imageUrl,
                        memoryCacheKey?.key,
                        item.collectionName
                    )
                },
            onSuccess = { state ->
                memoryCacheKey = state.result.memoryCacheKey
                coroutineScope.launch {
                    val palette = withContext(Dispatchers.Default) {
                        Palette.from(state.result.image.toBitmap()).generate()
                    }
                    onPaletteGenerated(palette)
                }
            }
        )
        MainSection(item, isEditMode, iconColor, onEditStatus, onEditRating, onEditComment)
        PrivateInfoSection(item, isEditMode, iconColor, onEditPrivateInfo, onEditPrivateComment)
        WishlistSection(item, isEditMode, iconColor, onEditStatus, onEditWishlistPriority, onEditWishlistComment)
        TradeSection(item, isEditMode, iconColor, onEditStatus, onEditCondition, onEditWantParts, onEditHasParts)
        FooterSection(item)
    }
}

@Composable
private fun MainSection(
    item: CollectionItem,
    isEditMode: Boolean,
    headerColor: Color,
    onUpdateStatuses: (CollectionStatus) -> Unit,
    onEditRating: (Double) -> Unit,
    onEditComment: () -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                if (isEditMode) {
                    StatusEditContainer(item, onUpdateStatuses, modifier = Modifier.weight(1f))
                } else {
                    val statusOwn = stringResource(R.string.collection_status_own)
                    val statusPrevOwned = stringResource(R.string.collection_status_prev_owned)
                    val statusWantToBuy = stringResource(R.string.collection_status_want_to_buy)
                    val statusWantToPlay = stringResource(R.string.collection_status_want_to_play)
                    val statusPreordered = stringResource(R.string.collection_status_preordered)
                    val statusPlayed = stringResource(R.string.played)

                    val statusDescription = remember(item, statusOwn, statusPrevOwned, statusWantToBuy, statusWantToPlay, statusPreordered, statusPlayed) {
                        val descriptions = buildList {
                            if (item.own) add(statusOwn)
                            if (item.previouslyOwned) add(statusPrevOwned)
                            if (item.wantToBuy) add(statusWantToBuy)
                            if (item.wantToPlay) add(statusWantToPlay)
                            if (item.preOrdered) add(statusPreordered)
                        }
                        if (descriptions.isEmpty() && item.numberOfPlays > 0) {
                            statusPlayed
                        } else descriptions.formatList()
                    }

                    if (statusDescription.isNotEmpty()) {
                        Text(
                            text = statusDescription,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }
                }

                if (isEditMode || item.rating > 0.0) {
                    Rating(
                        rating = item.rating,
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .clickable(enabled = isEditMode) {
                                onEditRating(item.rating)
                            }
                    )
                }
            }
            TextEditor(
                header = stringResource(R.string.comment),
                content = item.comment,
                timestamp = item.commentDirtyTimestamp,
                headerColor = headerColor,
                isEditMode = isEditMode,
                onClick = onEditComment,
            )
        }
    }
}

@Composable
private fun StatusEditContainer(
    item: CollectionItem,
    onUpdateStatus: (CollectionStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        StatusCheckbox(stringResource(R.string.collection_status_want_to_buy), item.statuses.first.contains(CollectionStatus.WantToBuy)) {
            onUpdateStatus(CollectionStatus.WantToBuy)
        }
        StatusCheckbox(stringResource(R.string.collection_status_preordered), item.statuses.first.contains(CollectionStatus.Preordered)) {
            onUpdateStatus(CollectionStatus.Preordered)
        }
        StatusCheckbox(stringResource(R.string.collection_status_own), item.statuses.first.contains(CollectionStatus.Own)) {
            onUpdateStatus(CollectionStatus.Own)
        }
        StatusCheckbox(stringResource(R.string.collection_status_want_to_play), item.statuses.first.contains(CollectionStatus.WantToPlay)) {
            onUpdateStatus(CollectionStatus.WantToPlay)
        }
        StatusCheckbox(stringResource(R.string.collection_status_prev_owned), item.statuses.first.contains(CollectionStatus.PreviouslyOwned)) {
            onUpdateStatus(CollectionStatus.PreviouslyOwned)
        }
    }
}

@Composable
private fun StatusCheckbox(
    label: String,
    checked: Boolean,
    onUpdate: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(48.dp)
            .selectable(
                selected = checked,
                onClick = onUpdate,
                role = Role.Checkbox
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = null)
        Spacer(Modifier.size(16.dp))
        Text(text = label)
    }
}

@Composable
private fun PrivateInfoSection(
    item: CollectionItem,
    isEditMode: Boolean,
    headerColor: Color,
    onEditPrivateInfo: () -> Unit,
    onEditPrivateComment: () -> Unit,
) {
    val context = LocalContext.current
    val hasPrivateInfo = item.hasPrivateInfo()

    if (isEditMode || hasPrivateInfo) {
        ElevatedCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SectionHeader(stringResource(R.string.private_info), headerColor)

                val privateInfoDescription = item.getPrivateInfo(context).toString()
                if (isEditMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (hasPrivateInfo) {
                            Text(privateInfoDescription, modifier = Modifier.weight(1f))
                        } else {
                            Text(text = stringResource(R.string.edit), modifier = Modifier.weight(1f))
                        }
                        FilledTonalIconButton(onClick = onEditPrivateInfo) {
                            Icon(painterResource(R.drawable.edit_24px), contentDescription = null)
                        }
                    }
                } else {
                    Text(privateInfoDescription)
                }

                TextEditor(
                    header = stringResource(R.string.private_comment),
                    content = item.privateComment,
                    timestamp = item.privateInfoDirtyTimestamp,
                    headerColor = headerColor,
                    isEditMode = isEditMode,
                    onClick = onEditPrivateComment
                )
            }
        }
    }
}

@Composable
private fun WishlistSection(
    item: CollectionItem,
    isEditMode: Boolean,
    headerColor: Color,
    onToggleStatus: (CollectionStatus) -> Unit,
    onEditWishlistPriority: (Int) -> Unit,
    onEditWishlistComment: () -> Unit
) {
    if (isEditMode || item.wishList) {
        ElevatedCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionHeader(stringResource(R.string.wishlist), headerColor)

                if (isEditMode) {
                    WishlistEdit(item, onToggleStatus, onEditWishlistPriority)
                } else if (item.wishList) {
                    Text(item.wishListPriority.asWishListPriority(LocalContext.current))
                }

                TextEditor(
                    header = stringResource(R.string.wishlist_comment),
                    content = item.wishListComment,
                    timestamp = item.wishListCommentDirtyTimestamp,
                    headerColor = headerColor,
                    isEditMode = isEditMode,
                    onClick = onEditWishlistComment
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WishlistEdit(
    item: CollectionItem,
    onToggleStatus: (CollectionStatus) -> Unit,
    onUpdateWishlistPriority: (Int) -> Unit = {},
) {
    val priorities = stringArrayResource(R.array.wishlist_priority_finite)

    Column {
        StatusCheckbox(stringResource(R.string.collection_status_wishlist), item.statuses.first.contains(CollectionStatus.Wishlist)) {
            onToggleStatus(CollectionStatus.Wishlist)
        }
        var isExpanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = isExpanded,
            onExpandedChange = { isExpanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = priorities.getOrNull(item.wishListPriority - 1) ?: priorities[2],
                onValueChange = { },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
                readOnly = true,
                enabled = item.statuses.first.contains(CollectionStatus.Wishlist),
                shape = MaterialTheme.shapes.small,
                label = { Text(stringResource(R.string.collection_sort_wishlist_priority)) },
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded) },
            )
            ExposedDropdownMenu(
                expanded = isExpanded,
                onDismissRequest = { isExpanded = false },
                modifier = Modifier.exposedDropdownSize(),
            ) {
                priorities.forEach { label ->
                    DropdownMenuItem(
                        text = { Text(text = label) },
                        onClick = {
                            onUpdateWishlistPriority(priorities.indexOf(label) + 1)
                            isExpanded = false
                        },
                        contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                    )
                }
            }
        }
    }
}

@Composable
private fun TradeSection(
    item: CollectionItem,
    isEditMode: Boolean,
    headerColor: Color,
    onUpdateStatus: (CollectionStatus) -> Unit,
    onEditCondition: () -> Unit,
    onEditWantParts: () -> Unit,
    onEditHasParts: () -> Unit,
) {
    val showTradeSection = remember(item, isEditMode) {
        isEditMode ||
                item.forTrade ||
                item.wantInTrade ||
                item.conditionText.isNotBlank() ||
                item.wantPartsList.isNotBlank() ||
                item.hasPartsList.isNotBlank()
    }

    if (showTradeSection) {
        ElevatedCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SectionHeader(stringResource(R.string.title_trade), headerColor)

                if (isEditMode) {
                    StatusCheckbox(
                        stringResource(R.string.collection_status_want_in_trade),
                        item.statuses.first.contains(CollectionStatus.WantInTrade)
                    ) {
                        onUpdateStatus(CollectionStatus.WantInTrade)
                    }
                    StatusCheckbox(stringResource(R.string.collection_status_for_trade), item.statuses.first.contains(CollectionStatus.ForTrade)) {
                        onUpdateStatus(CollectionStatus.ForTrade)
                    }
                } else {
                    val tradeStatuses = buildList {
                        if (item.forTrade) add(stringResource(R.string.collection_status_for_trade))
                        if (item.wantInTrade) add(stringResource(R.string.collection_status_want_in_trade))
                    }
                    if (tradeStatuses.isNotEmpty()) {
                        Text(tradeStatuses.formatList())
                    }
                }

                TextEditor(
                    header = stringResource(R.string.trade_condition),
                    content = item.conditionText,
                    timestamp = item.tradeConditionDirtyTimestamp,
                    headerColor = headerColor,
                    isEditMode = isEditMode,
                    onClick = onEditCondition
                )
                TextEditor(
                    header = stringResource(R.string.want_parts_list),
                    content = item.wantPartsList,
                    timestamp = item.wantPartsDirtyTimestamp,
                    headerColor = headerColor,
                    isEditMode = isEditMode,
                    onClick = onEditWantParts
                )
                TextEditor(
                    header = stringResource(R.string.has_parts_list),
                    content = item.hasPartsList,
                    timestamp = item.hasPartsDirtyTimestamp,
                    headerColor = headerColor,
                    isEditMode = isEditMode,
                    onClick = onEditHasParts
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, color: Color) {
    Text(
        text = title,
        color = color,
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun TextEditor(
    header: String,
    content: String,
    timestamp: Long = 0L,
    headerColor: Color = MaterialTheme.colorScheme.primary,
    isEditMode: Boolean,
    onClick: () -> Unit
) {
    // TODO move markup converter down a layer
    val context = LocalContext.current
    val markupConverter = remember(context) { XmlApiMarkupConverter(context) }
    val contentHtml = remember(content, markupConverter) {
        if (content.isNotBlank()) {
            AnnotatedString.fromHtml(markupConverter.toHtml(content, prewrap = false))
        } else AnnotatedString("")
    }

    if (isEditMode || content.isNotBlank() || timestamp != 0L) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = isEditMode, onClick = onClick)
                .padding(vertical = 4.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(header, color = headerColor, style = MaterialTheme.typography.titleMedium)
                if (isEditMode) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        painterResource(R.drawable.edit_24px),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = headerColor
                    )
                }
            }
            if (content.isNotBlank()) {
                Text(contentHtml, style = MaterialTheme.typography.bodyMedium)
            }
            if (timestamp != 0L) {
                Timestamp(timestamp)
            }
        }
    }
}

@Composable
private fun Timestamp(
    timestamp: Long,
    modifier: Modifier = Modifier,
    prefix: String = "",
    never: String = "",
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    val context = LocalContext.current
    var relativeTimestamp by remember(timestamp, prefix, never) {
        mutableStateOf(
            if (timestamp > 0L) {
                "$prefix ${timestamp.formatTimestamp(context, includeTime = true, isForumTimestamp = false)}".trim()
            } else never
        )
    }
    if (timestamp > 0L) {
        LaunchedEffect(timestamp, prefix) {
            while (true) {
                delay(30.seconds)
                relativeTimestamp = "$prefix ${timestamp.formatTimestamp(context, includeTime = true, isForumTimestamp = false)}".trim()
            }
        }
    }
    Text(
        text = relativeTimestamp,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        modifier = modifier,
    )
}

@Composable
private fun FooterSection(item: CollectionItem) {
    val lastModified = remember(item) {
        when {
            item.dirtyTimestamp > 0 -> item.dirtyTimestamp
            item.statusDirtyTimestamp > 0 -> item.statusDirtyTimestamp
            else -> item.lastModifiedDate
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Column(horizontalAlignment = Alignment.Start) {
            if (lastModified > 0) {
                Timestamp(lastModified, prefix = stringResource(R.string.collection_sort_last_modified))
            }
            if (item.syncTimestamp > 0) {
                Timestamp(item.syncTimestamp, prefix = stringResource(R.string.synced))
            }
        }
        if (item.collectionId != -1) {
            Text("${item.collectionId}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@PreviewLightDark
@Composable
private fun GameCollectionItemContentPreview() {
    BggAppTheme {
        Surface {
            GameCollectionItemContent(
                item = CollectionItem(
                    gameName = "Gaia Project",
                    collectionName = "Gaia Project",
                    rating = 8.5,
                    comment = "One of my favorite games!",
                    own = true,
                    wantToPlay = true,
                    wishList = true,
                    wishListPriority = 1,
                    wishListComment = "Must have expansion",
                    privateComment = "Lent to Steve",
                    conditionText = "Like new",
                    hasPartsList = "All parts",
                    wantPartsList = "",
                    lastModifiedDate = System.currentTimeMillis() - 86400000,
                    syncTimestamp = System.currentTimeMillis() - 3600000,
                    collectionId = 12345
                ),
                isEditMode = false,
                iconColor = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun GameCollectionItemContentEditPreview() {
    BggAppTheme {
        Surface {
            GameCollectionItemContent(
                item = CollectionItem(
                    gameName = "Gaia Project",
                    collectionName = "Gaia Project",
                    rating = 8.5,
                    own = true,
                    collectionId = 12345,
                    comment = "I'm editing this.",
                    commentDirtyTimestamp = 1234123412341L,
                ),
                isEditMode = true,
                iconColor = MaterialTheme.colorScheme.primary,
            )
        }
    }
}
