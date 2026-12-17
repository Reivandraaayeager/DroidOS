package com.example.data.repository

import com.example.data.local.AppOverrideEntity
import com.example.data.local.ContainerType
import com.example.data.local.FolderChildEntity
import com.example.data.local.HiddenAppEntity
import com.example.data.local.ItemType
import com.example.data.local.LauncherDao
import com.example.data.local.HomeItemEntity
import com.example.domain.model.AppCategory
import com.example.domain.model.AppCustomization
import com.example.domain.model.CustomIconType
import com.example.domain.model.FolderAppItem
import com.example.domain.model.GridPreset
import com.example.domain.model.HomeItem
import com.example.domain.model.HomePage
import com.example.domain.model.InstalledApp
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

data class PersistedLayout(
    val pages: List<HomePage>,
    val dockItems: List<HomeItem.AppShortcut>
)

class LayoutRepository(private val dao: LauncherDao) {

    fun observeLayout(gridPresetFlow: Flow<GridPreset>): Flow<PersistedLayout> {
        return combine(
            dao.observeHomeItems(),
            dao.observeFolderChildren(),
            gridPresetFlow
        ) { homeEntities, childEntities, _ ->
            val childrenByFolder = childEntities
                .groupBy { it.folderId }
                .mapValues { (_, list) ->
                    list.sortedBy { it.positionIndex }.map { entity ->
                        FolderAppItem(
                            id = entity.id,
                            folderId = entity.folderId,
                            packageName = entity.packageName,
                            activityName = entity.activityName,
                            userSerialNumber = entity.userSerialNumber,
                            label = entity.label,
                            positionIndex = entity.positionIndex
                        )
                    }
                }

            val dock = homeEntities
                .filter { it.containerType == ContainerType.DOCK && it.itemType == ItemType.APP }
                .sortedBy { it.positionIndex }
                .take(MAX_DOCK_ITEMS)
                .mapNotNull { it.toAppShortcut() }

            val pageItems = homeEntities.filter { it.containerType == ContainerType.PAGE }
            val maxPage = pageItems.maxOfOrNull { it.pageIndex } ?: 0
            val pages = (0..maxOf(0, maxPage)).map { pIdx ->
                val itemsOnPage = pageItems
                    .filter { it.pageIndex == pIdx }
                    .sortedBy { it.positionIndex }
                    .mapNotNull { entity ->
                        when (entity.itemType) {
                            ItemType.APP -> entity.toAppShortcut()
                            ItemType.FOLDER -> HomeItem.AppFolder(
                                id = entity.id,
                                positionIndex = entity.positionIndex,
                                label = entity.label,
                                children = childrenByFolder[entity.id].orEmpty()
                            )
                            else -> null
                        }
                    }
                HomePage(pageIndex = pIdx, items = itemsOnPage)
            }

            PersistedLayout(pages = pages, dockItems = dock)
        }
    }

    fun observeAppCustomizations(): Flow<Map<String, AppCustomization>> {
        return dao.observeAppOverrides().map { list ->
            list.associate { entity ->
                val iconType = entity.customIconType?.let { typeStr ->
                    CustomIconType.entries.firstOrNull { it.name == typeStr }
                }
                entity.uniqueKey to AppCustomization(
                    uniqueKey = entity.uniqueKey,
                    customLabel = entity.customLabel,
                    customIconType = iconType,
                    customIconValue = entity.customIconValue
                )
            }
        }
    }

    fun observeHiddenAppKeys(): Flow<Set<String>> {
        return dao.observeHiddenApps().map { list -> list.map { it.uniqueKey }.toSet() }
    }

