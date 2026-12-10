package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.ui.components.FinTrackFormatters
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.VaultEmerald
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.FinTrackUiData

@Composable
fun DashboardScreen(
  data: FinTrackUiData,
  onAddIncome: () -> Unit,
  onAddExpense: () -> Unit,
  onOpenAccounts: () -> Unit,
  onOpenReports: () -> Unit,
  onViewAllTransactions: () -> Unit,
  onViewPlanning: () -> Unit,
  onEditTransaction: (TransactionEntity) -> Unit,
) {
  val currency = data.user?.currencyCode ?: "USD"
  val upcomingBills = data.bills.filter { !it.isPaid }.take(3)

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Net Worth & Cashflow Card
      item {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(24.dp))
              .background(
                Brush.linearGradient(listOf(MidnightNavy, MidnightSlate, VaultEmerald.copy(alpha = 0.85f)))
              )
              .padding(22.dp)
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text(
                  text = "NET WORTH",
                  style = MaterialTheme.typography.labelMedium,
                  color = Color.White.copy(alpha = 0.72f),
                )
                Text(
                  text = FinTrackFormatters.formatMoney(data.netWorth, currency),
                  style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.displayLarge.fontSize),
                  color = Color.White,
                )
              }
              Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(50),
              ) {
                Text(
                  text = "Savings ${data.analytics.savingsRatePercent.toInt()}%",
                  style = MaterialTheme.typography.labelLarge,
                  color = Color.White,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              CashflowPill(
                label = "Month Income",
                amount = FinTrackFormatters.formatMoney(data.analytics.currentMonthIncome, currency),
                icon = Icons.Rounded.ArrowDownward,
                tint = Color(0xFF34D399),
                modifier = Modifier.weight(1f),
              )
              CashflowPill(
                label = "Month Expense",
                amount = FinTrackFormatters.formatMoney(data.analytics.currentMonthExpense, currency),
                icon = Icons.Rounded.ArrowUpward,
                tint = Color(0xFFF87171),
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Quick Actions Row
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          item {
            QuickActionButton(
              icon = Icons.Rounded.Add,
              label = "Add Income",
              tint = IncomeGreen,
              tag = "quick_add_income",
              onClick = onAddIncome,
            )
          }
          item {
            QuickActionButton(
              icon = Icons.Rounded.Add,
              label = "Add Expense",
              tint = ExpenseRed,
              tag = "quick_add_expense",
              onClick = onAddExpense,
            )
          }
          item {
            QuickActionButton(
              icon = Icons.Rounded.AccountBalance,
              label = "Accounts",
              tint = MaterialTheme.colorScheme.primary,
              tag = "quick_accounts",
              onClick = onOpenAccounts,
            )
          }
          item {
            QuickActionButton(
              icon = Icons.Rounded.Description,
              label = "Statements",
              tint = MaterialTheme.colorScheme.secondary,
              tag = "quick_reports",
              onClick = onOpenReports,
            )
          }
        }
      }

      // Budget Utilization Snapshot
      if (data.budgets.isNotEmpty()) {
        item {
          SectionHeader(title = "Monthly Budgets", actionLabel = "Manage", onAction = onViewPlanning)
        }
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(20.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              data.budgets.take(3).forEach { item ->
                val barColor =
                  when {
                    item.isOverBudget -> ExpenseRed
                    item.isNearLimit -> WarningAmber
                    else -> MaterialTheme.colorScheme.primary
                  }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Text(item.budget.categoryName, style = MaterialTheme.typography.titleMedium)
                      if (item.isOverBudget || item.isNearLimit) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                          Icons.Rounded.WarningAmber,
                          contentDescription = "Budget alert",
                          tint = barColor,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    }
                    Text(
                      text =
                        "${FinTrackFormatters.formatMoney(item.spent, currency)} / ${FinTrackFormatters.formatMoney(item.budget.limitAmount, currency)}",
                      style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                      color = barColor,
                    )
                  }
                  LinearProgressIndicator(
                    progress = { item.progress.coerceIn(0f, 1f) },
                    color = barColor,
                    trackColor = barColor.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                  )
                }
              }
            }
          }
        }
      }

      // Upcoming Bills
      if (upcomingBills.isNotEmpty()) {
        item {
          SectionHeader(title = "Upcoming Bills", actionLabel = "Schedule", onAction = onViewPlanning)
        }
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(upcomingBills, key = { it.id }) { bill ->
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.width(205.dp).clickable { onViewPlanning() },
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      Icons.Rounded.CalendarMonth,
                      contentDescription = null,
                      tint = WarningAmber,
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                      text = "Due ${FinTrackFormatters.formatDateMonthDay(bill.dueDateEpochMs)}",
                      style = MaterialTheme.typography.labelMedium,
                      color = WarningAmber,
                    )
                  }
                  Text(
                    bill.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    FinTrackFormatters.formatMoney(bill.amount, currency),
                    style = TabularNumberStyle,
                  )
                }
              }
            }
          }
        }
      }

      // Recent Transactions or Empty State
      item {
        SectionHeader(
          title = "Recent Activity",
          actionLabel = "See All",
          onAction = onViewAllTransactions,
        )
      }

      if (data.transactions.isEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(20.dp),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Image(
                painter = painterResource(id = R.drawable.img_empty_ledger_1796917551700),
                contentDescription = stringResource(R.string.cd_empty_ledger),
                contentScale = ContentScale.Crop,
                modifier = Modifier.height(140.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)),
              )
              Text("Start building your financial ledger", style = MaterialTheme.typography.titleMedium)
              Text(
                "Record your first salary, freelance payment, or daily expense to unlock charts, budget tracking, and smart spending insights.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Button(onClick = onAddExpense, modifier = Modifier.height(48.dp)) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Log First Transaction")
              }
            }
          }
        }
      } else {
        items(data.transactions.take(6), key = { it.id }) { tx ->
          TransactionRowCard(
            tx = tx,
            currencyCode = currency,
            onClick = { onEditTransaction(tx) },
          )
        }
      }

      item { Spacer(Modifier.height(72.dp)) }
    }
  }
}

