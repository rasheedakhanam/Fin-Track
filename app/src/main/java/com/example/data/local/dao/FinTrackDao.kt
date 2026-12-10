package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.NotificationEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FinTrackDao {

  // --- Users ---
  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertUser(user: UserEntity): Long

  @Update suspend fun updateUser(user: UserEntity)

  @Query("SELECT * FROM users WHERE LOWER(email) = LOWER(:email) LIMIT 1")
  suspend fun getUserByEmail(email: String): UserEntity?

  @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
  suspend fun getUserById(userId: Long): UserEntity?

  @Query("SELECT * FROM users WHERE id = :userId LIMIT 1")
  fun observeUser(userId: Long): Flow<UserEntity?>

  // --- Accounts ---
  @Query("SELECT * FROM accounts WHERE userId = :userId ORDER BY createdAt ASC")
  fun observeAccounts(userId: Long): Flow<List<AccountEntity>>

  @Query("SELECT * FROM accounts WHERE id = :accountId AND userId = :userId LIMIT 1")
  suspend fun getAccountById(accountId: Long, userId: Long): AccountEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertAccount(account: AccountEntity): Long

  @Update suspend fun updateAccount(account: AccountEntity)

  @Query("UPDATE accounts SET balance = balance + :delta WHERE id = :accountId AND userId = :userId")
  suspend fun adjustAccountBalance(accountId: Long, userId: Long, delta: Double)

  @Query("DELETE FROM accounts WHERE id = :accountId AND userId = :userId")
  suspend fun deleteAccount(accountId: Long, userId: Long)

  // --- Categories ---
  @Query("SELECT * FROM categories WHERE userId = :userId ORDER BY type ASC, name ASC")
  fun observeCategories(userId: Long): Flow<List<CategoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCategories(categories: List<CategoryEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertCategory(category: CategoryEntity): Long

  @Query("SELECT * FROM categories WHERE userId = :userId")
  suspend fun getCategoriesOnce(userId: Long): List<CategoryEntity>

  // --- Transactions ---
  @Query("SELECT * FROM transactions WHERE userId = :userId ORDER BY timestampEpochMs DESC, id DESC")
  fun observeTransactions(userId: Long): Flow<List<TransactionEntity>>

  @Query("SELECT * FROM transactions WHERE id = :transactionId AND userId = :userId LIMIT 1")
  suspend fun getTransactionById(transactionId: Long, userId: Long): TransactionEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransaction(transaction: TransactionEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTransactions(transactions: List<TransactionEntity>)

  @Update suspend fun updateTransaction(transaction: TransactionEntity)

  @Query("DELETE FROM transactions WHERE id = :transactionId AND userId = :userId")
  suspend fun deleteTransactionById(transactionId: Long, userId: Long)

  @Transaction
  suspend fun insertTransactionAndAdjustBalance(transaction: TransactionEntity, delta: Double): Long {
    val id = insertTransaction(transaction)
    adjustAccountBalance(transaction.accountId, transaction.userId, delta)
    return id
  }

  // --- Budgets ---
  @Query("SELECT * FROM budgets WHERE userId = :userId ORDER BY monthKey DESC, categoryName ASC")
  fun observeBudgets(userId: Long): Flow<List<BudgetEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBudget(budget: BudgetEntity): Long

  @Update suspend fun updateBudget(budget: BudgetEntity)

  @Query("DELETE FROM budgets WHERE id = :budgetId AND userId = :userId")
  suspend fun deleteBudget(budgetId: Long, userId: Long)

  @Query("SELECT * FROM budgets WHERE userId = :userId AND monthKey = :monthKey")
  suspend fun getBudgetsForMonth(userId: Long, monthKey: String): List<BudgetEntity>

  // --- Savings Goals ---
  @Query("SELECT * FROM savings_goals WHERE userId = :userId ORDER BY targetDateEpochMs ASC")
  fun observeSavingsGoals(userId: Long): Flow<List<SavingsGoalEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSavingsGoal(goal: SavingsGoalEntity): Long

  @Update suspend fun updateSavingsGoal(goal: SavingsGoalEntity)

  @Query("DELETE FROM savings_goals WHERE id = :goalId AND userId = :userId")
  suspend fun deleteSavingsGoal(goalId: Long, userId: Long)

  @Query("SELECT * FROM savings_goals WHERE id = :goalId AND userId = :userId LIMIT 1")
  suspend fun getSavingsGoalById(goalId: Long, userId: Long): SavingsGoalEntity?

  // --- Notifications ---
  @Query("SELECT * FROM notifications WHERE userId = :userId ORDER BY createdAt DESC")
  fun observeNotifications(userId: Long): Flow<List<NotificationEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotification(notification: NotificationEntity): Long

  @Query("SELECT COUNT(*) FROM notifications WHERE userId = :userId AND referenceKey = :referenceKey")
  suspend fun countNotificationsByReference(userId: Long, referenceKey: String): Int

  @Query("UPDATE notifications SET isRead = 1 WHERE id = :notificationId AND userId = :userId")
  suspend fun markNotificationRead(notificationId: Long, userId: Long)

  @Query("UPDATE notifications SET isRead = 1 WHERE userId = :userId")
  suspend fun markAllNotificationsRead(userId: Long)

  @Query("DELETE FROM notifications WHERE id = :notificationId AND userId = :userId")
  suspend fun deleteNotification(notificationId: Long, userId: Long)

  // --- Bills ---
  @Query("SELECT * FROM bills WHERE userId = :userId ORDER BY isPaid ASC, dueDateEpochMs ASC")
  fun observeBills(userId: Long): Flow<List<BillEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertBill(bill: BillEntity): Long

  @Update suspend fun updateBill(bill: BillEntity)

  @Query("DELETE FROM bills WHERE id = :billId AND userId = :userId")
  suspend fun deleteBill(billId: Long, userId: Long)

  @Query("SELECT * FROM bills WHERE id = :billId AND userId = :userId LIMIT 1")
  suspend fun getBillById(billId: Long, userId: Long): BillEntity?
}
