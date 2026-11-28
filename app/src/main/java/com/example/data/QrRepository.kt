package com.example.data

import android.content.Context
import com.example.model.QrDesignConfig
import com.example.model.QrFormState
import com.example.model.QrTemplateModel
import com.example.model.QrType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File

data class CollectionWithItems(
  val collection: QrCollectionEntity,
  val items: List<QrRecordEntity>,
)

class QrRepository(
  private val context: Context,
  private val database: QrStudioDatabase,
  val preferencesRepository: PreferencesRepository,
) {
  private val recordDao = database.qrRecordDao()
  private val collectionDao = database.qrCollectionDao()
  private val templateDao = database.customTemplateDao()

  val allRecords: Flow<List<QrRecordEntity>> = recordDao.observeAllRecords()
  val createdRecords: Flow<List<QrRecordEntity>> = recordDao.observeBySource(QrRecordSource.CREATED.name)
  val scannedRecords: Flow<List<QrRecordEntity>> = recordDao.observeBySource(QrRecordSource.SCANNED.name)
  val favoriteRecords: Flow<List<QrRecordEntity>> = recordDao.observeFavorites()
  val collections: Flow<List<QrCollectionEntity>> = collectionDao.observeCollections()
  val collectionCrossRefs: Flow<List<CollectionItemCrossRef>> = collectionDao.observeCrossRefs()
  val customTemplates: Flow<List<QrTemplateModel>> = templateDao.observeTemplates().map { list ->
    list.map { entity ->
      QrTemplateModel(
        id = "custom_${entity.id}",
        name = entity.name,
        nameKm = entity.name,
        category = entity.category,
        design = QrDesignConfig.fromJson(entity.designJson),
        isBuiltIn = false,
      )
    }
  }

  suspend fun saveCreatedQr(
    existingId: Long? = null,
    name: String,
    type: QrType,
    payload: String,
    form: QrFormState,
    design: QrDesignConfig,
  ): Long {
    val now = System.currentTimeMillis()
    val entity = QrRecordEntity(
      id = existingId ?: 0L,
      name = name,
      qrType = type.name,
      rawPayload = payload,
      formFieldsJson = form.toJson(),
      designJson = design.toJson(),
      source = QrRecordSource.CREATED.name,
      createdAt = now,
      updatedAt = now,
    )
    return recordDao.insert(entity)
  }

  suspend fun saveScannedQr(name: String, type: QrType, payload: String): Long {
    val now = System.currentTimeMillis()
    return recordDao.insert(
      QrRecordEntity(
        name = name,
        qrType = type.name,
        rawPayload = payload,
        designJson = QrDesignConfig().toJson(),
        source = QrRecordSource.SCANNED.name,
        createdAt = now,
        updatedAt = now,
      )
    )
  }

  suspend fun duplicateRecord(record: QrRecordEntity): Long {
    val now = System.currentTimeMillis()
    return recordDao.insert(
      record.copy(
        id = 0L,
        name = "${record.name} (Copy)",
        createdAt = now,
        updatedAt = now,
      )
    )
  }

  suspend fun toggleFavorite(id: Long, current: Boolean) = recordDao.setFavorite(id, !current)
  suspend fun renameRecord(id: Long, newName: String) = recordDao.rename(id, newName)
  suspend fun deleteRecord(id: Long) = recordDao.deleteById(id)
  suspend fun clearScannedHistory() = recordDao.deleteBySource(QrRecordSource.SCANNED.name)
  suspend fun clearCreatedHistory() = recordDao.deleteBySource(QrRecordSource.CREATED.name)

  suspend fun clearAllLocalData() {
    recordDao.deleteAll()
    collectionDao.deleteAllCollections()
    templateDao.deleteAll()
    clearExportCache()
  }

  suspend fun createCollection(name: String): Long =
    collectionDao.insertCollection(QrCollectionEntity(name = name.trim()))

  suspend fun renameCollection(id: Long, name: String) =
    collectionDao.renameCollection(id, name.trim())

  suspend fun toggleCollectionFavorite(id: Long, current: Boolean) =
    collectionDao.setCollectionFavorite(id, !current)

  suspend fun deleteCollection(id: Long) = collectionDao.deleteCollection(id)

  suspend fun addQrToCollection(collectionId: Long, qrId: Long) =
    collectionDao.addItemToCollection(CollectionItemCrossRef(collectionId, qrId))

  suspend fun removeQrFromCollection(collectionId: Long, qrId: Long) =
    collectionDao.removeItemFromCollection(collectionId, qrId)

  suspend fun saveCustomTemplate(name: String, category: String, design: QrDesignConfig): Long =
    templateDao.insert(
      CustomTemplateEntity(
        name = name.trim(),
        category = category,
        designJson = design.toJson(),
      )
    )

  suspend fun deleteCustomTemplate(templateId: String) {
    val numericId = templateId.removePrefix("custom_").toLongOrNull() ?: return
    templateDao.deleteById(numericId)
  }

  suspend fun calculateStorageUsageBytes(): Long = withContext(Dispatchers.IO) {
    val dbFile = context.getDatabasePath("qrstudio_local.db")
    val dbBytes = if (dbFile.exists()) dbFile.length() else 0L
    val cacheDir = File(context.cacheDir, "exports")
    val cacheBytes = if (cacheDir.exists()) {
      cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    } else 0L
    dbBytes + cacheBytes
  }

  suspend fun clearExportCache() = withContext(Dispatchers.IO) {
    val cacheDir = File(context.cacheDir, "exports")
    if (cacheDir.exists()) cacheDir.deleteRecursively()
  }
}
