package com.devekene.kalkulate.math

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sqrt

data class CalculusSummary(
  val fx: Double?,
  val firstDerivative: Double?,
  val secondDerivative: Double?,
)

data class ValueTableRow(val x: Double, val y: Double?)

data class QuadraticSolution(
  val discriminant: Double,
  val rootsDescription: List<String>,
  val realRoots: List<Double>,
  val vertexX: Double?,
  val vertexY: Double?,
)

data class CubicSolution(
  val rootsDescription: List<String>,
  val realRoots: List<Double>,
)

sealed interface LinearSystemSolution {
  data class Unique(val values: List<Double>) : LinearSystemSolution
  data class Error(val message: String) : LinearSystemSolution
}

data class FractionResult(
  val numerator: Long,
  val denominator: Long,
  val wholePart: Long,
  val remainderNumerator: Long,
  val isNegative: Boolean,
) {
  val fractionString: String
    get() =
      if (denominator == 1L) "${if (isNegative) "-" else ""}$numerator"
      else "${if (isNegative) "-" else ""}$numerator / $denominator"

  val mixedString: String
    get() =
      when {
        denominator == 1L -> "${if (isNegative) "-" else ""}$numerator"
        wholePart == 0L -> fractionString
        remainderNumerator == 0L -> "${if (isNegative) "-" else ""}$wholePart"
        else -> "${if (isNegative) "-" else ""}$wholePart  $remainderNumerator/$denominator"
      }
}

object AdvancedMathEngine {

  private val evaluator = MathExpressionEvaluator()

  fun evalAt(expr: String, x: Double, angleMode: AngleMode): Double? {
    val res = evaluator.evaluate(expr, angleMode = angleMode, xValue = x, precision = 12)
    return if (res is EvaluationResult.Success && res.value.isFinite()) res.value else null
  }

  /**
   * 4th-order central finite difference for f'(x) and central difference for f''(x).
   */
  fun differentiate(expr: String, x0: Double, angleMode: AngleMode = AngleMode.RAD): CalculusSummary {
    val fx = evalAt(expr, x0, angleMode)
    val h = 1e-4 * maxOf(1.0, abs(x0))
    val fPlus1 = evalAt(expr, x0 + h, angleMode)
    val fMinus1 = evalAt(expr, x0 - h, angleMode)
    val fPlus2 = evalAt(expr, x0 + 2 * h, angleMode)
    val fMinus2 = evalAt(expr, x0 - 2 * h, angleMode)

    val first =
      if (fPlus1 != null && fMinus1 != null && fPlus2 != null && fMinus2 != null) {
        val raw = (-fPlus2 + 8.0 * fPlus1 - 8.0 * fMinus1 + fMinus2) / (12.0 * h)
        if (raw.isFinite()) cleanSmall(raw) else null
      } else if (fPlus1 != null && fMinus1 != null) {
        val raw = (fPlus1 - fMinus1) / (2.0 * h)
        if (raw.isFinite()) cleanSmall(raw) else null
      } else {
        null
      }

    val h2 = 1e-3 * maxOf(1.0, abs(x0))
    val gPlus = evalAt(expr, x0 + h2, angleMode)
    val gMinus = evalAt(expr, x0 - h2, angleMode)
    val second =
      if (fx != null && gPlus != null && gMinus != null) {
        val raw = (gPlus - 2.0 * fx + gMinus) / (h2 * h2)
        if (raw.isFinite()) cleanSmall(raw) else null
      } else {
        null
      }

    return CalculusSummary(fx = fx, firstDerivative = first, secondDerivative = second)
  }

  /**
   * Composite Simpson's rule for definite integral ∫_a^b f(x) dx.
   */
  fun definiteIntegral(
    expr: String,
    a: Double,
    b: Double,
    angleMode: AngleMode = AngleMode.RAD,
    intervals: Int = 1000,
  ): Double? {
    if (!a.isFinite() || !b.isFinite()) return null
    if (a == b) return 0.0
    val n = if (intervals % 2 == 0) intervals else intervals + 1
    val h = (b - a) / n
    val fa = evalAt(expr, a, angleMode) ?: return null
    val fb = evalAt(expr, b, angleMode) ?: return null
    var sum = fa + fb
    for (i in 1 until n) {
      val xi = a + i * h
      val yi = evalAt(expr, xi, angleMode) ?: return null
      sum += if (i % 2 == 0) 2.0 * yi else 4.0 * yi
    }
    val result = sum * h / 3.0
    return if (result.isFinite()) cleanSmall(result) else null
  }

