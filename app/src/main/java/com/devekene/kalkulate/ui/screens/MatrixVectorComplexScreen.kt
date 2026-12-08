package com.devekene.kalkulate.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.devekene.kalkulate.math.AdvancedMathEngine
import com.devekene.kalkulate.math.ComplexNumber
import com.devekene.kalkulate.math.LinearAlgebraAndPhysicsEngine
import com.devekene.kalkulate.math.Vector3

@Composable
fun MatrixVectorComplexScreen(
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
      tabs = listOf("Matrices", "Vectors & Physics", "Complex & Phasors"),
      selectedIndex = selectedTab,
      onSelect = { selectedTab = it },
      tagPrefix = "mat_vec",
    )

    when (selectedTab) {
      0 -> MatrixLabTab(onUseValue = onUseValue, onCopyText = onCopyText)
      1 -> VectorAndPhysicsTab(onUseValue = onUseValue, onCopyText = onCopyText)
      2 -> ComplexPhasorTab(onUseValue = onUseValue, onCopyText = onCopyText)
    }

    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
private fun MatrixLabTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var size by remember { mutableIntStateOf(2) }
  var selectedOp by remember { mutableIntStateOf(0) }
  val ops = listOf("A + B", "A − B", "A × B", "det(A)", "A⁻¹", "Aᵀ")

  val matA = remember { mutableStateListOf("2", "1", "0", "1", "3", "0", "0", "0", "1") }
  val matB = remember { mutableStateListOf("1", "0", "0", "2", "4", "0", "0", "0", "1") }

  fun readMatrix(cells: List<String>, n: Int): Array<DoubleArray>? {
    val result = Array(n) { DoubleArray(n) }
    for (r in 0 until n) {
      for (c in 0 until n) {
        val v = cells[r * 3 + c].toDoubleOrNull() ?: return null
        result[r][c] = v
      }
    }
    return result
  }

  fun formatMatrix(m: Array<DoubleArray>): String =
    m.joinToString("\n") { row ->
      "[ " + row.joinToString("   ") { AdvancedMathEngine.fmt(it, 4) } + " ]"
    }

  LabSectionCard(
    title = "Matrix Dimensions & Operation",
    headerAction = {
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FilterChip(selected = size == 2, onClick = { size = 2 }, label = { Text("2×2") })
        FilterChip(selected = size == 3, onClick = { size = 3 }, label = { Text("3×3") })
      }
    },
  ) {
    LabTabStrip(
      tabs = ops,
      selectedIndex = selectedOp,
      onSelect = { selectedOp = it },
      tagPrefix = "matrix_op",
    )
  }

  LabSectionCard(title = "Matrix A ($size×$size)") {
    for (r in 0 until size) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (c in 0 until size) {
          val idx = r * 3 + c
          LabNumericField(
            label = "a${r + 1}${c + 1}",
            value = matA[idx],
            onValueChange = { matA[idx] = it },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }

  if (selectedOp <= 2) {
    LabSectionCard(title = "Matrix B ($size×$size)") {
      for (r in 0 until size) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          for (c in 0 until size) {
            val idx = r * 3 + c
            LabNumericField(
              label = "b${r + 1}${c + 1}",
              value = matB[idx],
              onValueChange = { matB[idx] = it },
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }
  }

  val a = readMatrix(matA, size)
  val b = readMatrix(matB, size)
  if (a != null) {
    LabSectionCard(title = "Result — ${ops[selectedOp]}") {
      val detA = LinearAlgebraAndPhysicsEngine.determinant(a)
      val traceA = LinearAlgebraAndPhysicsEngine.trace(a)
      when (selectedOp) {
        0 -> b?.let {
          val out = formatMatrix(LinearAlgebraAndPhysicsEngine.add(a, it))
          LabResultRow("A + B", out, highlight = true, onCopy = { onCopyText(out) })
        }
        1 -> b?.let {
          val out = formatMatrix(LinearAlgebraAndPhysicsEngine.subtract(a, it))
          LabResultRow("A − B", out, highlight = true, onCopy = { onCopyText(out) })
        }
        2 -> b?.let {
          val out = formatMatrix(LinearAlgebraAndPhysicsEngine.multiply(a, it))
          LabResultRow("A × B", out, highlight = true, onCopy = { onCopyText(out) })
        }
        3 -> {
          val detStr = AdvancedMathEngine.fmt(detA)
          val trStr = AdvancedMathEngine.fmt(traceA)
          LabResultRow("Determinant det(A)", detStr, highlight = true, onCopy = { onCopyText(detStr) }, onUse = { onUseValue(detStr) })
          LabResultRow("Trace tr(A)", trStr, onCopy = { onCopyText(trStr) }, onUse = { onUseValue(trStr) })
        }
        4 -> {
          val inv = LinearAlgebraAndPhysicsEngine.inverse(a)
          if (inv != null) {
            val out = formatMatrix(inv)
            LabResultRow("Inverse A⁻¹", out, highlight = true, onCopy = { onCopyText(out) })
          } else {
            Text(
              text = "Matrix A is singular (det = 0); inverse does not exist.",
              color = MaterialTheme.colorScheme.error,
              style = MaterialTheme.typography.bodyMedium,
            )
          }
        }
        5 -> {
          val out = formatMatrix(LinearAlgebraAndPhysicsEngine.transpose(a))
          LabResultRow("Transpose Aᵀ", out, highlight = true, onCopy = { onCopyText(out) })
        }
      }
    }
  }
}

@Composable
private fun VectorAndPhysicsTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var ux by remember { mutableStateOf("3") }
  var uy by remember { mutableStateOf("4") }
  var uz by remember { mutableStateOf("0") }
  var vx by remember { mutableStateOf("1") }
  var vy by remember { mutableStateOf("2") }
  var vz by remember { mutableStateOf("2") }

  var v0 by remember { mutableStateOf("25") }
  var launchAngle by remember { mutableStateOf("45") }
  var h0 by remember { mutableStateOf("0") }
  var grav by remember { mutableStateOf("9.80665") }

  LabSectionCard(
    title = "3D Vector Analysis",
    subtitle = "Dot product, cross product, magnitudes, unit vector & angle",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      LabNumericField("uₓ", ux, { ux = it }, Modifier.weight(1f))
      LabNumericField("uᵧ", uy, { uy = it }, Modifier.weight(1f))
      LabNumericField("u_z", uz, { uz = it }, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      LabNumericField("vₓ", vx, { vx = it }, Modifier.weight(1f))
      LabNumericField("vᵧ", vy, { vy = it }, Modifier.weight(1f))
      LabNumericField("v_z", vz, { vz = it }, Modifier.weight(1f))
    }

    val uVec =
      listOf(ux, uy, uz).map { it.toDoubleOrNull() }.let { vals ->
        if (vals.all { it != null }) Vector3(vals[0]!!, vals[1]!!, vals[2]!!) else null
      }
    val vVec =
      listOf(vx, vy, vz).map { it.toDoubleOrNull() }.let { vals ->
        if (vals.all { it != null }) Vector3(vals[0]!!, vals[1]!!, vals[2]!!) else null
      }

    if (uVec != null && vVec != null) {
      val fmt: (Double) -> String = { AdvancedMathEngine.fmt(it, 5) }
      val res = LinearAlgebraAndPhysicsEngine.analyzeVectors(uVec, vVec)
      val dotStr = fmt(res.dot)
      val crossStr = res.cross.formatted(fmt)
      LabResultRow("Dot Product (u · v)", dotStr, highlight = true, onCopy = { onCopyText(dotStr) }, onUse = { onUseValue(dotStr) })
      LabResultRow("Cross Product (u × v)", crossStr, highlight = true, onCopy = { onCopyText(crossStr) })
      LabResultRow("Sum (u + v)", res.sum.formatted(fmt), onCopy = { onCopyText(res.sum.formatted(fmt)) })
      LabResultRow("Magnitudes", "|u| = ${fmt(res.magA)}   |v| = ${fmt(res.magB)}", onUse = { onUseValue(fmt(res.magA)) })
      res.angleDeg?.let { deg ->
        val rad = res.angleRad ?: 0.0
        LabResultRow("Angle Between Vectors", "${fmt(deg)}°  (${fmt(rad)} rad)", onCopy = { onCopyText(fmt(deg)) }, onUse = { onUseValue(fmt(deg)) })
      }
      res.unitA?.let { unit ->
        LabResultRow("Unit Vector û", unit.formatted(fmt), onCopy = { onCopyText(unit.formatted(fmt)) })
      }
    }
  }

  LabSectionCard(
    title = "Projectile Motion Kinematics",
    subtitle = "Time of flight, apex height, range & impact speed",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("v₀ (m/s)", v0, { v0 = it }, Modifier.weight(1f))
      LabNumericField("Angle (°)", launchAngle, { launchAngle = it }, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("Init Height h₀ (m)", h0, { h0 = it }, Modifier.weight(1f))
      LabNumericField("Gravity g (m/s²)", grav, { grav = it }, Modifier.weight(1f))
    }
    val p =
      listOf(v0, launchAngle, h0, grav).map { it.toDoubleOrNull() }.let { vals ->
        if (vals.all { it != null }) {
          LinearAlgebraAndPhysicsEngine.solveProjectile(vals[0]!!, vals[1]!!, vals[2]!!, vals[3]!!)
        } else null
      }
    if (p != null) {
      val rangeStr = AdvancedMathEngine.fmt(p.horizontalRange, 5)
      val heightStr = AdvancedMathEngine.fmt(p.maxHeight, 5)
      val timeStr = AdvancedMathEngine.fmt(p.timeOfFlight, 5)
      val impactStr = AdvancedMathEngine.fmt(p.impactSpeed, 5)
      LabResultRow("Horizontal Range (R)", "$rangeStr m", highlight = true, onCopy = { onCopyText(rangeStr) }, onUse = { onUseValue(rangeStr) })
      LabResultRow("Maximum Height (H)", "$heightStr m", onCopy = { onCopyText(heightStr) }, onUse = { onUseValue(heightStr) })
      LabResultRow("Time of Flight (T)", "$timeStr s", onCopy = { onCopyText(timeStr) }, onUse = { onUseValue(timeStr) })
      LabResultRow("Impact Speed", "$impactStr m/s", onCopy = { onCopyText(impactStr) }, onUse = { onUseValue(impactStr) })
    }
  }
}

@Composable
private fun ComplexPhasorTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var r1 by remember { mutableStateOf("3") }
  var i1 by remember { mutableStateOf("4") }
  var r2 by remember { mutableStateOf("1") }
  var i2 by remember { mutableStateOf("-2") }

  LabSectionCard(
    title = "Complex Numbers & AC Phasors",
    subtitle = "Rectangular (a + bi) & Polar (r ∠ θ°) arithmetic",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("z₁ Real (a)", r1, { r1 = it }, Modifier.weight(1f))
      LabNumericField("z₁ Imag (b)", i1, { i1 = it }, Modifier.weight(1f))
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("z₂ Real (c)", r2, { r2 = it }, Modifier.weight(1f))
      LabNumericField("z₂ Imag (d)", i2, { i2 = it }, Modifier.weight(1f))
    }

    val z1 = r1.toDoubleOrNull()?.let { a -> i1.toDoubleOrNull()?.let { b -> ComplexNumber(a, b) } }
    val z2 = r2.toDoubleOrNull()?.let { c -> i2.toDoubleOrNull()?.let { d -> ComplexNumber(c, d) } }
    val fmt: (Double) -> String = { AdvancedMathEngine.fmt(it, 5) }

    if (z1 != null) {
      LabResultRow(
        label = "z₁ Polar Form (Phasor)",
        value = z1.polar(fmt),
        highlight = true,
        onCopy = { onCopyText(z1.polar(fmt)) },
        onUse = { onUseValue(fmt(z1.modulus)) },
      )
      LabResultRow(
        label = "|z₁| Modulus & Conjugate z̄₁",
        value = "|z₁| = ${fmt(z1.modulus)}   z̄₁ = ${z1.conjugate.rectangular(fmt)}",
        onUse = { onUseValue(fmt(z1.modulus)) },
      )
    }
    if (z1 != null && z2 != null) {
      val sum = LinearAlgebraAndPhysicsEngine.add(z1, z2)
      val diff = LinearAlgebraAndPhysicsEngine.subtract(z1, z2)
      val prod = LinearAlgebraAndPhysicsEngine.multiply(z1, z2)
      val quot = LinearAlgebraAndPhysicsEngine.divide(z1, z2)
      LabResultRow("z₁ + z₂", "${sum.rectangular(fmt)}   (${sum.polar(fmt)})", onCopy = { onCopyText(sum.rectangular(fmt)) })
      LabResultRow("z₁ − z₂", "${diff.rectangular(fmt)}   (${diff.polar(fmt)})", onCopy = { onCopyText(diff.rectangular(fmt)) })
      LabResultRow("z₁ × z₂", "${prod.rectangular(fmt)}   (${prod.polar(fmt)})", highlight = true, onCopy = { onCopyText(prod.rectangular(fmt)) })
      if (quot != null) {
        LabResultRow("z₁ ÷ z₂", "${quot.rectangular(fmt)}   (${quot.polar(fmt)})", onCopy = { onCopyText(quot.rectangular(fmt)) })
      }
    }
  }
}
