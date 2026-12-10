package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.AccountType
import com.example.data.local.entity.NotificationEntity
import com.example.data.local.entity.NotificationType
import com.example.data.local.entity.UserEntity
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TabularNumberStyle
import com.example.ui.theme.WarningAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
  notifications: List<NotificationEntity>,
  onDismiss: () -> Unit,
  onMarkRead: (Long) -> Unit,
  onMarkAllRead: () -> Unit,
  onDelete: (Long) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Alerts & Reminders", style = MaterialTheme.typography.headlineMedium)
        if (notifications.any { !it.isRead }) {
          TextButton(onClick = onMarkAllRead, modifier = Modifier.testTag("mark_all_read_button")) {
            Icon(Icons.Rounded.DoneAll, contentDescription = "Mark all read")
            Spacer(Modifier.width(4.dp))
            Text("Read all")
          }
        }
      }

      if (notifications.isEmpty()) {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Rounded.NotificationsNone,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(36.dp),
            )
            Text("You're all caught up", style = MaterialTheme.typography.titleMedium)
            Text(
              "Budget thresholds, bill reminders, goal milestones, and monthly summaries appear here.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      } else {
        notifications.forEach { item ->
          val accent =
            when (item.type) {
              NotificationType.OVERSPEND.name -> ExpenseRed
              NotificationType.BUDGET_ALERT.name -> WarningAmber
              NotificationType.GOAL_MILESTONE.name -> IncomeGreen
              else -> MaterialTheme.colorScheme.primary
            }
          val icon =
            when (item.type) {
              NotificationType.OVERSPEND.name,
              NotificationType.BUDGET_ALERT.name -> Icons.Rounded.WarningAmber
              NotificationType.GOAL_MILESTONE.name -> Icons.Rounded.EmojiEvents
              NotificationType.BILL_REMINDER.name -> Icons.Rounded.CalendarMonth
              else -> Icons.Rounded.CheckCircle
            }

          Card(
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (item.isRead) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                  else MaterialTheme.colorScheme.surface
              ),
            border =
              androidx.compose.foundation.BorderStroke(
                1.dp,
                if (item.isRead) MaterialTheme.colorScheme.outline.copy(alpha = 0.4f) else accent.copy(alpha = 0.5f),
              ),
            modifier = Modifier.fillMaxWidth().clickable { onMarkRead(item.id) },
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalAlignment = Alignment.Top,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Box(
                modifier = Modifier.size(38.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(icon, contentDescription = item.type, tint = accent, modifier = Modifier.size(20.dp))
              }
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleMedium)
                Text(
                  item.message,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  FinTrackFormatters.formatDateShort(item.createdAt),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              IconButton(onClick = { onDelete(item.id) }) {
                Icon(
                  Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete notification",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileAndAccountsSheet(
  user: UserEntity,
  accounts: List<AccountEntity>,
  onDismiss: () -> Unit,
  onSaveProfile: (name: String, currency: String, monthlyTarget: Double) -> Unit,
  onChangePassword: (current: String, next: String) -> Unit,
  onAddAccount: () -> Unit,
  onEditAccount: (AccountEntity) -> Unit,
  onDeleteAccount: (Long) -> Unit,
  onLogout: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var fullName by remember(user) { mutableStateOf(user.fullName) }
  var currency by remember(user) { mutableStateOf(user.currencyCode) }
  var targetText by remember(user) { mutableStateOf(user.monthlyIncomeTarget.toInt().toString()) }
  var showPasswordBox by remember { mutableStateOf(false) }
  var currentPwd by remember { mutableStateOf("") }
  var newPwd by remember { mutableStateOf("") }

  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text("Profile & Accounts", style = MaterialTheme.typography.headlineMedium)
          Text(
            user.email,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        OutlinedButton(
          onClick = onLogout,
          colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed),
          modifier = Modifier.testTag("logout_button"),
        ) {
          Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "Sign out")
          Spacer(Modifier.width(6.dp))
          Text("Sign Out")
        }
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(16.dp),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("User Profile & Preferences", style = MaterialTheme.typography.titleMedium)
          OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = { Text("Full Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Text("Display Currency", style = MaterialTheme.typography.labelLarge)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("USD", "EUR", "GBP", "INR", "CAD").forEach { code ->
              FilterChip(
                selected = currency == code,
                onClick = { currency = code },
                label = { Text("$code (${FinTrackFormatters.currencySymbol(code)})") },
              )
            }
          }
          OutlinedTextField(
            value = targetText,
            onValueChange = { targetText = it },
            label = { Text("Monthly Income Target") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Button(
            onClick = {
              onSaveProfile(fullName, currency, targetText.toDoubleOrNull() ?: user.monthlyIncomeTarget)
            },
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_profile_button"),
          ) {
            Text("Save Profile")
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Financial Accounts (${accounts.size})", style = MaterialTheme.typography.titleLarge)
        TextButton(onClick = onAddAccount, modifier = Modifier.testTag("add_account_button")) {
          Icon(Icons.Rounded.Add, contentDescription = "Add account")
          Spacer(Modifier.width(4.dp))
          Text("Add")
        }
      }

      accounts.forEach { acc ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth().clickable { onEditAccount(acc) },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
              Icon(
                FinTrackFormatters.accountIcon(acc.type),
                contentDescription = acc.type,
                tint = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.width(12.dp))
              Column {
                Text(acc.name, style = MaterialTheme.typography.titleMedium)
                Text(
                  "${acc.institution} •••• ${acc.lastFourDigits}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            Column(horizontalAlignment = Alignment.End) {
              Text(
                text =
                  FinTrackFormatters.formatMoney(
                    if (acc.type == AccountType.CREDIT.name) -acc.balance else acc.balance,
                    user.currencyCode,
                  ),
                style = TabularNumberStyle,
              )
              if (accounts.size > 1) {
                TextButton(onClick = { onDeleteAccount(acc.id) }) {
                  Text("Remove", color = ExpenseRed, style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }
        }
      }

      HorizontalDivider()

      OutlinedButton(
        onClick = { showPasswordBox = !showPasswordBox },
        modifier = Modifier.fillMaxWidth().height(48.dp),
      ) {
        Icon(Icons.Rounded.Security, contentDescription = "Security settings")
        Spacer(Modifier.width(8.dp))
        Text(if (showPasswordBox) "Hide Password Security" else "Change Password")
      }

      if (showPasswordBox) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = currentPwd,
            onValueChange = { currentPwd = it },
            label = { Text("Current Password") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          OutlinedTextField(
            value = newPwd,
            onValueChange = { newPwd = it },
            label = { Text("New Password (min 6 chars)") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Button(
            onClick = {
              onChangePassword(currentPwd, newPwd)
              currentPwd = ""
              newPwd = ""
            },
            modifier = Modifier.fillMaxWidth().height(48.dp),
          ) {
            Text("Update Password")
          }
        }
      }
    }
  }
}