  /**
   * Finds real roots of f(x) = 0 in [a, b] via interval scanning + bisection refinement.
   */
  fun findRoots(
    expr: String,
    a: Double,
    b: Double,
    angleMode: AngleMode = AngleMode.RAD,
    samples: Int = 400,
  ): List<Double> {
    if (!a.isFinite() || !b.isFinite() || a >= b) return emptyList()
    val roots = mutableListOf<Double>()
    val step = (b - a) / samples
    var prevX = a
    var prevY = evalAt(expr, prevX, angleMode)

    if (prevY != null && abs(prevY) < 1e-9) {
      roots += cleanSmall(prevX)
    }

    for (i in 1..samples) {
      val currX = a + i * step
      val currY = evalAt(expr, currX, angleMode)
      if (prevY != null && currY != null) {
        if (abs(currY) < 1e-9) {
          addUniqueRoot(roots, cleanSmall(currX))
        } else if (prevY * currY < 0.0) {
          val refined = bisectRoot(expr, prevX, currX, prevY, angleMode)
          if (refined != null) {
            // Verify continuity (reject vertical asymptotes like tan(x))
            val checkY = evalAt(expr, refined, angleMode)
            if (checkY != null && abs(checkY) < 1e-3) {
              addUniqueRoot(roots, cleanSmall(refined))
            }
          }
        }
      }
      prevX = currX
      prevY = currY
    }
    return roots
  }

  private fun bisectRoot(
    expr: String,
    loStart: Double,
    hiStart: Double,
    fLoStart: Double,
    angleMode: AngleMode,
  ): Double? {
    var lo = loStart
    var hi = hiStart
    var fLo = fLoStart
    repeat(50) {
      val mid = (lo + hi) * 0.5
      val fMid = evalAt(expr, mid, angleMode) ?: return null
      if (abs(fMid) < 1e-12 || (hi - lo) < 1e-11) return mid
      if (fLo * fMid <= 0.0) {
        hi = mid
      } else {
        lo = mid
        fLo = fMid
      }
    }
    return (lo + hi) * 0.5
  }

  private fun addUniqueRoot(roots: MutableList<Double>, candidate: Double) {
    if (roots.none { abs(it - candidate) < 1e-4 }) {
      roots += candidate
    }
  }

  fun valueTable(
    expr: String,
    start: Double,
    end: Double,
    step: Double,
    angleMode: AngleMode = AngleMode.RAD,
    maxRows: Int = 100,
  ): List<ValueTableRow> {
    if (!start.isFinite() || !end.isFinite() || !step.isFinite() || step <= 0.0 || start > end) {
      return emptyList()
    }
    val rows = mutableListOf<ValueTableRow>()
    var x = start
    var count = 0
    while (x <= end + step * 1e-6 && count < maxRows) {
      rows += ValueTableRow(cleanSmall(x), evalAt(expr, x, angleMode))
      x += step
      count++
    }
    return rows
  }

