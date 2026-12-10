package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CategoryBreakdownItem
import com.example.domain.MonthlyBarPoint
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TabularNumberStyle
import kotlin.math.max

@Composable
fun IncomeVsExpenseBarChart(
  series: List<MonthlyBarPoint>,
  modifier: Modifier = Modifier,
) {
  var revealed by remember(series) { mutableStateOf(false) }
  LaunchedEffect(series) { revealed = true }
  val animProgress by animateFloatAsState(
    targetValue = if (revealed) 1f else 0f,
    animationSpec = tween(durationMillis = 650),
    label = "barChartReveal",
  )

  val maxVal = max(series.maxOfOrNull { max(it.income, it.expense) } ?: 1.0, 1.0)
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

  Column(modifier = modifier) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LegendDot(color = IncomeGreen, label = "Income")
      LegendDot(color = ExpenseRed, label = "Expenses")
    }
    Spacer(modifier = Modifier.height(14.dp))
    Canvas(
      modifier = Modifier.fillMaxWidth().height(170.dp)
    ) {
      val w = size.width
      val h = size.height
      val gridLines = 3
      for (i in 0..gridLines) {
        val y = h - (h * i / gridLines.toFloat())
        drawLine(
          color = gridColor,
          start = Offset(0f, y),
          end = Offset(w, y),
          strokeWidth = 1.dp.toPx(),
        )
      }
      if (series.isEmpty()) return@Canvas
      val groupWidth = w / series.size.toFloat()
      val barWidth = (groupWidth * 0.28f).coerceIn(8.dp.toPx(), 18.dp.toPx())
      val gap = 4.dp.toPx()

      series.forEachIndexed { idx, point ->
        val centerX = groupWidth * idx + groupWidth / 2f
        val incHeight = ((point.income / maxVal).toFloat() * (h - 8.dp.toPx())) * animProgress
        val expHeight = ((point.expense / maxVal).toFloat() * (h - 8.dp.toPx())) * animProgress

        if (incHeight > 0f) {
          drawRoundRect(
            color = IncomeGreen,
            topLeft = Offset(centerX - barWidth - gap / 2f, h - incHeight),
            size = Size(barWidth, incHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
        }
        if (expHeight > 0f) {
          drawRoundRect(
            color = ExpenseRed,
            topLeft = Offset(centerX + gap / 2f, h - expHeight),
            size = Size(barWidth, expHeight),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
          )
        }
      }
    }
    Spacer(modifier = Modifier.height(8.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceAround,
    ) {
      series.forEach { point ->
        Text(
          text = point.label,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun CategoryDonutChart(
  breakdown: List<CategoryBreakdownItem>,
  totalAmount: Double,
  currencyCode: String,
  modifier: Modifier = Modifier,
) {
  var revealed by remember(breakdown) { mutableStateOf(false) }
  LaunchedEffect(breakdown) { revealed = true }
  val sweepScale by animateFloatAsState(
    targetValue = if (revealed) 1f else 0f,
    animationSpec = tween(durationMillis = 700),
    label = "donutReveal",
  )

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    Box(
      modifier = Modifier.size(144.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
        val strokeWidth = 20.dp.toPx()
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

        if (breakdown.isEmpty() || totalAmount <= 0.0) {
          drawArc(
            color = Color.LightGray.copy(alpha = 0.35f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth),
          )
        } else {
          var startAngle = -90f
          breakdown.forEach { item ->
            val sweep = ((item.percentage / 100.0).toFloat() * 360f) * sweepScale
            if (sweep > 1f) {
              drawArc(
                color = Color(item.colorHex),
                startAngle = startAngle,
                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
              )
            }
            startAngle += sweep
          }
        }
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "Spent",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = FinTrackFormatters.formatMoney(totalAmount, currencyCode),
          style = TabularNumberStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (breakdown.isEmpty()) {
        Text(
          text = "No expenses in this period yet.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        breakdown.take(5).forEach { item ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.weight(1f),
            ) {
              Box(
                modifier = Modifier.size(10.dp).clip(CircleShape).background(Color(item.colorHex))
              )
              Spacer(modifier = Modifier.width(8.dp))
              Text(
                text = item.categoryName,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = "${item.percentage.toInt()}%",
              style = TabularNumberStyle.copy(fontWeight = FontWeight.SemiBold),
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
fun DailySpendSparkChart(
  dailySeries: List<Pair<Int, Double>>,
  modifier: Modifier = Modifier,
) {
  val lineColor = MaterialTheme.colorScheme.primary
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  val maxVal = max(dailySeries.maxOfOrNull { it.second } ?: 1.0, 1.0)

  Canvas(modifier = modifier.fillMaxWidth().height(120.dp)) {
    val w = size.width
    val h = size.height
    drawLine(gridColor, Offset(0f, h - 1.dp.toPx()), Offset(w, h - 1.dp.toPx()), 1.dp.toPx())
    drawLine(gridColor, Offset(0f, h / 2f), Offset(w, h / 2f), 1.dp.toPx())

    if (dailySeries.size < 2) return@Canvas
    val stepX = w / (dailySeries.size - 1).toFloat()
    val strokePath = Path()
    val fillPath = Path()

    dailySeries.forEachIndexed { index, (_, value) ->
      val x = index * stepX
      val normalized = (value / maxVal).toFloat().coerceIn(0f, 1f)
      val y = h - 8.dp.toPx() - normalized * (h - 20.dp.toPx())
      if (index == 0) {
        strokePath.moveTo(x, y)
        fillPath.moveTo(x, h)
        fillPath.lineTo(x, y)
      } else {
        strokePath.lineTo(x, y)
        fillPath.lineTo(x, y)
      }
    }
    fillPath.lineTo((dailySeries.size - 1) * stepX, h)
    fillPath.close()

    drawPath(
      path = fillPath,
      brush =
        Brush.verticalGradient(
          colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))
        ),
    )
    drawPath(
      path = strokePath,
      color = lineColor,
      style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
    )
  }
}

@Composable
private fun LegendDot(color: Color, label: String) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(color))
    Spacer(modifier = Modifier.width(6.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
