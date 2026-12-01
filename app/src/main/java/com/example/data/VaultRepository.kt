package com.example.data

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.documentfile.provider.DocumentFile
import com.example.security.VaultCryptoManager
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class VaultRepository(
  private val context: Context,
  private val dao: VaultDao,
  private val cryptoManager: VaultCryptoManager,
) {

  private val blobsDir = File(context.filesDir, "vault_blobs").apply {
    mkdirs()
    ensureNoMedia(this)
  }
  private val thumbsDir = File(context.filesDir, "vault_thumbs").apply {
    mkdirs()
    ensureNoMedia(this)
  }
  private val previewCacheDir = File(context.cacheDir, "vault_preview").apply { mkdirs() }
  private val backupWorkDir = File(context.cacheDir, "vault_backup").apply { mkdirs() }

  val allItemsFlow: Flow<List<VaultItemEntity>> = dao.observeAllItems()
  val allFoldersFlow: Flow<List<VaultFolderEntity>> = dao.observeAllFolders()

  val statsFlow: Flow<VaultStats> =
    allItemsFlow.map { items ->
      var photoCount = 0
      var videoCount = 0
      var docCount = 0
      var audioCount = 0
      var otherCount = 0
      var photoBytes = 0L
      var videoBytes = 0L
      var docBytes = 0L
      var audioBytes = 0L
      var otherBytes = 0L

      for (item in items) {
        when (item.category) {
          VaultCategory.PHOTOS.name -> {
            photoCount++
            photoBytes += item.sizeBytes
          }
          VaultCategory.VIDEOS.name -> {
            videoCount++
            videoBytes += item.sizeBytes
          }
          VaultCategory.DOCUMENTS.name -> {
            docCount++
            docBytes += item.sizeBytes
          }
          VaultCategory.AUDIO.name -> {
            audioCount++
            audioBytes += item.sizeBytes
          }
          else -> {
            otherCount++
            otherBytes += item.sizeBytes
          }
        }
      }
      VaultStats(
        photoCount = photoCount,
        videoCount = videoCount,
        documentCount = docCount,
        audioCount = audioCount,
        otherCount = otherCount,
        totalFiles = items.size,
        totalBytes = photoBytes + videoBytes + docBytes + audioBytes + otherBytes,
        photoBytes = photoBytes,
        videoBytes = videoBytes,
        documentBytes = docBytes,
        audioBytes = audioBytes,
        otherBytes = otherBytes,
      )
    }

  fun observeItemsByCategory(category: VaultCategory): Flow<List<VaultItemEntity>> =
    dao.observeItemsByCategory(category.name)

  fun observeFoldersByCategory(category: VaultCategory): Flow<List<VaultFolderEntity>> =
    dao.observeFoldersByCategory(category.name)

  suspend fun createFolder(name: String, category: VaultCategory) =
    withContext(Dispatchers.IO) {
      val trimmed = name.trim()
      if (trimmed.isEmpty()) return@withContext
      dao.insertFolder(VaultFolderEntity(name = trimmed, category = category.name))
    }

  suspend fun renameFolder(folderId: String, newName: String) =
    withContext(Dispatchers.IO) {
      val trimmed = newName.trim()
      if (trimmed.isEmpty()) return@withContext
      dao.renameFolder(folderId, trimmed, System.currentTimeMillis())
    }

  suspend fun deleteFolder(folderId: String) =
    withContext(Dispatchers.IO) {
      dao.deleteFolderSafely(folderId, System.currentTimeMillis())
    }

  suspend fun importUris(
    uris: List<Uri>,
    category: VaultCategory,
    folderId: String? = null,
  ): Int =
    withContext(Dispatchers.IO) {
      var importedCount = 0
      val resolver = context.contentResolver
      for (uri in uris) {
        try {
          val meta = queryUriMetadata(resolver, uri)
          val itemId = UUID.randomUUID().toString()
          val blobName = "${itemId}.pvblob"
          val targetBlob = File(blobsDir, blobName)

          val plainSize =
            resolver.openInputStream(uri)?.use { input ->
              cryptoManager.encryptFile(input, targetBlob)
            } ?: continue

          val effectiveCategory = inferCategoryIfGeneric(category, meta.mimeType, meta.extension)
          val thumbName = generateEncryptedThumbnailIfSupported(uri, effectiveCategory, itemId)

          val entity =
            VaultItemEntity(
              id = itemId,
              folderId = folderId,
              category = effectiveCategory.name,
              displayName = meta.displayName,
              originalExtension = meta.extension,
              mimeType = meta.mimeType,
              sizeBytes = plainSize,
              encryptedFileName = blobName,
              thumbnailFileName = thumbName,
            )
          dao.insertItem(entity)
          importedCount++
        } catch (_: Exception) {
          // Skip unreadable item while preserving already imported items
        }
      }
      importedCount
    }

  suspend fun decryptThumbnailBytes(item: VaultItemEntity): ByteArray? =
    withContext(Dispatchers.IO) {
      val thumbName = item.thumbnailFileName ?: return@withContext null
      val thumbFile = File(thumbsDir, thumbName)
      if (!thumbFile.exists()) return@withContext null
      runCatching { cryptoManager.decryptBytes(thumbFile.readBytes()) }.getOrNull()
    }

  suspend fun decryptToByteArray(item: VaultItemEntity): ByteArray =
    withContext(Dispatchers.IO) {
      val blobFile = File(blobsDir, item.encryptedFileName)
      cryptoManager.decryptToByteArray(blobFile)
    }

  suspend fun decryptToTempPreviewFile(item: VaultItemEntity): File =
    withContext(Dispatchers.IO) {
      previewCacheDir.mkdirs()
      val ext = item.originalExtension.ifBlank { "bin" }
      val tempFile = File(previewCacheDir, "preview_${item.id}.$ext")
      val blobFile = File(blobsDir, item.encryptedFileName)
      FileOutputStream(tempFile).use { fos ->
        cryptoManager.decryptFile(blobFile, fos)
      }
      tempFile
    }

  fun clearPreviewCache() {
    runCatching {
      previewCacheDir.listFiles()?.forEach { it.delete() }
      backupWorkDir.listFiles()?.forEach { it.delete() }
    }
  }

  suspend fun renameItem(itemId: String, newName: String) =
    withContext(Dispatchers.IO) {
      val trimmed = newName.trim()
      if (trimmed.isEmpty()) return@withContext
      dao.renameItem(itemId, trimmed, System.currentTimeMillis())
    }

  suspend fun moveItemToFolder(itemId: String, folderId: String?) =
    withContext(Dispatchers.IO) {
      dao.moveItemToFolder(itemId, folderId, System.currentTimeMillis())
    }

  suspend fun deleteItems(itemIds: List<String>) =
    withContext(Dispatchers.IO) {
      for (id in itemIds) {
        val item = dao.getItemById(id) ?: continue
        File(blobsDir, item.encryptedFileName).delete()
        item.thumbnailFileName?.let { File(thumbsDir, it).delete() }
        dao.deleteItemById(id)
      }
    }

  suspend fun exportItemToUri(item: VaultItemEntity, targetUri: Uri): Boolean =
    withContext(Dispatchers.IO) {
      runCatching {
        val blobFile = File(blobsDir, item.encryptedFileName)
        context.contentResolver.openOutputStream(targetUri)?.use { out ->
          cryptoManager.decryptFile(blobFile, out)
        } ?: return@withContext false
        true
      }.getOrDefault(false)
    }

  suspend fun exportItemsToDirectoryUri(items: List<VaultItemEntity>, treeUri: Uri): Int =
    withContext(Dispatchers.IO) {
      val tree = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext 0
      var exported = 0
      for (item in items) {
        runCatching {
          val fileName = buildExportFileName(item)
          val docFile = tree.createFile(item.mimeType.ifBlank { "application/octet-stream" }, fileName)
            ?: return@runCatching
          val blobFile = File(blobsDir, item.encryptedFileName)
          context.contentResolver.openOutputStream(docFile.uri)?.use { out ->
            cryptoManager.decryptFile(blobFile, out)
          }
          exported++
        }
      }
      exported
    }

  suspend fun createEncryptedBackup(targetUri: Uri, passphrase: String): Int =
    withContext(Dispatchers.IO) {
      backupWorkDir.mkdirs()
      val tempZip = File(backupWorkDir, "backup_${UUID.randomUUID()}.zip")
      try {
        val folders = dao.getAllFoldersOnce()
        val items = dao.getAllItemsOnce()

        val manifest = JSONObject().apply {
          put("version", 1)
          put("createdAt", System.currentTimeMillis())
          put(
            "folders",
            JSONArray().apply {
              folders.forEach { f ->
                put(
                  JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("category", f.category)
                    put("createdAt", f.createdAt)
                    put("updatedAt", f.updatedAt)
                  }
                )
              }
            },
          )
          put(
            "items",
            JSONArray().apply {
              items.forEach { i ->
                put(
                  JSONObject().apply {
                    put("id", i.id)
                    put("folderId", i.folderId)
                    put("category", i.category)
                    put("displayName", i.displayName)
                    put("originalExtension", i.originalExtension)
                    put("mimeType", i.mimeType)
                    put("sizeBytes", i.sizeBytes)
                    put("createdAt", i.createdAt)
                    put("updatedAt", i.updatedAt)
                  }
                )
              }
            },
          )
        }

        ZipOutputStream(FileOutputStream(tempZip)).use { zos ->
          zos.putNextEntry(ZipEntry("manifest.json"))
          zos.write(manifest.toString().toByteArray(Charsets.UTF_8))
          zos.closeEntry()

          for (item in items) {
            val blob = File(blobsDir, item.encryptedFileName)
            if (blob.exists()) {
              zos.putNextEntry(ZipEntry("payloads/${item.id}"))
              cryptoManager.decryptFile(blob, zos)
              zos.closeEntry()
            }
          }
        }

        FileInputStream(tempZip).use { fis ->
          context.contentResolver.openOutputStream(targetUri)?.use { out ->
            cryptoManager.encryptFileWithPassphrase(fis, out, passphrase)
          } ?: error("Cannot open backup destination")
        }
        items.size
      } finally {
        tempZip.delete()
      }
    }

  suspend fun restoreFromEncryptedBackup(sourceUri: Uri, passphrase: String): Int =
    withContext(Dispatchers.IO) {
      backupWorkDir.mkdirs()
      val tempZip = File(backupWorkDir, "restore_${UUID.randomUUID()}.zip")
      try {
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
          FileOutputStream(tempZip).use { out ->
            cryptoManager.decryptFileWithPassphrase(input, out, passphrase)
          }
        } ?: error("Cannot open backup file")

        var manifestJson: JSONObject? = null
        val extractedPayloads = mutableMapOf<String, File>()

        ZipInputStream(FileInputStream(tempZip)).use { zis ->
          var entry = zis.nextEntry
          while (entry != null) {
            if (entry.name == "manifest.json") {
              val bytes = zis.readBytes()
              manifestJson = JSONObject(String(bytes, Charsets.UTF_8))
            } else if (entry.name.startsWith("payloads/")) {
              val itemId = entry.name.removePrefix("payloads/")
              val tempPayload = File(backupWorkDir, "p_${UUID.randomUUID()}")
              FileOutputStream(tempPayload).use { fos ->
                zis.copyTo(fos)
              }
              extractedPayloads[itemId] = tempPayload
            }
            zis.closeEntry()
            entry = zis.nextEntry
          }
        }

        val manifest = manifestJson ?: error("Missing manifest")
        val existingFolderIds = dao.getAllFoldersOnce().map { it.id }.toSet()
        val existingItemIds = dao.getAllItemsOnce().map { it.id }.toSet()

        val folderArray = manifest.optJSONArray("folders") ?: JSONArray()
        for (idx in 0 until folderArray.length()) {
          val obj = folderArray.getJSONObject(idx)
          val id = obj.getString("id")
          if (id !in existingFolderIds) {
            dao.insertFolder(
              VaultFolderEntity(
                id = id,
                name = obj.getString("name"),
                category = obj.getString("category"),
                createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
              )
            )
          }
        }

        val itemArray = manifest.optJSONArray("items") ?: JSONArray()
        var restoredCount = 0
        for (idx in 0 until itemArray.length()) {
          val obj = itemArray.getJSONObject(idx)
          val oldId = obj.getString("id")
          val payloadFile = extractedPayloads[oldId] ?: continue
          val targetId = if (oldId in existingItemIds) UUID.randomUUID().toString() else oldId
          val blobName = "${targetId}.pvblob"
          val targetBlob = File(blobsDir, blobName)

          val plainSize =
            FileInputStream(payloadFile).use { fis ->
              cryptoManager.encryptFile(fis, targetBlob)
            }

          val categoryStr = obj.getString("category")
          val category =
            runCatching { VaultCategory.valueOf(categoryStr) }.getOrDefault(VaultCategory.OTHER)
          val thumbName = generateEncryptedThumbnailFromFile(payloadFile, category, targetId)

          val folderIdRaw = if (obj.isNull("folderId")) null else obj.optString("folderId")
          dao.insertItem(
            VaultItemEntity(
              id = targetId,
              folderId = folderIdRaw?.takeIf { it.isNotBlank() },
              category = category.name,
              displayName = obj.getString("displayName"),
              originalExtension = obj.optString("originalExtension", ""),
              mimeType = obj.optString("mimeType", "application/octet-stream"),
              sizeBytes = plainSize,
              encryptedFileName = blobName,
              thumbnailFileName = thumbName,
              createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
              updatedAt = System.currentTimeMillis(),
            )
          )
          restoredCount++
          payloadFile.delete()
        }
        extractedPayloads.values.forEach { it.delete() }
        restoredCount
      } finally {
        tempZip.delete()
      }
    }

  fun getAvailableDeviceBytes(): Long {
    return runCatching {
      val stat = StatFs(context.filesDir.absolutePath)
      stat.availableBytes
    }.getOrDefault(0L)
  }

  fun buildExportFileName(item: VaultItemEntity): String {
    val ext = item.originalExtension.trim()
    return if (ext.isNotEmpty() && !item.displayName.lowercase(Locale.US).endsWith(".$ext")) {
      "${item.displayName}.$ext"
    } else {
      item.displayName
    }
  }

  private fun generateEncryptedThumbnailIfSupported(
    uri: Uri,
    category: VaultCategory,
    itemId: String,
  ): String? {
    if (category != VaultCategory.PHOTOS && category != VaultCategory.VIDEOS) return null
    return runCatching {
      val thumbBytes =
        if (category == VaultCategory.PHOTOS) {
          context.contentResolver.openInputStream(uri)?.use { stream ->
            decodeScaledBitmapBytes(stream)
          }
        } else {
          val retriever = MediaMetadataRetriever()
          try {
            retriever.setDataSource(context, uri)
            val frame = retriever.getFrameAtTime(0L)
            frame?.let { compressBitmap(scaleBitmap(it, 360)) }
          } finally {
            retriever.release()
          }
        }
      if (thumbBytes != null && thumbBytes.isNotEmpty()) {
        val name = "${itemId}.pvthumb"
        File(thumbsDir, name).writeBytes(cryptoManager.encryptBytes(thumbBytes))
        name
      } else {
        null
      }
    }.getOrNull()
  }

  private fun generateEncryptedThumbnailFromFile(
    plainFile: File,
    category: VaultCategory,
    itemId: String,
  ): String? {
    if (category != VaultCategory.PHOTOS && category != VaultCategory.VIDEOS) return null
    return runCatching {
      val thumbBytes =
        if (category == VaultCategory.PHOTOS) {
          FileInputStream(plainFile).use { decodeScaledBitmapBytes(it) }
        } else {
          val retriever = MediaMetadataRetriever()
          try {
            retriever.setDataSource(plainFile.absolutePath)
            retriever.getFrameAtTime(0L)?.let { compressBitmap(scaleBitmap(it, 360)) }
          } finally {
            retriever.release()
          }
        }
      if (thumbBytes != null && thumbBytes.isNotEmpty()) {
        val name = "${itemId}.pvthumb"
        File(thumbsDir, name).writeBytes(cryptoManager.encryptBytes(thumbBytes))
        name
      } else {
        null
      }
    }.getOrNull()
  }

  private fun decodeScaledBitmapBytes(input: java.io.InputStream): ByteArray? {
    val raw = input.readBytes()
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
    var sample = 1
    while (bounds.outWidth / sample > 400 || bounds.outHeight / sample > 400) {
      sample *= 2
    }
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = BitmapFactory.decodeByteArray(raw, 0, raw.size, opts) ?: return null
    val scaled = scaleBitmap(bmp, 360)
    return compressBitmap(scaled)
  }

  private fun scaleBitmap(source: Bitmap, maxDim: Int): Bitmap {
    val w = source.width
    val h = source.height
    if (w <= maxDim && h <= maxDim) return source
    val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
    val nw = (w * ratio).toInt().coerceAtLeast(1)
    val nh = (h * ratio).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(source, nw, nh, true)
  }

  private fun compressBitmap(bitmap: Bitmap): ByteArray {
    val baos = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, 82, baos)
    return baos.toByteArray()
  }

  private fun queryUriMetadata(resolver: ContentResolver, uri: Uri): UriMetadata {
    var displayName: String? = null
    if (uri.scheme == ContentResolver.SCHEME_CONTENT) {
      resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (idx >= 0) displayName = cursor.getString(idx)
        }
      }
    }
    val rawName =
      displayName?.takeIf { it.isNotBlank() }
        ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        ?: "vault_item_${System.currentTimeMillis()}"
    val extFromName = rawName.substringAfterLast('.', "").lowercase(Locale.US)
    val mime =
      resolver.getType(uri)
        ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(extFromName)
        ?: "application/octet-stream"
    val extFromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime).orEmpty()
    val finalExt =
      if (extFromName.isNotBlank() && extFromName != rawName.lowercase(Locale.US)) extFromName
      else extFromMime
    val cleanTitle =
      if (finalExt.isNotBlank() && rawName.lowercase(Locale.US).endsWith(".$finalExt")) {
        rawName.dropLast(finalExt.length + 1)
      } else {
        rawName
      }
    return UriMetadata(
      displayName = cleanTitle.ifBlank { "Item" },
      extension = finalExt,
      mimeType = mime,
    )
  }

  private fun inferCategoryIfGeneric(
    requested: VaultCategory,
    mimeType: String,
    ext: String,
  ): VaultCategory {
    if (requested != VaultCategory.OTHER) return requested
    val lowerMime = mimeType.lowercase(Locale.US)
    val lowerExt = ext.lowercase(Locale.US)
    return when {
      lowerMime.startsWith("image/") -> VaultCategory.PHOTOS
      lowerMime.startsWith("video/") -> VaultCategory.VIDEOS
      lowerMime.startsWith("audio/") -> VaultCategory.AUDIO
      lowerExt in setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "csv", "rtf") ->
        VaultCategory.DOCUMENTS
      else -> VaultCategory.OTHER
    }
  }

  private fun ensureNoMedia(dir: File) {
    val noMedia = File(dir, ".nomedia")
    if (!noMedia.exists()) {
      runCatching { noMedia.createNewFile() }
    }
  }

  private data class UriMetadata(
    val displayName: String,
    val extension: String,
    val mimeType: String,
  )

  companion object {
    fun formatFileSize(bytes: Long): String {
      if (bytes < 1024L) return "$bytes B"
      val kb = bytes / 1024.0
      if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
      val mb = kb / 1024.0
      if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb)
      val gb = mb / 1024.0
      return String.format(Locale.US, "%.2f GB", gb)
    }
  }
}
