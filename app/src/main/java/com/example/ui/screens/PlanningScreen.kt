package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.ui.components.FinTrackFormatters
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.WarningAmber
import com.example.ui.viewmodel.FinTrackUiData

private enum class PlanningSection(val label: String) {
  BUDGETS("Budgets"),
  GOALS("Savings Goals"),
  BILLS("Bills"),
}

@Composable
fun PlanningScreen(
  data: FinTrackUiData,
  onAddBudget: () -> Unit,
  onEditBudget: (BudgetEntity) -> Unit,
  onDeleteBudget: (Long) -> Unit,
  onAddGoal: () -> Unit,
  onEditGoal: (SavingsGoalEntity) -> Unit,
  onContributeGoal: (SavingsGoalEntity) -> Unit,
  onDeleteGoal: (Long) -> Unit,
  onAddBill: () -> Unit,
  onMarkBillPaid: (Long) -> Unit,
  onDeleteBill: (Long) -> Unit,
) {
  val currency = data.user?.currencyCode ?: "USD"
  var activeSection by remember { mutableStateOf(PlanningSection.BUDGETS) }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          PlanningSection.entries.forEachIndexed { idx, section ->
            SegmentedButton(
              selected = activeSection == section,
              onClick = { activeSection = section },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
              modifier = Modifier.testTag("planning_tab_${section.name.lowercase()}"),
            ) {
              Text(section.label)
            }
          }
        }
      }

      when (activeSection) {
        PlanningSection.BUDGETS -> {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text("Monthly Budgets", style = MaterialTheme.typography.titleLarge)
                Text(
                  FinTrackFormatters.formatMonthLabel(data.selectedMonthKey),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Button(onClick = onAddBudget, modifier = Modifier.height(48.dp).testTag("add_budget_button")) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("New Budget")
              }
            }
          }

          if (data.budgets.isEmpty()) {
            item {
              EmptyPlanningCard(
                title = "No budgets configured for this month",
                subtitle = "Set an overall monthly cap or category limits for Food, Travel, and Shopping to receive automatic overspending alerts.",
              )
            }
          } else {
            items(data.budgets, key = { it.budget.id }) { item ->
              val color =
                when {
                  item.isOverBudget -> ExpenseRed
                  item.isNearLimit -> WarningAmber
                  else -> MaterialTheme.colorScheme.primary
                }
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(item.budget.categoryName, style = MaterialTheme.typography.titleMedium)
                      val status =
                        when {
                          item.isOverBudget -> "Overspent (${(item.progress * 100).toInt()}%)"
                          item.isNearLimit -> "Approaching limit (${(item.progress * 100).toInt()}%)"
                          else -> "${(item.progress * 100).toInt()}% utilized"
                        }
                      Text(status, style = MaterialTheme.typography.bodyMedium, color = color)
                    }
                    Row {
                      IconButton(onClick = { onEditBudget(item.budget) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit budget")
                      }
                      IconButton(onClick = { onDeleteBudget(item.budget.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete budget")
                      }
                    }
                  }
                  LinearProgressIndicator(
                    progress = { item.progress.coerceIn(0f, 1f) },
                    color = color,
                    trackColor = color.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)),
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      "Spent: ${FinTrackFormatters.formatMoney(item.spent, currency)}",
                      style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                    )
                    Text(
                      "Limit: ${FinTrackFormatters.formatMoney(item.budget.limitAmount, currency)}",
                      style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }

        PlanningSection.GOALS -> {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Savings Goals", style = MaterialTheme.typography.titleLarge)
              Button(onClick = onAddGoal, modifier = Modifier.height(48.dp).testTag("add_goal_button")) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("New Goal")
              }
            }
          }

          if (data.savingsGoals.isEmpty()) {
            item {
              EmptyPlanningCard(
                title = "No savings targets yet",
                subtitle = "Create a goal for your emergency fund, vacation, or home down payment and track completion percentage.",
              )
            }
          } else {
            items(data.savingsGoals, key = { it.id }) { goal ->
              val pct =
                if (goal.targetAmount > 0) ((goal.savedAmount / goal.targetAmount) * 100).coerceIn(0.0, 100.0)
                else 0.0
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(18.dp),
              ) {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(goal.title, style = MaterialTheme.typography.titleMedium)
                      Text(
                        "Target date: ${FinTrackFormatters.formatDateShort(goal.targetDateEpochMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                    Surface(
                      color = IncomeGreen.copy(alpha = 0.14f),
                      shape = RoundedCornerShape(50),
                    ) {
                      Text(
                        "${pct.toInt()}%",
                        style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize),
                        color = IncomeGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                      )
                    }
                  }
                  LinearProgressIndicator(
                    progress = { (pct / 100.0).toFloat() },
                    color = IncomeGreen,
                    trackColor = IncomeGreen.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)),
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      "${FinTrackFormatters.formatMoney(goal.savedAmount, currency)} / ${FinTrackFormatters.formatMoney(goal.targetAmount, currency)}",
                      style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      OutlinedButton(
                        onClick = { onContributeGoal(goal) },
                        modifier = Modifier.height(40.dp).testTag("contribute_goal_${goal.id}"),
                      ) {
                        Text("+ Contribute")
                      }
                      IconButton(onClick = { onEditGoal(goal) }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit goal")
                      }
                      IconButton(onClick = { onDeleteGoal(goal.id) }) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete goal")
                      }
                    }
                  }
                }
              }
            }
          }
        }

        PlanningSection.BILLS -> {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Upcoming Bills", style = MaterialTheme.typography.titleLarge)
              Button(onClick = onAddBill, modifier = Modifier.height(48.dp).testTag("add_bill_button")) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Add Bill")
              }
            }
          }

          if (data.bills.isEmpty()) {
            item {
              EmptyPlanningCard(
                title = "No upcoming bills scheduled",
                subtitle = "Track recurring rent, utilities, and subscriptions to receive timely payment reminders.",
              )
            }
          } else {
            items(data.bills, key = { it.id }) { bill ->
              BillCard(
                bill = bill,
                currencyCode = currency,
                onMarkPaid = { onMarkBillPaid(bill.id) },
                onDelete = { onDeleteBill(bill.id) },
              )
            }
          }
        }
      }

      item { Spacer(Modifier.height(72.dp)) }
    }
  }
}

@Composable
private fun BillCard(
  bill: BillEntity,
  currencyCode: String,
  onMarkPaid: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shape = RoundedCornerShape(18.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(bill.title, style = MaterialTheme.typography.titleMedium)
        Text(
          "${bill.categoryName} • ${bill.recurrence.lowercase().replaceFirstChar { it.uppercase() }} • Due ${FinTrackFormatters.formatDateShort(bill.dueDateEpochMs)}",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          FinTrackFormatters.formatMoney(bill.amount, currencyCode),
          style = TabularNumberStyle,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (!bill.isPaid) {
          OutlinedButton(
            onClick = onMarkPaid,
            modifier = Modifier.height(40.dp).testTag("pay_bill_${bill.id}"),
          ) {
            Icon(Icons.Rounded.CheckCircle, contentDescription = null)
            Spacer(Modifier.width(4.dp))
            Text("Pay")
          }
        } else {
          Text("Paid", color = IncomeGreen, style = MaterialTheme.typography.labelLarge)
        }
        IconButton(onClick = onDelete) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete bill")
        }
      }
    }
  }
}

@Composable
private fun EmptyPlanningCard(title: String, subtitle: String) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(title, style = MaterialTheme.typography.titleMedium)
      Text(
        subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