    suspend fun saveAppCustomization(
        uniqueKey: String,
        customLabel: String?,
        customIconType: CustomIconType?,
        customIconValue: String?,
        defaultSystemLabel: String
    ) {
        val trimmedLabel = customLabel?.trim()?.takeIf { it.isNotEmpty() && it != defaultSystemLabel }
        if (trimmedLabel == null && customIconType == null) {
            dao.deleteAppOverride(uniqueKey)
        } else {
            dao.upsertAppOverride(
                AppOverrideEntity(
                    uniqueKey = uniqueKey,
                    customLabel = trimmedLabel,
                    customIconType = customIconType?.name,
                    customIconValue = customIconValue
                )
            )
        }

        val targetLabel = trimmedLabel ?: defaultSystemLabel
        val parts = uniqueKey.split("/", "@")
        if (parts.size == 3) {
            val pkg = parts[0]
            val act = parts[1]
            val serial = parts[2].toLongOrNull() ?: 0L

            val allHome = dao.getAllHomeItemsOnce().map { item ->
                if (item.itemType == ItemType.APP &&
                    item.packageName == pkg &&
                    item.activityName == act &&
                    item.userSerialNumber == serial
                ) {
                    item.copy(label = targetLabel)
                } else {
                    item
                }
            }
            val allChildren = dao.getAllFolderChildrenOnce().map { child ->
                if (child.packageName == pkg &&
                    child.activityName == act &&
                    child.userSerialNumber == serial
                ) {
                    child.copy(label = targetLabel)
                } else {
                    child
                }
            }
            dao.replaceEntireLayout(allHome, allChildren)
        }
    }

    suspend fun hideApp(uniqueKey: String) {
        dao.insertHiddenApp(HiddenAppEntity(uniqueKey = uniqueKey))
        val allHome = dao.getAllHomeItemsOnce()
        val allChildren = dao.getAllFolderChildrenOnce()

        val remainingChildren = allChildren.filter {
            "${it.packageName}/${it.activityName}@${it.userSerialNumber}" != uniqueKey
        }
        val remainingHome = allHome.filterNot {
            it.itemType == ItemType.APP &&
                "${it.packageName}/${it.activityName}@${it.userSerialNumber}" == uniqueKey
        }.toMutableList()

        // Collapse folders with 0 or 1 remaining apps
        val groupedKids = remainingChildren.groupBy { it.folderId }.toMutableMap()
        val cleanedHome = mutableListOf<HomeItemEntity>()
        for (item in remainingHome) {
            if (item.itemType == ItemType.FOLDER) {
                val kids = groupedKids[item.id].orEmpty().sortedBy { it.positionIndex }
                when {
                    kids.isEmpty() -> Unit
                    kids.size == 1 -> {
                        val sole = kids.first()
                        cleanedHome.add(
                            item.copy(
                                itemType = ItemType.APP,
                                packageName = sole.packageName,
                                activityName = sole.activityName,
                                userSerialNumber = sole.userSerialNumber,
                                label = sole.label
                            )
                        )
                        groupedKids.remove(item.id)
                    }
                    else -> cleanedHome.add(item)
                }
            } else {
                cleanedHome.add(item)
            }
        }

        // Reindex affected pages and dock cleanly
        var finalHome = reindexContainer(cleanedHome, ContainerType.DOCK, 0)
        val distinctPages = finalHome
            .filter { it.containerType == ContainerType.PAGE }
            .map { it.pageIndex }
            .distinct()
        for (p in distinctPages) {
            finalHome = reindexContainer(finalHome, ContainerType.PAGE, p)
        }

        dao.replaceEntireLayout(finalHome, groupedKids.values.flatten())
    }

    suspend fun unhideApp(uniqueKey: String) {
        dao.deleteHiddenApp(uniqueKey)
    }

