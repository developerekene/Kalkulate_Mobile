package com.devekene.kalkulate.math

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt

data class DescriptiveStats(
  val count: Int,
  val sum: Double,
  val mean: Double,
  val median: Double,
  val modeDisplay: String,
  val min: Double,
  val max: Double,
  val range: Double,
  val q1: Double,
  val q3: Double,
  val iqr: Double,
  val popVariance: Double,
  val sampleVariance: Double?,
  val popStdDev: Double,
  val sampleStdDev: Double?,
  val histogramBins: List<Int>,
)

data class NormalDistResult(
  val zScore: Double,
  val pdf: Double,
  val cdf: Double,
  val upperTail: Double,
)

data class DiscreteDistResult(
  val pmf: Double,
  val cdf: Double,
  val upperTail: Double,
)

data class ZTestResult(
  val zStatistic: Double,
  val twoTailedPValue: Double,
  val standardError: Double,
  val marginOfError: Double,
  val ciLower: Double,
  val ciUpper: Double,
  val rejectNull: Boolean,
  val alpha: Double,
)

data class DataPoint(val x: Double, val y: Double)

data class RegressionResult(
  val equation: String,
  val rSquared: Double,
  val pearsonR: Double?,
  val predict: (Double) -> Double,
)

object StatisticsEngine {

  fun parseDataset(raw: String): List<Double> =
    raw.split(',', ';', '\n', '\t', ' ')
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .mapNotNull { it.toDoubleOrNull() }
      .filter { it.isFinite() }

  fun parsePointPairs(raw: String): List<DataPoint> {
    val lines = raw.split('\n', ';').map { it.trim() }.filter { it.isNotEmpty() }
    return lines.mapNotNull { line ->
      val parts = line.split(',', ' ', '\t').map { it.trim() }.filter { it.isNotEmpty() }
      if (parts.size >= 2) {
        val x = parts[0].toDoubleOrNull()
        val y = parts[1].toDoubleOrNull()
        if (x != null && y != null && x.isFinite() && y.isFinite()) DataPoint(x, y) else null
      } else {
        null
      }
    }
  }

  fun computeDescriptiveStats(values: List<Double>): DescriptiveStats? {
    if (values.isEmpty()) return null
    val sorted = values.sorted()
    val n = sorted.size
    val sum = sorted.sum()
    val mean = sum / n
    val median = computeMedian(sorted)
    val min = sorted.first()
    val max = sorted.last()
    val range = max - min

    val lowerHalf = sorted.subList(0, n / 2)
    val upperHalf = sorted.subList((n + 1) / 2, n)
    val q1 = if (lowerHalf.isNotEmpty()) computeMedian(lowerHalf) else median
    val q3 = if (upperHalf.isNotEmpty()) computeMedian(upperHalf) else median
    val iqr = q3 - q1

    val sqDiffSum = sorted.sumOf { (it - mean).pow(2) }
    val popVar = sqDiffSum / n
    val sampleVar = if (n > 1) sqDiffSum / (n - 1) else null

    // Mode calculation
    val freq = sorted.groupingBy { it }.eachCount()
    val maxFreq = freq.values.maxOrNull() ?: 1
    val modeDisplay =
      if (maxFreq <= 1) "None (all unique)"
      else freq.filterValues { it == maxFreq }.keys.take(3).joinToString(", ") { AdvancedMathEngine.fmt(it, 4) }

    // 6-bin histogram for visualization
    val binCount = 6
    val bins = IntArray(binCount)
    if (range <= 1e-12) {
      bins[binCount / 2] = n
    } else {
      sorted.forEach { v ->
        val idx = floor(((v - min) / range) * binCount).toInt().coerceIn(0, binCount - 1)
        bins[idx]++
      }
    }

    return DescriptiveStats(
      count = n,
      sum = sum,
      mean = mean,
      median = median,
      modeDisplay = modeDisplay,
      min = min,
      max = max,
      range = range,
      q1 = q1,
      q3 = q3,
      iqr = iqr,
      popVariance = popVar,
      sampleVariance = sampleVar,
      popStdDev = sqrt(popVar),
      sampleStdDev = sampleVar?.let(::sqrt),
      histogramBins = bins.toList(),
    )
  }

