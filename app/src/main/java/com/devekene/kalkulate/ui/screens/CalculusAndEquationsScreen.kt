package com.devekene.kalkulate.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.kalkulate.math.AdvancedMathEngine
import com.devekene.kalkulate.math.AngleMode
import com.devekene.kalkulate.math.LinearSystemSolution
import com.devekene.kalkulate.ui.theme.JetBrainsMonoFontFamily

@Composable
fun CalculusAndEquationsScreen(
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
      tabs = listOf("Calculus", "Equations", "Fractions"),
      selectedIndex = selectedTab,
      onSelect = { selectedTab = it },
      tagPrefix = "calc_eq",
    )

    when (selectedTab) {
      0 -> CalculusLabTab(onUseValue = onUseValue, onCopyText = onCopyText)
      1 -> EquationsLabTab(onUseValue = onUseValue, onCopyText = onCopyText)
      2 -> FractionsLabTab(onUseValue = onUseValue, onCopyText = onCopyText)
    }

    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
private fun CalculusLabTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var expr by remember { mutableStateOf("x^3 - 3*x + 1") }
  var angleMode by remember { mutableStateOf(AngleMode.RAD) }
  var pointX by remember { mutableStateOf("1") }
  var lowerA by remember { mutableStateOf("0") }
  var upperB by remember { mutableStateOf("2") }
  var tableStart by remember { mutableStateOf("-2") }
  var tableEnd by remember { mutableStateOf("2") }
  var tableStep by remember { mutableStateOf("0.5") }

  val xVal = pointX.toDoubleOrNull()
  val aVal = lowerA.toDoubleOrNull()
  val bVal = upperB.toDoubleOrNull()
  val diffSummary =
    remember(expr, xVal, angleMode) {
      if (xVal != null && expr.isNotBlank()) AdvancedMathEngine.differentiate(expr, xVal, angleMode)
      else null
    }
  val integralVal =
    remember(expr, aVal, bVal, angleMode) {
      if (aVal != null && bVal != null && expr.isNotBlank()) {
        AdvancedMathEngine.definiteIntegral(expr, aVal, bVal, angleMode)
      } else {
        null
      }
    }
  val roots =
    remember(expr, aVal, bVal, angleMode) {
      if (aVal != null && bVal != null && aVal < bVal && expr.isNotBlank()) {
        AdvancedMathEngine.findRoots(expr, aVal, bVal, angleMode)
      } else {
        emptyList()
      }
    }
  val tableRows =
    remember(expr, tableStart, tableEnd, tableStep, angleMode) {
      val s = tableStart.toDoubleOrNull()
      val e = tableEnd.toDoubleOrNull()
      val st = tableStep.toDoubleOrNull()
      if (s != null && e != null && st != null && st > 0.0 && expr.isNotBlank()) {
        AdvancedMathEngine.valueTable(expr, s, e, st, angleMode, maxRows = 40)
      } else {
        emptyList()
      }
    }

  LabSectionCard(
    title = "Function f(x)",
    subtitle = "Enter any expression in x (trig, logs, powers)",
    headerAction = {
      FilterChip(
        selected = true,
        onClick = { angleMode = if (angleMode == AngleMode.RAD) AngleMode.DEG else AngleMode.RAD },
        label = { Text(angleMode.shortLabel) },
        modifier = Modifier.testTag("calculus_angle_toggle"),
      )
    },
  ) {
    LabNumericField(
      label = "f(x) =",
      value = expr,
      onValueChange = { expr = it },
      modifier = Modifier.fillMaxWidth(),
      testTag = "calculus_expr_input",
    )
    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      listOf("x^3 - 3*x + 1", "sin(x)", "exp(-x^2)", "x^2 - 4", "ln(x)").forEach { preset ->
        AssistChip(
          onClick = { expr = preset },
          label = { Text(preset, fontFamily = JetBrainsMonoFontFamily) },
        )
      }
    }
  }

  LabSectionCard(
    title = "Numerical Differentiation",
    subtitle = "Evaluates f(x₀), first derivative f'(x₀), and second derivative f''(x₀)",
  ) {
    LabNumericField(
      label = "Point x₀",
      value = pointX,
      onValueChange = { pointX = it },
      modifier = Modifier.fillMaxWidth(),
      testTag = "calculus_x0_input",
    )
    if (diffSummary != null) {
      diffSummary.fx?.let {
        val f = AdvancedMathEngine.fmt(it)
        LabResultRow("f($pointX)", f, onCopy = { onCopyText(f) }, onUse = { onUseValue(f) })
      }
      diffSummary.firstDerivative?.let {
        val f = AdvancedMathEngine.fmt(it)
        LabResultRow(
          "f'($pointX)  (df/dx)",
          f,
          highlight = true,
          onCopy = { onCopyText(f) },
          onUse = { onUseValue(f) },
        )
      }
      diffSummary.secondDerivative?.let {
        val f = AdvancedMathEngine.fmt(it)
        LabResultRow("f''($pointX)  (d²f/dx²)", f, onCopy = { onCopyText(f) }, onUse = { onUseValue(f) })
      }
    } else {
      Text(
        text = "Enter a valid expression and x₀ to compute derivatives.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }

  LabSectionCard(
    title = "Definite Integral & Root Finder",
    subtitle = "Composite Simpson's rule ∫ f(x) dx and real zeros in [a, b]",
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LabNumericField(
        label = "Lower a",
        value = lowerA,
        onValueChange = { lowerA = it },
        modifier = Modifier.weight(1f),
        testTag = "calculus_a_input",
      )
      LabNumericField(
        label = "Upper b",
        value = upperB,
        onValueChange = { upperB = it },
        modifier = Modifier.weight(1f),
        testTag = "calculus_b_input",
      )
    }

    if (integralVal != null) {
      val formatted = AdvancedMathEngine.fmt(integralVal)
      LabResultRow(
        label = "∫ from $lowerA to $upperB f(x) dx",
        value = formatted,
        highlight = true,
        onCopy = { onCopyText(formatted) },
        onUse = { onUseValue(formatted) },
      )
    }

    val rootsStr =
      if (roots.isEmpty()) "No real roots found in [$lowerA, $upperB]"
      else roots.joinToString(", ") { AdvancedMathEngine.fmt(it, 5) }
    LabResultRow(
      label = "Real Roots / Zeros in [$lowerA, $upperB]",
      value = rootsStr,
      onCopy = if (roots.isNotEmpty()) { { onCopyText(rootsStr) } } else null,
      onUse = if (roots.isNotEmpty()) { { onUseValue(AdvancedMathEngine.fmt(roots.first())) } } else null,
    )
  }

  LabSectionCard(
    title = "Function Value Table",
    subtitle = "Evaluate f(x) over a custom step interval",
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      LabNumericField("Start", tableStart, { tableStart = it }, Modifier.weight(1f))
      LabNumericField("End", tableEnd, { tableEnd = it }, Modifier.weight(1f))
      LabNumericField("Step", tableStep, { tableStep = it }, Modifier.weight(1f))
    }

    if (tableRows.isNotEmpty()) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("x", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Text("f(x)", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
          tableRows.take(15).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
              Text(AdvancedMathEngine.fmt(row.x, 4), fontFamily = JetBrainsMonoFontFamily, style = MaterialTheme.typography.bodyMedium)
              Text(
                row.y?.let { AdvancedMathEngine.fmt(it, 6) } ?: "undef",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
              )
            }
          }
          if (tableRows.size > 15) {
            Text(
              text = "Showing first 15 of ${tableRows.size} rows",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun EquationsLabTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  // Quadratic ax² + bx + c = 0
  var qa by remember { mutableStateOf("1") }
  var qb by remember { mutableStateOf("-5") }
  var qc by remember { mutableStateOf("6") }

  // Cubic ax³ + bx² + cx + d = 0
  var ca by remember { mutableStateOf("1") }
  var cb by remember { mutableStateOf("-6") }
  var cc by remember { mutableStateOf("11") }
  var cd by remember { mutableStateOf("-6") }

  // Simultaneous linear system (2x2 or 3x3)
  var sysSize by remember { mutableIntStateOf(2) }
  var a11 by remember { mutableStateOf("2") }
  var a12 by remember { mutableStateOf("1") }
  var a13 by remember { mutableStateOf("0") }
  var b1 by remember { mutableStateOf("5") }
  var a21 by remember { mutableStateOf("1") }
  var a22 by remember { mutableStateOf("-1") }
  var a23 by remember { mutableStateOf("1") }
  var b2 by remember { mutableStateOf("1") }
  var a31 by remember { mutableStateOf("3") }
  var a32 by remember { mutableStateOf("2") }
  var a33 by remember { mutableStateOf("1") }
  var b3 by remember { mutableStateOf("10") }

  LabSectionCard(title = "Quadratic Solver", subtitle = "ax² + bx + c = 0 (real & complex roots)") {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("a", qa, { qa = it }, Modifier.weight(1f), testTag = "quad_a")
      LabNumericField("b", qb, { qb = it }, Modifier.weight(1f), testTag = "quad_b")
      LabNumericField("c", qc, { qc = it }, Modifier.weight(1f), testTag = "quad_c")
    }
    val av = qa.toDoubleOrNull()
    val bv = qb.toDoubleOrNull()
    val cv = qc.toDoubleOrNull()
    if (av != null && bv != null && cv != null) {
      val sol = AdvancedMathEngine.solveQuadratic(av, bv, cv)
      LabResultRow(
        label = "Roots (Δ = ${AdvancedMathEngine.fmt(sol.discriminant)})",
        value = sol.rootsDescription.joinToString("\n"),
        highlight = true,
        onCopy = { onCopyText(sol.rootsDescription.joinToString(", ")) },
        onUse = sol.realRoots.firstOrNull()?.let { r -> { onUseValue(AdvancedMathEngine.fmt(r)) } },
      )
      if (sol.vertexX != null && sol.vertexY != null) {
        val vText = "(${AdvancedMathEngine.fmt(sol.vertexX)}, ${AdvancedMathEngine.fmt(sol.vertexY)})"
        LabResultRow("Parabola Vertex", vText, onCopy = { onCopyText(vText) })
      }
    }
  }

  LabSectionCard(title = "Cubic Solver", subtitle = "ax³ + bx² + cx + d = 0") {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      LabNumericField("a", ca, { ca = it }, Modifier.weight(1f))
      LabNumericField("b", cb, { cb = it }, Modifier.weight(1f))
      LabNumericField("c", cc, { cc = it }, Modifier.weight(1f))
      LabNumericField("d", cd, { cd = it }, Modifier.weight(1f))
    }
    val av = ca.toDoubleOrNull()
    val bv = cb.toDoubleOrNull()
    val cv = cc.toDoubleOrNull()
    val dv = cd.toDoubleOrNull()
    if (av != null && bv != null && cv != null && dv != null) {
      val sol = AdvancedMathEngine.solveCubic(av, bv, cv, dv)
      LabResultRow(
        label = "Cubic Roots",
        value = sol.rootsDescription.joinToString("\n"),
        highlight = true,
        onCopy = { onCopyText(sol.rootsDescription.joinToString(", ")) },
        onUse = sol.realRoots.firstOrNull()?.let { r -> { onUseValue(AdvancedMathEngine.fmt(r)) } },
      )
    }
  }

  LabSectionCard(
    title = "Simultaneous Linear Equations",
    subtitle = "Gaussian elimination for 2×2 or 3×3 systems",
    headerAction = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = sysSize == 2, onClick = { sysSize = 2 }, label = { Text("2×2") })
        FilterChip(selected = sysSize == 3, onClick = { sysSize = 3 }, label = { Text("3×3") })
      }
    },
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      LabNumericField("a₁", a11, { a11 = it }, Modifier.weight(1f))
      LabNumericField("b₁", a12, { a12 = it }, Modifier.weight(1f))
      if (sysSize == 3) LabNumericField("c₁", a13, { a13 = it }, Modifier.weight(1f))
      LabNumericField("= d₁", b1, { b1 = it }, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      LabNumericField("a₂", a21, { a21 = it }, Modifier.weight(1f))
      LabNumericField("b₂", a22, { a22 = it }, Modifier.weight(1f))
      if (sysSize == 3) LabNumericField("c₂", a23, { a23 = it }, Modifier.weight(1f))
      LabNumericField("= d₂", b2, { b2 = it }, Modifier.weight(1f))
    }
    if (sysSize == 3) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        LabNumericField("a₃", a31, { a31 = it }, Modifier.weight(1f))
        LabNumericField("b₃", a32, { a32 = it }, Modifier.weight(1f))
        LabNumericField("c₃", a33, { a33 = it }, Modifier.weight(1f))
        LabNumericField("= d₃", b3, { b3 = it }, Modifier.weight(1f))
      }
    }

    val solution =
      if (sysSize == 2) {
        val nums = listOf(a11, a12, b1, a21, a22, b2).map { it.toDoubleOrNull() }
        if (nums.all { it != null }) {
          AdvancedMathEngine.solveLinearSystem(
            arrayOf(doubleArrayOf(nums[0]!!, nums[1]!!), doubleArrayOf(nums[3]!!, nums[4]!!)),
            doubleArrayOf(nums[2]!!, nums[5]!!),
          )
        } else null
      } else {
        val nums =
          listOf(a11, a12, a13, b1, a21, a22, a23, b2, a31, a32, a33, b3).map { it.toDoubleOrNull() }
        if (nums.all { it != null }) {
          AdvancedMathEngine.solveLinearSystem(
            arrayOf(
              doubleArrayOf(nums[0]!!, nums[1]!!, nums[2]!!),
              doubleArrayOf(nums[4]!!, nums[5]!!, nums[6]!!),
              doubleArrayOf(nums[8]!!, nums[9]!!, nums[10]!!),
            ),
            doubleArrayOf(nums[3]!!, nums[7]!!, nums[11]!!),
          )
        } else null
      }

    when (solution) {
      is LinearSystemSolution.Unique -> {
        val vars = listOf("x", "y", "z")
        val text =
          solution.values.mapIndexed { idx, v -> "${vars[idx]} = ${AdvancedMathEngine.fmt(v)}" }.joinToString("   ")
        LabResultRow(
          label = "System Solution",
          value = text,
          highlight = true,
          onCopy = { onCopyText(text) },
          onUse = { onUseValue(AdvancedMathEngine.fmt(solution.values.first())) },
        )
      }
      is LinearSystemSolution.Error -> {
        Text(solution.message, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
      }
      null -> {}
    }
  }
}

