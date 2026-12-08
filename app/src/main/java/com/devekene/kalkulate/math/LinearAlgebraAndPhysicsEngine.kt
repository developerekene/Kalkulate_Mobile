package com.devekene.kalkulate.math

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

data class Vector3(val x: Double, val y: Double, val z: Double) {
  val magnitude: Double get() = sqrt(x * x + y * y + z * z)
  fun formatted(fmt: (Double) -> String): String = "(${fmt(x)}, ${fmt(y)}, ${fmt(z)})"
}

data class VectorAnalysis(
  val sum: Vector3,
  val diff: Vector3,
  val dot: Double,
  val cross: Vector3,
  val magA: Double,
  val magB: Double,
  val unitA: Vector3?,
  val angleDeg: Double?,
  val angleRad: Double?,
)

data class ProjectileResult(
  val vx0: Double,
  val vy0: Double,
  val timeOfFlight: Double,
  val maxHeight: Double,
  val horizontalRange: Double,
  val impactSpeed: Double,
)

data class ComplexNumber(val re: Double, val im: Double) {
  val modulus: Double get() = hypot(re, im)
  val argumentRad: Double get() = atan2(im, re)
  val argumentDeg: Double get() = argumentRad * 180.0 / PI
  val conjugate: ComplexNumber get() = ComplexNumber(re, -im)

  fun rectangular(fmt: (Double) -> String): String {
    val cleanRe = if (abs(re) < 1e-12) 0.0 else re
    val cleanIm = if (abs(im) < 1e-12) 0.0 else im
    return when {
      cleanIm == 0.0 -> fmt(cleanRe)
      cleanRe == 0.0 -> "${fmt(cleanIm)}i"
      cleanIm > 0.0 -> "${fmt(cleanRe)} + ${fmt(cleanIm)}i"
      else -> "${fmt(cleanRe)} − ${fmt(abs(cleanIm))}i"
    }
  }

  fun polar(fmt: (Double) -> String): String = "${fmt(modulus)} ∠ ${fmt(argumentDeg)}°"
}

object LinearAlgebraAndPhysicsEngine {

  // --- Matrix Operations (2x2 & 3x3) ---

  fun add(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
    val n = a.size
    return Array(n) { r -> DoubleArray(n) { c -> clean(a[r][c] + b[r][c]) } }
  }

  fun subtract(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
    val n = a.size
    return Array(n) { r -> DoubleArray(n) { c -> clean(a[r][c] - b[r][c]) } }
  }

