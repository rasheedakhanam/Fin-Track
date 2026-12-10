package com.example.data.repository

import com.example.data.local.dao.FinTrackDao
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BillRecurrence
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.NotificationEntity
import com.example.data.local.entity.NotificationType
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.Flow

class FinTrackRepository(private val dao: FinTrackDao) {

  fun observeAccounts(userId: Long): Flow<List<AccountEntity>> = dao.observeAccounts(userId)

  fun observeCategories(userId: Long): Flow<List<CategoryEntity>> = dao.observeCategories(userId)

  fun observeTransactions(userId: Long): Flow<List<TransactionEntity>> = dao.observeTransactions(userId)

  fun observeBudgets(userId: Long): Flow<List<BudgetEntity>> = dao.observeBudgets(userId)

  fun observeSavingsGoals(userId: Long): Flow<List<SavingsGoalEntity>> = dao.observeSavingsGoals(userId)

  fun observeNotifications(userId: Long): Flow<List<NotificationEntity>> = dao.observeNotifications(userId)

  fun observeBills(userId: Long): Flow<List<BillEntity>> = dao.observeBills(userId)

  // --- Accounts ---
  suspend fun saveAccount(account: AccountEntity): Long {
    return if (account.id == 0L) {
      dao.insertAccount(account)
    } else {
      dao.updateAccount(account)
      account.id
    }
  }

  suspend fun deleteAccount(accountId: Long, userId: Long) {
    dao.deleteAccount(accountId, userId)
  }

  // --- Categories ---
  suspend fun addCategory(
    userId: Long,
    name: String,
    type: TransactionType,
    iconName: String = "Category",
    colorHex: Long = 0xFF0F766E,
  ): Long {
    return dao.insertCategory(
      CategoryEntity(
        userId = userId,
        name = name.trim(),
        type = type.name,
        iconName = iconName,
        colorHex = colorHex,
        isDefault = false,
      )
    )
  }

  // --- Transactions (Income & Expense) ---
  suspend fun addTransaction(
    userId: Long,
    accountId: Long,
    categoryId: Long,
    categoryName: String,
    type: TransactionType,
    amount: Double,
    title: String,
    merchant: String,
    notes: String,
    incomeSource: String,
    timestampEpochMs: Long,
    allMonthTransactions: List<TransactionEntity>,
  ): Long {
    val entity =
      TransactionEntity(
        userId = userId,
        accountId = accountId,
        categoryId = categoryId,
        categoryName = categoryName,
        type = type.name,
        amount = amount,
        title = title.trim(),
        merchant = merchant.trim(),
        notes = notes.trim(),
        incomeSource = incomeSource.trim(),
        timestampEpochMs = timestampEpochMs,
      )
    val delta = if (type == TransactionType.INCOME) amount else -amount
    val id = dao.insertTransactionAndAdjustBalance(entity, delta)
    if (type == TransactionType.EXPENSE) {
      evaluateBudgetsAndNotify(userId, timestampEpochMs, allMonthTransactions + entity)
    }
    return id
  }

  suspend fun updateTransaction(
    updated: TransactionEntity,
    allTransactions: List<TransactionEntity>,
  ) {
    val existing = dao.getTransactionById(updated.id, updated.userId) ?: return
    val oldDelta = if (existing.type == TransactionType.INCOME.name) -existing.amount else existing.amount
    val newDelta = if (updated.type == TransactionType.INCOME.name) updated.amount else -updated.amount
    if (existing.accountId == updated.accountId) {
      dao.adjustAccountBalance(updated.accountId, updated.userId, oldDelta + newDelta)
    } else {
      dao.adjustAccountBalance(existing.accountId, existing.userId, oldDelta)
      dao.adjustAccountBalance(updated.accountId, updated.userId, newDelta)
    }
    dao.updateTransaction(updated)
    if (updated.type == TransactionType.EXPENSE.name) {
      val refreshed = allTransactions.map { if (it.id == updated.id) updated else it }
      evaluateBudgetsAndNotify(updated.userId, updated.timestampEpochMs, refreshed)
    }
  }

  suspend fun deleteTransaction(transaction: TransactionEntity) {
    val reverseDelta =
      if (transaction.type == TransactionType.INCOME.name) -transaction.amount else transaction.amount
    dao.adjustAccountBalance(transaction.accountId, transaction.userId, reverseDelta)
    dao.deleteTransactionById(transaction.id, transaction.userId)
  }

