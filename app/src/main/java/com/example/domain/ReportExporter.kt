package com.example.domain

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.local.entity.TransactionType
import com.example.data.local.entity.UserEntity
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportExporter {

  fun writeMonthlyPdfReport(
    outputStream: OutputStream,
    user: UserEntity,
    periodLabel: String,
    accounts: List<AccountEntity>,
    transactions: List<TransactionEntity>,
    analytics: AnalyticsSnapshot,
    currencySymbol: String,
  ) {
    val pdf = PdfDocument()
    val pageWidth = 595 // A4 width in pt
    val pageHeight = 842 // A4 height in pt
    var pageNumber = 1

    var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
    var page = pdf.startPage(pageInfo)
    var canvas = page.canvas

    val headerBgPaint = Paint().apply { color = Color.rgb(15, 41, 46) }
    val titlePaint =
      Paint().apply {
        color = Color.WHITE
        textSize = 20f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val subTitlePaint =
      Paint().apply {
        color = Color.rgb(167, 243, 208)
        textSize = 11f
      }
    val sectionPaint =
      Paint().apply {
        color = Color.rgb(15, 23, 42)
        textSize = 13f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val bodyPaint =
      Paint().apply {
        color = Color.rgb(51, 65, 85)
        textSize = 10.5f
      }
    val mutedPaint =
      Paint().apply {
        color = Color.rgb(100, 116, 139)
        textSize = 9.5f
      }
    val linePaint =
      Paint().apply {
        color = Color.rgb(226, 232, 240)
        strokeWidth = 1f
      }
    val greenPaint =
      Paint().apply {
        color = Color.rgb(5, 150, 105)
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    val redPaint =
      Paint().apply {
        color = Color.rgb(220, 38, 38)
        textSize = 10.5f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }

    // Header banner
    canvas.drawRect(0f, 0f, pageWidth.toFloat(), 96f, headerBgPaint)
    canvas.drawText("FinTrack Financial Statement", 36f, 42f, titlePaint)
    canvas.drawText(
      "Account Holder: ${user.fullName} (${user.email})  •  Period: $periodLabel",
      36f,
      66f,
      subTitlePaint,
    )
    canvas.drawText(
      "Generated: ${SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US).format(Date())}",
      36f,
      82f,
      subTitlePaint,
    )

    var y = 128f
    canvas.drawText("Executive Summary", 36f, y, sectionPaint)
    y += 20f
    val netSavings = analytics.currentMonthIncome - analytics.currentMonthExpense
    val totalBalance = accounts.sumOf { if (it.type == "CREDIT") -it.balance else it.balance }
    canvas.drawText(
      String.format(Locale.US, "Net Worth: %s%.2f    |    Period Income: %s%.2f", currencySymbol, totalBalance, currencySymbol, analytics.currentMonthIncome),
      36f,
      y,
      bodyPaint,
    )
    y += 18f
    canvas.drawText(
      String.format(
        Locale.US,
        "Period Expenses: %s%.2f    |    Net Cashflow: %s%.2f    |    Savings Rate: %.1f%%",
        currencySymbol,
        analytics.currentMonthExpense,
        currencySymbol,
        netSavings,
        analytics.savingsRatePercent,
      ),
      36f,
      y,
      bodyPaint,
    )
    y += 18f
    canvas.drawText(
      String.format(
        Locale.US,
        "Year-to-Date Income: %s%.2f    |    Year-to-Date Expenses: %s%.2f",
        currencySymbol,
        analytics.ytdIncome,
        currencySymbol,
        analytics.ytdExpense,
      ),
      36f,
      y,
      bodyPaint,
    )

    y += 16f
    canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
    y += 24f

    // Category Breakdown
    canvas.drawText("Category Breakdown", 36f, y, sectionPaint)
    y += 18f
    if (analytics.categoryBreakdown.isEmpty()) {
      canvas.drawText("No categorized expenses for this period.", 36f, y, mutedPaint)
      y += 16f
    } else {
      for (item in analytics.categoryBreakdown.take(8)) {
        canvas.drawText(item.categoryName, 36f, y, bodyPaint)
        canvas.drawText(
          String.format(Locale.US, "%s%.2f (%.1f%%)", currencySymbol, item.amount, item.percentage),
          380f,
          y,
          bodyPaint,
        )
        y += 16f
      }
    }

    y += 10f
    canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
    y += 24f

    // Transaction Ledger
    canvas.drawText("Transaction Ledger (${transactions.size} entries)", 36f, y, sectionPaint)
    y += 18f
    val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    for (tx in transactions) {
      if (y > pageHeight - 50f) {
        pdf.finishPage(page)
        pageNumber += 1
        pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        page = pdf.startPage(pageInfo)
        canvas = page.canvas
        y = 48f
        canvas.drawText("FinTrack Statement (Cont. - Page $pageNumber)", 36f, y, sectionPaint)
        y += 22f
      }
      val dateStr = dateFmt.format(Date(tx.timestampEpochMs))
      val label = tx.title.take(28)
      canvas.drawText("$dateStr  •  ${tx.categoryName}", 36f, y, mutedPaint)
      canvas.drawText(label, 195f, y, bodyPaint)
      val isIncome = tx.type == TransactionType.INCOME.name
      val amtStr =
        String.format(Locale.US, "%s%s%.2f", if (isIncome) "+" else "-", currencySymbol, tx.amount)
      canvas.drawText(amtStr, 465f, y, if (isIncome) greenPaint else redPaint)
      y += 18f
    }

    pdf.finishPage(page)
    pdf.writeTo(outputStream)
    pdf.close()
    outputStream.flush()
  }

  fun writeCsvExport(
    outputStream: OutputStream,
    transactions: List<TransactionEntity>,
    accountsById: Map<Long, AccountEntity>,
  ) {
    val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    OutputStreamWriter(outputStream, Charsets.UTF_8).use { writer ->
      writer.appendLine("Date,Type,Category,Title,Merchant,Account,Amount,Notes")
      for (tx in transactions) {
        val accountName = accountsById[tx.accountId]?.name ?: "Primary"
        val row =
          listOf(
              dateFmt.format(Date(tx.timestampEpochMs)),
              tx.type,
              tx.categoryName,
              tx.title,
              tx.merchant,
              accountName,
              String.format(Locale.US, "%.2f", tx.amount),
              tx.notes,
            )
            .joinToString(",") { cell -> "\"${cell.replace("\"", "\"\"")}\"" }
        writer.appendLine(row)
      }
      writer.flush()
    }
  }
}