  fun multiply(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {
    val n = a.size
    return Array(n) { r ->
      DoubleArray(n) { c ->
        var sum = 0.0
        for (k in 0 until n) sum += a[r][k] * b[k][c]
        clean(sum)
      }
    }
  }

  fun transpose(a: Array<DoubleArray>): Array<DoubleArray> {
    val n = a.size
    return Array(n) { r -> DoubleArray(n) { c -> clean(a[c][r]) } }
  }

  fun trace(a: Array<DoubleArray>): Double {
    var sum = 0.0
    for (i in a.indices) sum += a[i][i]
    return clean(sum)
  }

  fun determinant(a: Array<DoubleArray>): Double {
    return when (a.size) {
      1 -> clean(a[0][0])
      2 -> clean(a[0][0] * a[1][1] - a[0][1] * a[1][0])
      3 -> {
        val term1 = a[0][0] * (a[1][1] * a[2][2] - a[1][2] * a[2][1])
        val term2 = a[0][1] * (a[1][0] * a[2][2] - a[1][2] * a[2][0])
        val term3 = a[0][2] * (a[1][0] * a[2][1] - a[1][1] * a[2][0])
        clean(term1 - term2 + term3)
      }
      else -> 0.0
    }
  }

  fun inverse(a: Array<DoubleArray>): Array<DoubleArray>? {
    val n = a.size
    val det = determinant(a)
    if (abs(det) < 1e-12) return null

    if (n == 2) {
      return arrayOf(
        doubleArrayOf(clean(a[1][1] / det), clean(-a[0][1] / det)),
        doubleArrayOf(clean(-a[1][0] / det), clean(a[0][0] / det)),
      )
    }
    if (n == 3) {
      val cof = Array(3) { DoubleArray(3) }
      for (r in 0 until 3) {
        for (c in 0 until 3) {
          val sub = Array(2) { DoubleArray(2) }
          var sr = 0
          for (i in 0 until 3) {
            if (i == r) continue
            var sc = 0
            for (j in 0 until 3) {
              if (j == c) continue
              sub[sr][sc++] = a[i][j]
            }
            sr++
          }
          val sign = if ((r + c) % 2 == 0) 1.0 else -1.0
          cof[r][c] = sign * determinant(sub)
        }
      }
      // Inverse = adjugate / det = transpose(cof) / det
      return Array(3) { r -> DoubleArray(3) { c -> clean(cof[c][r] / det) } }
    }
    return null
  }

  // --- 3D Vector Math ---

  fun analyzeVectors(a: Vector3, b: Vector3): VectorAnalysis {
    val sum = Vector3(clean(a.x + b.x), clean(a.y + b.y), clean(a.z + b.z))
    val diff = Vector3(clean(a.x - b.x), clean(a.y - b.y), clean(a.z - b.z))
    val dot = clean(a.x * b.x + a.y * b.y + a.z * b.z)
    val cross =
      Vector3(
        clean(a.y * b.z - a.z * b.y),
        clean(a.z * b.x - a.x * b.z),
        clean(a.x * b.y - a.y * b.x),
      )
    val magA = clean(a.magnitude)
    val magB = clean(b.magnitude)
    val unitA = if (magA > 1e-12) Vector3(clean(a.x / magA), clean(a.y / magA), clean(a.z / magA)) else null
    val angleRad =
      if (magA > 1e-12 && magB > 1e-12) {
        acos((dot / (magA * magB)).coerceIn(-1.0, 1.0))
      } else {
        null
      }
    val angleDeg = angleRad?.let { clean(it * 180.0 / PI) }
    return VectorAnalysis(sum, diff, dot, cross, magA, magB, unitA, angleDeg, angleRad?.let(::clean))
  }

  // --- Projectile Motion Kinematics ---

  fun solveProjectile(v0: Double, angleDeg: Double, h0: Double, g: Double = 9.80665): ProjectileResult? {
    if (v0 < 0.0 || h0 < 0.0 || g <= 0.0) return null
    val rad = angleDeg * PI / 180.0
    val vx0 = clean(v0 * cos(rad))
    val vy0 = clean(v0 * sin(rad))
    val disc = vy0 * vy0 + 2.0 * g * h0
    if (disc < 0.0) return null
    val tFlight = clean((vy0 + sqrt(disc)) / g)
    val maxH =
      if (vy0 > 0.0) clean(h0 + (vy0 * vy0) / (2.0 * g)) else clean(h0)
    val range = clean(vx0 * tFlight)
    val vyFinal = vy0 - g * tFlight
    val impactSpeed = clean(hypot(vx0, vyFinal))
    return ProjectileResult(vx0, vy0, tFlight, maxH, range, impactSpeed)
  }

  // --- Complex Arithmetic & AC Phasors ---

  fun add(z1: ComplexNumber, z2: ComplexNumber): ComplexNumber =
    ComplexNumber(clean(z1.re + z2.re), clean(z1.im + z2.im))

  fun subtract(z1: ComplexNumber, z2: ComplexNumber): ComplexNumber =
    ComplexNumber(clean(z1.re - z2.re), clean(z1.im - z2.im))

  fun multiply(z1: ComplexNumber, z2: ComplexNumber): ComplexNumber =
    ComplexNumber(
      clean(z1.re * z2.re - z1.im * z2.im),
      clean(z1.re * z2.im + z1.im * z2.re),
    )

  fun divide(z1: ComplexNumber, z2: ComplexNumber): ComplexNumber? {
    val denom = z2.re * z2.re + z2.im * z2.im
    if (abs(denom) < 1e-15) return null
    return ComplexNumber(
      clean((z1.re * z2.re + z1.im * z2.im) / denom),
      clean((z1.im * z2.re - z1.re * z2.im) / denom),
    )
  }

  private fun clean(v: Double): Double = if (abs(v) < 1e-12) 0.0 else v
}
