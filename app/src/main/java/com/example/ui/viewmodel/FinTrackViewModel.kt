package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FinTrackDatabase
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.AccountType
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.NotificationEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.local.entity.UserEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.FinTrackRepository
import com.example.data.security.SessionManager
import com.example.domain.AnalyticsSnapshot
import com.example.domain.ReportExporter
import com.example.domain.SmartInsightsEngine
import com.example.domain.SpendingInsight
import com.example.ui.components.FinTrackFormatters
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface AuthState {
  data object Checking : AuthState
  data object Unauthenticated : AuthState
  data class Authenticated(val user: UserEntity) : AuthState
}

data class BudgetUtilization(
  val budget: BudgetEntity,
  val spent: Double,
  val progress: Float,
  val isOverBudget: Boolean,
  val isNearLimit: Boolean,
)

data class FinTrackUiData(
  val user: UserEntity? = null,
  val accounts: List<AccountEntity> = emptyList(),
  val categories: List<CategoryEntity> = emptyList(),
  val transactions: List<TransactionEntity> = emptyList(),
  val budgets: List<BudgetUtilization> = emptyList(),
  val savingsGoals: List<SavingsGoalEntity> = emptyList(),
  val notifications: List<NotificationEntity> = emptyList(),
  val bills: List<BillEntity> = emptyList(),
  val analytics: AnalyticsSnapshot =
    SmartInsightsEngine.buildAnalytics(emptyList(), emptyList(), FinTrackFormatters.currentMonthKey()),
  val insights: List<SpendingInsight> = emptyList(),
  val selectedMonthKey: String = FinTrackFormatters.currentMonthKey(),
  val netWorth: Double = 0.0,
  val unreadNotificationCount: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class FinTrackViewModel(application: Application) : AndroidViewModel(application) {

  private val db = FinTrackDatabase.getInstance(application)
  private val dao = db.finTrackDao()
  private val sessionManager = SessionManager(application)
  private val authRepository = AuthRepository(dao, sessionManager)
  private val financeRepository = FinTrackRepository(dao)

  private val _authState = MutableStateFlow<AuthState>(AuthState.Checking)
  val authState: StateFlow<AuthState> = _authState.asStateFlow()

  private val _authError = MutableStateFlow<String?>(null)
  val authError: StateFlow<String?> = _authError.asStateFlow()

  private val _authNotice = MutableStateFlow<String?>(null)
  val authNotice: StateFlow<String?> = _authNotice.asStateFlow()

  private val _isAuthBusy = MutableStateFlow(false)
  val isAuthBusy: StateFlow<Boolean> = _isAuthBusy.asStateFlow()

  private val _selectedMonthKey = MutableStateFlow(FinTrackFormatters.currentMonthKey())
  val selectedMonthKey: StateFlow<String> = _selectedMonthKey.asStateFlow()

  private val _toastEvents = MutableSharedFlow<String>()
  val toastEvents = _toastEvents.asSharedFlow()

  val uiData: StateFlow<FinTrackUiData> =
    _authState
      .flatMapLatest { state ->
        if (state !is AuthState.Authenticated) {
          flowOf(FinTrackUiData())
        } else {
          val uid = state.user.id
          val coreFlow: Flow<FinTrackCore> =
            combine(
              authRepository.observeUser(uid),
              financeRepository.observeAccounts(uid),
              financeRepository.observeCategories(uid),
              financeRepository.observeTransactions(uid),
              financeRepository.observeBudgets(uid),
            ) { user, accounts, categories, transactions, budgets ->
              FinTrackCore(user ?: state.user, accounts, categories, transactions, budgets)
            }
          val auxFlow: Flow<FinTrackAux> =
            combine(
              financeRepository.observeSavingsGoals(uid),
              financeRepository.observeNotifications(uid),
              financeRepository.observeBills(uid),
              _selectedMonthKey,
            ) { goals, notifications, bills, monthKey ->
              FinTrackAux(goals, notifications, bills, monthKey)
            }
          combine(coreFlow, auxFlow) { core, aux ->
            buildUiData(core, aux)
          }
        }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = FinTrackUiData(),
      )

  init {
    viewModelScope.launch {
      val activeUser = authRepository.restoreActiveUser()
      if (activeUser != null) {
        _authState.value = AuthState.Authenticated(activeUser)
      } else {
        _authState.value = AuthState.Unauthenticated
      }
    }
  }

  private fun buildUiData(core: FinTrackCore, aux: FinTrackAux): FinTrackUiData {
    val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val selectedMonthExpenses =
      core.transactions.filter {
        it.type == TransactionType.EXPENSE.name &&
          monthFmt.format(java.util.Date(it.timestampEpochMs)) == aux.monthKey
      }

    val budgetUtils =
      core.budgets
        .filter { it.monthKey == aux.monthKey }
        .map { b ->
          val spent =
            if (b.categoryId == null) selectedMonthExpenses.sumOf { it.amount }
            else
              selectedMonthExpenses
                .filter { it.categoryId == b.categoryId || it.categoryName == b.categoryName }
                .sumOf { it.amount }
          val progress = if (b.limitAmount > 0.0) (spent / b.limitAmount).toFloat() else 0f
          val pct = progress * 100f
          BudgetUtilization(
            budget = b,
            spent = spent,
            progress = progress,
            isOverBudget = pct >= 100f,
            isNearLimit = pct >= b.alertThresholdPercent && pct < 100f,
          )
        }

    val analytics = SmartInsightsEngine.buildAnalytics(core.transactions, core.categories, aux.monthKey)
    val insights =
      SmartInsightsEngine.generateInsights(
        transactions = core.transactions,
        accounts = core.accounts,
        bills = aux.bills,
        selectedMonthKey = aux.monthKey,
        currencySymbol = FinTrackFormatters.currencySymbol(core.user.currencyCode),
      )

    val netWorth =
      core.accounts.sumOf { acc ->
        if (acc.type == AccountType.CREDIT.name) -acc.balance else acc.balance
      }

    return FinTrackUiData(
      user = core.user,
      accounts = core.accounts,
      categories = core.categories,
      transactions = core.transactions,
      budgets = budgetUtils,
      savingsGoals = aux.goals,
      notifications = aux.notifications,
      bills = aux.bills,
      analytics = analytics,
      insights = insights,
      selectedMonthKey = aux.monthKey,
      netWorth = netWorth,
      unreadNotificationCount = aux.notifications.count { !it.isRead },
    )
  }

  fun clearAuthMessages() {
    _authError.value = null
    _authNotice.value = null
  }

  fun login(email: String, password: String) {
    viewModelScope.launch {
      _isAuthBusy.value = true
      clearAuthMessages()
      val res = authRepository.login(email, password)
      _isAuthBusy.value = false
      res
        .onSuccess { user ->
          _authState.value = AuthState.Authenticated(user)
          syncNotificationsForUser(user.id)
        }
        .onFailure { _authError.value = it.message ?: "Sign in failed." }
    }
  }

  fun register(
    fullName: String,
    email: String,
    password: String,
    recoveryHint: String,
    currencyCode: String,
  ) {
    viewModelScope.launch {
      _isAuthBusy.value = true
      clearAuthMessages()
      val res = authRepository.register(fullName, email, password, recoveryHint, currencyCode)
      _isAuthBusy.value = false
      res
        .onSuccess { user -> _authState.value = AuthState.Authenticated(user) }
        .onFailure { _authError.value = it.message ?: "Registration failed." }
    }
  }

  fun resetPassword(email: String, recoveryHint: String, newPassword: String) {
    viewModelScope.launch {
      _isAuthBusy.value = true
      clearAuthMessages()
      val res = authRepository.resetPassword(email, recoveryHint, newPassword)
      _isAuthBusy.value = false
      res
        .onSuccess { _authNotice.value = "Password updated. You can sign in now." }
        .onFailure { _authError.value = it.message ?: "Unable to reset password." }
    }
  }

  fun signInSamplePortfolio() {
    viewModelScope.launch {
      _isAuthBusy.value = true
      clearAuthMessages()
      val user = authRepository.signInSamplePortfolio()
      _isAuthBusy.value = false
      _authState.value = AuthState.Authenticated(user)
      syncNotificationsForUser(user.id)
    }
  }

  fun logout() {
    viewModelScope.launch {
      authRepository.logout()
      _authState.value = AuthState.Unauthenticated
    }
  }

  fun updateProfile(fullName: String, currencyCode: String, monthlyTarget: Double) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch {
      authRepository
        .updateProfile(uid, fullName, currencyCode, monthlyTarget)
        .onSuccess { updated ->
          _authState.value = AuthState.Authenticated(updated)
          _toastEvents.emit("Profile updated")
        }
        .onFailure { _toastEvents.emit(it.message ?: "Update failed") }
    }
  }

  fun changePassword(currentPassword: String, newPassword: String) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch {
      authRepository
        .changePassword(uid, currentPassword, newPassword)
        .onSuccess { _toastEvents.emit("Password updated securely") }
        .onFailure { _toastEvents.emit(it.message ?: "Password change failed") }
    }
  }

  fun shiftSelectedMonth(delta: Int) {
    val parts = _selectedMonthKey.value.split("-")
    val cal = Calendar.getInstance()
    if (parts.size == 2) {
      cal.set(Calendar.YEAR, parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR))
      cal.set(Calendar.MONTH, ((parts[1].toIntOrNull() ?: 1) - 1).coerceIn(0, 11))
    }
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, delta)
    _selectedMonthKey.value = SimpleDateFormat("yyyy-MM", Locale.US).format(cal.time)
  }

  // --- Transactions ---
  fun saveTransaction(
    existing: TransactionEntity?,
    accountId: Long,
    category: CategoryEntity,
    type: TransactionType,
    amount: Double,
    title: String,
    merchant: String,
    notes: String,
    incomeSource: String,
    timestampEpochMs: Long,
  ) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    val allTxs = uiData.value.transactions
    viewModelScope.launch {
      if (existing == null) {
        financeRepository.addTransaction(
          userId = uid,
          accountId = accountId,
          categoryId = category.id,
          categoryName = category.name,
          type = type,
          amount = amount,
          title = title,
          merchant = merchant,
          notes = notes,
          incomeSource = incomeSource,
          timestampEpochMs = timestampEpochMs,
          allMonthTransactions = allTxs,
        )
        _toastEvents.emit("${type.label} recorded")
      } else {
        financeRepository.updateTransaction(
          existing.copy(
            accountId = accountId,
            categoryId = category.id,
            categoryName = category.name,
            type = type.name,
            amount = amount,
            title = title.trim(),
            merchant = merchant.trim(),
            notes = notes.trim(),
            incomeSource = incomeSource.trim(),
            timestampEpochMs = timestampEpochMs,
          ),
          allTxs,
        )
        _toastEvents.emit("Transaction updated")
      }
    }
  }

  fun deleteTransaction(tx: TransactionEntity) {
    viewModelScope.launch {
      financeRepository.deleteTransaction(tx)
      _toastEvents.emit("Transaction removed")
    }
  }

  fun addCustomCategory(name: String, type: TransactionType) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    if (name.isBlank()) return
    viewModelScope.launch {
      financeRepository.addCategory(uid, name, type)
      _toastEvents.emit("Category \"$name\" added")
    }
  }

  // --- Accounts ---
  fun saveAccount(existing: AccountEntity?, name: String, type: AccountType, balance: Double, institution: String, lastFour: String) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch {
      val entity =
        existing?.copy(
          name = name.trim(),
          type = type.name,
          balance = balance,
          institution = institution.trim(),
          lastFourDigits = lastFour.take(4).ifBlank { "0000" },
        )
          ?: AccountEntity(
            userId = uid,
            name = name.trim(),
            type = type.name,
            balance = balance,
            institution = institution.trim().ifBlank { "Personal Vault" },
            lastFourDigits = lastFour.take(4).ifBlank { "0000" },
          )
      financeRepository.saveAccount(entity)
      _toastEvents.emit("Account saved")
    }
  }

  fun deleteAccount(accountId: Long) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch {
      financeRepository.deleteAccount(accountId, uid)
      _toastEvents.emit("Account removed")
    }
  }

  // --- Budgets ---
  fun saveBudget(existing: BudgetEntity?, category: CategoryEntity?, limitAmount: Double, alertThresholdPercent: Int) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    val monthKey = _selectedMonthKey.value
    val allTxs = uiData.value.transactions
    viewModelScope.launch {
      val budget =
        existing?.copy(
          categoryId = category?.id,
          categoryName = category?.name ?: "Overall Monthly",
          limitAmount = limitAmount,
          alertThresholdPercent = alertThresholdPercent,
        )
          ?: BudgetEntity(
            userId = uid,
            categoryId = category?.id,
            categoryName = category?.name ?: "Overall Monthly",
            monthKey = monthKey,
            limitAmount = limitAmount,
            alertThresholdPercent = alertThresholdPercent,
          )
      financeRepository.upsertBudget(budget, allTxs)
      _toastEvents.emit("Budget saved")
    }
  }

  fun deleteBudget(budgetId: Long) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch {
      financeRepository.deleteBudget(budgetId, uid)
      _toastEvents.emit("Budget deleted")
    }
  }

  // --- Savings Goals ---
  fun saveSavingsGoal(existing: SavingsGoalEntity?, title: String, targetAmount: Double, savedAmount: Double, targetDateEpochMs: Long) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch {
      val entity =
        existing?.copy(
          title = title.trim(),
          targetAmount = targetAmount,
          savedAmount = savedAmount,
          targetDateEpochMs = targetDateEpochMs,
        )
          ?: SavingsGoalEntity(
            userId = uid,
            title = title.trim(),
            targetAmount = targetAmount,
            savedAmount = savedAmount,
            targetDateEpochMs = targetDateEpochMs,
          )
      financeRepository.saveSavingsGoal(entity)
      _toastEvents.emit("Savings goal saved")
    }
  }

  fun contributeToGoal(goalId: Long, amount: Double, fromAccountId: Long?) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch {
      financeRepository.contributeToSavingsGoal(uid, goalId, amount, fromAccountId)
      _toastEvents.emit("Contribution added to goal")
    }
  }

  fun deleteGoal(goalId: Long) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch {
      financeRepository.deleteSavingsGoal(goalId, uid)
      _toastEvents.emit("Savings goal deleted")
    }
  }

  // --- Bills ---
  fun saveBill(existing: BillEntity?, title: String, amount: Double, dueDateEpochMs: Long, category: CategoryEntity, accountId: Long, recurrence: String) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch {
      val bill =
        existing?.copy(
          title = title.trim(),
          amount = amount,
          dueDateEpochMs = dueDateEpochMs,
          categoryId = category.id,
          categoryName = category.name,
          accountId = accountId,
          recurrence = recurrence,
        )
          ?: BillEntity(
            userId = uid,
            title = title.trim(),
            amount = amount,
            dueDateEpochMs = dueDateEpochMs,
            categoryId = category.id,
            categoryName = category.name,
            accountId = accountId,
            recurrence = recurrence,
          )
      financeRepository.saveBill(bill)
      syncNotificationsForUser(uid)
      _toastEvents.emit("Bill reminder saved")
    }
  }

  fun markBillPaid(billId: Long) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    val allTxs = uiData.value.transactions
    viewModelScope.launch {
      financeRepository.markBillPaid(uid, billId, allTxs)
      _toastEvents.emit("Bill paid & logged to expenses")
    }
  }

  fun deleteBill(billId: Long) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch {
      financeRepository.deleteBill(billId, uid)
      _toastEvents.emit("Bill removed")
    }
  }

  // --- Notifications ---
  private fun syncNotificationsForUser(userId: Long) {
    viewModelScope.launch {
      val current = uiData.value
      financeRepository.syncSystemNotifications(userId, current.bills, current.transactions)
    }
  }

  fun markNotificationRead(id: Long) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch { financeRepository.markNotificationRead(id, uid) }
  }

  fun markAllNotificationsRead() {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch { financeRepository.markAllNotificationsRead(uid) }
  }

  fun deleteNotification(id: Long) {
    val uid = (authState.value as? AuthState.Authenticated)?.user?.id ?: return
    viewModelScope.launch { financeRepository.deleteNotification(id, uid) }
  }

  // --- Reports & Statements ---
  fun exportPdfStatement(uri: Uri) {
    val snapshot = uiData.value
    val user = snapshot.user ?: return
    val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val periodTxs =
      snapshot.transactions.filter {
        monthFmt.format(java.util.Date(it.timestampEpochMs)) == snapshot.selectedMonthKey
      }
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use { stream ->
              ReportExporter.writeMonthlyPdfReport(
                outputStream = stream,
                user = user,
                periodLabel = FinTrackFormatters.formatMonthLabel(snapshot.selectedMonthKey),
                accounts = snapshot.accounts,
                transactions = periodTxs.ifEmpty { snapshot.transactions },
                analytics = snapshot.analytics,
                currencySymbol = FinTrackFormatters.currencySymbol(user.currencyCode),
              )
            } ?: error("Unable to open destination file.")
          }
        }
      result
        .onSuccess { _toastEvents.emit("PDF financial report saved") }
        .onFailure { _toastEvents.emit("PDF export failed: ${it.message}") }
    }
  }

  fun exportCsvTransactions(uri: Uri) {
    val snapshot = uiData.value
    val accountsById = snapshot.accounts.associateBy { it.id }
    viewModelScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
            getApplication<Application>().contentResolver.openOutputStream(uri)?.use { stream ->
              ReportExporter.writeCsvExport(stream, snapshot.transactions, accountsById)
            } ?: error("Unable to open destination file.")
          }
        }
      result
        .onSuccess { _toastEvents.emit("CSV transaction history exported") }
        .onFailure { _toastEvents.emit("CSV export failed: ${it.message}") }
    }
  }
}

private data class FinTrackCore(
  val user: UserEntity,
  val accounts: List<AccountEntity>,
  val categories: List<CategoryEntity>,
  val transactions: List<TransactionEntity>,
  val budgets: List<BudgetEntity>,
)

private data class FinTrackAux(
  val goals: List<SavingsGoalEntity>,
  val notifications: List<NotificationEntity>,
  val bills: List<BillEntity>,
  val monthKey: String,
)
