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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.devekene.kalkulate.math.AdvancedMathEngine
import com.devekene.kalkulate.math.ChemistryAndBaseNEngine

@Composable
fun ChemistryLabScreen(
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
      tabs = listOf("Molar Mass", "Solutions & Gas", "pH & Kinetics"),
      selectedIndex = selectedTab,
      onSelect = { selectedTab = it },
      tagPrefix = "chem_lab",
    )

    when (selectedTab) {
      0 -> MolarMassTab(onUseValue = onUseValue, onCopyText = onCopyText)
      1 -> SolutionsAndGasTab(onUseValue = onUseValue, onCopyText = onCopyText)
      2 -> PhAndKineticsTab(onUseValue = onUseValue, onCopyText = onCopyText)
    }

    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
private fun MolarMassTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var formula by remember { mutableStateOf("H2SO4") }
  var sampleMassStr by remember { mutableStateOf("100") }

  val molarRes = remember(formula) { ChemistryAndBaseNEngine.calculateMolarMass(formula) }

  LabSectionCard(
    title = "Molar Mass & Composition",
    subtitle = "Supports all 118 elements, parentheses, and hydrates (e.g. CuSO4·5H2O)",
  ) {
    LabNumericField(
      label = "Chemical Formula",
      value = formula,
      onValueChange = { formula = it },
      modifier = Modifier.fillMaxWidth(),
      testTag = "chem_formula_input",
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf("H2SO4", "Ca(OH)2", "C6H12O6", "CuSO4·5H2O", "NaCl").forEach { preset ->
        AssistChip(
          onClick = { formula = preset },
          label = { Text(preset) },
          modifier = Modifier.testTag("chem_preset_$preset"),
        )
      }
    }

    if (molarRes != null) {
      val mmStr = AdvancedMathEngine.fmt(molarRes.molarMass, 4)
      LabResultRow(
        label = "Molar Mass (${molarRes.formula})",
        value = "$mmStr g/mol",
        highlight = true,
        onCopy = { onCopyText(mmStr) },
        onUse = { onUseValue(mmStr) },
      )
      molarRes.composition.forEach { item ->
        LabResultRow(
          label = "${item.name} (${item.symbol} × ${item.count})",
          value =
            "${AdvancedMathEngine.fmt(item.totalMass, 3)} g/mol  •  ${AdvancedMathEngine.fmt(item.massPercent, 2)}%",
        )
      }
    } else {
      Text(
        text = "Invalid chemical formula. Use proper element capitalization (e.g., NaCl, H2O).",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }
  }

  if (molarRes != null) {
    val massGrams = sampleMassStr.toDoubleOrNull()
    val moles =
      massGrams?.let { ChemistryAndBaseNEngine.molesFromMass(it, molarRes.molarMass) }

    LabSectionCard(
      title = "Mass ↔ Moles & Particles",
      subtitle = "Convert sample mass (g) using ${molarRes.formula}",
    ) {
      LabNumericField(
        label = "Sample Mass (g)",
        value = sampleMassStr,
        onValueChange = { sampleMassStr = it },
        modifier = Modifier.fillMaxWidth(),
        testTag = "chem_sample_mass_input",
      )
      if (moles != null) {
        val molStr = AdvancedMathEngine.fmt(moles, 6)
        val particles = ChemistryAndBaseNEngine.particlesFromMoles(moles)
        val partStr = String.format(java.util.Locale.US, "%.4e", particles)
        LabResultRow("Amount (n)", "$molStr mol", { onCopyText(molStr) }, { onUseValue(molStr) }, highlight = true)
        LabResultRow("Molecules / Formula Units", partStr, { onCopyText(partStr) })
      }
    }
  }
}

