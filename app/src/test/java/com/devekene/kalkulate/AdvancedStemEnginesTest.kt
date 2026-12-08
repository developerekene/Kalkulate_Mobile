package com.devekene.kalkulate

import com.devekene.kalkulate.math.AdvancedMathEngine
import com.devekene.kalkulate.math.AngleMode
import com.devekene.kalkulate.math.BitwiseOperation
import com.devekene.kalkulate.math.ChemistryAndBaseNEngine
import com.devekene.kalkulate.math.ComplexNumber
import com.devekene.kalkulate.math.DataPoint
import com.devekene.kalkulate.math.LinearAlgebraAndPhysicsEngine
import com.devekene.kalkulate.math.LinearSystemSolution
import com.devekene.kalkulate.math.NumberBase
import com.devekene.kalkulate.math.StatisticsEngine
import com.devekene.kalkulate.math.UnitCategory
import com.devekene.kalkulate.math.UnitConverterEngine
import com.devekene.kalkulate.math.Vector3
import kotlin.math.PI
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvancedStemEnginesTest {

  // --- AdvancedMathEngine (Calculus, Equations, Fractions) ---

  @Test
  fun testDerivativeAndSecondDerivative() {
    // f(x) = x^3 -> f(2)=8, f'(2)=12, f''(2)=12
    val summary = AdvancedMathEngine.differentiate("x^3", 2.0, AngleMode.RAD)
    assertEquals(8.0, summary.fx!!, 1e-6)
    assertEquals(12.0, summary.firstDerivative!!, 1e-5)
    assertEquals(12.0, summary.secondDerivative!!, 1e-3)
  }

  @Test
  fun testDefiniteIntegral() {
    // ∫_0^pi sin(x) dx = 2
    val integral = AdvancedMathEngine.definiteIntegral("sin(x)", 0.0, PI, AngleMode.RAD)
    assertNotNull(integral)
    assertEquals(2.0, integral!!, 1e-6)

    // ∫_0^3 x^2 dx = 9
    val polyIntegral = AdvancedMathEngine.definiteIntegral("x^2", 0.0, 3.0, AngleMode.RAD)
    assertEquals(9.0, polyIntegral!!, 1e-6)
  }

  @Test
  fun testFindRootsAndValueTable() {
    val roots = AdvancedMathEngine.findRoots("x^2 - 4", -5.0, 5.0, AngleMode.RAD)
    assertEquals(2, roots.size)
    assertEquals(-2.0, roots[0], 1e-4)
    assertEquals(2.0, roots[1], 1e-4)

    val table = AdvancedMathEngine.valueTable("2*x + 1", 0.0, 4.0, 1.0)
    assertEquals(5, table.size)
    assertEquals(1.0, table[0].y!!, 1e-6)
    assertEquals(9.0, table[4].y!!, 1e-6)
  }

  @Test
  fun testQuadraticAndCubicSolvers() {
    val qReal = AdvancedMathEngine.solveQuadratic(1.0, -5.0, 6.0)
    assertEquals(1.0, qReal.discriminant, 1e-6)
    assertEquals(listOf(3.0, 2.0), qReal.realRoots)

    val qComplex = AdvancedMathEngine.solveQuadratic(1.0, 0.0, 4.0)
    assertTrue(qComplex.realRoots.isEmpty())
    assertTrue(qComplex.rootsDescription[0].contains("2i"))

    // (x - 1)(x - 2)(x - 3) = x^3 - 6x^2 + 11x - 6
    val cubic = AdvancedMathEngine.solveCubic(1.0, -6.0, 11.0, -6.0)
    assertEquals(3, cubic.realRoots.size)
    assertEquals(3.0, cubic.realRoots[0], 1e-5)
    assertEquals(2.0, cubic.realRoots[1], 1e-5)
    assertEquals(1.0, cubic.realRoots[2], 1e-5)
  }

  @Test
  fun testLinearSystemAndFraction() {
    // 2x + y = 5, x - y = 1 -> x = 2, y = 1
    val mat = arrayOf(doubleArrayOf(2.0, 1.0), doubleArrayOf(1.0, -1.0))
    val sol = AdvancedMathEngine.solveLinearSystem(mat, doubleArrayOf(5.0, 1.0))
    assertTrue(sol is LinearSystemSolution.Unique)
    val vals = (sol as LinearSystemSolution.Unique).values
    assertEquals(2.0, vals[0], 1e-6)
    assertEquals(1.0, vals[1], 1e-6)

    val frac = AdvancedMathEngine.decimalToFraction(2.75)!!
    assertEquals(11L, frac.numerator)
    assertEquals(4L, frac.denominator)
    assertEquals(2L, frac.wholePart)
    assertEquals(3L, frac.remainderNumerator)
  }

  // --- LinearAlgebraAndPhysicsEngine ---

  @Test
  fun testMatrixDeterminantInverseAndMultiply() {
    val a = arrayOf(doubleArrayOf(4.0, 7.0), doubleArrayOf(2.0, 6.0))
    assertEquals(10.0, LinearAlgebraAndPhysicsEngine.determinant(a), 1e-6)
    assertEquals(10.0, LinearAlgebraAndPhysicsEngine.trace(a), 1e-6)

    val inv = LinearAlgebraAndPhysicsEngine.inverse(a)!!
    val identity = LinearAlgebraAndPhysicsEngine.multiply(a, inv)
    assertEquals(1.0, identity[0][0], 1e-6)
    assertEquals(0.0, identity[0][1], 1e-6)
    assertEquals(0.0, identity[1][0], 1e-6)
    assertEquals(1.0, identity[1][1], 1e-6)

    val singular = arrayOf(doubleArrayOf(1.0, 2.0), doubleArrayOf(2.0, 4.0))
    assertNull(LinearAlgebraAndPhysicsEngine.inverse(singular))
  }

  @Test
  fun testVectorsProjectileAndComplex() {
    val v = LinearAlgebraAndPhysicsEngine.analyzeVectors(Vector3(1.0, 0.0, 0.0), Vector3(0.0, 1.0, 0.0))
    assertEquals(0.0, v.dot, 1e-6)
    assertEquals(1.0, v.cross.z, 1e-6)
    assertEquals(90.0, v.angleDeg!!, 1e-6)

    // v0 = 20 m/s at 45 deg, h0 = 0, g = 10 -> range = 40 m, maxH = 10 m
    val proj = LinearAlgebraAndPhysicsEngine.solveProjectile(20.0, 45.0, 0.0, g = 10.0)!!
    assertEquals(40.0, proj.horizontalRange, 1e-4)
    assertEquals(10.0, proj.maxHeight, 1e-4)

    val z1 = ComplexNumber(3.0, 4.0)
    val z2 = ComplexNumber(1.0, -2.0)
    assertEquals(5.0, z1.modulus, 1e-6)
    val prod = LinearAlgebraAndPhysicsEngine.multiply(z1, z2)
    assertEquals(11.0, prod.re, 1e-6)
    assertEquals(-2.0, prod.im, 1e-6)
    val quot = LinearAlgebraAndPhysicsEngine.divide(prod, z2)!!
    assertEquals(3.0, quot.re, 1e-6)
    assertEquals(4.0, quot.im, 1e-6)
  }

  // --- StatisticsEngine ---

  @Test
  fun testDescriptiveStatsAndDistributions() {
    val data = StatisticsEngine.parseDataset("10, 20, 30, 40, 50")
    val stats = StatisticsEngine.computeDescriptiveStats(data)!!
    assertEquals(5, stats.count)
    assertEquals(30.0, stats.mean, 1e-6)
    assertEquals(30.0, stats.median, 1e-6)
    assertEquals(40.0, stats.range, 1e-6)
    assertEquals(200.0, stats.popVariance, 1e-6)
    assertEquals(250.0, stats.sampleVariance!!, 1e-6)

    val norm = StatisticsEngine.normalDist(0.0, 1.0, 0.0)!!
    assertEquals(0.5, norm.cdf, 1e-6)
    val norm196 = StatisticsEngine.normalDist(0.0, 1.0, 1.959964)!!
    assertEquals(0.975, norm196.cdf, 1e-4)

    // B(4, 0.5) at k=2 -> 6/16 = 0.375
    val bin = StatisticsEngine.binomialDist(4, 0.5, 2)!!
    assertEquals(0.375, bin.pmf, 1e-5)

    // Pois(2.0) at k=0 -> e^-2 ≈ 0.135335
    val pois = StatisticsEngine.poissonDist(2.0, 0)!!
    assertEquals(0.135335, pois.pmf, 1e-5)
  }

  @Test
  fun testZTestAndRegression() {
    val zRes = StatisticsEngine.oneSampleZTest(106.0, 100.0, 12.0, 36, 0.95)!!
    assertEquals(3.0, zRes.zStatistic, 1e-6)
    assertTrue(zRes.rejectNull)
    assertTrue(zRes.twoTailedPValue < 0.01)

    val linPts = listOf(DataPoint(1.0, 3.0), DataPoint(2.0, 5.0), DataPoint(3.0, 7.0))
    val lin = StatisticsEngine.linearRegression(linPts)!!
    assertEquals(1.0, lin.rSquared, 1e-6)
    assertEquals(9.0, lin.predict(4.0), 1e-6)

    // y = x^2 + 1
    val quadPts = listOf(DataPoint(0.0, 1.0), DataPoint(1.0, 2.0), DataPoint(2.0, 5.0), DataPoint(3.0, 10.0))
    val quad = StatisticsEngine.quadraticRegression(quadPts)!!
    assertEquals(1.0, quad.rSquared, 1e-6)
    assertEquals(17.0, quad.predict(4.0), 1e-5)
  }

  // --- ChemistryAndBaseNEngine ---

  @Test
  fun testMolarMassDilutionGasPhAndKinetics() {
    val h2so4 = ChemistryAndBaseNEngine.calculateMolarMass("H2SO4")!!
    assertEquals(98.08, h2so4.molarMass, 0.05)

    val caoh2 = ChemistryAndBaseNEngine.calculateMolarMass("Ca(OH)2")!!
    assertEquals(74.09, caoh2.molarMass, 0.05)

    val hydrate = ChemistryAndBaseNEngine.calculateMolarMass("CuSO4·5H2O")!!
    assertEquals(249.68, hydrate.molarMass, 0.1)

    // M1=2, V1=0.5, M2=0.4 -> V2=2.5
    val dil = ChemistryAndBaseNEngine.solveDilution(2.0, 0.5, 0.4, null)!!
    assertEquals(2.5, dil.second, 1e-6)

    // STP: 1 mol at 1 atm, 273.15 K -> ~22.414 L
    val gas = ChemistryAndBaseNEngine.solveIdealGas(1.0, null, 1.0, 273.15)!!
    assertEquals(22.414, gas.second, 0.01)

    val phRes = ChemistryAndBaseNEngine.computePhFromHydrogen(1e-3)!!
    assertEquals(3.0, phRes.ph, 1e-6)
    assertEquals(11.0, phRes.poh, 1e-6)
    assertEquals("Acidic", phRes.classification)

    val hl = ChemistryAndBaseNEngine.computeHalfLife(100.0, 10.0, 30.0)!!
    assertEquals(12.5, hl.remainingAmount, 1e-6)

    val gibbs = ChemistryAndBaseNEngine.computeGibbs(-100.0, 300.0, 50.0)!!
    assertEquals(-115.0, gibbs.deltaGKjPerMol, 1e-6)
    assertTrue(gibbs.spontaneity.startsWith("Spontaneous"))

    val arr = ChemistryAndBaseNEngine.computeArrhenius(1e10, 50.0, 300.0)!!
    assertTrue(arr > 0.0 && arr < 1e10)
  }

  @Test
  fun testBaseNBitwiseAndEngineeringNotation() {
    val v = ChemistryAndBaseNEngine.parseInBase("FF", NumberBase.HEX)!!
    assertEquals(255L, v)
    assertEquals("1111 1111", ChemistryAndBaseNEngine.formatInBase(v, NumberBase.BIN))
    assertEquals("377", ChemistryAndBaseNEngine.formatInBase(v, NumberBase.OCT))

    assertEquals(0x005AL, ChemistryAndBaseNEngine.bitwiseEval(0x0F5AL, 0x00FFL, BitwiseOperation.AND))
    assertEquals(16L, ChemistryAndBaseNEngine.bitwiseEval(1L, 4L, BitwiseOperation.SHL))

    val eng = ChemistryAndBaseNEngine.toEngineeringNotation(0.000047)!!
    assertEquals(-6, eng.exponent)
    assertTrue(abs(eng.mantissa - 47.0) < 1e-6)
    assertTrue(eng.siFormatted.contains("μ"))
  }

  // --- Expanded UnitConverterEngine Categories ---

  @Test
  fun testNewScientificUnitCategories() {
    val atm = UnitConverterEngine.unitsByCategory[UnitCategory.PRESSURE]!!.first { it.id == "atm" }
    val kpa = UnitConverterEngine.unitsByCategory[UnitCategory.PRESSURE]!!.first { it.id == "kpa" }
    assertEquals(101.325, UnitConverterEngine.convert(1.0, UnitCategory.PRESSURE, atm, kpa), 1e-4)

    val kn = UnitConverterEngine.unitsByCategory[UnitCategory.FORCE]!!.first { it.id == "kn" }
    val n = UnitConverterEngine.unitsByCategory[UnitCategory.FORCE]!!.first { it.id == "n" }
    assertEquals(1000.0, UnitConverterEngine.convert(1.0, UnitCategory.FORCE, kn, n), 1e-6)

    val kw = UnitConverterEngine.unitsByCategory[UnitCategory.POWER]!!.first { it.id == "kw" }
    val hp = UnitConverterEngine.unitsByCategory[UnitCategory.POWER]!!.first { it.id == "hp" }
    assertEquals(1.34102, UnitConverterEngine.convert(1.0, UnitCategory.POWER, kw, hp), 1e-3)

    val l = UnitConverterEngine.unitsByCategory[UnitCategory.VOLUME]!!.first { it.id == "l" }
    val ml = UnitConverterEngine.unitsByCategory[UnitCategory.VOLUME]!!.first { it.id == "ml" }
    assertEquals(1000.0, UnitConverterEngine.convert(1.0, UnitCategory.VOLUME, l, ml), 1e-6)
  }
}
