package com.example.domain

import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

enum class InsightSeverity {
  INFO,
  WARNING,
  ALERT,
  POSITIVE,
}

data class SpendingInsight(
  val id: String,
  val title: String,
  val description: String,
  val category: String,
  val severity: InsightSeverity,
)

data class MonthlyBarPoint(
  val monthKey: String,
  val label: String,
  val income: Double,
  val expense: Double,
)

data class CategoryBreakdownItem(
  val categoryName: String,
  val amount: Double,
  val percentage: Double,
  val colorHex: Long,
)

data class AnalyticsSnapshot(
  val currentMonthIncome: Double,
  val currentMonthExpense: Double,
  val previousMonthExpense: Double,
  val expenseMoMChangePercent: Double,
  val savingsRatePercent: Double,
  val ytdIncome: Double,
  val ytdExpense: Double,
  val monthlySeries: List<MonthlyBarPoint>,
  val categoryBreakdown: List<CategoryBreakdownItem>,
  val dailyExpenseSeries: List<Pair<Int, Double>>,
)

object SmartInsightsEngine {

  fun buildAnalytics(
    transactions: List<TransactionEntity>,
    categories: List<CategoryEntity>,
    selectedMonthKey: String,
  ): AnalyticsSnapshot {
    val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val labelFmt = SimpleDateFormat("MMM", Locale.US)
    val yearFmt = SimpleDateFormat("yyyy", Locale.US)

    val cal = Calendar.getInstance()
    val monthParts = selectedMonthKey.split("-")
    if (monthParts.size == 2) {
      cal.set(Calendar.YEAR, monthParts[0].toIntOrNull() ?: cal.get(Calendar.YEAR))
      cal.set(Calendar.MONTH, ((monthParts[1].toIntOrNull() ?: 1) - 1).coerceIn(0, 11))
    }
    cal.set(Calendar.DAY_OF_MONTH, 1)

    val prevCal = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
    val prevMonthKey = monthFmt.format(prevCal.time)
    val selectedYear = yearFmt.format(cal.time)

    val currentMonthTxs = transactions.filter { monthFmt.format(Date(it.timestampEpochMs)) == selectedMonthKey }
    val prevMonthTxs = transactions.filter { monthFmt.format(Date(it.timestampEpochMs)) == prevMonthKey }
    val ytdTxs = transactions.filter { yearFmt.format(Date(it.timestampEpochMs)) == selectedYear }

    val currIncome = currentMonthTxs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
    val currExpense = currentMonthTxs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
    val prevExpense = prevMonthTxs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }

    val momChange =
      if (prevExpense > 0.0) ((currExpense - prevExpense) / prevExpense) * 100.0
      else if (currExpense > 0.0) 100.0 else 0.0

    val savingsRate =
      if (currIncome > 0.0) ((currIncome - currExpense) / currIncome) * 100.0 else 0.0