  // --- Budgets ---
  suspend fun upsertBudget(
    budget: BudgetEntity,
    allTransactions: List<TransactionEntity>,
  ) {
    if (budget.id == 0L) {
      dao.insertBudget(budget)
    } else {
      dao.updateBudget(budget)
    }
    evaluateBudgetsAndNotify(budget.userId, System.currentTimeMillis(), allTransactions)
  }

  suspend fun deleteBudget(budgetId: Long, userId: Long) {
    dao.deleteBudget(budgetId, userId)
  }

  private suspend fun evaluateBudgetsAndNotify(
    userId: Long,
    referenceEpochMs: Long,
    transactions: List<TransactionEntity>,
  ) {
    val monthFormat = SimpleDateFormat("yyyy-MM", Locale.US)
    val monthKey = monthFormat.format(Date(referenceEpochMs))
    val budgets = dao.getBudgetsForMonth(userId, monthKey)
    if (budgets.isEmpty()) return

    val monthExpenses =
      transactions.filter { tx ->
        tx.type == TransactionType.EXPENSE.name &&
          monthFormat.format(Date(tx.timestampEpochMs)) == monthKey
      }

    for (budget in budgets) {
      val spent =
        if (budget.categoryId == null) {
          monthExpenses.sumOf { it.amount }
        } else {
          monthExpenses.filter { it.categoryId == budget.categoryId || it.categoryName == budget.categoryName }.sumOf { it.amount }
        }
      if (budget.limitAmount <= 0.0) continue
      val pct = (spent / budget.limitAmount) * 100.0
      if (pct >= 100.0) {
        val ref = "overspend_${budget.id}_$monthKey"
        if (dao.countNotificationsByReference(userId, ref) == 0) {
          dao.insertNotification(
            NotificationEntity(
              userId = userId,
              title = "${budget.categoryName} budget exceeded",
              message =
                String.format(
                  Locale.US,
                  "Spent $%.2f against your $%.2f limit (%.0f%%).",
                  spent,
                  budget.limitAmount,
                  pct,
                ),
              type = NotificationType.OVERSPEND.name,
              referenceKey = ref,
            )
          )
        }
      } else if (pct >= budget.alertThresholdPercent) {
        val ref = "threshold_${budget.id}_$monthKey"
        if (dao.countNotificationsByReference(userId, ref) == 0) {
          dao.insertNotification(
            NotificationEntity(
              userId = userId,
              title = "${budget.categoryName} budget at ${pct.toInt()}%",
              message =
                String.format(
                  Locale.US,
                  "You have used $%.2f of your $%.2f monthly budget.",
                  spent,
                  budget.limitAmount,
                ),
              type = NotificationType.BUDGET_ALERT.name,
              referenceKey = ref,
            )
          )
        }
      }
    }
  }

  // --- Savings Goals ---
  suspend fun saveSavingsGoal(goal: SavingsGoalEntity) {
    if (goal.id == 0L) {
      dao.insertSavingsGoal(goal)
    } else {
      dao.updateSavingsGoal(goal)
    }
  }

  suspend fun contributeToSavingsGoal(
    userId: Long,
    goalId: Long,
    amount: Double,
    fromAccountId: Long?,
  ) {
    val goal = dao.getSavingsGoalById(goalId, userId) ?: return
    val updatedSaved = goal.savedAmount + amount
    dao.updateSavingsGoal(goal.copy(savedAmount = updatedSaved))
    if (fromAccountId != null) {
      dao.adjustAccountBalance(fromAccountId, userId, -amount)
    }
    val pct = if (goal.targetAmount > 0) (updatedSaved / goal.targetAmount) * 100.0 else 0.0
    if (pct >= 100.0) {
      val ref = "goal_100_${goal.id}"
      if (dao.countNotificationsByReference(userId, ref) == 0) {
        dao.insertNotification(
          NotificationEntity(
            userId = userId,
            title = "Goal achieved: ${goal.title}",
            message = String.format(Locale.US, "Congratulations! You reached your $%.2f target.", goal.targetAmount),
            type = NotificationType.GOAL_MILESTONE.name,
            referenceKey = ref,
          )
        )
      }
    } else if (pct >= 50.0) {
      val ref = "goal_50_${goal.id}"
      if (dao.countNotificationsByReference(userId, ref) == 0) {
        dao.insertNotification(
          NotificationEntity(
            userId = userId,
            title = "Halfway to ${goal.title}",
            message = String.format(Locale.US, "You've saved %.0f%% ($%.2f) of your goal.", pct, updatedSaved),
            type = NotificationType.GOAL_MILESTONE.name,
            referenceKey = ref,
          )
        )
      }
    }
  }

