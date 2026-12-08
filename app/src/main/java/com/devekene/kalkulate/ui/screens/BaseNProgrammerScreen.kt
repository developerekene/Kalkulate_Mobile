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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.devekene.kalkulate.math.BitwiseOperation
import com.devekene.kalkulate.math.ChemistryAndBaseNEngine
import com.devekene.kalkulate.math.NumberBase

@Composable
fun BaseNProgrammerScreen(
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
      tabs = listOf("Base Converter", "Bitwise Logic", "Eng Notation"),
      selectedIndex = selectedTab,
      onSelect = { selectedTab = it },
      tagPrefix = "basen",
    )

    when (selectedTab) {
      0 -> BaseConverterTab(onUseValue = onUseValue, onCopyText = onCopyText)
      1 -> BitwiseLogicTab(onUseValue = onUseValue, onCopyText = onCopyText)
      2 -> EngineeringNotationTab(onUseValue = onUseValue, onCopyText = onCopyText)
    }

    Spacer(modifier = Modifier.height(16.dp))
  }
}

@Composable
private fun BaseConverterTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var activeBase by remember { mutableStateOf(NumberBase.DEC) }
  var rawInput by remember { mutableStateOf("255") }

  val parsedValue =
    remember(rawInput, activeBase) { ChemistryAndBaseNEngine.parseInBase(rawInput, activeBase) }

  LabSectionCard(
    title = "Base-N Integer Converter",
    subtitle = "Convert signed 64-bit integers across DEC, HEX, OCT, and BIN",
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      NumberBase.entries.forEach { base ->
        FilterChip(
          selected = activeBase == base,
          onClick = {
            if (parsedValue != null) {
              rawInput = ChemistryAndBaseNEngine.formatInBase(parsedValue, base).replace(" ", "")
            }
            activeBase = base
          },
          label = { Text(base.label, fontWeight = FontWeight.Bold) },
          modifier = Modifier.testTag("basen_input_base_${base.name}"),
        )
      }
    }

    LabNumericField(
      label = "Value in ${activeBase.label} (Radix ${activeBase.radix})",
      value = rawInput,
      onValueChange = { rawInput = it.uppercase() },
      modifier = Modifier.fillMaxWidth(),
      testTag = "basen_value_input",
    )

    if (parsedValue != null) {
      NumberBase.entries.forEach { targetBase ->
        val formatted = ChemistryAndBaseNEngine.formatInBase(parsedValue, targetBase)
        val rawNoSpaces = formatted.replace(" ", "")
        LabResultRow(
          label = "${targetBase.label} (Base ${targetBase.radix})",
          value = formatted,
          highlight = targetBase == activeBase,
          onCopy = { onCopyText(rawNoSpaces) },
          onUse = if (targetBase == NumberBase.DEC) { { onUseValue(rawNoSpaces) } } else null,
        )
      }
    } else {
      Text(
        text = "Enter a valid ${activeBase.label} integer.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }
  }
}

