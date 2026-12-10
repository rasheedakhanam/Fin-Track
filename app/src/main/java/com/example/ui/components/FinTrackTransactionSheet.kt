package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
  existing: TransactionEntity?,
  initialType: TransactionType,
  categories: List<CategoryEntity>,
  accounts: List<AccountEntity>,
  currencyCode: String,
  onDismiss: () -> Unit,
  onAddCategory: (String, TransactionType) -> Unit,
  onSave: (
    accountId: Long,
    category: CategoryEntity,
    type: TransactionType,
    amount: Double,
    title: String,
    merchant: String,
    notes: String,
    incomeSource: String,
    timestampEpochMs: Long,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedType by remember {
    mutableStateOf(
      if (existing != null) {
        if (existing.type == TransactionType.INCOME.name) TransactionType.INCOME
        else TransactionType.EXPENSE
      } else initialType
    )
  }
  val filteredCategories = categories.filter { it.type == selectedType.name }
  var selectedCategoryId by remember(selectedType, existing) {
    mutableStateOf(
      existing?.takeIf { it.type == selectedType.name }?.categoryId
        ?: filteredCategories.firstOrNull()?.id
    )
  }
  var selectedAccountId by remember {
    mutableStateOf(existing?.accountId ?: accounts.firstOrNull()?.id ?: 0L)
  }
  var title by remember { mutableStateOf(existing?.title ?: "") }
  var amountText by remember {
    mutableStateOf(if (existing != null) existing.amount.toString() else "")
  }
  var merchant by remember { mutableStateOf(existing?.merchant ?: "") }
  var incomeSource by remember {
    mutableStateOf(existing?.incomeSource?.ifBlank { "Salary" } ?: "Salary")
  }
  var notes by remember { mutableStateOf(existing?.notes ?: "") }
  var daysOffset by remember { mutableIntStateOf(0) }
  var showNewCatDialog by remember { mutableStateOf(false) }
  var errorText by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = if (existing == null) "Record Transaction" else "Edit Transaction",
        style = MaterialTheme.typography.headlineMedium,
      )

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        TransactionType.entries.forEachIndexed { idx, type ->
          SegmentedButton(
            selected = selectedType == type,
            onClick = { selectedType = type },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
            modifier = Modifier.testTag("tx_type_${type.name.lowercase()}"),
          ) {
            Text(type.label)
          }
        }
      }

      OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it },
        label = { Text("Amount (${FinTrackFormatters.currencySymbol(currencyCode)})") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("tx_amount_input"),
      )

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = {
          Text(if (selectedType == TransactionType.INCOME) "Income Title" else "Expense Title")
        },
        placeholder = {
          Text(
            if (selectedType == TransactionType.INCOME) "e.g., Monthly Payroll"
            else "e.g., Grocery Run"
          )
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("tx_title_input"),
      )

      if (selectedType == TransactionType.INCOME) {
        Text("Income Source", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf("Salary", "Freelance", "Bonus", "Dividends", "Other").forEach { src ->
            FilterChip(
              selected = incomeSource == src,
              onClick = { incomeSource = src },
              label = { Text(src) },
            )
          }
        }
      } else {
        OutlinedTextField(
          value = merchant,
          onValueChange = { merchant = it },
          label = { Text("Merchant / Payee (optional)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text("Category", style = MaterialTheme.typography.labelLarge)
        TextButton(onClick = { showNewCatDialog = true }) {
          Icon(Icons.Rounded.Add, contentDescription = "Add custom category")
          Spacer(Modifier.width(4.dp))
          Text("New Category")
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        filteredCategories.forEach { cat ->
          FilterChip(
            selected = selectedCategoryId == cat.id,
            onClick = { selectedCategoryId = cat.id },
            label = { Text(cat.name) },
            modifier = Modifier.testTag("tx_cat_${cat.name.lowercase()}"),
          )
        }
      }

      if (accounts.isNotEmpty()) {
        Text("Account", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          accounts.forEach { acc ->
            FilterChip(
              selected = selectedAccountId == acc.id,
              onClick = { selectedAccountId = acc.id },
              label = { Text("${acc.name} (${acc.lastFourDigits})") },
            )
          }
        }
      }

      if (existing == null) {
        Text("Date", style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          listOf(0 to "Today", 1 to "Yesterday", 7 to "Last Week").forEach { (off, lbl) ->
            FilterChip(
              selected = daysOffset == off,
              onClick = { daysOffset = off },
              label = { Text(lbl) },
            )
          }
        }
      }

      OutlinedTextField(
        value = notes,
        onValueChange = { notes = it },
        label = { Text("Notes (optional)") },
        maxLines = 2,
        modifier = Modifier.fillMaxWidth(),
      )

      errorText?.let {
        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(48.dp)) {
          Text("Cancel")
        }
        Button(
          onClick = {
            val parsedAmount = amountText.toDoubleOrNull()
            val cat = filteredCategories.firstOrNull { it.id == selectedCategoryId }
              ?: filteredCategories.firstOrNull()
            val accId = accounts.firstOrNull { it.id == selectedAccountId }?.id
              ?: accounts.firstOrNull()?.id ?: 0L
            when {
              parsedAmount == null || parsedAmount <= 0.0 ->
                errorText = "Enter a valid positive amount."
              title.isBlank() -> errorText = "Enter a short title."
              cat == null -> errorText = "Select or add a category."
              accId == 0L -> errorText = "Create an account in Profile & Accounts first."
              else -> {
                val ts =
                  existing?.timestampEpochMs
                    ?: (System.currentTimeMillis() - daysOffset * 24L * 60L * 60L * 1000L)
                onSave(
                  accId,
                  cat,
                  selectedType,
                  parsedAmount,
                  title,
                  merchant,
                  notes,
                  if (selectedType == TransactionType.INCOME) incomeSource else "",
                  ts,
                )
              }
            }
          },
          modifier = Modifier.weight(1f).height(48.dp).testTag("save_transaction_button"),
        ) {
          Text(if (existing == null) "Save" else "Update")
        }
      }
    }
  }

  if (showNewCatDialog) {
    var catName by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showNewCatDialog = false },
      title = { Text("New ${selectedType.label} Category") },
      text = {
        OutlinedTextField(
          value = catName,
          onValueChange = { catName = it },
          label = { Text("Category Name") },
          singleLine = true,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (catName.isNotBlank()) {
              onAddCategory(catName.trim(), selectedType)
              showNewCatDialog = false
            }
          }
        ) {
          Text("Add")
        }
      },
      dismissButton = {
        TextButton(onClick = { showNewCatDialog = false }) { Text("Cancel") }
      },
    )
  }
}
