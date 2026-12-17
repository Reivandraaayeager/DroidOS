package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface LauncherDao {

    @Query("SELECT * FROM home_items ORDER BY containerType ASC, pageIndex ASC, positionIndex ASC")
    fun observeHomeItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM folder_children ORDER BY folderId ASC, positionIndex ASC")
    fun observeFolderChildren(): Flow<List<FolderChildEntity>>

    @Query("SELECT * FROM home_items")
    suspend fun getAllHomeItemsOnce(): List<HomeItemEntity>

    @Query("SELECT * FROM folder_children")
    suspend fun getAllFolderChildrenOnce(): List<FolderChildEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeItems(items: List<HomeItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHomeItem(item: HomeItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderChildren(children: List<FolderChildEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolderChild(child: FolderChildEntity)

    @Query("DELETE FROM home_items WHERE id = :id")
    suspend fun deleteHomeItemById(id: String)

    @Query("DELETE FROM folder_children WHERE id = :id")
    suspend fun deleteFolderChildById(id: String)

    @Query("DELETE FROM folder_children WHERE folderId = :folderId")
    suspend fun deleteChildrenByFolderId(folderId: String)

    @Query("UPDATE home_items SET label = :newTitle WHERE id = :folderId")
    suspend fun renameFolder(folderId: String, newTitle: String)

    @Query("DELETE FROM home_items")
    suspend fun clearHomeItems()

    @Query("DELETE FROM folder_children")
    suspend fun clearFolderChildren()

    @Transaction
    suspend fun replaceEntireLayout(
        homeItems: List<HomeItemEntity>,
        folderChildren: List<FolderChildEntity>
    ) {
        clearHomeItems()
        clearFolderChildren()
        if (homeItems.isNotEmpty()) insertHomeItems(homeItems)
        if (folderChildren.isNotEmpty()) insertFolderChildren(folderChildren)
    }

    @Query("SELECT * FROM app_overrides")
    fun observeAppOverrides(): Flow<List<AppOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAppOverride(override: AppOverrideEntity)

    @Query("DELETE FROM app_overrides WHERE uniqueKey = :uniqueKey")
    suspend fun deleteAppOverride(uniqueKey: String)

    @Query("SELECT * FROM hidden_apps ORDER BY hiddenAtMillis DESC")
    fun observeHiddenApps(): Flow<List<HiddenAppEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHiddenApp(entity: HiddenAppEntity)

    @Query("DELETE FROM hidden_apps WHERE uniqueKey = :uniqueKey")
    suspend fun deleteHiddenApp(uniqueKey: String)
}
