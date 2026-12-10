package com.example.data.repository

import com.example.data.local.dao.FinTrackDao
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.AccountType
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BillRecurrence
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.NotificationEntity
import com.example.data.local.entity.NotificationType
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.local.entity.UserEntity
import com.example.data.security.PasswordSecurity
import com.example.data.security.SessionManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlinx.coroutines.flow.Flow

class AuthRepository(
  private val dao: FinTrackDao,
  private val sessionManager: SessionManager,
) {

  fun observeUser(userId: Long): Flow<UserEntity?> = dao.observeUser(userId)

  suspend fun restoreActiveUser(): UserEntity? {
    val userId = sessionManager.validateActiveUserId() ?: return null
    val user = dao.getUserById(userId)
    if (user == null) {
      sessionManager.clearSession()
    }
    return user
  }

  suspend fun register(
    fullName: String,
    email: String,
    password: String,
    recoveryHint: String,
    currencyCode: String = "USD",
    monthlyIncomeTarget: Double = 5000.0,
  ): Result<UserEntity> {
    val cleanName = fullName.trim()
    val cleanEmail = email.trim().lowercase(Locale.US)
    val cleanHint = recoveryHint.trim()
    if (cleanName.length < 2) return Result.failure(IllegalArgumentException("Enter your full name."))
    if (!cleanEmail.contains("@") || !cleanEmail.contains(".")) {
      return Result.failure(IllegalArgumentException("Enter a valid email address."))
    }
    if (password.length < 6) {
      return Result.failure(IllegalArgumentException("Password must be at least 6 characters."))
    }
    if (cleanHint.length < 2) {
      return Result.failure(IllegalArgumentException("Enter a recovery keyword for password reset."))
    }
    if (dao.getUserByEmail(cleanEmail) != null) {
      return Result.failure(IllegalArgumentException("An account with this email already exists."))
    }

    val salt = PasswordSecurity.generateSalt()
    val hash = PasswordSecurity.hashPassword(password, salt)
    val userId =
      dao.insertUser(
        UserEntity(
          fullName = cleanName,
          email = cleanEmail,
          passwordHash = hash,
          passwordSalt = salt,
          recoveryHint = cleanHint,
          currencyCode = currencyCode,
          monthlyIncomeTarget = monthlyIncomeTarget,
        )
      )

    seedDefaultCategoriesAndAccount(userId)
    sessionManager.createSession(userId)
    val created = dao.getUserById(userId)!!
    return Result.success(created)
  }

  suspend fun login(email: String, password: String): Result<UserEntity> {
    val cleanEmail = email.trim().lowercase(Locale.US)
    val user =
      dao.getUserByEmail(cleanEmail)
        ?: return Result.failure(IllegalArgumentException("No account found for that email."))
    val valid = PasswordSecurity.verifyPassword(password, user.passwordSalt, user.passwordHash)
    if (!valid) {
      return Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
    }
    sessionManager.createSession(user.id)
    return Result.success(user)
  }

  suspend fun resetPassword(
    email: String,
    recoveryHint: String,
    newPassword: String,
  ): Result<Unit> {
    val cleanEmail = email.trim().lowercase(Locale.US)
    val user =
      dao.getUserByEmail(cleanEmail)
        ?: return Result.failure(IllegalArgumentException("No account found for that email."))
    if (!user.recoveryHint.equals(recoveryHint.trim(), ignoreCase = true)) {
      return Result.failure(IllegalArgumentException("Recovery keyword does not match."))
    }
    if (newPassword.length < 6) {
      return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
    }
    val newSalt = PasswordSecurity.generateSalt()
    val newHash = PasswordSecurity.hashPassword(newPassword, newSalt)
    dao.updateUser(user.copy(passwordHash = newHash, passwordSalt = newSalt))
    return Result.success(Unit)
  }

  suspend fun updateProfile(
    userId: Long,
    fullName: String,
    currencyCode: String,
    monthlyIncomeTarget: Double,
  ): Result<UserEntity> {
    val user =
      dao.getUserById(userId)
        ?: return Result.failure(IllegalStateException("User not found."))
    val cleanName = fullName.trim()
    if (cleanName.length < 2) {
      return Result.failure(IllegalArgumentException("Name must be at least 2 characters."))
    }
    val updated =
      user.copy(
        fullName = cleanName,
        currencyCode = currencyCode,
        monthlyIncomeTarget = monthlyIncomeTarget.coerceAtLeast(0.0),
      )
    dao.updateUser(updated)
    return Result.success(updated)
  }

  suspend fun changePassword(
    userId: Long,
    currentPassword: String,
    newPassword: String,
  ): Result<Unit> {
    val user =
      dao.getUserById(userId)
        ?: return Result.failure(IllegalStateException("User not found."))
    if (!PasswordSecurity.verifyPassword(currentPassword, user.passwordSalt, user.passwordHash)) {
      return Result.failure(IllegalArgumentException("Current password is incorrect."))
    }
    if (newPassword.length < 6) {
      return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
    }
    val salt = PasswordSecurity.generateSalt()
    val hash = PasswordSecurity.hashPassword(newPassword, salt)
    dao.updateUser(user.copy(passwordHash = hash, passwordSalt = salt))
    return Result.success(Unit)
  }

  suspend fun signInSamplePortfolio(): UserEntity {
    val demoEmail = "alex.morgan@fintrack.local"
    val existing = dao.getUserByEmail(demoEmail)
    if (existing != null) {
      sessionManager.createSession(existing.id)
      return existing
    }
    val salt = PasswordSecurity.generateSalt()
    val hash = PasswordSecurity.hashPassword("FinTrack2026!", salt)
    val userId =
      dao.insertUser(
        UserEntity(
          fullName = "Alex Morgan",
          email = demoEmail,
          passwordHash = hash,
          passwordSalt = salt,
          recoveryHint = "emerald",
          currencyCode = "USD",
          monthlyIncomeTarget = 6800.0,
        )
      )
    seedSamplePortfolioData(userId)
    sessionManager.createSession(userId)
    return dao.getUserById(userId)!!
  }

  suspend fun logout() {
    sessionManager.clearSession()
  }

  private suspend fun seedDefaultCategoriesAndAccount(userId: Long) {
    val categories = defaultCategoriesForUser(userId)
    dao.insertCategories(categories)
    dao.insertAccount(
      AccountEntity(
        userId = userId,
        name = "Primary Checking",
        type = AccountType.CHECKING.name,
        balance = 0.0,
        institution = "FinTrack Vault",
        lastFourDigits = "1024",
        colorHex = 0xFF0F766E,
      )
    )
  }

  private suspend fun seedSamplePortfolioData(userId: Long) {
    dao.insertCategories(defaultCategoriesForUser(userId))
    val categories = dao.getCategoriesOnce(userId)
    val catByName = categories.associateBy { it.name }

    val checkingId =
      dao.insertAccount(
        AccountEntity(
          userId = userId,
          name = "Everyday Checking",
          type = AccountType.CHECKING.name,
          balance = 4680.50,
          institution = "Apex National",
          lastFourDigits = "4821",
          colorHex = 0xFF0F766E,
        )
      )
    val savingsId =
      dao.insertAccount(
        AccountEntity(
          userId = userId,
          name = "High-Yield Reserve",
          type = AccountType.SAVINGS.name,
          balance = 14250.00,
          institution = "Vault Direct",
          lastFourDigits = "9914",
          colorHex = 0xFF1D4ED8,
        )
      )
    val cardId =
      dao.insertAccount(
        AccountEntity(
          userId = userId,
          name = "Rewards Cashback",
          type = AccountType.CREDIT.name,
          balance = 1120.40,
          institution = "Meridian Card",
          lastFourDigits = "3308",
          colorHex = 0xFF334155,
        )
      )

    fun daysAgo(days: Int, hour: Int = 11): Long {
      val cal = Calendar.getInstance()
      cal.add(Calendar.DAY_OF_YEAR, -days)
      cal.set(Calendar.HOUR_OF_DAY, hour)
      cal.set(Calendar.MINUTE, 15)
      return cal.timeInMillis
    }

    fun daysAhead(days: Int): Long {
      val cal = Calendar.getInstance()
      cal.add(Calendar.DAY_OF_YEAR, days)
      cal.set(Calendar.HOUR_OF_DAY, 9)
      return cal.timeInMillis
    }

    fun tx(
      daysBack: Int,
      catName: String,
      type: TransactionType,
      amount: Double,
      title: String,
      merchant: String,
      accId: Long = checkingId,
      source: String = "",
      notes: String = "",
    ): TransactionEntity {
      val cat = catByName[catName] ?: categories.first()
      val ts = daysAgo(daysBack)
      return TransactionEntity(
        userId = userId,
        accountId = accId,
        categoryId = cat.id,
        categoryName = cat.name,
        type = type.name,
        amount = amount,
        title = title,
        merchant = merchant,
        incomeSource = source,
        notes = notes,
        timestampEpochMs = ts,
        createdAt = ts,
      )
    }

    val sampleTransactions =
      listOf(
        // Current month income & expenses
        tx(1, "Salary", TransactionType.INCOME, 5400.0, "Monthly Payroll", "Northstar Tech", checkingId, "Salary"),
        tx(4, "Freelance", TransactionType.INCOME, 1350.0, "Design Sprint Retainer", "Studio K", savingsId, "Freelance"),
        tx(0, "Food", TransactionType.EXPENSE, 64.80, "Whole Foods Market", "Whole Foods", cardId),
        tx(1, "Food", TransactionType.EXPENSE, 18.50, "Artisan Roast Coffee", "Blue Bottle", cardId),
        tx(2, "Food", TransactionType.EXPENSE, 18.50, "Artisan Roast Coffee", "Blue Bottle", cardId, notes = "Check duplicate charge"),
        tx(3, "Housing", TransactionType.EXPENSE, 1750.0, "Apartment Rent", "Oakwood Properties", checkingId),
        tx(5, "Travel", TransactionType.EXPENSE, 420.00, "Regional Flight Booking", "Delta Air Lines", cardId, notes = "Above usual travel avg"),
        tx(6, "Utilities", TransactionType.EXPENSE, 142.30, "Fiber & Electric Bundle", "Metro Grid", checkingId),
        tx(7, "Shopping", TransactionType.EXPENSE, 189.00, "Running Shoes & Gear", "Nike Store", cardId),
        tx(9, "Health", TransactionType.EXPENSE, 75.00, "Wellness & Gym Membership", "Equinox", cardId),
        tx(11, "Entertainment", TransactionType.EXPENSE, 48.00, "Cinema & Streaming", "AMC / Spotify", cardId),
        // Last month (~32-55 days ago)
        tx(32, "Salary", TransactionType.INCOME, 5400.0, "Monthly Payroll", "Northstar Tech", checkingId, "Salary"),
        tx(38, "Freelance", TransactionType.INCOME, 920.0, "Product Audit Consulting", "Vanguard Labs", savingsId, "Freelance"),
        tx(33, "Housing", TransactionType.EXPENSE, 1750.0, "Apartment Rent", "Oakwood Properties", checkingId),
        tx(35, "Food", TransactionType.EXPENSE, 290.40, "Monthly Groceries", "Trader Joe's", cardId),
        tx(40, "Utilities", TransactionType.EXPENSE, 136.00, "Fiber & Electric Bundle", "Metro Grid", checkingId),
        tx(43, "Travel", TransactionType.EXPENSE, 118.00, "Metro & Rideshare Pass", "Uber / Transit", cardId),
        tx(46, "Shopping", TransactionType.EXPENSE, 124.50, "Home Desk Accessories", "IKEA", cardId),
        tx(50, "Entertainment", TransactionType.EXPENSE, 62.00, "Concert Tickets", "LiveNation", cardId),
        // 2 months ago (~62-80 days ago)
        tx(63, "Salary", TransactionType.INCOME, 5200.0, "Monthly Payroll", "Northstar Tech", checkingId, "Salary"),
        tx(65, "Housing", TransactionType.EXPENSE, 1750.0, "Apartment Rent", "Oakwood Properties", checkingId),
        tx(68, "Food", TransactionType.EXPENSE, 315.00, "Groceries & Dining", "Fresh Market", cardId),
        tx(72, "Travel", TransactionType.EXPENSE, 140.00, "Fuel & Commute", "Shell", cardId),
        tx(76, "Health", TransactionType.EXPENSE, 95.00, "Dental Checkup", "City Dental", checkingId),
      )
    dao.insertTransactions(sampleTransactions)

    val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Calendar.getInstance().time)
    val foodCat = catByName["Food"]
    val travelCat = catByName["Travel"]
    val shoppingCat = catByName["Shopping"]

    dao.insertBudget(
      BudgetEntity(
        userId = userId,
        categoryId = null,
        categoryName = "Overall Monthly",
        monthKey = monthKey,
        limitAmount = 3200.0,
        alertThresholdPercent = 80,
      )
    )
    if (foodCat != null) {
      dao.insertBudget(
        BudgetEntity(
          userId = userId,
          categoryId = foodCat.id,
          categoryName = foodCat.name,
          monthKey = monthKey,
          limitAmount = 450.0,
          alertThresholdPercent = 80,
        )
      )
    }
    if (travelCat != null) {
      dao.insertBudget(
        BudgetEntity(
          userId = userId,
          categoryId = travelCat.id,
          categoryName = travelCat.name,
          monthKey = monthKey,
          limitAmount = 350.0,
          alertThresholdPercent = 80,
        )
      )
    }
    if (shoppingCat != null) {
      dao.insertBudget(
        BudgetEntity(
          userId = userId,
          categoryId = shoppingCat.id,
          categoryName = shoppingCat.name,
          monthKey = monthKey,
          limitAmount = 300.0,
          alertThresholdPercent = 80,
        )
      )
    }

    dao.insertSavingsGoal(
      SavingsGoalEntity(
        userId = userId,
        title = "Emergency Reserve (6 Mo)",
        targetAmount = 18000.0,
        savedAmount = 14250.0,
        targetDateEpochMs = daysAhead(120),
        colorHex = 0xFF0F766E,
      )
    )
    dao.insertSavingsGoal(
      SavingsGoalEntity(
        userId = userId,
        title = "Kyoto Autumn Trip",
        targetAmount = 4200.0,
        savedAmount = 2350.0,
        targetDateEpochMs = daysAhead(210),
        colorHex = 0xFF1D4ED8,
      )
    )

    val utilCat = catByName["Utilities"] ?: categories.first()
    val entCat = catByName["Entertainment"] ?: categories.first()
    dao.insertBill(
      BillEntity(
        userId = userId,
        title = "Cloud Storage & Suite",
        amount = 19.99,
        dueDateEpochMs = daysAhead(3),
        categoryId = entCat.id,
        categoryName = entCat.name,
        accountId = cardId,
        recurrence = BillRecurrence.MONTHLY.name,
      )
    )
    dao.insertBill(
      BillEntity(
        userId = userId,
        title = "City Water & Gas",
        amount = 88.40,
        dueDateEpochMs = daysAhead(5),
        categoryId = utilCat.id,
        categoryName = utilCat.name,
        accountId = checkingId,
        recurrence = BillRecurrence.MONTHLY.name,
      )
    )

    dao.insertNotification(
      NotificationEntity(
        userId = userId,
        title = "Travel budget exceeded",
        message = "Travel spending ($420.00) is over your $350.00 monthly limit.",
        type = NotificationType.OVERSPEND.name,
        referenceKey = "seed_travel_overspend_$monthKey",
      )
    )
  }

  companion object {
    fun defaultCategoriesForUser(userId: Long): List<CategoryEntity> =
      listOf(
        CategoryEntity(userId = userId, name = "Food", type = TransactionType.EXPENSE.name, iconName = "Restaurant", colorHex = 0xFFD97706),
        CategoryEntity(userId = userId, name = "Housing", type = TransactionType.EXPENSE.name, iconName = "Home", colorHex = 0xFF0F766E),
        CategoryEntity(userId = userId, name = "Travel", type = TransactionType.EXPENSE.name, iconName = "Flight", colorHex = 0xFF2563EB),
        CategoryEntity(userId = userId, name = "Shopping", type = TransactionType.EXPENSE.name, iconName = "ShoppingBag", colorHex = 0xFFDB2777),
        CategoryEntity(userId = userId, name = "Utilities", type = TransactionType.EXPENSE.name, iconName = "Bolt", colorHex = 0xFF0891B2),
        CategoryEntity(userId = userId, name = "Health", type = TransactionType.EXPENSE.name, iconName = "Favorite", colorHex = 0xFFDC2626),
        CategoryEntity(userId = userId, name = "Entertainment", type = TransactionType.EXPENSE.name, iconName = "Movie", colorHex = 0xFF7C3AED),
        CategoryEntity(userId = userId, name = "Salary", type = TransactionType.INCOME.name, iconName = "Work", colorHex = 0xFF059669),
        CategoryEntity(userId = userId, name = "Freelance", type = TransactionType.INCOME.name, iconName = "Laptop", colorHex = 0xFF0D9488),
        CategoryEntity(userId = userId, name = "Investments", type = TransactionType.INCOME.name, iconName = "TrendingUp", colorHex = 0xFF1D4ED8),
        CategoryEntity(userId = userId, name = "Other Income", type = TransactionType.INCOME.name, iconName = "Payments", colorHex = 0xFF475569),
      )
  }
}