@Composable
private fun BitwiseLogicTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var inputBase by remember { mutableStateOf(NumberBase.HEX) }
  var inputA by remember { mutableStateOf("0F5A") }
  var inputB by remember { mutableStateOf("00FF") }
  var operation by remember { mutableStateOf(BitwiseOperation.AND) }

  val valA = remember(inputA, inputBase) { ChemistryAndBaseNEngine.parseInBase(inputA, inputBase) }
  val valB = remember(inputB, inputBase) { ChemistryAndBaseNEngine.parseInBase(inputB, inputBase) }
  val result =
    remember(valA, valB, operation) {
      if (valA != null && (operation == BitwiseOperation.NOT || valB != null)) {
        ChemistryAndBaseNEngine.bitwiseEval(valA, valB ?: 0L, operation)
      } else null
    }

  LabSectionCard(
    title = "Bitwise & Shift Operations",
    subtitle = "64-bit integer logic gates and bit shifts",
  ) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      NumberBase.entries.forEach { base ->
        FilterChip(
          selected = inputBase == base,
          onClick = { inputBase = base },
          label = { Text(base.label) },
          modifier = Modifier.testTag("bitwise_base_${base.name}"),
        )
      }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      LabNumericField(
        label = "A (${inputBase.label})",
        value = inputA,
        onValueChange = { inputA = it.uppercase() },
        modifier = Modifier.weight(1f),
        testTag = "bitwise_input_a",
      )
      if (operation != BitwiseOperation.NOT) {
        LabNumericField(
          label =
            if (operation == BitwiseOperation.SHL || operation == BitwiseOperation.SHR) "Shift B"
            else "B (${inputBase.label})",
          value = inputB,
          onValueChange = { inputB = it.uppercase() },
          modifier = Modifier.weight(1f),
          testTag = "bitwise_input_b",
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      BitwiseOperation.entries.forEach { op ->
        FilterChip(
          selected = operation == op,
          onClick = { operation = op },
          label = { Text(op.label, fontWeight = FontWeight.SemiBold) },
          modifier = Modifier.testTag("bitwise_op_${op.name}"),
        )
      }
    }

    if (result != null) {
      val decStr = ChemistryAndBaseNEngine.formatInBase(result, NumberBase.DEC)
      val hexStr = ChemistryAndBaseNEngine.formatInBase(result, NumberBase.HEX)
      val octStr = ChemistryAndBaseNEngine.formatInBase(result, NumberBase.OCT)
      val binStr = ChemistryAndBaseNEngine.formatInBase(result, NumberBase.BIN)
      LabResultRow("DEC Result", decStr, { onCopyText(decStr) }, { onUseValue(decStr) }, highlight = true)
      LabResultRow("HEX Result", hexStr, { onCopyText(hexStr.replace(" ", "")) })
      LabResultRow("OCT Result", octStr, { onCopyText(octStr) })
      LabResultRow("BIN Result", binStr, { onCopyText(binStr.replace(" ", "")) })
    } else {
      Text(
        text = "Enter valid ${inputBase.label} operand(s).",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }
  }
}

@Composable
private fun EngineeringNotationTab(
  onUseValue: (String) -> Unit,
  onCopyText: (String) -> Unit,
) {
  var valueInput by remember { mutableStateOf("0.000047") }
  val parsed = remember(valueInput) { valueInput.trim().toDoubleOrNull() }
  val engRes = remember(parsed) { parsed?.let { ChemistryAndBaseNEngine.toEngineeringNotation(it) } }

  LabSectionCard(
    title = "Engineering Notation & SI Prefixes",
    subtitle = "Formats numbers as m × 10^(3k) with standard SI metric prefixes",
  ) {
    LabNumericField(
      label = "Number (decimal or e.g. 4.7e-5)",
      value = valueInput,
      onValueChange = { valueInput = it },
      modifier = Modifier.fillMaxWidth(),
      testTag = "eng_value_input",
    )

    Row(
      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      listOf("0.000047", "150000", "2.4e9", "3.3e-12").forEach { preset ->
        AssistChip(
          onClick = { valueInput = preset },
          label = { Text(preset) },
          modifier = Modifier.testTag("eng_preset_$preset"),
        )
      }
    }

    if (engRes != null && parsed != null) {
      LabResultRow(
        label = "Engineering Notation",
        value = engRes.formatted,
        highlight = true,
        onCopy = { onCopyText(engRes.formatted) },
        onUse = { onUseValue(parsed.toString()) },
      )
      LabResultRow(
        label = "SI Prefix Form",
        value = engRes.siFormatted,
        onCopy = { onCopyText(engRes.siFormatted) },
      )
      if (engRes.siPrefix.isNotEmpty()) {
        LabResultRow(
          label = "Metric Prefix • Exponent",
          value = "${engRes.siPrefix}  •  10^${engRes.exponent}",
        )
      }
    } else {
      Text(
        text = "Enter a valid finite number.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
      )
    }
  }
}
