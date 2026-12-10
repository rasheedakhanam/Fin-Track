package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AccountType(val label: String) {
  CHECKING("Checking"),
  SAVINGS("Savings"),
  CASH("Cash Wallet"),
  CREDIT("Credit Card"),
  INVESTMENT("Investment"),
}

enum class TransactionType(val label: String) {
  INCOME("Income"),
  EXPENSE("Expense"),
}

enum class NotificationType(val label: String) {
  BUDGET_ALERT("Budget Alert"),
  OVERSPEND("Overspending"),
  BILL_REMINDER("Bill Reminder"),
  GOAL_MILESTONE("Goal Milestone"),
  MONTHLY_SUMMARY("Monthly Summary"),
}

enum class BillRecurrence(val label: String) {
  MONTHLY("Monthly"),
  WEEKLY("Weekly"),
  YEARLY("Yearly"),
  ONE_TIME("One-Time"),
}

@Entity(
  tableName = "users",
  indices = [Index(value = ["email"], unique = true)],
)
data class UserEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val fullName: String,
  val email: String,
  val passwordHash: String,
  val passwordSalt: String,
  val recoveryHint: String = "",
  val currencyCode: String = "USD",
  val monthlyIncomeTarget: Double = 5000.0,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "accounts",
  foreignKeys =
    [
      ForeignKey(
        entity = UserEntity::class,
        parentColumns = ["id"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("userId")],
)
data class AccountEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val userId: Long,
  val name: String,
  val type: String = AccountType.CHECKING.name,
  val balance: Double = 0.0,
  val institution: String = "Primary Bank",
  val lastFourDigits: String = "4821",
  val colorHex: Long = 0xFF0F766E,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "categories",
  foreignKeys =
    [
      ForeignKey(
        entity = UserEntity::class,
        parentColumns = ["id"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("userId")],
)
data class CategoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val userId: Long,
  val name: String,
  val type: String, // INCOME or EXPENSE
  val iconName: String,
  val colorHex: Long,
  val isDefault: Boolean = true,
)

@Entity(
  tableName = "transactions",
  foreignKeys =
    [
      ForeignKey(
        entity = UserEntity::class,
        parentColumns = ["id"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("userId"), Index("accountId"), Index("categoryId"), Index("timestampEpochMs")],
)
data class TransactionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val userId: Long,
  val accountId: Long,
  val categoryId: Long,
  val categoryName: String,
  val type: String, // INCOME or EXPENSE
  val amount: Double,
  val title: String,
  val merchant: String = "",
  val notes: String = "",
  val incomeSource: String = "",
  val timestampEpochMs: Long = System.currentTimeMillis(),
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "budgets",
  foreignKeys =
    [
      ForeignKey(
        entity = UserEntity::class,
        parentColumns = ["id"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("userId"), Index("monthKey")],
)
data class BudgetEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val userId: Long,
  val categoryId: Long?, // null = Overall Monthly Budget
  val categoryName: String,
  val monthKey: String, // yyyy-MM
  val limitAmount: Double,
  val alertThresholdPercent: Int = 80,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "savings_goals",
  foreignKeys =
    [
      ForeignKey(
        entity = UserEntity::class,
        parentColumns = ["id"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("userId")],
)
data class SavingsGoalEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val userId: Long,
  val title: String,
  val targetAmount: Double,
  val savedAmount: Double = 0.0,
  val targetDateEpochMs: Long,
  val colorHex: Long = 0xFF0F766E,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "notifications",
  foreignKeys =
    [
      ForeignKey(
        entity = UserEntity::class,
        parentColumns = ["id"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("userId"), Index("referenceKey")],
)
data class NotificationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val userId: Long,
  val title: String,
  val message: String,
  val type: String = NotificationType.BUDGET_ALERT.name,
  val isRead: Boolean = false,
  val referenceKey: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "bills",
  foreignKeys =
    [
      ForeignKey(
        entity = UserEntity::class,
        parentColumns = ["id"],
        childColumns = ["userId"],
        onDelete = ForeignKey.CASCADE,
      )
    ],
  indices = [Index("userId"), Index("dueDateEpochMs")],
)
data class BillEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val userId: Long,
  val title: String,
  val amount: Double,
  val dueDateEpochMs: Long,
  val categoryId: Long,
  val categoryName: String,
  val accountId: Long,
  val recurrence: String = BillRecurrence.MONTHLY.name,
  val isPaid: Boolean = false,
  val lastPaidEpochMs: Long? = null,
  val notes: String = "",
  val createdAt: Long = System.currentTimeMillis(),
)