    suspend fun syncWithInstalledApps(
        installedApps: List<InstalledApp>,
        gridPreset: GridPreset,
        activeProfileSerials: Set<Long> = emptySet()
    ) {
        if (installedApps.isEmpty()) return

        val hiddenKeys = dao.observeHiddenApps().first().map { it.uniqueKey }.toSet()
        val overrides = dao.observeAppOverrides().first().associateBy { it.uniqueKey }
        val visibleInstalled = installedApps.filter { it.uniqueKey !in hiddenKeys }

        val existingHome = dao.getAllHomeItemsOnce()
        val existingChildren = dao.getAllFolderChildrenOnce()

        if (existingHome.isEmpty() && existingChildren.isEmpty()) {
            seedInitialLayout(visibleInstalled, gridPreset)
            return
        }

        val installedByKey = installedApps.associateBy { it.uniqueKey }
        var changed = false

        val keptChildren = mutableListOf<FolderChildEntity>()
        for (child in existingChildren) {
            val key = "${child.packageName}/${child.activityName}@${child.userSerialNumber}"
            if (key in hiddenKeys) {
                changed = true
                continue
            }
            val match = installedByKey[key]
            val profileOffline = activeProfileSerials.isNotEmpty() && child.userSerialNumber !in activeProfileSerials
            if (match != null) {
                val desiredLabel = overrides[key]?.customLabel?.takeIf { it.isNotBlank() } ?: match.label
                keptChildren.add(
                    if (child.label != desiredLabel) child.copy(label = desiredLabel) else child
                )
                if (child.label != desiredLabel) changed = true
            } else if (profileOffline) {
                keptChildren.add(child)
            } else {
                changed = true
            }
        }

        val childrenGrouped = keptChildren.groupBy { it.folderId }.toMutableMap()
        val updatedHome = mutableListOf<HomeItemEntity>()

        for (item in existingHome) {
            if (item.itemType == ItemType.APP) {
                val key = "${item.packageName}/${item.activityName}@${item.userSerialNumber}"
                if (key in hiddenKeys) {
                    changed = true
                    continue
                }
                val match = installedByKey[key]
                val profileOffline = activeProfileSerials.isNotEmpty() && item.userSerialNumber !in activeProfileSerials
                if (match != null) {
                    val desiredLabel = overrides[key]?.customLabel?.takeIf { it.isNotBlank() } ?: match.label
                    updatedHome.add(
                        if (item.label != desiredLabel) item.copy(label = desiredLabel) else item
                    )
                    if (item.label != desiredLabel) changed = true
                } else if (profileOffline) {
                    updatedHome.add(item)
                } else {
                    changed = true
                }
            } else if (item.itemType == ItemType.FOLDER) {
                val kids = childrenGrouped[item.id].orEmpty().sortedBy { it.positionIndex }
                when {
                    kids.isEmpty() -> {
                        changed = true
                    }
                    kids.size == 1 -> {
                        val sole = kids.first()
                        updatedHome.add(
                            HomeItemEntity(
                                id = item.id,
                                containerType = item.containerType,
                                pageIndex = item.pageIndex,
                                positionIndex = item.positionIndex,
                                itemType = ItemType.APP,
                                packageName = sole.packageName,
                                activityName = sole.activityName,
                                userSerialNumber = sole.userSerialNumber,
                                label = sole.label
                            )
                        )
                        childrenGrouped.remove(item.id)
                        changed = true
                    }
                    else -> {
                        updatedHome.add(item)
                    }
                }
            }
        }

        val finalChildren = childrenGrouped.values.flatten()
        if (changed) {
            dao.replaceEntireLayout(updatedHome, finalChildren)
        }
    }

    suspend fun addNewlyInstalledApps(
        newApps: List<InstalledApp>,
        gridPreset: GridPreset
    ) {
        if (newApps.isEmpty()) return
        val existingHome = dao.getAllHomeItemsOnce().toMutableList()
        val existingChildren = dao.getAllFolderChildrenOnce()

        val presentKeys = buildSet {
            existingHome.filter { it.itemType == ItemType.APP }.forEach {
                add("${it.packageName}/${it.activityName}@${it.userSerialNumber}")
            }
            existingChildren.forEach {
                add("${it.packageName}/${it.activityName}@${it.userSerialNumber}")
            }
        }

        val toAdd = newApps.filter { it.uniqueKey !in presentKeys }
        if (toAdd.isEmpty()) return

        for (app in toAdd) {
            val targetPage = findLastOrNewPageSlot(existingHome, gridPreset)
            existingHome.add(
                HomeItemEntity(
                    id = UUID.randomUUID().toString(),
                    containerType = ContainerType.PAGE,
                    pageIndex = targetPage.first,
                    positionIndex = targetPage.second,
                    itemType = ItemType.APP,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    userSerialNumber = app.userSerialNumber,
                    label = app.label
                )
            )
        }
        dao.insertHomeItems(existingHome)
    }