@Composable
private fun FractionsLabTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var decimalInput by remember { mutableStateOf("2.375") }
  var numInput by remember { mutableStateOf("18") }
  var denInput by remember { mutableStateOf("24") }

  LabSectionCard(
    title = "Decimal to Fraction & Mixed Number",
    subtitle = "Continued-fraction rational simplification",
  ) {
    LabNumericField(
      label = "Decimal Value",
      value = decimalInput,
      onValueChange = { decimalInput = it },
      modifier = Modifier.fillMaxWidth(),
      testTag = "fraction_decimal_input",
    )
    val parsed = decimalInput.toDoubleOrNull()
    val frac = parsed?.let { AdvancedMathEngine.decimalToFraction(it) }
    if (frac != null) {
      LabResultRow(
        label = "Improper / Simplified Fraction",
        value = frac.fractionString,
        highlight = true,
        onCopy = { onCopyText(frac.fractionString) },
        onUse = { onUseValue("(${frac.fractionString.replace(" ", "")})") },
      )
      LabResultRow(
        label = "Mixed Number",
        value = frac.mixedString,
        onCopy = { onCopyText(frac.mixedString) },
      )
    }
  }

  LabSectionCard(
    title = "Fraction Simplifier",
    subtitle = "Reduce p / q to lowest terms and decimal",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("Numerator (p)", numInput, { numInput = it }, Modifier.weight(1f))
      LabNumericField("Denominator (q)", denInput, { denInput = it }, Modifier.weight(1f))
    }
    val p = numInput.toDoubleOrNull()
    val q = denInput.toDoubleOrNull()
    if (p != null && q != null && q != 0.0) {
      val dec = p / q
      val simplified = AdvancedMathEngine.decimalToFraction(dec)
      val decStr = AdvancedMathEngine.fmt(dec, 8)
      if (simplified != null) {
        LabResultRow("Lowest Terms", simplified.fractionString, highlight = true, onCopy = { onCopyText(simplified.fractionString) })
        LabResultRow("Mixed Form", simplified.mixedString, onCopy = { onCopyText(simplified.mixedString) })
      }
      LabResultRow("Decimal Equivalent", decStr, onCopy = { onCopyText(decStr) }, onUse = { onUseValue(decStr) })
    }
  }
}
