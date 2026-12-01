package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

enum class VaultCategory {
  PHOTOS,
  VIDEOS,
  DOCUMENTS,
  AUDIO,
  OTHER,
}

enum class SortOrder {
  DATE_DESC,
  DATE_ASC,
  NAME_ASC,
  NAME_DESC,
  TYPE_ASC,
  SIZE_DESC,
}

@Entity(tableName = "vault_folders")
data class VaultFolderEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val name: String,
  val category: String,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "vault_items")
data class VaultItemEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val folderId: String? = null,
  val category: String,
  val displayName: String,
  val originalExtension: String,
  val mimeType: String,
  val sizeBytes: Long,
  val encryptedFileName: String,
  val thumbnailFileName: String? = null,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

data class VaultStats(
  val photoCount: Int = 0,
  val videoCount: Int = 0,
  val documentCount: Int = 0,
  val audioCount: Int = 0,
  val otherCount: Int = 0,
  val totalFiles: Int = 0,
  val totalBytes: Long = 0L,
  val photoBytes: Long = 0L,
  val videoBytes: Long = 0L,
  val documentBytes: Long = 0L,
  val audioBytes: Long = 0L,
  val otherBytes: Long = 0L,
)
