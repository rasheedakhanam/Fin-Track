package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.dao.FinTrackDao
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.NotificationEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity

@Database(
  entities =
    [
      UserEntity::class,
      AccountEntity::class,
      CategoryEntity::class,
      TransactionEntity::class,
      BudgetEntity::class,
      SavingsGoalEntity::class,
      NotificationEntity::class,
      BillEntity::class,
    ],
  version = 1,
  exportSchema = false,
)
abstract class FinTrackDatabase : RoomDatabase() {
  abstract fun finTrackDao(): FinTrackDao

  companion object {
    @Volatile private var INSTANCE: FinTrackDatabase? = null

    fun getInstance(context: Context): FinTrackDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                FinTrackDatabase::class.java,
                "fintrack_database.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = false)
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
