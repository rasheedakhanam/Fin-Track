package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.VaultEmerald

private enum class AuthTab(val label: String) {
  LOGIN("Sign In"),
  REGISTER("Register"),
  RESET("Reset"),
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
  isBusy: Boolean,
  errorMessage: String?,
  noticeMessage: String?,
  onClearMessages: () -> Unit,
  onLogin: (email: String, password: String) -> Unit,
  onRegister: (fullName: String, email: String, password: String, recoveryHint: String, currencyCode: String) -> Unit,
  onResetPassword: (email: String, recoveryHint: String, newPassword: String) -> Unit,
  onTrySamplePortfolio: () -> Unit,
) {
  var selectedTab by remember { mutableStateOf(AuthTab.LOGIN) }
  var fullName by remember { mutableStateOf("") }
  var email by remember { mutableStateOf("") }
  var password by remember { mutableStateOf("") }
  var recoveryHint by remember { mutableStateOf("") }
  var currencyCode by remember { mutableStateOf("USD") }
  var showPassword by remember { mutableStateOf(false) }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 540.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Hero Banner
      Box(
        modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(24.dp))
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_auth_hero_1796917552876),
          contentDescription = stringResource(R.string.cd_app_hero),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.verticalGradient(
                  listOf(Color.Transparent, MidnightNavy.copy(alpha = 0.88f))
                )
              )
              .padding(20.dp),
          contentAlignment = Alignment.BottomStart,
        ) {
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                "FINTRACK PERSONAL LEDGER",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
              )
            }
            Text(
              "Smart Personal Finance",
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
            )
          }
        }
      }

      SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        AuthTab.entries.forEachIndexed { idx, tab ->
          SegmentedButton(
            selected = selectedTab == tab,
            onClick = {
              selectedTab = tab
              onClearMessages()
            },
            shape = SegmentedButtonDefaults.itemShape(index = idx, count = AuthTab.entries.size),
            modifier = Modifier.testTag("auth_tab_${tab.name.lowercase()}"),
          ) {
            Text(tab.label)
          }
        }
      }

      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(20.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Text(
            text =
              when (selectedTab) {
                AuthTab.LOGIN -> "Sign in to your vault"
                AuthTab.REGISTER -> "Create encrypted account"
                AuthTab.RESET -> "Recover account access"
              },
            style = MaterialTheme.typography.titleLarge,
          )

          if (selectedTab == AuthTab.REGISTER) {
            OutlinedTextField(
              value = fullName,
              onValueChange = { fullName = it },
              label = { Text("Full Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("auth_name_input"),
            )
          }

          OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email Address") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("auth_email_input"),
          )

          if (selectedTab == AuthTab.REGISTER || selectedTab == AuthTab.RESET) {
            OutlinedTextField(
              value = recoveryHint,
              onValueChange = { recoveryHint = it },
              label = { Text("Recovery Keyword (for password reset)") },
              placeholder = { Text("e.g., childhood street or pet name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("auth_recovery_input"),
            )
          }

          OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(if (selectedTab == AuthTab.RESET) "New Password" else "Password") },
            visualTransformation =
              if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
              IconButton(onClick = { showPassword = !showPassword }) {
                Icon(
                  imageVector =
                    if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                  contentDescription = "Toggle password visibility",
                )
              }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("auth_password_input"),
          )

          if (selectedTab == AuthTab.REGISTER) {
            Text("Primary Currency", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf("USD", "EUR", "GBP", "INR").forEach { code ->
                FilterChip(
                  selected = currencyCode == code,
                  onClick = { currencyCode = code },
                  label = { Text(code) },
                )
              }
            }
          }

          errorMessage?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
          }
          noticeMessage?.let {
            Text(it, color = VaultEmerald, style = MaterialTheme.typography.bodyMedium)
          }

          Button(
            onClick = {
              when (selectedTab) {
                AuthTab.LOGIN -> onLogin(email, password)
                AuthTab.REGISTER -> onRegister(fullName, email, password, recoveryHint, currencyCode)
                AuthTab.RESET -> onResetPassword(email, recoveryHint, password)
              }
            },
            enabled = !isBusy,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("auth_submit_button"),
          ) {
            if (isBusy) {
              CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
            } else {
              Text(
                when (selectedTab) {
                  AuthTab.LOGIN -> "Sign In"
                  AuthTab.REGISTER -> "Create Account"
                  AuthTab.RESET -> "Reset Password"
                }
              )
            }
          }

          Text(
            text = "Protected locally with PBKDF2-HMAC-SHA256 password hashing and HMAC-signed session tokens.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      OutlinedButton(
        onClick = onTrySamplePortfolio,
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("demo_portfolio_button"),
      ) {
        Icon(Icons.Rounded.AutoGraph, contentDescription = "Explore sample portfolio")
        Spacer(Modifier.width(8.dp))
        Text("Explore Sample Portfolio")
      }
    }
  }
}
