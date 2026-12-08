package com.devekene.kalkulate.math

import com.devekene.kalkulate.data.PeriodicTableData
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.pow

data class ElementCompositionItem(
  val symbol: String,
  val name: String,
  val count: Int,
  val totalMass: Double,
  val massPercent: Double,
)

data class MolarMassResult(
  val formula: String,
  val molarMass: Double,
  val composition: List<ElementCompositionItem>,
)

data class PhResult(
  val ph: Double,
  val poh: Double,
  val hConcentration: Double,
  val ohConcentration: Double,
  val classification: String,
)

data class HalfLifeResult(
  val remainingAmount: Double,
  val decayConstant: Double,
  val elapsedHalfLives: Double,
)

data class GibbsResult(
  val deltaGKjPerMol: Double,
  val spontaneity: String,
)

enum class NumberBase(val label: String, val radix: Int) {
  DEC("DEC", 10),
  HEX("HEX", 16),
  OCT("OCT", 8),
  BIN("BIN", 2),
}

enum class BitwiseOperation(val label: String) {
  AND("AND"),
  OR("OR"),
  XOR("XOR"),
  NOT("NOT A"),
  NAND("NAND"),
  NOR("NOR"),
  SHL("A << B"),
  SHR("A >> B"),
}

data class EngineeringNotationResult(
  val mantissa: Double,
  val exponent: Int,
  val siPrefix: String,
  val formatted: String,
  val siFormatted: String,
)

object ChemistryAndBaseNEngine {

  private const val AVOGADRO = 6.02214076e23
  private const val IDEAL_GAS_R_ATM = 0.08205736608
  private const val IDEAL_GAS_R_JOULE = 8.314462618

  private val elementsBySymbol by lazy { PeriodicTableData.elements.associateBy { it.symbol } }

  /**
   * Parses chemical formulas like H2SO4, Ca(OH)2, Al2(SO4)3, CuSO4*5H2O or CuSO4·5H2O.
   */
  fun calculateMolarMass(rawFormula: String): MolarMassResult? {
    val cleaned = rawFormula.trim().replace(" ", "")
    if (cleaned.isEmpty()) return null

    // Support hydrates separated by ·, ., or *
    val segments = cleaned.split('·', '*', '.')
    val totalCounts = linkedMapOf<String, Int>()

    for (segment in segments) {
      if (segment.isEmpty()) return null
      var idx = 0
      var multiplier = 0
      while (idx < segment.length && segment[idx].isDigit()) {
        multiplier = multiplier * 10 + (segment[idx] - '0')
        idx++
      }
      val segMult = if (multiplier > 0) multiplier else 1
      val parsed = parseFormulaGroup(segment, idx) ?: return null
      if (parsed.second != segment.length) return null
      parsed.first.forEach { (sym, cnt) ->
        totalCounts[sym] = (totalCounts[sym] ?: 0) + cnt * segMult
      }
    }

    if (totalCounts.isEmpty()) return null
    var totalMass = 0.0
    val rawItems =
      totalCounts.map { (sym, cnt) ->
        val el = elementsBySymbol[sym] ?: return null
        val subMass = el.numericMass * cnt
        totalMass += subMass
        Triple(el, cnt, subMass)
      }

    val composition =
      rawItems.map { (el, cnt, subMass) ->
        ElementCompositionItem(
          symbol = el.symbol,
          name = el.name,
          count = cnt,
          totalMass = subMass,
          massPercent = if (totalMass > 0.0) (subMass / totalMass) * 100.0 else 0.0,
        )
      }
    return MolarMassResult(cleaned, totalMass, composition)
  }