    val ytdIncome = ytdTxs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
    val ytdExpense = ytdTxs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }

    val monthlySeries =
      (5 downTo 0).map { offset ->
        val mCal = (cal.clone() as Calendar).apply { add(Calendar.MONTH, -offset) }
        val key = monthFmt.format(mCal.time)
        val lbl = labelFmt.format(mCal.time)
        val txs = transactions.filter { monthFmt.format(Date(it.timestampEpochMs)) == key }
        MonthlyBarPoint(
          monthKey = key,
          label = lbl,
          income = txs.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount },
          expense = txs.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount },
        )
      }

    val catColorMap = categories.associate { it.name to it.colorHex }
    val expenseByCat =
      currentMonthTxs
        .filter { it.type == TransactionType.EXPENSE.name }
        .groupBy { it.categoryName }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
        .entries
        .sortedByDescending { it.value }

    val totalExp = expenseByCat.sumOf { it.value }
    val breakdown =
      expenseByCat.map { (name, amt) ->
        CategoryBreakdownItem(
          categoryName = name,
          amount = amt,
          percentage = if (totalExp > 0.0) (amt / totalExp) * 100.0 else 0.0,
          colorHex = catColorMap[name] ?: 0xFF0F766E,
        )
      }

    val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val dayMap =
      currentMonthTxs
        .filter { it.type == TransactionType.EXPENSE.name }
        .groupBy {
          val c = Calendar.getInstance().apply { timeInMillis = it.timestampEpochMs }
          c.get(Calendar.DAY_OF_MONTH)
        }
        .mapValues { (_, list) -> list.sumOf { it.amount } }
    val dailySeries = (1..maxDays).map { day -> day to (dayMap[day] ?: 0.0) }

    return AnalyticsSnapshot(
      currentMonthIncome = currIncome,
      currentMonthExpense = currExpense,
      previousMonthExpense = prevExpense,
      expenseMoMChangePercent = momChange,
      savingsRatePercent = savingsRate,
      ytdIncome = ytdIncome,
      ytdExpense = ytdExpense,
      monthlySeries = monthlySeries,
      categoryBreakdown = breakdown,
      dailyExpenseSeries = dailySeries,
    )
  }

  fun generateInsights(
    transactions: List<TransactionEntity>,
    accounts: List<AccountEntity>,
    bills: List<BillEntity>,
    selectedMonthKey: String,
    currencySymbol: String = "$",
  ): List<SpendingInsight> {
    val insights = mutableListOf<SpendingInsight>()
    val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US)
    val expenses = transactions.filter { it.type == TransactionType.EXPENSE.name }
    val currMonthExpenses = expenses.filter { monthFmt.format(Date(it.timestampEpochMs)) == selectedMonthKey }

    if (expenses.isEmpty()) {
      insights +=
        SpendingInsight(
          id = "empty_start",
          title = "Ready for smart insights",
          description = "Log expenses and income to unlock anomaly alerts, duplicate checks, and monthly comparisons.",
          category = "Overview",
          severity = InsightSeverity.INFO,
        )
      return insights
    }

    // 1. Duplicate Transaction Detection (within 48 hours, same amount and same category or similar title)
    val sortedExp = expenses.sortedByDescending { it.timestampEpochMs }
    val fortyEightHoursMs = 48L * 60L * 60L * 1000L
    val detectedPairs = mutableSetOf<String>()
    for (i in sortedExp.indices) {
      val a = sortedExp[i]
      for (j in i + 1 until sortedExp.size) {
        val b = sortedExp[j]
        if (a.timestampEpochMs - b.timestampEpochMs > fortyEightHoursMs) break
        val sameAmount = abs(a.amount - b.amount) < 0.01
        val sameCategoryOrTitle =
          a.categoryName == b.categoryName ||
            a.title.equals(b.title, ignoreCase = true) ||
            (a.merchant.isNotBlank() && a.merchant.equals(b.merchant, ignoreCase = true))
        if (sameAmount && sameCategoryOrTitle) {
          val key = "${minOf(a.id, b.id)}_${maxOf(a.id, b.id)}"
          if (detectedPairs.add(key)) {
            insights +=
              SpendingInsight(
                id = "dup_$key",
                title = "Possible duplicate charge detected",
                description =
                  String.format(
                    Locale.US,
                    "Two %s%s%.2f expenses for \"%s\" occurred within 48 hours.",
                    currencySymbol,
                    "",
                    a.amount,
                    a.title,
                  ),
                category = "Duplicate Check",
                severity = InsightSeverity.WARNING,
              )
          }
        }
      }
    }

    // 2. Unusual Spending Patterns (transactions >= 1.75x category historical average)
    val byCat = expenses.groupBy { it.categoryName }
    for (tx in currMonthExpenses) {
      val peers = byCat[tx.categoryName].orEmpty()
      if (peers.size >= 2) {
        val avg = peers.map { it.amount }.average()
        if (avg > 0.0 && tx.amount >= avg * 1.75 && tx.amount >= 50.0) {
          insights +=
            SpendingInsight(
              id = "anomaly_${tx.id}",
              title = "Unusual ${tx.categoryName} spend",
              description =
                String.format(
                  Locale.US,
                  "\"%s\" (%s%.2f) is %.1fx higher than your usual %s average (%s%.2f).",
                  tx.title,
                  currencySymbol,
                  tx.amount,
                  tx.amount / avg,
                  tx.categoryName,
                  currencySymbol,
                  avg,
                ),
              category = "Anomaly Detection",
              severity = InsightSeverity.ALERT,
            )
        }
      }
    }

    // 3. Monthly Expense Comparison
    val cal = Calendar.getInstance()
    val parts = selectedMonthKey.split("-")
    if (parts.size == 2) {
      cal.set(Calendar.YEAR, parts[0].toIntOrNull() ?: cal.get(Calendar.YEAR))
      cal.set(Calendar.MONTH, ((parts[1].toIntOrNull() ?: 1) - 1).coerceIn(0, 11))
    }
    cal.add(Calendar.MONTH, -1)
    val prevMonthKey = monthFmt.format(cal.time)
    val prevMonthExpenses = expenses.filter { monthFmt.format(Date(it.timestampEpochMs)) == prevMonthKey }

    val currTotal = currMonthExpenses.sumOf { it.amount }
    val prevTotal = prevMonthExpenses.sumOf { it.amount }
    if (prevTotal > 0.0 && currTotal > 0.0) {
      val diffPct = ((currTotal - prevTotal) / prevTotal) * 100.0
      if (diffPct > 10.0) {
        insights +=
          SpendingInsight(
            id = "mom_up_$selectedMonthKey",
            title = "Monthly spending trending higher",
            description =
              String.format(
                Locale.US,
                "Spending this month (%s%.2f) is %.0f%% above last month (%s%.2f).",
                currencySymbol,
                currTotal,
                diffPct,
                currencySymbol,
                prevTotal,
              ),
            category = "Monthly Comparison",
            severity = InsightSeverity.WARNING,
          )
      } else if (diffPct < -5.0) {
        insights +=
          SpendingInsight(
            id = "mom_down_$selectedMonthKey",
            title = "Monthly expenses reduced",
            description =
              String.format(
                Locale.US,
                "Great discipline! You spent %.0f%% less this month (%s%.2f vs %s%.2f).",
                abs(diffPct),
                currencySymbol,
                currTotal,
                currencySymbol,
                prevTotal,
              ),
            category = "Monthly Comparison",
            severity = InsightSeverity.POSITIVE,
          )
      }
    }

    // 4. Rule-based Savings & Cashflow Observations
    val currIncome =
      transactions
        .filter { it.type == TransactionType.INCOME.name && monthFmt.format(Date(it.timestampEpochMs)) == selectedMonthKey }
        .sumOf { it.amount }
    if (currIncome > 0.0) {
      val savingsRate = ((currIncome - currTotal) / currIncome) * 100.0
      if (savingsRate >= 20.0) {
        insights +=
          SpendingInsight(
            id = "savings_strong_$selectedMonthKey",
            title = "Strong ${savingsRate.toInt()}% savings rate",
            description = "You are exceeding the 20% savings benchmark this month. Consider allocating surplus to a savings goal.",
            category = "Rule-Based Advice",
            severity = InsightSeverity.POSITIVE,
          )
      } else if (savingsRate < 10.0) {
        insights +=
          SpendingInsight(
            id = "savings_low_$selectedMonthKey",
            title = "Tight monthly savings margin",
            description =
              String.format(
                Locale.US,
                "Your current savings rate is %.1f%%. Trimming discretionary shopping or dining by 15%% can restore your buffer.",
                savingsRate.coerceAtLeast(0.0),
              ),
            category = "Rule-Based Advice",
            severity = InsightSeverity.ALERT,
          )
      }
    }

    // 5. Weekend vs Weekday Spending Pattern
    var weekendTotal = 0.0
    var weekdayTotal = 0.0
    for (tx in currMonthExpenses) {
      val c = Calendar.getInstance().apply { timeInMillis = tx.timestampEpochMs }
      val dow = c.get(Calendar.DAY_OF_WEEK)
      if (dow == Calendar.SATURDAY || dow == Calendar.SUNDAY) weekendTotal += tx.amount else weekdayTotal += tx.amount
    }
    if (currTotal > 0.0 && (weekendTotal / currTotal) >= 0.42) {
      insights +=
        SpendingInsight(
          id = "weekend_skew_$selectedMonthKey",
          title = "High weekend spending concentration",
          description =
            String.format(
              Locale.US,
              "%.0f%% of your monthly expenses happen on weekends (%s%.2f). Setting a weekend cap can curb impulse buys.",
              (weekendTotal / currTotal) * 100.0,
              currencySymbol,
              weekendTotal,
            ),
          category = "Behavior Pattern",
          severity = InsightSeverity.INFO,
        )
    }

    // 6. Upcoming Bills Coverage Check
    val unpaidBills = bills.filter { !it.isPaid }.sumOf { it.amount }
    val liquidBalance = accounts.filter { it.type != "CREDIT" }.sumOf { it.balance }
    if (unpaidBills > 0.0 && liquidBalance < unpaidBills) {
      insights +=
        SpendingInsight(
          id = "bill_coverage",
          title = "Upcoming bills exceed liquid cash",
          description =
            String.format(
              Locale.US,
              "Unpaid bills total %s%.2f while liquid accounts hold %s%.2f.",
              currencySymbol,
              unpaidBills,
              currencySymbol,
              liquidBalance,
            ),
          category = "Cashflow Alert",
          severity = InsightSeverity.ALERT,
        )
    }

    return insights
  }
}