    suspend fun addAppToHome(app: InstalledApp, gridPreset: GridPreset) {
        addNewlyInstalledApps(listOf(app), gridPreset)
    }

    suspend fun duplicateShortcutToHome(app: InstalledApp, gridPreset: GridPreset) {
        val existingHome = dao.getAllHomeItemsOnce().toMutableList()
        val targetPage = findLastOrNewPageSlot(existingHome, gridPreset)
        dao.insertHomeItem(
            HomeItemEntity(
                id = UUID.randomUUID().toString(),
                containerType = ContainerType.PAGE,
                pageIndex = targetPage.first,
                positionIndex = targetPage.second,
                itemType = ItemType.APP,
                packageName = app.packageName,
                activityName = app.activityName,
                userSerialNumber = app.userSerialNumber,
                label = app.label
            )
        )
    }

    suspend fun resetLayout(installedApps: List<InstalledApp>, gridPreset: GridPreset) {
        seedInitialLayout(installedApps, gridPreset)
    }

    suspend fun reflowPagesForGrid(gridPreset: GridPreset) {
        val allHome = dao.getAllHomeItemsOnce()
        val allChildren = dao.getAllFolderChildrenOnce()
        val dockItems = allHome.filter { it.containerType == ContainerType.DOCK }
        val pageItems = allHome
            .filter { it.containerType == ContainerType.PAGE }
            .sortedWith(compareBy<HomeItemEntity> { it.pageIndex }.thenBy { it.positionIndex })

        var pageIdx = 0
        var posIdx = 0
        val reflowed = mutableListOf<HomeItemEntity>()
        for (item in pageItems) {
            val cap = pageCapacity(pageIdx, gridPreset)
            if (posIdx >= cap) {
                pageIdx++
                posIdx = 0
            }
            reflowed.add(item.copy(pageIndex = pageIdx, positionIndex = posIdx))
            posIdx++
        }
        dao.replaceEntireLayout(dockItems + reflowed, allChildren)
    }

    private suspend fun seedInitialLayout(
        installedApps: List<InstalledApp>,
        gridPreset: GridPreset
    ) {
        val dockPreferred = listOf("dialer", "phone", "messaging", "sms", "messages", "chrome", "browser", "camera")
        val chosenDock = mutableListOf<InstalledApp>()

        for (hint in dockPreferred) {
            if (chosenDock.size >= MAX_DOCK_ITEMS) break
            val match = installedApps.firstOrNull { app ->
                app !in chosenDock && (
                    app.packageName.lowercase().contains(hint) ||
                        app.label.lowercase().contains(hint)
                    )
            }
            if (match != null) chosenDock.add(match)
        }

        for (app in installedApps) {
            if (chosenDock.size >= MAX_DOCK_ITEMS) break
            if (app !in chosenDock) chosenDock.add(app)
        }

        val remaining = installedApps.filter { it !in chosenDock }
        val entities = mutableListOf<HomeItemEntity>()

        chosenDock.forEachIndexed { idx, app ->
            entities.add(
                HomeItemEntity(
                    id = UUID.randomUUID().toString(),
                    containerType = ContainerType.DOCK,
                    pageIndex = 0,
                    positionIndex = idx,
                    itemType = ItemType.APP,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    userSerialNumber = app.userSerialNumber,
                    label = app.label
                )
            )
        }

        var pageIdx = 0
        var posIdx = 0
        for (app in remaining) {
            val capacity = pageCapacity(pageIdx, gridPreset)
            if (posIdx >= capacity) {
                pageIdx++
                posIdx = 0
            }
            entities.add(
                HomeItemEntity(
                    id = UUID.randomUUID().toString(),
                    containerType = ContainerType.PAGE,
                    pageIndex = pageIdx,
                    positionIndex = posIdx,
                    itemType = ItemType.APP,
                    packageName = app.packageName,
                    activityName = app.activityName,
                    userSerialNumber = app.userSerialNumber,
                    label = app.label
                )
            )
            posIdx++
        }

        dao.replaceEntireLayout(entities, emptyList())
    }

