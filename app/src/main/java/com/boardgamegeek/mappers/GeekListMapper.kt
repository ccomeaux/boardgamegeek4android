package com.boardgamegeek.mappers

import com.boardgamegeek.extensions.toMillis
import com.boardgamegeek.io.model.GeekListCommentRemote
import com.boardgamegeek.io.model.GeekListEntry
import com.boardgamegeek.io.model.GeekListItemRemote
import com.boardgamegeek.io.model.GeekListResponse
import com.boardgamegeek.model.GeekList
import com.boardgamegeek.model.GeekListComment
import com.boardgamegeek.model.GeekListItem
import com.boardgamegeek.provider.BggContract
import java.text.SimpleDateFormat
import java.util.Locale

fun GeekListResponse.mapToModel(): GeekList {
    val dateFormat = SimpleDateFormat(DATE_PATTERN, Locale.US)
    return GeekList(
        id = id,
        title = title.orEmpty().trim(),
        username = username.orEmpty(),
        description = description.orEmpty().trim(),
        numberOfItems = numitems.toIntOrNull() ?: 0,
        numberOfThumbs = thumbs.toIntOrNull() ?: 0,
        postTicks = postdate.toMillis(dateFormat),
        editTicks = editdate.toMillis(dateFormat),
        items = items?.map { it.mapToModel() }.orEmpty(),
        comments = comments.mapToModel()
    )
}

fun GeekListEntry.mapToModel(): GeekList {
    val id = if (this.href.isEmpty()) {
        BggContract.INVALID_ID
    } else {
        this.href.substring(
            this.href.indexOf("/geeklist/") + 10,
            this.href.lastIndexOf("/"),
        ).toIntOrNull() ?: BggContract.INVALID_ID
    }
    return GeekList(
        id = id,
        title = this.title.orEmpty().trim(),
        username = this.username.orEmpty().trim(),
        numberOfItems = this.numitems,
        numberOfThumbs = this.numpositive
    )
}

private fun GeekListItemRemote.mapToModel(): GeekListItem {
    val dateFormat = SimpleDateFormat(DATE_PATTERN, Locale.US)
    return GeekListItem(
        id = this.id.toLongOrNull() ?: BggContract.INVALID_ID.toLong(),
        objectId = this.objectid.toIntOrNull() ?: BggContract.INVALID_ID,
        objectName = this.objectname.orEmpty(),
        objectType = mapObjectType(this.objecttype.orEmpty(), this.subtype.orEmpty()),
        imageId = this.imageid.toIntOrNull() ?: 0,
        username = this.username.orEmpty(),
        body = this.body.orEmpty(),
        numberOfThumbs = this.thumbs.toIntOrNull() ?: 0,
        postDateTime = this.postdate.toMillis(dateFormat),
        editDateTime = this.editdate.toMillis(dateFormat),
        comments = this.comments.mapToModel()
    )
}

private fun mapObjectType(objectType: String, subtype: String): GeekListItem.ObjectType {
    return GeekListItem.ObjectType.entries.find { it.type == objectType && it.subtype == subtype }
        ?: GeekListItem.ObjectType.entries.find { it.type == objectType && it.subtype.isEmpty() }
        ?: GeekListItem.ObjectType.Unknown
}

private fun GeekListCommentRemote.mapToModel(): GeekListComment {
    val dateFormat = SimpleDateFormat(DATE_PATTERN, Locale.US)
    return GeekListComment(
        postDate = this.postdate.toMillis(dateFormat),
        editDate = this.editdate.toMillis(dateFormat),
        numberOfThumbs = this.thumbs.toIntOrNull() ?: 0,
        username = this.username.orEmpty(),
        content = this.content.orEmpty().trim()
    )
}

private fun List<GeekListCommentRemote>?.mapToModel() = this?.map { it.mapToModel() }.orEmpty()

private const val DATE_PATTERN = "EEE, dd MMM yyyy HH:mm:ss Z"
