package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.QrDesignConfig
import com.example.model.QrFormState
import com.example.model.QrType

enum class QrRecordSource {
  CREATED,
  SCANNED,
}

@Entity(tableName = "qr_records")
data class QrRecordEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val qrType: String,
  val rawPayload: String,
  val formFieldsJson: String = "",
  val designJson: String = "",
  val source: String = QrRecordSource.CREATED.name,
  val isFavorite: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
) {
  fun typeEnum(): QrType = QrType.fromName(qrType)
  fun designConfig(): QrDesignConfig = QrDesignConfig.fromJson(designJson)
  fun formState(): QrFormState = QrFormState.fromJson(formFieldsJson)
  fun sourceEnum(): QrRecordSource =
    if (source == QrRecordSource.SCANNED.name) QrRecordSource.SCANNED else QrRecordSource.CREATED
}

@Entity(tableName = "qr_collections")
data class QrCollectionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val isFavorite: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "collection_items",
  primaryKeys = ["collectionId", "qrRecordId"],
  foreignKeys = [
    ForeignKey(
      entity = QrCollectionEntity::class,
      parentColumns = ["id"],
      childColumns = ["collectionId"],
      onDelete = ForeignKey.CASCADE,
    ),
    ForeignKey(
      entity = QrRecordEntity::class,
      parentColumns = ["id"],
      childColumns = ["qrRecordId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [Index("qrRecordId")],
)
data class CollectionItemCrossRef(
  val collectionId: Long,
  val qrRecordId: Long,
  val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "custom_templates")
data class CustomTemplateEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val category: String = "Custom",
  val designJson: String,
  val createdAt: Long = System.currentTimeMillis(),
)
