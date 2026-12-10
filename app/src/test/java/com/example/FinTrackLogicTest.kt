package com.example

import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.domain.SmartInsightsEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FinTrackLogicTest {

  @Test
  fun smartInsightsDetectsDuplicatesAndAnomalies() {
    val now = System.currentTimeMillis()
    val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).format(Date(now))
    val categories =
      listOf(
        CategoryEntity(id = 1, userId = 1, name = "Food", type = TransactionType.EXPENSE.name, iconName = "Restaurant", colorHex = 0xFFD97706),
        CategoryEntity(id = 2, userId = 1, name = "Salary", type = TransactionType.INCOME.name, iconName = "Work", colorHex = 0xFF059669),
      )
    val txs =
      listOf(
        TransactionEntity(id = 1, userId = 1, accountId = 1, categoryId = 2, categoryName = "Salary", type = TransactionType.INCOME.name, amount = 5000.0, title = "Payroll", timestampEpochMs = now - 100000),
        TransactionEntity(id = 2, userId = 1, accountId = 1, categoryId = 1, categoryName = "Food", type = TransactionType.EXPENSE.name, amount = 18.50, title = "Coffee Shop", timestampEpochMs = now - 50000),
        TransactionEntity(id = 3, userId = 1, accountId = 1, categoryId = 1, categoryName = "Food", type = TransactionType.EXPENSE.name, amount = 18.50, title = "Coffee Shop", timestampEpochMs = now - 10000),
        TransactionEntity(id = 4, userId = 1, accountId = 1, categoryId = 1, categoryName = "Food", type = TransactionType.EXPENSE.name, amount = 450.0, title = "Catering Event", timestampEpochMs = now - 5000),
      )
    val accounts = listOf(AccountEntity(id = 1, userId = 1, name = "Checking", balance = 4000.0))

    val analytics = SmartInsightsEngine.buildAnalytics(txs, categories, monthKey)
    assertEquals(5000.0, analytics.currentMonthIncome, 0.01)
    assertEquals(487.0, analytics.currentMonthExpense, 0.01)

    val insights = SmartInsightsEngine.generateInsights(txs, accounts, emptyList(), monthKey)
    assertTrue(insights.any { it.category == "Duplicate Check" })
    assertTrue(insights.any { it.category == "Anomaly Detection" })
  }
}
