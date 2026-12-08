package com.devekene.kalkulate.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.kalkulate.math.AdvancedMathEngine
import com.devekene.kalkulate.math.DataPoint
import com.devekene.kalkulate.math.RegressionResult
import com.devekene.kalkulate.math.StatisticsEngine
import com.devekene.kalkulate.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.max
import kotlin.math.min

@Composable
fun StatisticsProbabilityScreen(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember { mutableIntStateOf(0) }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    LabTabStrip(
      tabs = listOf("Stats", "Distributions", "Hypothesis & CI", "Regression"),
      selectedIndex = selectedTab,
      onSelect = { selectedTab = it },
      tagPrefix = "stats_prob",
    )

    when (selectedTab) {
      0 -> DescriptiveStatsTab(onUseValue = onUseValue, onCopyText = onCopyText)
      1 -> DistributionsTab(onUseValue = onUseValue, onCopyText = onCopyText)
      2 -> HypothesisTestTab(onUseValue = onUseValue, onCopyText = onCopyText)
      3 -> RegressionTab(onUseValue = onUseValue, onCopyText = onCopyText)
    }

    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
private fun DescriptiveStatsTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var datasetRaw by remember { mutableStateOf("12, 15, 18, 18, 21, 24, 29, 32, 35") }
  val values = remember(datasetRaw) { StatisticsEngine.parseDataset(datasetRaw) }
  val stats = remember(values) { StatisticsEngine.computeDescriptiveStats(values) }

  LabSectionCard(
    title = "Dataset Input",
    subtitle = "Enter values separated by commas, spaces, or new lines",
  ) {
    OutlinedTextField(
      value = datasetRaw,
      onValueChange = { datasetRaw = it },
      label = { Text("Sample Values") },
      minLines = 2,
      maxLines = 4,
      textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().testTag("stats_dataset_input"),
    )
  }

  if (stats != null) {
    LabSectionCard(
      title = "Summary Statistics",
      subtitle = "n = ${stats.count} observations",
    ) {
      val meanStr = AdvancedMathEngine.fmt(stats.mean, 6)
      val medStr = AdvancedMathEngine.fmt(stats.median, 6)
      val sumStr = AdvancedMathEngine.fmt(stats.sum, 6)
      val popSdStr = AdvancedMathEngine.fmt(stats.popStdDev, 6)
      val sampleSdStr = stats.sampleStdDev?.let { AdvancedMathEngine.fmt(it, 6) } ?: "N/A (n < 2)"

      LabResultRow(
        label = "Mean (x̄)",
        value = meanStr,
        highlight = true,
        onCopy = { onCopyText(meanStr) },
        onUse = { onUseValue(meanStr) },
      )
      LabResultRow(
        label = "Median (Q₂)",
        value = medStr,
        onCopy = { onCopyText(medStr) },
        onUse = { onUseValue(medStr) },
      )
      LabResultRow(
        label = "Sample Std Dev (s)",
        value = sampleSdStr,
        onCopy = stats.sampleStdDev?.let { { onCopyText(sampleSdStr) } },
        onUse = stats.sampleStdDev?.let { { onUseValue(sampleSdStr) } },
      )
      LabResultRow(
        label = "Population Std Dev (σ)",
        value = popSdStr,
        onCopy = { onCopyText(popSdStr) },
        onUse = { onUseValue(popSdStr) },
      )
      LabResultRow(
        label = "Sum (Σx) • Mode",
        value = "$sumStr  •  ${stats.modeDisplay}",
        onCopy = { onCopyText(sumStr) },
        onUse = { onUseValue(sumStr) },
      )
      LabResultRow(
        label = "Min / Max / Range",
        value =
          "${AdvancedMathEngine.fmt(stats.min, 4)} / ${AdvancedMathEngine.fmt(stats.max, 4)} / ${AdvancedMathEngine.fmt(stats.range, 4)}",
      )
      LabResultRow(
        label = "Quartiles (Q₁ / Q₃ / IQR)",
        value =
          "${AdvancedMathEngine.fmt(stats.q1, 4)} / ${AdvancedMathEngine.fmt(stats.q3, 4)} / ${AdvancedMathEngine.fmt(stats.iqr, 4)}",
      )
      LabResultRow(
        label = "Variance (Sample / Pop)",
        value =
          "${stats.sampleVariance?.let { AdvancedMathEngine.fmt(it, 5) } ?: "N/A"} / ${AdvancedMathEngine.fmt(stats.popVariance, 5)}",
      )
    }

    LabSectionCard(
      title = "Distribution Histogram",
      subtitle = "6-bin frequency distribution across [${AdvancedMathEngine.fmt(stats.min, 3)}, ${AdvancedMathEngine.fmt(stats.max, 3)}]",
    ) {
      HistogramChart(bins = stats.histogramBins)
    }
  } else {
    LabSectionCard(title = "Summary Statistics") {
      Text(
        text = "Enter at least one valid number to calculate descriptive statistics.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun HistogramChart(bins: List<Int>) {
  val barColor = MaterialTheme.colorScheme.primary
  val barTrack = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
  val axisColor = MaterialTheme.colorScheme.outline

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      Canvas(modifier = Modifier.fillMaxWidth().height(130.dp)) {
        val maxVal = max(bins.maxOrNull() ?: 1, 1).toFloat()
        val gap = 10.dp.toPx()
        val padBottom = 8.dp.toPx()
        val usableHeight = size.height - padBottom - 6.dp.toPx()
        val totalGaps = gap * (bins.size + 1)
        val barWidth = ((size.width - totalGaps) / bins.size.coerceAtLeast(1)).coerceAtLeast(8f)

        drawLine(
          color = axisColor,
          start = Offset(0f, size.height - padBottom),
          end = Offset(size.width, size.height - padBottom),
          strokeWidth = 1.5.dp.toPx(),
        )

        bins.forEachIndexed { idx, count ->
          val left = gap + idx * (barWidth + gap)
          val ratio = count / maxVal
          val barH = (usableHeight * ratio).coerceAtLeast(if (count > 0) 6.dp.toPx() else 0f)
          val top = size.height - padBottom - barH

          drawRoundRect(
            color = barTrack,
            topLeft = Offset(left, 6.dp.toPx()),
            size = Size(barWidth, usableHeight),
            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
          )
          if (barH > 0f) {
            drawRoundRect(
              color = barColor,
              topLeft = Offset(left, top),
              size = Size(barWidth, barH),
              cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
          }
        }
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceAround,
      ) {
        bins.forEachIndexed { idx, count ->
          Text(
            text = "B${idx + 1}:$count",
            fontFamily = JetBrainsMonoFontFamily,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun DistributionsTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var meanStr by remember { mutableStateOf("0") }
  var sdStr by remember { mutableStateOf("1") }
  var xStr by remember { mutableStateOf("1.96") }

  var binN by remember { mutableStateOf("10") }
  var binP by remember { mutableStateOf("0.5") }
  var binK by remember { mutableStateOf("6") }

  var poisLambda by remember { mutableStateOf("4.5") }
  var poisK by remember { mutableStateOf("3") }

  val normalRes =
    remember(meanStr, sdStr, xStr) {
      val m = meanStr.toDoubleOrNull()
      val s = sdStr.toDoubleOrNull()
      val x = xStr.toDoubleOrNull()
      if (m != null && s != null && x != null) StatisticsEngine.normalDist(m, s, x) else null
    }

  LabSectionCard(
    title = "Normal Distribution N(μ, σ²)",
    subtitle = "Z-score, density f(x), and cumulative probabilities",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("μ (Mean)", meanStr, { meanStr = it }, Modifier.weight(1f), testTag = "dist_norm_mu")
      LabNumericField("σ (SD)", sdStr, { sdStr = it }, Modifier.weight(1f), testTag = "dist_norm_sd")
      LabNumericField("x", xStr, { xStr = it }, Modifier.weight(1f), testTag = "dist_norm_x")
    }
    if (normalRes != null) {
      val cdfStr = AdvancedMathEngine.fmt(normalRes.cdf, 6)
      val pdfStr = AdvancedMathEngine.fmt(normalRes.pdf, 6)
      val zStr = AdvancedMathEngine.fmt(normalRes.zScore, 6)
      val upperStr = AdvancedMathEngine.fmt(normalRes.upperTail, 6)
      LabResultRow("P(X ≤ x) [CDF]", cdfStr, { onCopyText(cdfStr) }, { onUseValue(cdfStr) }, highlight = true)
      LabResultRow("P(X > x) [Upper Tail]", upperStr, { onCopyText(upperStr) }, { onUseValue(upperStr) })
      LabResultRow("Z-Score • PDF f(x)", "z = $zStr  •  f(x) = $pdfStr", { onCopyText(pdfStr) }, { onUseValue(zStr) })
    } else {
      Text("Enter valid numbers with σ > 0.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
  }

  val binRes =
    remember(binN, binP, binK) {
      val n = binN.toIntOrNull()
      val p = binP.toDoubleOrNull()
      val k = binK.toIntOrNull()
      if (n != null && p != null && k != null) StatisticsEngine.binomialDist(n, p, k) else null
    }

  LabSectionCard(
    title = "Binomial Distribution B(n, p)",
    subtitle = "Exact successes P(X = k) and cumulative P(X ≤ k)",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("n (Trials)", binN, { binN = it }, Modifier.weight(1f), testTag = "dist_bin_n")
      LabNumericField("p (0..1)", binP, { binP = it }, Modifier.weight(1f), testTag = "dist_bin_p")
      LabNumericField("k (Hits)", binK, { binK = it }, Modifier.weight(1f), testTag = "dist_bin_k")
    }
    if (binRes != null) {
      val pmfStr = AdvancedMathEngine.fmt(binRes.pmf, 6)
      val cdfStr = AdvancedMathEngine.fmt(binRes.cdf, 6)
      val upStr = AdvancedMathEngine.fmt(binRes.upperTail, 6)
      LabResultRow("P(X = k) [PMF]", pmfStr, { onCopyText(pmfStr) }, { onUseValue(pmfStr) }, highlight = true)
      LabResultRow("P(X ≤ k) • P(X ≥ k)", "$cdfStr  •  $upStr", { onCopyText(cdfStr) }, { onUseValue(cdfStr) })
    } else {
      Text("Require 0 ≤ k ≤ n and 0 ≤ p ≤ 1.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
  }

  val poisRes =
    remember(poisLambda, poisK) {
      val l = poisLambda.toDoubleOrNull()
      val k = poisK.toIntOrNull()
      if (l != null && k != null) StatisticsEngine.poissonDist(l, k) else null
    }

  LabSectionCard(
    title = "Poisson Distribution Pois(λ)",
    subtitle = "Event counts over fixed interval",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("λ (Rate)", poisLambda, { poisLambda = it }, Modifier.weight(1f), testTag = "dist_pois_lambda")
      LabNumericField("k (Events)", poisK, { poisK = it }, Modifier.weight(1f), testTag = "dist_pois_k")
    }
    if (poisRes != null) {
      val pmfStr = AdvancedMathEngine.fmt(poisRes.pmf, 6)
      val cdfStr = AdvancedMathEngine.fmt(poisRes.cdf, 6)
      LabResultRow("P(X = k) [PMF]", pmfStr, { onCopyText(pmfStr) }, { onUseValue(pmfStr) }, highlight = true)
      LabResultRow("P(X ≤ k) [CDF]", cdfStr, { onCopyText(cdfStr) }, { onUseValue(cdfStr) })
    } else {
      Text("Require λ > 0 and 0 ≤ k ≤ 500.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
  }
}

@Composable
private fun HypothesisTestTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var sampleMeanStr by remember { mutableStateOf("104.2") }
  var nullMeanStr by remember { mutableStateOf("100") }
  var popSdStr by remember { mutableStateOf("12") }
  var nStr by remember { mutableStateOf("36") }
  var confLevel by remember { mutableDoubleStateOf(0.95) }

  val zRes =
    remember(sampleMeanStr, nullMeanStr, popSdStr, nStr, confLevel) {
      val xBar = sampleMeanStr.toDoubleOrNull()
      val mu0 = nullMeanStr.toDoubleOrNull()
      val sigma = popSdStr.toDoubleOrNull()
      val n = nStr.toIntOrNull()
      if (xBar != null && mu0 != null && sigma != null && n != null) {
        StatisticsEngine.oneSampleZTest(xBar, mu0, sigma, n, confLevel)
      } else null
    }

  LabSectionCard(
    title = "One-Sample Z-Test & Confidence Interval",
    subtitle = "Two-tailed test of H₀: μ = μ₀ with known σ",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("Sample x̄", sampleMeanStr, { sampleMeanStr = it }, Modifier.weight(1f), testTag = "ztest_xbar")
      LabNumericField("Null μ₀", nullMeanStr, { nullMeanStr = it }, Modifier.weight(1f), testTag = "ztest_mu0")
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("Pop σ", popSdStr, { popSdStr = it }, Modifier.weight(1f), testTag = "ztest_sigma")
      LabNumericField("Sample n", nStr, { nStr = it }, Modifier.weight(1f), testTag = "ztest_n")
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(0.90 to "90% CI", 0.95 to "95% CI", 0.99 to "99% CI").forEach { (lvl, label) ->
        FilterChip(
          selected = confLevel == lvl,
          onClick = { confLevel = lvl },
          label = { Text(label, fontWeight = FontWeight.SemiBold) },
          modifier = Modifier.testTag("ztest_ci_${(lvl * 100).toInt()}"),
        )
      }
    }

    if (zRes != null) {
      val zStr = AdvancedMathEngine.fmt(zRes.zStatistic, 6)
      val pStr = AdvancedMathEngine.fmt(zRes.twoTailedPValue, 6)
      val seStr = AdvancedMathEngine.fmt(zRes.standardError, 6)
      val moeStr = AdvancedMathEngine.fmt(zRes.marginOfError, 6)
      val ciStr = "[${AdvancedMathEngine.fmt(zRes.ciLower, 4)}, ${AdvancedMathEngine.fmt(zRes.ciUpper, 4)}]"
      val decision =
        if (zRes.rejectNull) "Reject H₀ (statistically significant at α = ${AdvancedMathEngine.fmt(zRes.alpha, 2)})"
        else "Fail to Reject H₀ (not significant at α = ${AdvancedMathEngine.fmt(zRes.alpha, 2)})"

      LabResultRow("Z-Statistic", zStr, { onCopyText(zStr) }, { onUseValue(zStr) }, highlight = true)
      LabResultRow("Two-Tailed p-value", pStr, { onCopyText(pStr) }, { onUseValue(pStr) })
      LabResultRow("${(confLevel * 100).toInt()}% Confidence Interval", ciStr, { onCopyText(ciStr) })
      LabResultRow("Standard Error • MOE", "SE = $seStr  •  ±$moeStr", { onCopyText(seStr) }, { onUseValue(seStr) })
      LabResultRow("Decision", decision)
    } else {
      Text("Enter valid numbers with σ > 0 and n ≥ 1.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
  }
}

@Composable
private fun RegressionTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var pointsRaw by remember { mutableStateOf("1, 2.1\n2, 3.9\n3, 6.2\n4, 8.1\n5, 9.8") }
  var isQuadratic by remember { mutableStateOf(false) }

  val points = remember(pointsRaw) { StatisticsEngine.parsePointPairs(pointsRaw) }
  val result =
    remember(points, isQuadratic) {
      if (isQuadratic) StatisticsEngine.quadraticRegression(points)
      else StatisticsEngine.linearRegression(points)
    }

  LabSectionCard(
    title = "Curve Fitting & Regression",
    subtitle = "Enter one (x, y) pair per line",
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = !isQuadratic,
        onClick = { isQuadratic = false },
        label = { Text("Linear (ax + b)") },
        modifier = Modifier.testTag("reg_mode_linear"),
      )
      FilterChip(
        selected = isQuadratic,
        onClick = { isQuadratic = true },
        label = { Text("Quadratic (ax² + bx + c)") },
        modifier = Modifier.testTag("reg_mode_quadratic"),
      )
    }

    OutlinedTextField(
      value = pointsRaw,
      onValueChange = { pointsRaw = it },
      label = { Text("(x, y) Data Pairs") },
      minLines = 4,
      maxLines = 6,
      textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily),
      shape = RoundedCornerShape(14.dp),
      modifier = Modifier.fillMaxWidth().testTag("reg_points_input"),
    )

    if (result != null) {
      val r2Str = AdvancedMathEngine.fmt(result.rSquared, 6)
      LabResultRow("Fitted Model", result.equation, { onCopyText(result.equation) }, highlight = true)
      LabResultRow("Coefficient of Determination (R²)", r2Str, { onCopyText(r2Str) }, { onUseValue(r2Str) })
      result.pearsonR?.let { r ->
        val rStr = AdvancedMathEngine.fmt(r, 6)
        LabResultRow("Pearson Correlation (r)", rStr, { onCopyText(rStr) }, { onUseValue(rStr) })
      }
      RegressionScatterPlot(points = points, regression = result)
    } else {
      Text(
        text = if (isQuadratic) "Enter at least 3 non-collinear (x, y) points." else "Enter at least 2 distinct (x, y) points.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }
  }
}

@Composable
private fun RegressionScatterPlot(
  points: List<DataPoint>,
  regression: RegressionResult,
) {
  val lineColor = MaterialTheme.colorScheme.primary
  val dotColor = MaterialTheme.colorScheme.tertiary
  val gridColor = MaterialTheme.colorScheme.outlineVariant

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Canvas(modifier = Modifier.fillMaxWidth().height(165.dp).padding(12.dp)) {
      if (points.isEmpty()) return@Canvas
      val minX = points.minOf { it.x }
      val maxX = points.maxOf { it.x }
      val xSpan = (maxX - minX).takeIf { it > 1e-9 } ?: 1.0
      val padX = xSpan * 0.12
      val xLo = minX - padX
      val xHi = maxX + padX

      val samples = 60
      val curveYs =
        (0..samples).map { i ->
          val x = xLo + (xHi - xLo) * (i.toDouble() / samples)
          regression.predict(x)
        }
      val minY = min(points.minOf { it.y }, curveYs.minOrNull() ?: 0.0)
      val maxY = max(points.maxOf { it.y }, curveYs.maxOrNull() ?: 1.0)
      val ySpan = (maxY - minY).takeIf { it > 1e-9 } ?: 1.0
      val padY = ySpan * 0.15
      val yLo = minY - padY
      val yHi = maxY + padY

      fun toScreenX(x: Double): Float = (((x - xLo) / (xHi - xLo)) * size.width).toFloat()
      fun toScreenY(y: Double): Float = (size.height - ((y - yLo) / (yHi - yLo)) * size.height).toFloat()

      // Subtle grid lines
      for (g in 0..4) {
        val gy = size.height * (g / 4f)
        drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
      }

      // Regression curve
      val path = Path()
      for (i in 0..samples) {
        val x = xLo + (xHi - xLo) * (i.toDouble() / samples)
        val sx = toScreenX(x)
        val sy = toScreenY(curveYs[i])
        if (i == 0) path.moveTo(sx, sy) else path.lineTo(sx, sy)
      }
      drawPath(
        path = path,
        color = lineColor,
        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round),
      )

      // Data points
      points.forEach { pt ->
        drawCircle(
          color = dotColor,
          radius = 4.5.dp.toPx(),
          center = Offset(toScreenX(pt.x), toScreenY(pt.y)),
        )
      }
    }
  }
}
