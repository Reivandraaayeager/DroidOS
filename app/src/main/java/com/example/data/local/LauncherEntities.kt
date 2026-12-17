package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "home_items",
    indices = [Index(value = ["containerType", "pageIndex", "positionIndex"])]
)
data class HomeItemEntity(
    @PrimaryKey val id: String,
    val containerType: String, // "PAGE" or "DOCK"
    val pageIndex: Int,
    val positionIndex: Int,
    val itemType: String, // "APP" or "FOLDER"
    val packageName: String? = null,
    val activityName: String? = null,
    val userSerialNumber: Long = 0L,
    val label: String
)

@Entity(
    tableName = "folder_children",
    indices = [Index(value = ["folderId", "positionIndex"])]
)
data class FolderChildEntity(
    @PrimaryKey val id: String,
    val folderId: String,
    val packageName: String,
    val activityName: String,
    val userSerialNumber: Long = 0L,
    val label: String,
    val positionIndex: Int
)

object ContainerType {
    const val PAGE = "PAGE"
    const val DOCK = "DOCK"
}

object ItemType {
    const val APP = "APP"
    const val FOLDER = "FOLDER"
}