  private fun parseFormulaGroup(str: String, startIndex: Int): Pair<Map<String, Int>, Int>? {
    val counts = linkedMapOf<String, Int>()
    var i = startIndex
    while (i < str.length) {
      val ch = str[i]
      when {
        ch == '(' || ch == '[' -> {
          val closeChar = if (ch == '(') ')' else ']'
          val inner = parseFormulaGroup(str, i + 1) ?: return null
          i = inner.second
          if (i >= str.length || str[i] != closeChar) return null
          i++
          val (mult, nextIdx) = readInt(str, i)
          i = nextIdx
          inner.first.forEach { (sym, cnt) ->
            counts[sym] = (counts[sym] ?: 0) + cnt * mult
          }
        }
        ch == ')' || ch == ']' -> return counts to i
        ch.isUpperCase() -> {
          val symStart = i
          i++
          while (i < str.length && str[i].isLowerCase()) i++
          val sym = str.substring(symStart, i)
          if (!elementsBySymbol.containsKey(sym)) return null
          val (mult, nextIdx) = readInt(str, i)
          i = nextIdx
          counts[sym] = (counts[sym] ?: 0) + mult
        }
        else -> return null
      }
    }
    return counts to i
  }

  private fun readInt(str: String, start: Int): Pair<Int, Int> {
    var i = start
    var value = 0
    while (i < str.length && str[i].isDigit()) {
      value = value * 10 + (str[i] - '0')
      i++
    }
    return (if (value > 0) value else 1) to i
  }

  fun molesFromMass(massGrams: Double, molarMass: Double): Double? =
    if (molarMass > 0.0) massGrams / molarMass else null

  fun particlesFromMoles(moles: Double): Double = moles * AVOGADRO

  /**
   * Solves M1 * V1 = M2 * V2 for whichever single parameter is null.
   */
  fun solveDilution(m1: Double?, v1: Double?, m2: Double?, v2: Double?): Pair<String, Double>? {
    val nulls = listOf(m1, v1, m2, v2).count { it == null }
    if (nulls != 1) return null
    return when {
      m1 == null && v1!! > 0.0 -> "M₁ (M)" to (m2!! * v2!! / v1)
      v1 == null && m1!! > 0.0 -> "V₁ (L)" to (m2!! * v2!! / m1)
      m2 == null && v2!! > 0.0 -> "M₂ (M)" to (m1!! * v1!! / v2)
      v2 == null && m2!! > 0.0 -> "V₂ (L)" to (m1!! * v1!! / m2)
      else -> null
    }
  }

  /**
   * Solves PV = nRT (P in atm, V in L, n in mol, T in K) for the single null parameter.
   */
  fun solveIdealGas(pAtm: Double?, vLiters: Double?, nMoles: Double?, tempK: Double?): Pair<String, Double>? {
    val nulls = listOf(pAtm, vLiters, nMoles, tempK).count { it == null }
    if (nulls != 1) return null
    return when {
      pAtm == null && vLiters!! > 0.0 -> "Pressure P (atm)" to (nMoles!! * IDEAL_GAS_R_ATM * tempK!! / vLiters)
      vLiters == null && pAtm!! > 0.0 -> "Volume V (L)" to (nMoles!! * IDEAL_GAS_R_ATM * tempK!! / pAtm)
      nMoles == null && tempK!! > 0.0 -> "Moles n (mol)" to (pAtm!! * vLiters!! / (IDEAL_GAS_R_ATM * tempK))
      tempK == null && nMoles!! > 0.0 -> "Temperature T (K)" to (pAtm!! * vLiters!! / (nMoles * IDEAL_GAS_R_ATM))
      else -> null
    }
  }

  fun computePhFromPh(ph: Double): PhResult {
    val poh = 14.0 - ph
    val h = 10.0.pow(-ph)
    val oh = 10.0.pow(-poh)
    val cls =
      when {
        ph < 6.95 -> "Acidic"
        ph > 7.05 -> "Basic (Alkaline)"
        else -> "Neutral"
      }
    return PhResult(ph, poh, h, oh, cls)
  }

  fun computePhFromHydrogen(hConc: Double): PhResult? {
    if (hConc <= 0.0) return null
    return computePhFromPh(-log10(hConc))
  }

  fun computeHalfLife(n0: Double, halfLife: Double, elapsedTime: Double): HalfLifeResult? {
    if (halfLife <= 0.0 || elapsedTime < 0.0) return null
    val lambda = ln(2.0) / halfLife
    val n = n0 * 0.5.pow(elapsedTime / halfLife)
    return HalfLifeResult(n, lambda, elapsedTime / halfLife)
  }