    suspend fun removeHomeItem(itemId: String) {
        val allHome = dao.getAllHomeItemsOnce()
        val target = allHome.firstOrNull { it.id == itemId } ?: return
        val remaining = allHome.filter { it.id != itemId }
        val reindexed = reindexContainer(remaining, target.containerType, target.pageIndex)
        dao.deleteChildrenByFolderId(itemId)
        val children = dao.getAllFolderChildrenOnce().filter { it.folderId != itemId }
        dao.replaceEntireLayout(reindexed, children)
    }

    suspend fun moveItemToPosition(
        itemId: String,
        targetContainer: String,
        targetPageIndex: Int,
        targetPositionIndex: Int,
        gridPreset: GridPreset
    ) {
        val allHome = dao.getAllHomeItemsOnce().toMutableList()
        val allChildren = dao.getAllFolderChildrenOnce()
        val moving = allHome.firstOrNull { it.id == itemId } ?: return

        if (targetContainer == ContainerType.DOCK && moving.itemType == ItemType.FOLDER) {
            // Folders are not pinned to the 4-app dock; keep on page
            return
        }

        val sourceContainer = moving.containerType
        val sourcePage = moving.pageIndex

        // If moving into dock and dock already has 4 items (and source wasn't dock), swap with target slot!
        if (targetContainer == ContainerType.DOCK && sourceContainer != ContainerType.DOCK) {
            val dockItems = allHome.filter { it.containerType == ContainerType.DOCK }.sortedBy { it.positionIndex }
            if (dockItems.size >= MAX_DOCK_ITEMS) {
                val displaced = dockItems.getOrNull(targetPositionIndex.coerceIn(0, dockItems.lastIndex))
                    ?: dockItems.last()
                val idxMoving = allHome.indexOfFirst { it.id == moving.id }
                val idxDisplaced = allHome.indexOfFirst { it.id == displaced.id }
                allHome[idxMoving] = moving.copy(
                    containerType = ContainerType.DOCK,
                    pageIndex = 0,
                    positionIndex = displaced.positionIndex
                )
                allHome[idxDisplaced] = displaced.copy(
                    containerType = sourceContainer,
                    pageIndex = sourcePage,
                    positionIndex = moving.positionIndex
                )
                dao.replaceEntireLayout(allHome, allChildren)
                return
            }
        }

        allHome.removeAll { it.id == itemId }

        val targetList = allHome
            .filter { it.containerType == targetContainer && it.pageIndex == targetPageIndex }
            .sortedBy { it.positionIndex }
            .toMutableList()

        val clampedPos = targetPositionIndex.coerceIn(0, targetList.size)
        val updatedMoving = moving.copy(
            containerType = targetContainer,
            pageIndex = targetPageIndex,
            positionIndex = clampedPos
        )
        targetList.add(clampedPos, updatedMoving)

        // If page exceeds capacity, overflow last item to next page
        val updatedOthers = allHome.filterNot {
            it.containerType == targetContainer && it.pageIndex == targetPageIndex
        }.toMutableList()

        if (targetContainer == ContainerType.PAGE) {
            val cap = pageCapacity(targetPageIndex, gridPreset)
            if (targetList.size > cap) {
                val overflow = targetList.removeAt(targetList.lastIndex)
                val nextSlot = findNextPageFrom(targetPageIndex + 1, updatedOthers, gridPreset)
                updatedOthers.add(
                    overflow.copy(
                        containerType = ContainerType.PAGE,
                        pageIndex = nextSlot.first,
                        positionIndex = nextSlot.second
                    )
                )
            }
        }

        val reindexedTarget = targetList.mapIndexed { idx, e -> e.copy(positionIndex = idx) }
        val merged = (updatedOthers + reindexedTarget).toMutableList()
        val finalHome = if (sourceContainer != targetContainer || sourcePage != targetPageIndex) {
            reindexContainer(merged, sourceContainer, sourcePage)
        } else {
            merged
        }

        dao.replaceEntireLayout(finalHome, allChildren)
    }