@Composable
private fun SolutionsAndGasTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var m1 by remember { mutableStateOf("2.0") }
  var v1 by remember { mutableStateOf("0.5") }
  var m2 by remember { mutableStateOf("0.4") }
  var v2 by remember { mutableStateOf("") }

  var pAtm by remember { mutableStateOf("1.0") }
  var vLiters by remember { mutableStateOf("") }
  var nMoles by remember { mutableStateOf("1.0") }
  var tempK by remember { mutableStateOf("273.15") }

  val dilutionRes =
    remember(m1, v1, m2, v2) {
      ChemistryAndBaseNEngine.solveDilution(
        m1.trim().toDoubleOrNull(),
        v1.trim().toDoubleOrNull(),
        m2.trim().toDoubleOrNull(),
        v2.trim().toDoubleOrNull(),
      )
    }

  LabSectionCard(
    title = "Dilution Solver (M₁V₁ = M₂V₂)",
    subtitle = "Leave exactly ONE field blank to solve for it",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("M₁ (M)", m1, { m1 = it }, Modifier.weight(1f), testTag = "chem_dil_m1")
      LabNumericField("V₁ (L)", v1, { v1 = it }, Modifier.weight(1f), testTag = "chem_dil_v1")
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("M₂ (M)", m2, { m2 = it }, Modifier.weight(1f), testTag = "chem_dil_m2")
      LabNumericField("V₂ (L)", v2, { v2 = it }, Modifier.weight(1f), testTag = "chem_dil_v2")
    }
    if (dilutionRes != null) {
      val valStr = AdvancedMathEngine.fmt(dilutionRes.second, 6)
      LabResultRow(
        label = "Solved ${dilutionRes.first}",
        value = valStr,
        highlight = true,
        onCopy = { onCopyText(valStr) },
        onUse = { onUseValue(valStr) },
      )
    } else {
      Text(
        text = "Leave exactly one field empty and enter positive values for the other three.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }

  val gasRes =
    remember(pAtm, vLiters, nMoles, tempK) {
      ChemistryAndBaseNEngine.solveIdealGas(
        pAtm.trim().toDoubleOrNull(),
        vLiters.trim().toDoubleOrNull(),
        nMoles.trim().toDoubleOrNull(),
        tempK.trim().toDoubleOrNull(),
      )
    }

  LabSectionCard(
    title = "Ideal Gas Law (PV = nRT)",
    subtitle = "R = 0.082057 L·atm/(mol·K) • Leave ONE field blank",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("P (atm)", pAtm, { pAtm = it }, Modifier.weight(1f), testTag = "chem_gas_p")
      LabNumericField("V (L)", vLiters, { vLiters = it }, Modifier.weight(1f), testTag = "chem_gas_v")
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("n (mol)", nMoles, { nMoles = it }, Modifier.weight(1f), testTag = "chem_gas_n")
      LabNumericField("T (K)", tempK, { tempK = it }, Modifier.weight(1f), testTag = "chem_gas_t")
    }
    if (gasRes != null) {
      val valStr = AdvancedMathEngine.fmt(gasRes.second, 6)
      LabResultRow(
        label = "Solved ${gasRes.first}",
        value = valStr,
        highlight = true,
        onCopy = { onCopyText(valStr) },
        onUse = { onUseValue(valStr) },
      )
    } else {
      Text(
        text = "Leave exactly one field empty and enter positive values for the other three.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun PhAndKineticsTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var inputByPh by remember { mutableStateOf(true) }
  var phInput by remember { mutableStateOf("3.5") }
  var hConcInput by remember { mutableStateOf("1e-4") }

  var n0Str by remember { mutableStateOf("100") }
  var halfLifeStr by remember { mutableStateOf("5730") }
  var elapsedStr by remember { mutableStateOf("11460") }

  var dhStr by remember { mutableStateOf("-92.2") }
  var tempGStr by remember { mutableStateOf("298.15") }
  var dsStr by remember { mutableStateOf("-198.7") }

  var arrA by remember { mutableStateOf("1e11") }
  var arrEa by remember { mutableStateOf("75") }
  var arrT by remember { mutableStateOf("300") }

  val phRes =
    remember(inputByPh, phInput, hConcInput) {
      if (inputByPh) phInput.toDoubleOrNull()?.let { ChemistryAndBaseNEngine.computePhFromPh(it) }
      else hConcInput.toDoubleOrNull()?.let { ChemistryAndBaseNEngine.computePhFromHydrogen(it) }
    }

  LabSectionCard(
    title = "Acid–Base pH & pOH",
    subtitle = "Aqueous solution equilibrium at 25 °C (Kw = 1.0 × 10⁻¹⁴)",
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      FilterChip(
        selected = inputByPh,
        onClick = { inputByPh = true },
        label = { Text("Enter pH") },
        modifier = Modifier.testTag("chem_ph_mode_ph"),
      )
      FilterChip(
        selected = !inputByPh,
        onClick = { inputByPh = false },
        label = { Text("Enter [H⁺] (M)") },
        modifier = Modifier.testTag("chem_ph_mode_h"),
      )
    }
    if (inputByPh) {
      LabNumericField("pH Value", phInput, { phInput = it }, Modifier.fillMaxWidth(), testTag = "chem_ph_input")
    } else {
      LabNumericField("[H⁺] (mol/L)", hConcInput, { hConcInput = it }, Modifier.fillMaxWidth(), testTag = "chem_hconc_input")
    }

    if (phRes != null) {
      val phStr = AdvancedMathEngine.fmt(phRes.ph, 4)
      val pohStr = AdvancedMathEngine.fmt(phRes.poh, 4)
      val hStr = String.format(java.util.Locale.US, "%.3e M", phRes.hConcentration)
      val ohStr = String.format(java.util.Locale.US, "%.3e M", phRes.ohConcentration)
      LabResultRow("pH • pOH (${phRes.classification})", "pH $phStr  •  pOH $pohStr", { onCopyText(phStr) }, { onUseValue(phStr) }, highlight = true)
      LabResultRow("[H⁺] • [OH⁻]", "$hStr  •  $ohStr", { onCopyText(hStr) })
    }
  }

  val hlRes =
    remember(n0Str, halfLifeStr, elapsedStr) {
      val n0 = n0Str.toDoubleOrNull()
      val hl = halfLifeStr.toDoubleOrNull()
      val t = elapsedStr.toDoubleOrNull()
      if (n0 != null && hl != null && t != null) ChemistryAndBaseNEngine.computeHalfLife(n0, hl, t) else null
    }

  LabSectionCard(
    title = "First-Order Half-Life Decay",
    subtitle = "N(t) = N₀ · (1/2)^(t / t½)",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("N₀", n0Str, { n0Str = it }, Modifier.weight(1f), testTag = "chem_hl_n0")
      LabNumericField("t½", halfLifeStr, { halfLifeStr = it }, Modifier.weight(1f), testTag = "chem_hl_half")
      LabNumericField("Time t", elapsedStr, { elapsedStr = it }, Modifier.weight(1f), testTag = "chem_hl_t")
    }
    if (hlRes != null) {
      val remStr = AdvancedMathEngine.fmt(hlRes.remainingAmount, 6)
      val kStr = String.format(java.util.Locale.US, "%.4e", hlRes.decayConstant)
      LabResultRow("Remaining N(t)", remStr, { onCopyText(remStr) }, { onUseValue(remStr) }, highlight = true)
      LabResultRow("Decay Constant λ • Half-Lives", "λ = $kStr  •  ${AdvancedMathEngine.fmt(hlRes.elapsedHalfLives, 3)} t½", { onCopyText(kStr) })
    }
  }

  val gibbsRes =
    remember(dhStr, tempGStr, dsStr) {
      val dh = dhStr.toDoubleOrNull()
      val t = tempGStr.toDoubleOrNull()
      val ds = dsStr.toDoubleOrNull()
      if (dh != null && t != null && ds != null) ChemistryAndBaseNEngine.computeGibbs(dh, t, ds) else null
    }

  LabSectionCard(
    title = "Gibbs Free Energy (ΔG = ΔH − TΔS)",
    subtitle = "ΔH in kJ/mol, T in K, ΔS in J/(mol·K)",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("ΔH (kJ)", dhStr, { dhStr = it }, Modifier.weight(1f), testTag = "chem_gibbs_dh")
      LabNumericField("T (K)", tempGStr, { tempGStr = it }, Modifier.weight(1f), testTag = "chem_gibbs_t")
      LabNumericField("ΔS (J/K)", dsStr, { dsStr = it }, Modifier.weight(1f), testTag = "chem_gibbs_ds")
    }
    if (gibbsRes != null) {
      val dgStr = AdvancedMathEngine.fmt(gibbsRes.deltaGKjPerMol, 4)
      LabResultRow("ΔG (${gibbsRes.spontaneity})", "$dgStr kJ/mol", { onCopyText(dgStr) }, { onUseValue(dgStr) }, highlight = true)
    }
  }

  val arrRes =
    remember(arrA, arrEa, arrT) {
      val a = arrA.toDoubleOrNull()
      val ea = arrEa.toDoubleOrNull()
      val t = arrT.toDoubleOrNull()
      if (a != null && ea != null && t != null) ChemistryAndBaseNEngine.computeArrhenius(a, ea, t) else null
    }

  LabSectionCard(
    title = "Arrhenius Equation (k = A·e^(−Ea/RT))",
    subtitle = "Ea in kJ/mol, T in K",
  ) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField("Factor A", arrA, { arrA = it }, Modifier.weight(1f), testTag = "chem_arr_a")
      LabNumericField("Ea (kJ)", arrEa, { arrEa = it }, Modifier.weight(1f), testTag = "chem_arr_ea")
      LabNumericField("T (K)", arrT, { arrT = it }, Modifier.weight(1f), testTag = "chem_arr_t")
    }
    if (arrRes != null) {
      val kStr = String.format(java.util.Locale.US, "%.4e", arrRes)
      LabResultRow("Rate Constant k", kStr, { onCopyText(kStr) }, { onUseValue(kStr) }, highlight = true)
    }
  }
}
