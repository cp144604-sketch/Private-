package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultDao {

  @Query("SELECT * FROM vault_items ORDER BY createdAt DESC")
  fun observeAllItems(): Flow<List<VaultItemEntity>>

  @Query("SELECT * FROM vault_items WHERE category = :category ORDER BY createdAt DESC")
  fun observeItemsByCategory(category: String): Flow<List<VaultItemEntity>>

  @Query("SELECT * FROM vault_items WHERE id = :id LIMIT 1")
  suspend fun getItemById(id: String): VaultItemEntity?

  @Query("SELECT * FROM vault_items")
  suspend fun getAllItemsOnce(): List<VaultItemEntity>

  @Query("SELECT * FROM vault_folders ORDER BY name ASC")
  fun observeAllFolders(): Flow<List<VaultFolderEntity>>

  @Query("SELECT * FROM vault_folders WHERE category = :category ORDER BY name ASC")
  fun observeFoldersByCategory(category: String): Flow<List<VaultFolderEntity>>

  @Query("SELECT * FROM vault_folders")
  suspend fun getAllFoldersOnce(): List<VaultFolderEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertItem(item: VaultItemEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFolder(folder: VaultFolderEntity)

  @Query("UPDATE vault_items SET displayName = :newName, updatedAt = :updatedAt WHERE id = :id")
  suspend fun renameItem(id: String, newName: String, updatedAt: Long)

  @Query("UPDATE vault_items SET folderId = :folderId, updatedAt = :updatedAt WHERE id = :id")
  suspend fun moveItemToFolder(id: String, folderId: String?, updatedAt: Long)

  @Query("DELETE FROM vault_items WHERE id = :id")
  suspend fun deleteItemById(id: String)

  @Query("UPDATE vault_folders SET name = :newName, updatedAt = :updatedAt WHERE id = :id")
  suspend fun renameFolder(id: String, newName: String, updatedAt: Long)

  @Query("UPDATE vault_items SET folderId = NULL, updatedAt = :updatedAt WHERE folderId = :folderId")
  suspend fun detachItemsFromFolder(folderId: String, updatedAt: Long)

  @Query("DELETE FROM vault_folders WHERE id = :id")
  suspend fun deleteFolderById(id: String)

  @Transaction
  suspend fun deleteFolderSafely(folderId: String, updatedAt: Long) {
    detachItemsFromFolder(folderId, updatedAt)
    deleteFolderById(folderId)
  }
}