    suspend fun combineIntoFolder(
        draggedItemId: String,
        targetItemId: String,
        installedAppsByKey: Map<String, InstalledApp>
    ) {
        if (draggedItemId == targetItemId) return
        val allHome = dao.getAllHomeItemsOnce().toMutableList()
        val allChildren = dao.getAllFolderChildrenOnce().toMutableList()

        val dragged = allHome.firstOrNull { it.id == draggedItemId } ?: return
        val target = allHome.firstOrNull { it.id == targetItemId } ?: return

        if (dragged.itemType != ItemType.APP) return
        if (target.containerType == ContainerType.DOCK) return

        val draggedPkg = dragged.packageName ?: return
        val draggedAct = dragged.activityName ?: return

        if (target.itemType == ItemType.FOLDER) {
            val existingKids = allChildren.filter { it.folderId == target.id }
            allChildren.add(
                FolderChildEntity(
                    id = UUID.randomUUID().toString(),
                    folderId = target.id,
                    packageName = draggedPkg,
                    activityName = draggedAct,
                    userSerialNumber = dragged.userSerialNumber,
                    label = dragged.label,
                    positionIndex = existingKids.size
                )
            )
            allHome.removeAll { it.id == draggedItemId }
            val reindexed = reindexContainer(allHome, dragged.containerType, dragged.pageIndex)
            dao.replaceEntireLayout(reindexed, allChildren)
        } else if (target.itemType == ItemType.APP) {
            val targetPkg = target.packageName ?: return
            val targetAct = target.activityName ?: return

            val folderId = UUID.randomUUID().toString()
            val draggedKey = "$draggedPkg/$draggedAct@${dragged.userSerialNumber}"
            val targetKey = "$targetPkg/$targetAct@${target.userSerialNumber}"
            val cat1 = installedAppsByKey[targetKey]?.category
            val cat2 = installedAppsByKey[draggedKey]?.category
            val folderName = if (cat1 != null && cat1 == cat2 && cat1 != AppCategory.OTHER) {
                cat1.displayName.substringBefore(" ")
            } else {
                "Folder"
            }

            val folderEntity = HomeItemEntity(
                id = folderId,
                containerType = target.containerType,
                pageIndex = target.pageIndex,
                positionIndex = target.positionIndex,
                itemType = ItemType.FOLDER,
                packageName = null,
                activityName = null,
                userSerialNumber = 0L,
                label = folderName
            )

            allHome.removeAll { it.id == draggedItemId || it.id == targetItemId }
            allHome.add(folderEntity)

            allChildren.add(
                FolderChildEntity(
                    id = UUID.randomUUID().toString(),
                    folderId = folderId,
                    packageName = targetPkg,
                    activityName = targetAct,
                    userSerialNumber = target.userSerialNumber,
                    label = target.label,
                    positionIndex = 0
                )
            )
            allChildren.add(
                FolderChildEntity(
                    id = UUID.randomUUID().toString(),
                    folderId = folderId,
                    packageName = draggedPkg,
                    activityName = draggedAct,
                    userSerialNumber = dragged.userSerialNumber,
                    label = dragged.label,
                    positionIndex = 1
                )
            )

            val reindexed = reindexContainer(allHome, dragged.containerType, dragged.pageIndex)
            dao.replaceEntireLayout(reindexed, allChildren)
        }
    }

    suspend fun renameFolder(folderId: String, newTitle: String) {
        val clean = newTitle.trim().ifEmpty { "Folder" }
        dao.renameFolder(folderId, clean)
    }