  fun solveQuadratic(a: Double, b: Double, c: Double): QuadraticSolution {
    if (abs(a) < 1e-12) {
      if (abs(b) < 1e-12) {
        val msg = if (abs(c) < 1e-12) "Infinite solutions (0 = 0)" else "No solution"
        return QuadraticSolution(0.0, listOf(msg), emptyList(), null, null)
      }
      val root = cleanSmall(-c / b)
      return QuadraticSolution(
        discriminant = 0.0,
        rootsDescription = listOf("x = ${fmt(root)}"),
        realRoots = listOf(root),
        vertexX = null,
        vertexY = null,
      )
    }

    val disc = cleanSmall(b * b - 4.0 * a * c)
    val vx = cleanSmall(-b / (2.0 * a))
    val vy = cleanSmall(a * vx * vx + b * vx + c)

    return when {
      disc > 1e-12 -> {
        val sqrtD = sqrt(disc)
        val r1 = cleanSmall((-b + sqrtD) / (2.0 * a))
        val r2 = cleanSmall((-b - sqrtD) / (2.0 * a))
        QuadraticSolution(
          discriminant = disc,
          rootsDescription = listOf("x₁ = ${fmt(r1)}", "x₂ = ${fmt(r2)}"),
          realRoots = listOf(r1, r2),
          vertexX = vx,
          vertexY = vy,
        )
      }
      abs(disc) <= 1e-12 -> {
        val r = cleanSmall(-b / (2.0 * a))
        QuadraticSolution(
          discriminant = 0.0,
          rootsDescription = listOf("x₁ = x₂ = ${fmt(r)} (repeated)"),
          realRoots = listOf(r),
          vertexX = vx,
          vertexY = vy,
        )
      }
      else -> {
        val realPart = cleanSmall(-b / (2.0 * a))
        val imagPart = cleanSmall(sqrt(-disc) / (2.0 * abs(a)))
        QuadraticSolution(
          discriminant = disc,
          rootsDescription =
            listOf(
              "x₁ = ${fmt(realPart)} + ${fmt(imagPart)}i",
              "x₂ = ${fmt(realPart)} − ${fmt(imagPart)}i",
            ),
          realRoots = emptyList(),
          vertexX = vx,
          vertexY = vy,
        )
      }
    }
  }

  /**
   * Solves ax³ + bx² + cx + d = 0 using Cardano / depressed cubic trigonometric method.
   */
  fun solveCubic(a: Double, b: Double, c: Double, d: Double): CubicSolution {
    if (abs(a) < 1e-12) {
      val q = solveQuadratic(b, c, d)
      return CubicSolution(q.rootsDescription, q.realRoots)
    }

    val bn = b / a
    val cn = c / a
    val dn = d / a
    val p = cn - bn * bn / 3.0
    val q = 2.0 * bn * bn * bn / 27.0 - bn * cn / 3.0 + dn
    val shift = -bn / 3.0
    val disc = (q * q) / 4.0 + (p * p * p) / 27.0

    return when {
      disc > 1e-12 -> {
        val sqrtDisc = sqrt(disc)
        val u = cbrt(-q / 2.0 + sqrtDisc)
        val v = cbrt(-q / 2.0 - sqrtDisc)
        val r1 = cleanSmall(u + v + shift)
        val realPart = cleanSmall(-(u + v) / 2.0 + shift)
        val imagPart = cleanSmall(abs((u - v) * sqrt(3.0) / 2.0))
        CubicSolution(
          rootsDescription =
            listOf(
              "x₁ = ${fmt(r1)}",
              "x₂ = ${fmt(realPart)} + ${fmt(imagPart)}i",
              "x₃ = ${fmt(realPart)} − ${fmt(imagPart)}i",
            ),
          realRoots = listOf(r1),
        )
      }
      abs(disc) <= 1e-12 -> {
        if (abs(q) < 1e-12) {
          val r = cleanSmall(shift)
          CubicSolution(listOf("x₁ = x₂ = x₃ = ${fmt(r)}"), listOf(r))
        } else {
          val u = cbrt(-q / 2.0)
          val r1 = cleanSmall(2.0 * u + shift)
          val r2 = cleanSmall(-u + shift)
          CubicSolution(
            rootsDescription = listOf("x₁ = ${fmt(r1)}", "x₂ = x₃ = ${fmt(r2)} (double)"),
            realRoots = listOf(r1, r2),
          )
        }
      }
      else -> {
        // Three distinct real roots (casus irreducibilis)
        val rho = sqrt(-p * p * p / 27.0)
        val cosArg = (-q / (2.0 * rho)).coerceIn(-1.0, 1.0)
        val theta = acos(cosArg)
        val factor = 2.0 * sqrt(-p / 3.0)
        val r1 = cleanSmall(factor * cos(theta / 3.0) + shift)
        val r2 = cleanSmall(factor * cos((theta + 2.0 * PI) / 3.0) + shift)
        val r3 = cleanSmall(factor * cos((theta + 4.0 * PI) / 3.0) + shift)
        val sorted = listOf(r1, r2, r3).sortedDescending()
        CubicSolution(
          rootsDescription = sorted.mapIndexed { idx, v -> "x${idx + 1} = ${fmt(v)}" },
          realRoots = sorted,
        )
      }
    }
  }

