/*
 * Infomaniak SwissTransfer - Android
 * Copyright (C) 2025 Infomaniak Network SA
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.infomaniak.swisstransfer.ui.screen.newtransfer

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build.VERSION.SDK_INT
import androidx.core.net.toUri
import com.infomaniak.core.filetypes.FileType
import com.infomaniak.core.filetypes.FileType.Companion.guessFromFileName
import com.infomaniak.core.sentry.SentryLog
import com.infomaniak.core.thumbnails.ThumbnailsUtils.getLocalThumbnail
import com.infomaniak.multiplatform_swisstransfer.common.interfaces.ui.TransferUi
import com.infomaniak.swisstransfer.di.IoDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.invoke
import kotlinx.coroutines.withContext
import splitties.init.appCtx
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ThumbnailsLocalStorageImpl @Inject constructor(
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ThumbnailsLocalStorage {

    private val filesDir = appCtx.filesDir
    private val thumbnailsFolder by lazy { filesDir.resolve(THUMBNAILS_FOLDER) }
    private val ongoingThumbnailsFolder by lazy {
        filesDir.resolve("$THUMBNAILS_FOLDER/$THUMBNAILS_ONGOING_TRANSFER_FOLDER")
    }

    //region Delete
    override suspend fun removeOngoingThumbnailsFolder() = ioDispatcher {
        if (ongoingThumbnailsFolder.exists()) runCatching { ongoingThumbnailsFolder.deleteRecursively() }
    }

    override suspend fun cleanExpiredThumbnails(transfers: List<TransferUi>) {
        withContext(ioDispatcher) {
            thumbnailsFolder.listFiles()?.forEach { transferFolder ->
                if (transferFolder.name != THUMBNAILS_ONGOING_TRANSFER_FOLDER && transfers.none { it.uuid == transferFolder.name }) {
                    transferFolder.deleteRecursively()
                }
            }
        }
    }

    override suspend fun removeThumbnailForOngoingTransfer(fileName: String) {
        ioDispatcher {
            ongoingThumbnailsFolder.listFiles()?.find { fileName.contains(it.name) }?.delete()
        }
    }
    //endregion

    //region Get
    override suspend fun getThumbnailsFolderFor(transferUuid: String): Uri? {
        return resolveTransferThumbnailsFolder(transferUuid)?.toUri()
    }

    private suspend fun getOrCreateThumbnailsFolder(transferUuid: String): File? {
        return resolveTransferThumbnailsFolder(transferUuid)?.apply {
            withContext(ioDispatcher) {
                if (!exists()) mkdirs()
            }
        }
    }

    private suspend fun resolveTransferThumbnailsFolder(transferUuid: String): File? = withContext(ioDispatcher) {
        resolveContainedChild(baseDir = thumbnailsFolder, segment = transferUuid).also {
            if (it == null) SentryLog.e(TAG, "Rejected an unsafe transfer thumbnails folder name.")
        }
    }

    private suspend fun getOrCreateOngoingThumbnailsFolder() = ongoingThumbnailsFolder.apply {
        withContext(ioDispatcher) {
            if (!exists()) mkdirs()
        }
    }
    //endregion

    //region Rename
    override suspend fun renameOngoingThumbnailsFolderWith(transferUuid: String) {
        val newFolder = resolveTransferThumbnailsFolder(transferUuid) ?: return

        withContext(ioDispatcher) {
            ongoingThumbnailsFolder.renameTo(newFolder)
        }
    }
    //endregion

    //region Copy
    override suspend fun generateThumbnailFor(transferUuid: String?, fileUri: Uri, fileName: String, extension: String) {
        val targetFolder = if (transferUuid == null) {
            getOrCreateOngoingThumbnailsFolder()
        } else {
            getOrCreateThumbnailsFolder(transferUuid)
        }
        val fileToCreate = targetFolder?.let { folder ->
            withContext(ioDispatcher) {
                resolveContainedChild(baseDir = folder, segment = fileName)
            }
        }

        if (targetFolder == null || fileToCreate == null) {
            SentryLog.e(TAG, "Skipped thumbnail generation because the folder or file name was unsafe.")
            return
        }

        withContext(ioDispatcher) {
            val isVideo = guessFromFileName(extension) == FileType.VIDEO
            appCtx.getLocalThumbnail(fileUri, isVideo)?.copyTo(fileToCreate)
        }
    }

    @Suppress("DEPRECATION")
    private fun Bitmap.copyTo(outputFile: File): File? {
        val fileOutputStream = runCatching { FileOutputStream(outputFile) }.getOrNull() ?: return null
        return runCatching {
            val compressFormat = if (SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
            compress(compressFormat, 100, fileOutputStream)
            return@runCatching outputFile
        }.getOrNull().also { fileOutputStream.close() }
    }
    //endregion

    companion object {
        private val TAG = ThumbnailsLocalStorageImpl::class.java.simpleName
        private const val THUMBNAILS_FOLDER = "thumbnails"
        private const val THUMBNAILS_ONGOING_TRANSFER_FOLDER = "ongoing_transfer"
    }
}

/**
 * Resolves [segment] as a direct child of [baseDir], or returns null when it could escape it or cannot be resolved.
 */
internal fun resolveContainedChild(baseDir: File, segment: String): File? {
    if (segment.isBlank() || segment == "." || segment == ".." || '/' in segment || '\\' in segment) return null
    return try {
        val child = baseDir.resolve(segment)
        child.takeIf { it.canonicalFile.parentFile == baseDir.canonicalFile }
    } catch (_: IOException) {
        null
    }
}
