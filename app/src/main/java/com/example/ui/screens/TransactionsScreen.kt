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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.ui.components.FinTrackFormatters
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.viewmodel.FinTrackUiData

private enum class LedgerTypeFilter(val label: String) {
  ALL("All"),
  INCOME("Income"),
  EXPENSE("Expenses"),
}

@Composable
fun TransactionsScreen(
  data: FinTrackUiData,
  onEditTransaction: (TransactionEntity) -> Unit,
  onDeleteTransaction: (TransactionEntity) -> Unit,
) {
  val currency = data.user?.currencyCode ?: "USD"
  var searchQuery by remember { mutableStateOf("") }
  var typeFilter by remember { mutableStateOf(LedgerTypeFilter.ALL) }
  var selectedCategory by remember { mutableStateOf<String?>(null) }

  val filteredTransactions by
    remember(data.transactions, searchQuery, typeFilter, selectedCategory) {
      derivedStateOf {
        data.transactions.filter { tx ->
          val matchesType =
            when (typeFilter) {
              LedgerTypeFilter.ALL -> true
              LedgerTypeFilter.INCOME -> tx.type == TransactionType.INCOME.name
              LedgerTypeFilter.EXPENSE -> tx.type == TransactionType.EXPENSE.name
            }
          val matchesCat = selectedCategory == null || tx.categoryName == selectedCategory
          val q = searchQuery.trim()
          val matchesSearch =
            q.isEmpty() ||
              tx.title.contains(q, ignoreCase = true) ||
              tx.categoryName.contains(q, ignoreCase = true) ||
              tx.merchant.contains(q, ignoreCase = true) ||
              tx.notes.contains(q, ignoreCase = true)
          matchesType && matchesCat && matchesSearch
        }
      }
    }

  val totalIncome by
    remember(filteredTransactions) {
      derivedStateOf {
        filteredTransactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
      }
    }
  val totalExpense by
    remember(filteredTransactions) {
      derivedStateOf {
        filteredTransactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
      }
    }

  val availableCategories =
    remember(data.transactions, typeFilter) {
      data.transactions
        .filter {
          when (typeFilter) {
            LedgerTypeFilter.ALL -> true
            LedgerTypeFilter.INCOME -> it.type == TransactionType.INCOME.name
            LedgerTypeFilter.EXPENSE -> it.type == TransactionType.EXPENSE.name
          }
        }
        .map { it.categoryName }
        .distinct()
        .sorted()
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search merchant, title, category, or notes...") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search transactions") },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Rounded.Close, contentDescription = "Clear search")
              }
            }
          },
          singleLine = true,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().testTag("transactions_search_input"),
        )
      }

      item {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          LedgerTypeFilter.entries.forEachIndexed { idx, filter ->
            SegmentedButton(
              selected = typeFilter == filter,
              onClick = {
                typeFilter = filter
                selectedCategory = null
              },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = 3),
              modifier = Modifier.testTag("filter_type_${filter.name.lowercase()}"),
            ) {
              Text(filter.label)
            }
          }
        }
      }

      if (availableCategories.isNotEmpty()) {
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("All Categories") },
              )
            }
            items(availableCategories) { cat ->
              FilterChip(
                selected = selectedCategory == cat,
                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                label = { Text(cat) },
              )
            }
          }
        }
      }

      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shape = RoundedCornerShape(16.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column {
              Text("Filtered Income", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(FinTrackFormatters.formatMoney(totalIncome, currency), style = TabularNumberStyle, color = IncomeGreen)
            }
            Column(horizontalAlignment = Alignment.End) {
              Text("Filtered Expenses", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
              Text(FinTrackFormatters.formatMoney(totalExpense, currency), style = TabularNumberStyle, color = ExpenseRed)
            }
          }
        }
      }

      if (filteredTransactions.isEmpty()) {
        item {
          Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text("No matching transactions", style = MaterialTheme.typography.titleMedium)
              Text(
                "Adjust your search or filters, or tap + to add an income or expense entry.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(filteredTransactions, key = { it.id }) { tx ->
          TransactionRowCard(
            tx = tx,
            currencyCode = currency,
            onClick = { onEditTransaction(tx) },
            trailingContent = {
              IconButton(
                onClick = { onDeleteTransaction(tx) },
                modifier = Modifier.testTag("delete_tx_${tx.id}"),
              ) {
                Icon(
                  Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete transaction",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            },
          )
        }
      }

      item { Spacer(Modifier.height(72.dp)) }
    }
  }
}