  /**
   * Solves Ax = b via Gaussian elimination with partial pivoting.
   */
  fun solveLinearSystem(coefficients: Array<DoubleArray>, rhs: DoubleArray): LinearSystemSolution {
    val n = rhs.size
    if (n == 0 || coefficients.size != n || coefficients.any { it.size != n }) {
      return LinearSystemSolution.Error("Invalid matrix dimensions")
    }
    val aug = Array(n) { r -> DoubleArray(n + 1) { c -> if (c < n) coefficients[r][c] else rhs[r] } }

    for (col in 0 until n) {
      var pivotRow = col
      var maxVal = abs(aug[col][col])
      for (r in col + 1 until n) {
        val v = abs(aug[r][col])
        if (v > maxVal) {
          maxVal = v
          pivotRow = r
        }
      }
      if (maxVal < 1e-12) {
        return LinearSystemSolution.Error("Singular system (no unique solution)")
      }
      if (pivotRow != col) {
        val tmp = aug[col]
        aug[col] = aug[pivotRow]
        aug[pivotRow] = tmp
      }
      val pivot = aug[col][col]
      for (r in col + 1 until n) {
        val factor = aug[r][col] / pivot
        for (c in col..n) {
          aug[r][c] -= factor * aug[col][c]
        }
      }
    }

    val solution = DoubleArray(n)
    for (r in n - 1 downTo 0) {
      var sum = aug[r][n]
      for (c in r + 1 until n) {
        sum -= aug[r][c] * solution[c]
      }
      solution[r] = cleanSmall(sum / aug[r][r])
    }
    return LinearSystemSolution.Unique(solution.toList())
  }

  /**
   * Converts a real decimal into a simplified fraction & mixed number via continued fractions.
   */
  fun decimalToFraction(value: Double, maxDenominator: Long = 10_000L): FractionResult? {
    if (!value.isFinite()) return null
    val negative = value < 0.0
    val absVal = abs(value)
    if (absVal < 1e-12) {
      return FractionResult(0L, 1L, 0L, 0L, false)
    }

    var h1 = 1L
    var h2 = 0L
    var k1 = 0L
    var k2 = 1L
    var b = absVal
    for (iter in 0 until 32) {
      val a = floor(b).toLong()
      val h = a * h1 + h2
      val k = a * k1 + k2
      if (k > maxDenominator) {
        val remaining = (maxDenominator - k2) / k1.coerceAtLeast(1L)
        if (remaining > 0L) {
          val hAlt = remaining * h1 + h2
          val kAlt = remaining * k1 + k2
          if (abs(absVal - hAlt.toDouble() / kAlt) < abs(absVal - h1.toDouble() / k1)) {
            h1 = hAlt
            k1 = kAlt
          }
        }
        break
      }
      h2 = h1
      h1 = h
      k2 = k1
      k1 = k
      val frac = b - a
      if (frac < 1e-10) break
      b = 1.0 / frac
    }

    val g = gcd(h1, k1).coerceAtLeast(1L)
    val num = h1 / g
    val den = k1 / g
    val whole = num / den
    val rem = num % den
    return FractionResult(num, den, whole, rem, negative)
  }

  private fun gcd(a: Long, b: Long): Long {
    var x = abs(a)
    var y = abs(b)
    while (y != 0L) {
      val t = x % y
      x = y
      y = t
    }
    return x
  }

  private fun cleanSmall(value: Double): Double {
    if (abs(value) < 1e-12) return 0.0
    val rounded = value.roundToLong()
    return if (abs(value - rounded) < 1e-10 && abs(value) < 1e14) rounded.toDouble() else value
  }

  fun fmt(value: Double, precision: Int = 6): String = evaluator.formatNumber(value, precision)
}