  private fun computeMedian(sorted: List<Double>): Double {
    val n = sorted.size
    return if (n % 2 == 1) sorted[n / 2] else (sorted[n / 2 - 1] + sorted[n / 2]) / 2.0
  }

  // --- Probability Distributions ---

  fun normalDist(mean: Double, stdDev: Double, x: Double): NormalDistResult? {
    if (stdDev <= 0.0 || !mean.isFinite() || !x.isFinite()) return null
    val z = (x - mean) / stdDev
    val pdf = exp(-0.5 * z * z) / (stdDev * sqrt(2.0 * PI))
    val cdf = 0.5 * (1.0 + erf(z / sqrt(2.0)))
    return NormalDistResult(zScore = z, pdf = pdf, cdf = cdf, upperTail = (1.0 - cdf).coerceAtLeast(0.0))
  }

  fun binomialDist(n: Int, p: Double, k: Int): DiscreteDistResult? {
    if (n < 0 || k < 0 || k > n || p < 0.0 || p > 1.0) return null
    fun pmfAt(j: Int): Double {
      if (p == 0.0) return if (j == 0) 1.0 else 0.0
      if (p == 1.0) return if (j == n) 1.0 else 0.0
      val logComb = logGamma(n + 1.0) - logGamma(j + 1.0) - logGamma(n - j + 1.0)
      return exp(logComb + j * ln(p) + (n - j) * ln(1.0 - p))
    }
    val pmf = pmfAt(k)
    var cdf = 0.0
    for (j in 0..k) cdf += pmfAt(j)
    cdf = cdf.coerceIn(0.0, 1.0)
    return DiscreteDistResult(pmf = pmf, cdf = cdf, upperTail = (1.0 - cdf + pmf).coerceIn(0.0, 1.0))
  }

  fun poissonDist(lambda: Double, k: Int): DiscreteDistResult? {
    if (lambda <= 0.0 || k < 0 || k > 500) return null
    fun pmfAt(j: Int): Double = exp(j * ln(lambda) - lambda - logGamma(j + 1.0))
    val pmf = pmfAt(k)
    var cdf = 0.0
    for (j in 0..k) cdf += pmfAt(j)
    cdf = cdf.coerceIn(0.0, 1.0)
    return DiscreteDistResult(pmf = pmf, cdf = cdf, upperTail = (1.0 - cdf + pmf).coerceIn(0.0, 1.0))
  }

  // --- Hypothesis Test & Confidence Interval ---

  fun oneSampleZTest(
    sampleMean: Double,
    nullMean: Double,
    popStdDev: Double,
    n: Int,
    confidenceLevel: Double = 0.95,
  ): ZTestResult? {
    if (popStdDev <= 0.0 || n <= 0) return null
    val se = popStdDev / sqrt(n.toDouble())
    val z = (sampleMean - nullMean) / se
    val cdfAbs = 0.5 * (1.0 + erf(abs(z) / sqrt(2.0)))
    val pVal = (2.0 * (1.0 - cdfAbs)).coerceIn(0.0, 1.0)
    val zCrit =
      when {
        abs(confidenceLevel - 0.90) < 0.005 -> 1.6448536
        abs(confidenceLevel - 0.99) < 0.005 -> 2.5758293
        else -> 1.9599640 // 95%
      }
    val alpha = 1.0 - confidenceLevel
    val moe = zCrit * se
    return ZTestResult(
      zStatistic = z,
      twoTailedPValue = pVal,
      standardError = se,
      marginOfError = moe,
      ciLower = sampleMean - moe,
      ciUpper = sampleMean + moe,
      rejectNull = pVal < alpha,
      alpha = alpha,
    )
  }

  // --- Curve Fitting / Regression ---

