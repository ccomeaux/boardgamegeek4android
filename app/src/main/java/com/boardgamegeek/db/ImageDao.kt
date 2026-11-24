package com.boardgamegeek.db

import android.content.Context
import com.boardgamegeek.util.FileUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.IOException

class ImageDao(private val context: Context) {
    suspend fun deleteFile(avatarFileName: String, type: FileUtils.Type) = withContext(Dispatchers.IO) {
        val file = if (avatarFileName.isBlank()) null
        else File(FileUtils.generateContentPath(context, type), avatarFileName)
        if (file?.exists() == true) {
            if (file.delete()) 1 else 0
        } else 0
    }

    suspend fun deleteAvatars() = withContext(Dispatchers.IO) {
        try {
            FileUtils.deleteContents(FileUtils.generateContentPath(context, FileUtils.Type.AVATARS))
        } catch (e: IOException) {
            Timber.e(e, "Couldn't delete avatars")
            0
        }
    }

    suspend fun deleteThumbnails() = withContext(Dispatchers.IO) {
        try {
            FileUtils.deleteContents(FileUtils.generateContentPath(context, FileUtils.Type.THUMBNAILS))
        } catch (e: IOException) {
            Timber.e(e, "Couldn't delete thumbnails")
            0
        }
    }
}
