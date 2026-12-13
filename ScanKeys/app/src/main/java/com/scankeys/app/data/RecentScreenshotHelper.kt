package com.scankeys.app.data

import android.Manifest
import android.content.ClipDescription
import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Lightweight UI model representing a freshly captured system screenshot.
 */
data class RecentScreenshot(
    val id: Long,
    val contentUri: Uri,
    val thumbnail: ImageBitmap?
)

/**
 * Queries recent screenshots from MediaStore and commits them cleanly into
 * image-supporting editors via FileProvider + InputConnectionCompat.commitContent.
 */
object RecentScreenshotHelper {

    private const val RECENCY_WINDOW_SECONDS = 120L
    private const val THUMBNAIL_TARGET_PX = 64
    private const val MAX_SCAN_ROWS = 20
    private const val SHARED_DIR_NAME = "shared_screenshots"
    private const val SHARED_FILE_NAME = "latest_screenshot.png"

    fun requiredMediaPermissions(): Array<String> {
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED
            )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> arrayOf(
                Manifest.permission.READ_MEDIA_IMAGES
            )
            else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
    }

    fun hasMediaPermission(context: Context): Boolean {
        return requiredMediaPermissions().any { permission ->
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun acceptsImages(editorInfo: EditorInfo?): Boolean {
        if (editorInfo == null) return false
        return EditorInfoCompat.getContentMimeTypes(editorInfo).any { mime ->
            ClipDescription.compareMimeTypes("image/png", mime) ||
                ClipDescription.compareMimeTypes("image/jpeg", mime) ||
                ClipDescription.compareMimeTypes(mime, "image/*")
        }
    }

    /**
     * Finds the newest screenshot added within the last 120 seconds, returning null
     * if none exists or if the newest screenshot matches [lastHandledId].
     */
    suspend fun findRecentScreenshot(
        context: Context,
        lastHandledId: Long
    ): RecentScreenshot? = withContext(Dispatchers.IO) {
        if (!hasMediaPermission(context)) return@withContext null

        val cutoffSeconds = (System.currentTimeMillis() / 1000L) - RECENCY_WINDOW_SECONDS
        val resolver = context.contentResolver
        val isQOrHigher = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

        val projection = if (isQOrHigher) {
            arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME,
                MediaStore.Images.Media.RELATIVE_PATH
            )
        } else {
            arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DATE_ADDED,
                MediaStore.Images.Media.BUCKET_DISPLAY_NAME
            )
        }

        val selection = "${MediaStore.Images.Media.DATE_ADDED} >= ?"
        val selectionArgs = arrayOf(cutoffSeconds.toString())
        val sortOrder = "${MediaStore.Images.Media.DATE_ADDED} DESC"

        val matched = runCatching {
            resolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val bucketCol = cursor.getColumnIndex(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)
                val relativePathCol = if (isQOrHigher) {
                    cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                } else {
                    -1
                }

                var scanned = 0
                var newestPair: Pair<Long, Uri>? = null
                while (cursor.moveToNext() && scanned < MAX_SCAN_ROWS) {
                    scanned++
                    val bucket = if (bucketCol >= 0) cursor.getString(bucketCol).orEmpty() else ""
                    val relPath = if (relativePathCol >= 0) cursor.getString(relativePathCol).orEmpty() else ""
                    val isScreenshot = bucket.contains("screenshot", ignoreCase = true) ||
                        relPath.contains("screenshot", ignoreCase = true)
                    if (isScreenshot) {
                        val id = cursor.getLong(idCol)
                        val uri = ContentUris.withAppendedId(
                            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                            id
                        )
                        newestPair = id to uri
                        break
                    }
                }
                newestPair
            }
        }.getOrNull() ?: return@withContext null

        val (screenshotId, contentUri) = matched
        if (screenshotId == lastHandledId) return@withContext null

        val thumbnail = decodeThumbnail(resolver, contentUri)
        RecentScreenshot(
            id = screenshotId,
            contentUri = contentUri,
            thumbnail = thumbnail
        )
    }

    /**
     * Copies [screenshotUri] to FileProvider-exposed cache storage and commits it
     * via InputConnectionCompat.commitContent with temporary URI read permission.
     */
    suspend fun commitScreenshot(
        context: Context,
        inputConnection: InputConnection?,
        editorInfo: EditorInfo?,
        screenshotUri: Uri
    ): Boolean {
        if (inputConnection == null || editorInfo == null) return false
        if (!acceptsImages(editorInfo)) return false

        val contentUri = withContext(Dispatchers.IO) {
            copyToShareableFile(context, screenshotUri)
        } ?: return false

        val description = ClipDescription("Screenshot", arrayOf("image/png"))
        val inputContentInfo = InputContentInfoCompat(contentUri, description, null)

        return runCatching {
            InputConnectionCompat.commitContent(
                inputConnection,
                editorInfo,
                inputContentInfo,
                InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION,
                null
            )
        }.getOrDefault(false)
    }

    private fun copyToShareableFile(context: Context, sourceUri: Uri): Uri? {
        return runCatching {
            val shareDir = File(context.cacheDir, SHARED_DIR_NAME).apply { mkdirs() }
            val outFile = File(shareDir, SHARED_FILE_NAME)
            val copied = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                    true
                }
            } ?: false
            if (!copied || !outFile.exists() || outFile.length() == 0L) return null
            val authority = "${context.packageName}.fileprovider"
            FileProvider.getUriForFile(context, authority, outFile)
        }.getOrNull()
    }

    private fun decodeThumbnail(resolver: ContentResolver, contentUri: Uri): ImageBitmap? {
        return runCatching {
            val boundsOptions = BitmapFactory.Options().apply {
                inJustDecodeBounds = true
            }
            resolver.openInputStream(contentUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOptions)
            }
            if (boundsOptions.outWidth <= 0 || boundsOptions.outHeight <= 0) return null

            val sampleOptions = BitmapFactory.Options().apply {
                inSampleSize = calculateInSampleSize(
                    width = boundsOptions.outWidth,
                    height = boundsOptions.outHeight,
                    reqWidth = THUMBNAIL_TARGET_PX,
                    reqHeight = THUMBNAIL_TARGET_PX
                )
            }
            resolver.openInputStream(contentUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, sampleOptions)?.asImageBitmap()
            }
        }.getOrNull()
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (height > reqHeight || width > reqWidth) {
            val halfHeight = height / 2
            val halfWidth = width / 2
            while ((halfHeight / inSampleSize) >= reqHeight &&
                (halfWidth / inSampleSize) >= reqWidth
            ) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}