  fun linearRegression(points: List<DataPoint>): RegressionResult? {
    if (points.size < 2) return null
    val n = points.size.toDouble()
    val sumX = points.sumOf { it.x }
    val sumY = points.sumOf { it.y }
    val sumXX = points.sumOf { it.x * it.x }
    val sumYY = points.sumOf { it.y * it.y }
    val sumXY = points.sumOf { it.x * it.y }

    val denom = n * sumXX - sumX * sumX
    if (abs(denom) < 1e-12) return null
    val slope = (n * sumXY - sumX * sumY) / denom
    val intercept = (sumY - slope * sumX) / n

    val rDenom = sqrt((n * sumXX - sumX * sumX) * (n * sumYY - sumY * sumY))
    val r = if (rDenom > 1e-12) ((n * sumXY - sumX * sumY) / rDenom).coerceIn(-1.0, 1.0) else 0.0
    val sign = if (intercept >= 0) "+" else "−"
    val eq = "y = ${AdvancedMathEngine.fmt(slope, 5)}x $sign ${AdvancedMathEngine.fmt(abs(intercept), 5)}"
    return RegressionResult(
      equation = eq,
      rSquared = r * r,
      pearsonR = r,
      predict = { x -> slope * x + intercept },
    )
  }

  fun quadraticRegression(points: List<DataPoint>): RegressionResult? {
    if (points.size < 3) return null
    val n = points.size.toDouble()
    val sx = points.sumOf { it.x }
    val sx2 = points.sumOf { it.x.pow(2) }
    val sx3 = points.sumOf { it.x.pow(3) }
    val sx4 = points.sumOf { it.x.pow(4) }
    val sy = points.sumOf { it.y }
    val sxy = points.sumOf { it.x * it.y }
    val sx2y = points.sumOf { it.x * it.x * it.y }

    val mat =
      arrayOf(
        doubleArrayOf(sx4, sx3, sx2),
        doubleArrayOf(sx3, sx2, sx),
        doubleArrayOf(sx2, sx, n),
      )
    val rhs = doubleArrayOf(sx2y, sxy, sy)
    val sol = AdvancedMathEngine.solveLinearSystem(mat, rhs)
    if (sol !is LinearSystemSolution.Unique) return null

    val a = sol.values[0]
    val b = sol.values[1]
    val c = sol.values[2]
    val meanY = sy / n
    val ssTot = points.sumOf { (it.y - meanY).pow(2) }
    val ssRes = points.sumOf { (it.y - (a * it.x * it.x + b * it.x + c)).pow(2) }
    val r2 = if (ssTot > 1e-12) (1.0 - ssRes / ssTot).coerceIn(0.0, 1.0) else 1.0
    val sb = if (b >= 0) "+" else "−"
    val sc = if (c >= 0) "+" else "−"
    val eq =
      "y = ${AdvancedMathEngine.fmt(a, 4)}x² $sb ${AdvancedMathEngine.fmt(abs(b), 4)}x $sc ${AdvancedMathEngine.fmt(abs(c), 4)}"
    return RegressionResult(
      equation = eq,
      rSquared = r2,
      pearsonR = null,
      predict = { x -> a * x * x + b * x + c },
    )
  }

  // Abramowitz & Stegun 7.1.26 erf(x) approximation (max error 1.5e-7)
  private fun erf(x: Double): Double {
    val sign = if (x < 0) -1.0 else 1.0
    val ax = abs(x)
    val t = 1.0 / (1.0 + 0.3275911 * ax)
    val poly =
      ((((1.061405429 * t - 1.453152027) * t + 1.421413741) * t - 0.284496736) * t + 0.254829592) * t
    return sign * (1.0 - poly * exp(-ax * ax))
  }

  // Lanczos log-gamma for stable factorials/combinations
  private fun logGamma(z: Double): Double {
    val coeffs =
      doubleArrayOf(
        76.18009172947146,
        -86.50532032941677,
        24.01409824083091,
        -1.231739572450155,
        0.1208650973866179e-2,
        -0.5395239384953e-5,
      )
    var y = z
    var tmp = z + 5.5
    tmp -= (z + 0.5) * ln(tmp)
    var ser = 1.000000000190015
    for (c in coeffs) {
      y += 1.0
      ser += c / y
    }
    return -tmp + ln(2.5066282746310005 * ser / z)
  }
}