  suspend fun deleteSavingsGoal(goalId: Long, userId: Long) {
    dao.deleteSavingsGoal(goalId, userId)
  }

  // --- Bills & Reminders ---
  suspend fun saveBill(bill: BillEntity) {
    if (bill.id == 0L) {
      dao.insertBill(bill)
    } else {
      dao.updateBill(bill)
    }
  }

  suspend fun markBillPaid(
    userId: Long,
    billId: Long,
    allTransactions: List<TransactionEntity>,
  ) {
    val bill = dao.getBillById(billId, userId) ?: return
    val now = System.currentTimeMillis()
    addTransaction(
      userId = userId,
      accountId = bill.accountId,
      categoryId = bill.categoryId,
      categoryName = bill.categoryName,
      type = TransactionType.EXPENSE,
      amount = bill.amount,
      title = bill.title,
      merchant = bill.title,
      notes = "Bill payment",
      incomeSource = "",
      timestampEpochMs = now,
      allMonthTransactions = allTransactions,
    )
    if (bill.recurrence == BillRecurrence.ONE_TIME.name) {
      dao.updateBill(bill.copy(isPaid = true, lastPaidEpochMs = now))
    } else {
      val cal = Calendar.getInstance().apply { timeInMillis = bill.dueDateEpochMs }
      when (bill.recurrence) {
        BillRecurrence.WEEKLY.name -> cal.add(Calendar.WEEK_OF_YEAR, 1)
        BillRecurrence.YEARLY.name -> cal.add(Calendar.YEAR, 1)
        else -> cal.add(Calendar.MONTH, 1)
      }
      dao.updateBill(bill.copy(dueDateEpochMs = cal.timeInMillis, lastPaidEpochMs = now, isPaid = false))
    }
  }

  suspend fun deleteBill(billId: Long, userId: Long) {
    dao.deleteBill(billId, userId)
  }

  // --- Notifications ---
  suspend fun syncSystemNotifications(
    userId: Long,
    bills: List<BillEntity>,
    transactions: List<TransactionEntity>,
  ) {
    val now = System.currentTimeMillis()
    val sevenDaysMs = 7L * 24L * 60L * 60L * 1000L
    val dateFmt = SimpleDateFormat("MMM dd", Locale.US)

    for (bill in bills.filter { !it.isPaid }) {
      val diff = bill.dueDateEpochMs - now
      if (diff <= sevenDaysMs) {
        val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
        val ref = "bill_due_${bill.id}_${monthFmt.format(Date(bill.dueDateEpochMs))}"
        if (dao.countNotificationsByReference(userId, ref) == 0) {
          val statusText =
            if (diff < 0) "overdue since ${dateFmt.format(Date(bill.dueDateEpochMs))}"
            else "due on ${dateFmt.format(Date(bill.dueDateEpochMs))}"
          dao.insertNotification(
            NotificationEntity(
              userId = userId,
              title = "Upcoming bill: ${bill.title}",
              message = String.format(Locale.US, "$%.2f is %s.", bill.amount, statusText),
              type = NotificationType.BILL_REMINDER.name,
              referenceKey = ref,
            )
          )
        }
      }
    }

    val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(now))
    val summaryRef = "monthly_summary_$monthKey"
    if (transactions.isNotEmpty() && dao.countNotificationsByReference(userId, summaryRef) == 0) {
      val monthTxs = transactions.filter { SimpleDateFormat("yyyy-MM", Locale.US).format(Date(it.timestampEpochMs)) == monthKey }
      val inc = monthTxs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
      val exp = monthTxs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
      if (inc > 0 || exp > 0) {
        dao.insertNotification(
          NotificationEntity(
            userId = userId,
            title = "Monthly Summary ($monthKey)",
            message = String.format(Locale.US, "Income: $%.2f · Expenses: $%.2f · Net: $%.2f", inc, exp, inc - exp),
            type = NotificationType.MONTHLY_SUMMARY.name,
            referenceKey = summaryRef,
          )
        )
      }
    }
  }

  suspend fun markNotificationRead(id: Long, userId: Long) = dao.markNotificationRead(id, userId)

  suspend fun markAllNotificationsRead(userId: Long) = dao.markAllNotificationsRead(userId)

  suspend fun deleteNotification(id: Long, userId: Long) = dao.deleteNotification(id, userId)
}
