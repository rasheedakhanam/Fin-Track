package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.entity.AccountType
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FinTrackFormatters {

  fun currencySymbol(code: String): String =
    when (code.uppercase(Locale.US)) {
      "EUR" -> "€"
      "GBP" -> "£"
      "INR" -> "₹"
      "JPY" -> "¥"
      "CAD" -> "CA$"
      else -> "$"
    }

  fun formatMoney(amount: Double, currencyCode: String = "USD", showSign: Boolean = false): String {
    val sym = currencySymbol(currencyCode)
    val absVal = kotlin.math.abs(amount)
    val formatted = String.format(Locale.US, "%,.2f", absVal)
    return when {
      amount < 0 -> "-$sym$formatted"
      showSign && amount > 0 -> "+$sym$formatted"
      else -> "$sym$formatted"
    }
  }

  fun formatDateShort(epochMs: Long): String =
    SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date(epochMs))

  fun formatDateMonthDay(epochMs: Long): String =
    SimpleDateFormat("MMM dd", Locale.US).format(Date(epochMs))

  fun formatMonthLabel(monthKey: String): String {
    return try {
      val parser = SimpleDateFormat("yyyy-MM", Locale.US)
      val d = parser.parse(monthKey) ?: return monthKey
      SimpleDateFormat("MMMM yyyy", Locale.US).format(d)
    } catch (_: Exception) {
      monthKey
    }
  }

  fun currentMonthKey(): String = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

  fun categoryIcon(iconName: String): ImageVector =
    when (iconName) {
      "Restaurant" -> Icons.Rounded.Restaurant
      "Home" -> Icons.Rounded.Home
      "Flight" -> Icons.Rounded.Flight
      "ShoppingBag" -> Icons.Rounded.ShoppingBag
      "Bolt" -> Icons.Rounded.Bolt
      "Favorite" -> Icons.Rounded.Favorite
      "Movie" -> Icons.Rounded.Movie
      "Work" -> Icons.Rounded.Work
      "Laptop" -> Icons.Rounded.Laptop
      "TrendingUp" -> Icons.Rounded.TrendingUp
      "Payments" -> Icons.Rounded.Payments
      else -> Icons.Rounded.Category
    }

  fun accountIcon(type: String): ImageVector =
    when (type) {
      AccountType.SAVINGS.name -> Icons.Rounded.Savings
      AccountType.CREDIT.name -> Icons.Rounded.CreditCard
      AccountType.CASH.name -> Icons.Rounded.AccountBalanceWallet
      AccountType.INVESTMENT.name -> Icons.Rounded.TrendingUp
      else -> Icons.Rounded.AccountBalance
    }
}
