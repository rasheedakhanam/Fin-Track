package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.AccountType
import com.example.data.local.entity.BillEntity
import com.example.data.local.entity.BillRecurrence
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.SavingsGoalEntity
import com.example.data.local.entity.TransactionType
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BudgetEditorDialog(
  existing: BudgetEntity?,
  expenseCategories: List<CategoryEntity>,
  onDismiss: () -> Unit,
  onSave: (category: CategoryEntity?, limitAmount: Double, thresholdPercent: Int) -> Unit,
) {
  var selectedCategoryId by remember { mutableStateOf(existing?.categoryId) }
  var limitText by remember { mutableStateOf(existing?.limitAmount?.toString() ?: "") }
  var threshold by remember {
    mutableFloatStateOf((existing?.alertThresholdPercent ?: 80).toFloat())
  }
  var err by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Set Monthly Budget" else "Update Budget") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Scope", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = selectedCategoryId == null,
            onClick = { selectedCategoryId = null },
            label = { Text("Overall Monthly") },
          )
          expenseCategories.forEach { cat ->
            FilterChip(
              selected = selectedCategoryId == cat.id,
              onClick = { selectedCategoryId = cat.id },
              label = { Text(cat.name) },
            )
          }
        }
        OutlinedTextField(
          value = limitText,
          onValueChange = { limitText = it },
          label = { Text("Monthly Limit") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("budget_limit_input"),
        )
        Text(
          "Alert threshold: ${threshold.roundToInt()}%",
          style = MaterialTheme.typography.labelLarge,
        )
        Slider(
          value = threshold,
          onValueChange = { threshold = it },
          valueRange = 50f..95f,
        )
        err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amt = limitText.toDoubleOrNull()
          if (amt == null || amt <= 0.0) {
            err = "Enter a valid budget limit."
          } else {
            val cat = expenseCategories.firstOrNull { it.id == selectedCategoryId }
            onSave(cat, amt, threshold.roundToInt())
          }
        },
        modifier = Modifier.testTag("save_budget_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SavingsGoalEditorDialog(
  existing: SavingsGoalEntity?,
  onDismiss: () -> Unit,
  onSave: (title: String, target: Double, saved: Double, targetDateEpochMs: Long) -> Unit,
) {
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var targetText by remember { mutableStateOf(existing?.targetAmount?.toString() ?: "") }
  var savedText by remember { mutableStateOf(existing?.savedAmount?.toString() ?: "0") }
  var monthsAhead by remember { mutableIntStateOf(6) }
  var err by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Create Savings Goal" else "Edit Savings Goal") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Goal Name") },
          placeholder = { Text("e.g., Emergency Fund") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("goal_title_input"),
        )
        OutlinedTextField(
          value = targetText,
          onValueChange = { targetText = it },
          label = { Text("Target Amount") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("goal_target_input"),
        )
        OutlinedTextField(
          value = savedText,
          onValueChange = { savedText = it },
          label = { Text("Initial Saved Amount") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        if (existing == null) {
          Text("Target Horizon", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(3, 6, 12, 24).forEach { m ->
              FilterChip(
                selected = monthsAhead == m,
                onClick = { monthsAhead = m },
                label = { Text("${m}m") },
              )
            }
          }
        }
        err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val target = targetText.toDoubleOrNull()
          val saved = savedText.toDoubleOrNull() ?: 0.0
          when {
            title.isBlank() -> err = "Enter a goal title."
            target == null || target <= 0.0 -> err = "Enter a positive target amount."
            else -> {
              val targetDate =
                existing?.targetDateEpochMs
                  ?: (System.currentTimeMillis() + monthsAhead * 30L * 24L * 60L * 60L * 1000L)
              onSave(title, target, saved.coerceAtLeast(0.0), targetDate)
            }
          }
        },
        modifier = Modifier.testTag("save_goal_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContributeGoalDialog(
  goal: SavingsGoalEntity,
  accounts: List<AccountEntity>,
  onDismiss: () -> Unit,
  onContribute: (amount: Double, fromAccountId: Long?) -> Unit,
) {
  var amountText by remember { mutableStateOf("") }
  var selectedAccountId by remember { mutableStateOf(accounts.firstOrNull()?.id) }
  var err by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Add to ${goal.title}") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it },
          label = { Text("Contribution Amount") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("goal_contribute_input"),
        )
        if (accounts.isNotEmpty()) {
          Text("Deduct from account (optional)", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
              selected = selectedAccountId == null,
              onClick = { selectedAccountId = null },
              label = { Text("External") },
            )
            accounts.forEach { acc ->
              FilterChip(
                selected = selectedAccountId == acc.id,
                onClick = { selectedAccountId = acc.id },
                label = { Text(acc.name) },
              )
            }
          }
        }
        err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amt = amountText.toDoubleOrNull()
          if (amt == null || amt <= 0.0) err = "Enter a positive amount."
          else onContribute(amt, selectedAccountId)
        }
      ) {
        Text("Contribute")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillEditorDialog(
  existing: BillEntity?,
  categories: List<CategoryEntity>,
  accounts: List<AccountEntity>,
  onDismiss: () -> Unit,
  onSave: (title: String, amount: Double, dueDateEpochMs: Long, category: CategoryEntity, accountId: Long, recurrence: String) -> Unit,
) {
  val expenseCategories = categories.filter { it.type == TransactionType.EXPENSE.name }
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var amountText by remember { mutableStateOf(existing?.amount?.toString() ?: "") }
  var daysUntilDue by remember { mutableIntStateOf(5) }
  var selectedCatId by remember {
    mutableStateOf(existing?.categoryId ?: expenseCategories.firstOrNull()?.id)
  }
  var selectedAccId by remember { mutableStateOf(existing?.accountId ?: accounts.firstOrNull()?.id ?: 0L) }
  var recurrence by remember { mutableStateOf(existing?.recurrence ?: BillRecurrence.MONTHLY.name) }
  var err by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Schedule Bill Reminder" else "Edit Bill") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Bill Name") },
          placeholder = { Text("e.g., Internet Fiber") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("bill_title_input"),
        )
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it },
          label = { Text("Amount") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("bill_amount_input"),
        )
        if (existing == null) {
          Text("Due In", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1 to "Tomorrow", 3 to "3 Days", 7 to "1 Week", 14 to "2 Weeks").forEach { (d, lbl) ->
              FilterChip(
                selected = daysUntilDue == d,
                onClick = { daysUntilDue = d },
                label = { Text(lbl) },
              )
            }
          }
        }
        Text("Recurrence", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          BillRecurrence.entries.forEach { rec ->
            FilterChip(
              selected = recurrence == rec.name,
              onClick = { recurrence = rec.name },
              label = { Text(rec.label) },
            )
          }
        }
        if (expenseCategories.isNotEmpty()) {
          Text("Category", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            expenseCategories.take(6).forEach { cat ->
              FilterChip(
                selected = selectedCatId == cat.id,
                onClick = { selectedCatId = cat.id },
                label = { Text(cat.name) },
              )
            }
          }
        }
        err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amt = amountText.toDoubleOrNull()
          val cat = expenseCategories.firstOrNull { it.id == selectedCatId } ?: expenseCategories.firstOrNull()
          val acc = accounts.firstOrNull { it.id == selectedAccId }?.id ?: accounts.firstOrNull()?.id ?: 0L
          when {
            title.isBlank() -> err = "Enter bill name."
            amt == null || amt <= 0.0 -> err = "Enter a positive amount."
            cat == null || acc == 0L -> err = "Account and category required."
            else -> {
              val due = existing?.dueDateEpochMs
                ?: (System.currentTimeMillis() + daysUntilDue * 24L * 60L * 60L * 1000L)
              onSave(title, amt, due, cat, acc, recurrence)
            }
          }
        },
        modifier = Modifier.testTag("save_bill_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountEditorDialog(
  existing: AccountEntity?,
  onDismiss: () -> Unit,
  onSave: (name: String, type: AccountType, balance: Double, institution: String, lastFour: String) -> Unit,
) {
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var type by remember {
    mutableStateOf(
      AccountType.entries.firstOrNull { it.name == existing?.type } ?: AccountType.CHECKING
    )
  }
  var balanceText by remember { mutableStateOf(existing?.balance?.toString() ?: "0.0") }
  var institution by remember { mutableStateOf(existing?.institution ?: "") }
  var lastFour by remember { mutableStateOf(existing?.lastFourDigits ?: "1024") }
  var err by remember { mutableStateOf<String?>(null) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(if (existing == null) "Add Financial Account" else "Edit Account") },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Account Name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("account_name_input"),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          AccountType.entries.forEach { t ->
            FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.label) })
          }
        }
        OutlinedTextField(
          value = balanceText,
          onValueChange = { balanceText = it },
          label = { Text(if (type == AccountType.CREDIT) "Current Balance Owed" else "Current Balance") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = institution,
          onValueChange = { institution = it },
          label = { Text("Institution / Bank") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = lastFour,
          onValueChange = { lastFour = it.take(4) },
          label = { Text("Last 4 Digits") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        err?.let { Text(it, color = MaterialTheme.colorScheme.error) }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val bal = balanceText.toDoubleOrNull()
          when {
            name.isBlank() -> err = "Enter an account name."
            bal == null -> err = "Enter a valid balance."
            else -> onSave(name, type, bal, institution, lastFour)
          }
        },
        modifier = Modifier.testTag("save_account_button"),
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