@Composable
private fun CashflowPill(
  label: String,
  amount: String,
  icon: ImageVector,
  tint: Color,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .clip(RoundedCornerShape(14.dp))
        .background(Color.White.copy(alpha = 0.09f))
        .padding(horizontal = 12.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier = Modifier.size(32.dp).clip(CircleShape).background(tint.copy(alpha = 0.2f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
    }
    Column {
      Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.72f))
      Text(
        amount,
        style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
        color = Color.White,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun QuickActionButton(
  icon: ImageVector,
  label: String,
  tint: Color,
  tag: String,
  onClick: () -> Unit,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = Modifier.height(48.dp).testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
      Text(label, style = MaterialTheme.typography.labelLarge)
    }
  }
}

@Composable
private fun SectionHeader(title: String, actionLabel: String, onAction: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(title, style = MaterialTheme.typography.titleLarge)
    TextButton(onClick = onAction) {
      Text(actionLabel)
      Spacer(Modifier.width(4.dp))
      Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
    }
  }
}

@Composable
fun TransactionRowCard(
  tx: TransactionEntity,
  currencyCode: String,
  onClick: () -> Unit,
  trailingContent: (@Composable () -> Unit)? = null,
) {
  val isIncome = tx.type == TransactionType.INCOME.name
  val accent = if (isIncome) IncomeGreen else ExpenseRed
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier = Modifier.size(42.dp).clip(CircleShape).background(accent.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
          contentDescription = tx.type,
          tint = accent,
          modifier = Modifier.size(20.dp),
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = tx.title,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        val meta =
          buildString {
            append(tx.categoryName)
            if (isIncome && tx.incomeSource.isNotBlank()) append(" • ${tx.incomeSource}")
            else if (tx.merchant.isNotBlank()) append(" • ${tx.merchant}")
            append(" • ${FinTrackFormatters.formatDateMonthDay(tx.timestampEpochMs)}")
          }
        Text(
          text = meta,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text =
          FinTrackFormatters.formatMoney(
            if (isIncome) tx.amount else -tx.amount,
            currencyCode,
            showSign = true,
          ),
        style = TabularNumberStyle.copy(fontWeight = FontWeight.SemiBold),
        color = accent,
      )
      trailingContent?.invoke()
    }
  }
}
