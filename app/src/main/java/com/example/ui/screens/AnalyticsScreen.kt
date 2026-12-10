package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.domain.InsightSeverity
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.DailySpendSparkChart
import com.example.ui.components.FinTrackFormatters
import com.example.ui.components.IncomeVsExpenseBarChart
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.FinTrackUiData

@Composable
fun AnalyticsScreen(
  data: FinTrackUiData,
  onPrevMonth: () -> Unit,
  onNextMonth: () -> Unit,
  onExportPdf: () -> Unit,
  onExportCsv: () -> Unit,
) {
  val currency = data.user?.currencyCode ?: "USD"
  val analytics = data.analytics

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Month Switcher
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = RoundedCornerShape(16.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(onClick = onPrevMonth, modifier = Modifier.testTag("analytics_prev_month")) {
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous month")
            }
            Text(
              text = FinTrackFormatters.formatMonthLabel(data.selectedMonthKey),
              style = MaterialTheme.typography.titleMedium,
            )
            IconButton(onClick = onNextMonth, modifier = Modifier.testTag("analytics_next_month")) {
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next month")
            }
          }
        }
      }

      // KPI Summary Row
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          KpiCard(
            title = "Savings Rate",
            value = "${analytics.savingsRatePercent.toInt()}%",
            subtitle = "Monthly net ratio",
            accent = if (analytics.savingsRatePercent >= 15.0) IncomeGreen else WarningAmber,
            modifier = Modifier.weight(1f),
          )
          KpiCard(
            title = "MoM Spend",
            value = String.format("%+.0f%%", analytics.expenseMoMChangePercent),
            subtitle = "vs previous month",
            accent = if (analytics.expenseMoMChangePercent <= 0.0) IncomeGreen else ExpenseRed,
            modifier = Modifier.weight(1f),
          )
          KpiCard(
            title = "YTD Net",
            value = FinTrackFormatters.formatMoney(analytics.ytdIncome - analytics.ytdExpense, currency),
            subtitle = "Annual balance",
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
        }
      }

      // Income vs Expenses Chart
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = RoundedCornerShape(20.dp),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Income vs. Expenses (6 Months)", style = MaterialTheme.typography.titleLarge)
            IncomeVsExpenseBarChart(series = analytics.monthlySeries)
          }
        }
      }

      // Category-wise Analysis
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = RoundedCornerShape(20.dp),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Category Breakdown", style = MaterialTheme.typography.titleLarge)
            CategoryDonutChart(
              breakdown = analytics.categoryBreakdown,
              totalAmount = analytics.currentMonthExpense,
              currencyCode = currency,
            )
          }
        }
      }

      // Daily Spending Trend
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = RoundedCornerShape(20.dp),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Daily Spending Cadence", style = MaterialTheme.typography.titleLarge)
            DailySpendSparkChart(dailySeries = analytics.dailyExpenseSeries)
          }
        }
      }

      // Smart Spending Insights (Module 9)
      item {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text("Smart Spending Insights", style = MaterialTheme.typography.titleLarge)
        }
      }

      items(data.insights, key = { it.id }) { insight ->
        val (accent, icon) =
          when (insight.severity) {
            InsightSeverity.ALERT -> ExpenseRed to Icons.Rounded.WarningAmber
            InsightSeverity.WARNING -> WarningAmber to Icons.Rounded.WarningAmber
            InsightSeverity.POSITIVE -> IncomeGreen to Icons.Rounded.ThumbUp
            InsightSeverity.INFO -> MaterialTheme.colorScheme.primary to Icons.Rounded.Info
          }
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
          shape = RoundedCornerShape(16.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Box(
              modifier = Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(icon, contentDescription = insight.category, tint = accent, modifier = Modifier.size(20.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
              Text(insight.category.uppercase(), style = MaterialTheme.typography.labelMedium, color = accent)
              Text(insight.title, style = MaterialTheme.typography.titleMedium)
              Text(
                insight.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Reports & Statements (Module 8)
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = RoundedCornerShape(20.dp),
        ) {
          Column(modifier = Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Reports & Statements", style = MaterialTheme.typography.titleLarge)
            Text(
              "Annual YTD Income: ${FinTrackFormatters.formatMoney(analytics.ytdIncome, currency)}  •  YTD Expenses: ${FinTrackFormatters.formatMoney(analytics.ytdExpense, currency)}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = onExportPdf,
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_pdf_button"),
              ) {
                Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Download PDF statement")
                Spacer(Modifier.width(6.dp))
                Text("PDF Report")
              }
              OutlinedButton(
                onClick = onExportCsv,
                modifier = Modifier.weight(1f).height(48.dp).testTag("export_csv_button"),
              ) {
                Icon(Icons.Rounded.Download, contentDescription = "Export CSV history")
                Spacer(Modifier.width(6.dp))
                Text("CSV Export")
              }
            }
          }
        }
      }

      item { Spacer(Modifier.height(72.dp)) }
    }
  }
}

@Composable
private fun KpiCard(
  title: String,
  value: String,
  subtitle: String,
  accent: androidx.compose.ui.graphics.Color,
  modifier: Modifier = Modifier,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shape = RoundedCornerShape(16.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
      Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(value, style = TabularNumberStyle, color = accent, maxLines = 1)
      Text(subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
  }
}