    suspend fun moveChildOutOfFolder(
        folderId: String,
        childId: String,
        gridPreset: GridPreset
    ) {
        val allHome = dao.getAllHomeItemsOnce().toMutableList()
        val allChildren = dao.getAllFolderChildrenOnce().toMutableList()

        val folder = allHome.firstOrNull { it.id == folderId } ?: return
        val child = allChildren.firstOrNull { it.id == childId && it.folderId == folderId } ?: return

        allChildren.removeAll { it.id == childId }
        val slot = findNextPageFrom(folder.pageIndex, allHome, gridPreset)
        allHome.add(
            HomeItemEntity(
                id = UUID.randomUUID().toString(),
                containerType = ContainerType.PAGE,
                pageIndex = slot.first,
                positionIndex = slot.second,
                itemType = ItemType.APP,
                packageName = child.packageName,
                activityName = child.activityName,
                userSerialNumber = child.userSerialNumber,
                label = child.label
            )
        )

        val remainingKids = allChildren.filter { it.folderId == folderId }.sortedBy { it.positionIndex }
        if (remainingKids.size == 1) {
            val last = remainingKids.first()
            allChildren.removeAll { it.folderId == folderId }
            val folderIdx = allHome.indexOfFirst { it.id == folderId }
            if (folderIdx >= 0) {
                allHome[folderIdx] = folder.copy(
                    itemType = ItemType.APP,
                    packageName = last.packageName,
                    activityName = last.activityName,
                    userSerialNumber = last.userSerialNumber,
                    label = last.label
                )
            }
        } else if (remainingKids.isEmpty()) {
            allHome.removeAll { it.id == folderId }
        } else {
            remainingKids.forEachIndexed { idx, kid ->
                val kidIdx = allChildren.indexOfFirst { it.id == kid.id }
                if (kidIdx >= 0) allChildren[kidIdx] = kid.copy(positionIndex = idx)
            }
        }

        dao.replaceEntireLayout(allHome, allChildren)
    }

    private fun reindexContainer(
        items: List<HomeItemEntity>,
        containerType: String,
        pageIndex: Int
    ): List<HomeItemEntity> {
        val matching = items
            .filter { it.containerType == containerType && it.pageIndex == pageIndex }
            .sortedBy { it.positionIndex }
            .mapIndexed { idx, item -> item.copy(positionIndex = idx) }
        val others = items.filterNot { it.containerType == containerType && it.pageIndex == pageIndex }
        return others + matching
    }

    private fun findLastOrNewPageSlot(
        existingHome: List<HomeItemEntity>,
        gridPreset: GridPreset
    ): Pair<Int, Int> {
        val pageItems = existingHome.filter { it.containerType == ContainerType.PAGE }
        val maxPage = pageItems.maxOfOrNull { it.pageIndex } ?: 0
        val countOnLast = pageItems.count { it.pageIndex == maxPage }
        val cap = pageCapacity(maxPage, gridPreset)
        return if (countOnLast < cap) {
            maxPage to countOnLast
        } else {
            (maxPage + 1) to 0
        }
    }

    private fun findNextPageFrom(
        startPage: Int,
        existingHome: List<HomeItemEntity>,
        gridPreset: GridPreset
    ): Pair<Int, Int> {
        var page = startPage
        while (true) {
            val count = existingHome.count { it.containerType == ContainerType.PAGE && it.pageIndex == page }
            if (count < pageCapacity(page, gridPreset)) {
                return page to count
            }
            page++
        }
    }

    private fun HomeItemEntity.toAppShortcut(): HomeItem.AppShortcut? {
        val pkg = packageName ?: return null
        val act = activityName ?: return null
        return HomeItem.AppShortcut(
            id = id,
            positionIndex = positionIndex,
            packageName = pkg,
            activityName = act,
            userSerialNumber = userSerialNumber,
            label = label
        )
    }

    companion object {
        const val MAX_DOCK_ITEMS = 4

        fun pageCapacity(pageIndex: Int, gridPreset: GridPreset): Int {
            return if (pageIndex == 0) {
                (gridPreset.rows - 2).coerceAtLeast(2) * gridPreset.columns
            } else {
                gridPreset.rows * gridPreset.columns
            }
        }
    }
}
