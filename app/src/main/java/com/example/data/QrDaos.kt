package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface QrRecordDao {
  @Query("SELECT * FROM qr_records ORDER BY updatedAt DESC")
  fun observeAllRecords(): Flow<List<QrRecordEntity>>

  @Query("SELECT * FROM qr_records WHERE source = :source ORDER BY updatedAt DESC")
  fun observeBySource(source: String): Flow<List<QrRecordEntity>>

  @Query("SELECT * FROM qr_records WHERE isFavorite = 1 ORDER BY updatedAt DESC")
  fun observeFavorites(): Flow<List<QrRecordEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(record: QrRecordEntity): Long

  @Update
  suspend fun update(record: QrRecordEntity)

  @Query("UPDATE qr_records SET isFavorite = :favorite, updatedAt = :now WHERE id = :id")
  suspend fun setFavorite(id: Long, favorite: Boolean, now: Long = System.currentTimeMillis())

  @Query("UPDATE qr_records SET name = :name, updatedAt = :now WHERE id = :id")
  suspend fun rename(id: Long, name: String, now: Long = System.currentTimeMillis())

  @Query("DELETE FROM qr_records WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM qr_records WHERE source = :source")
  suspend fun deleteBySource(source: String)

  @Query("DELETE FROM qr_records")
  suspend fun deleteAll()
}

@Dao
interface QrCollectionDao {
  @Query("SELECT * FROM qr_collections ORDER BY isFavorite DESC, createdAt DESC")
  fun observeCollections(): Flow<List<QrCollectionEntity>>

  @Query("SELECT * FROM collection_items")
  fun observeCrossRefs(): Flow<List<CollectionItemCrossRef>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCollection(collection: QrCollectionEntity): Long

  @Query("UPDATE qr_collections SET name = :name WHERE id = :id")
  suspend fun renameCollection(id: Long, name: String)

  @Query("UPDATE qr_collections SET isFavorite = :favorite WHERE id = :id")
  suspend fun setCollectionFavorite(id: Long, favorite: Boolean)

  @Query("DELETE FROM qr_collections WHERE id = :id")
  suspend fun deleteCollection(id: Long)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun addItemToCollection(crossRef: CollectionItemCrossRef)

  @Query("DELETE FROM collection_items WHERE collectionId = :collectionId AND qrRecordId = :qrRecordId")
  suspend fun removeItemFromCollection(collectionId: Long, qrRecordId: Long)

  @Query("DELETE FROM qr_collections")
  suspend fun deleteAllCollections()
}

@Dao
interface CustomTemplateDao {
  @Query("SELECT * FROM custom_templates ORDER BY createdAt DESC")
  fun observeTemplates(): Flow<List<CustomTemplateEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insert(template: CustomTemplateEntity): Long

  @Query("DELETE FROM custom_templates WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM custom_templates")
  suspend fun deleteAll()
}