  /**
   * ΔG = ΔH − T·ΔS (ΔH in kJ/mol, T in K, ΔS in J/(mol·K)).
   */
  fun computeGibbs(deltaHKj: Double, tempK: Double, deltaSJ: Double): GibbsResult? {
    if (tempK < 0.0) return null
    val dg = deltaHKj - tempK * (deltaSJ / 1000.0)
    val label =
      when {
        dg < -1e-6 -> "Spontaneous (Exergonic)"
        dg > 1e-6 -> "Non-Spontaneous (Endergonic)"
        else -> "At Equilibrium"
      }
    return GibbsResult(dg, label)
  }

  /**
   * Arrhenius rate constant k = A * exp(-Ea / (R * T)) with Ea in kJ/mol and T in K.
   */
  fun computeArrhenius(preExponentialA: Double, activationEnergyKj: Double, tempK: Double): Double? {
    if (tempK <= 0.0 || preExponentialA < 0.0) return null
    val k = preExponentialA * exp(-(activationEnergyKj * 1000.0) / (IDEAL_GAS_R_JOULE * tempK))
    return if (k.isFinite()) k else null
  }

  // --- Base-N, Bitwise & Engineering Notation ---

  fun parseInBase(raw: String, base: NumberBase): Long? {
    val clean = raw.trim().replace(" ", "").replace("_", "")
    if (clean.isEmpty()) return null
    return clean.toLongOrNull(base.radix)
  }

  fun formatInBase(value: Long, base: NumberBase): String {
    val isNeg = value < 0
    val absStr =
      if (value == Long.MIN_VALUE) {
        java.lang.Long.toUnsignedString(value, base.radix).uppercase()
      } else {
        abs(value).toString(base.radix).uppercase()
      }
    val grouped =
      when (base) {
        NumberBase.BIN -> absStr.reversed().chunked(4).joinToString(" ").reversed()
        NumberBase.HEX -> absStr.reversed().chunked(4).joinToString(" ").reversed()
        else -> absStr
      }
    return if (isNeg && value != Long.MIN_VALUE) "-$grouped" else grouped
  }

  fun bitwiseEval(a: Long, b: Long, op: BitwiseOperation): Long =
    when (op) {
      BitwiseOperation.AND -> a and b
      BitwiseOperation.OR -> a or b
      BitwiseOperation.XOR -> a xor b
      BitwiseOperation.NOT -> a.inv()
      BitwiseOperation.NAND -> (a and b).inv()
      BitwiseOperation.NOR -> (a or b).inv()
      BitwiseOperation.SHL -> a shl (b.toInt().coerceIn(0, 63))
      BitwiseOperation.SHR -> a shr (b.toInt().coerceIn(0, 63))
    }

  fun toEngineeringNotation(value: Double): EngineeringNotationResult? {
    if (!value.isFinite()) return null
    if (value == 0.0) {
      return EngineeringNotationResult(0.0, 0, "", "0 × 10⁰", "0")
    }
    val sign = if (value < 0) -1.0 else 1.0
    val absVal = abs(value)
    val exp10 = floor(log10(absVal)).toInt()
    val engExp = floor(exp10 / 3.0).toInt() * 3
    val mantissa = sign * (absVal / 10.0.pow(engExp.toDouble()))
    val prefix =
      when (engExp) {
        -15 -> "f (femto)"
        -12 -> "p (pico)"
        -9 -> "n (nano)"
        -6 -> "μ (micro)"
        -3 -> "m (milli)"
        0 -> ""
        3 -> "k (kilo)"
        6 -> "M (mega)"
        9 -> "G (giga)"
        12 -> "T (tera)"
        15 -> "P (peta)"
        else -> ""
      }
    val shortPrefix = prefix.substringBefore(' ')
    val mStr = AdvancedMathEngine.fmt(mantissa, 6)
    val engStr = "$mStr × 10^$engExp"
    val siStr = if (shortPrefix.isNotEmpty()) "$mStr $shortPrefix" else engStr
    return EngineeringNotationResult(mantissa, engExp, prefix, engStr, siStr)
  }
}
