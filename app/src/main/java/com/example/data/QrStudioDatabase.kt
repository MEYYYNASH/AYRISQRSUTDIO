package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    QrRecordEntity::class,
    QrCollectionEntity::class,
    CollectionItemCrossRef::class,
    CustomTemplateEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class QrStudioDatabase : RoomDatabase() {
  abstract fun qrRecordDao(): QrRecordDao
  abstract fun qrCollectionDao(): QrCollectionDao
  abstract fun customTemplateDao(): CustomTemplateDao

  companion object {
    @Volatile
    private var INSTANCE: QrStudioDatabase? = null

    fun getInstance(context: Context): QrStudioDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          QrStudioDatabase::class.java,
          "qrstudio_local.db",
        ).build().also { INSTANCE = it }
      }
    }
  }
}
