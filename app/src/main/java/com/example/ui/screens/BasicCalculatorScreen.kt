package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.CalculatorUiState
import com.example.ui.components.CalcKeypadButton
import com.example.ui.theme.KeypadDigitBg
import com.example.ui.theme.KeypadFunctionBg
import com.example.ui.theme.KeypadOperatorOrange
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BasicCalculatorScreen(
    state: CalculatorUiState,
    onDigitClick: (String) -> Unit,
    onOperatorClick: (String) -> Unit,
    onToggleSign: () -> Unit,
    onPercentClick: () -> Unit,
    onBackspace: () -> Unit,
    onClearEntryOrAll: () -> Unit,
    onAllClear: () -> Unit,
    onEqualsClick: () -> Unit,
    onCopyResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val clearLabel = if (state.justEvaluated || state.expression.isEmpty()) "AC" else "C"

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            // Display Area (right-aligned, matching reference screenshot)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                if (state.secondaryExpression.isNotEmpty()) {
                    Text(
                        text = state.secondaryExpression,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextSecondary,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .testTag("basic_secondary_display")
                    )
                    Spacer(Modifier.height(4.dp))
                }

                val displayFontSize = when {
                    state.displayResult.length > 14 -> 36.sp
                    state.displayResult.length > 10 -> 46.sp
                    state.displayResult.length > 7 -> 56.sp
                    else -> 68.sp
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCopyResult(state.displayResult)
                            }
                        )
                        .testTag("basic_primary_display"),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = state.displayResult,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = displayFontSize,
                            lineHeight = displayFontSize * 1.12f,
                            fontWeight = FontWeight.Light,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextPrimary,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    )
                }

                if (state.livePreview.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "= ${state.livePreview}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 20.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextSecondary.copy(alpha = 0.78f),
                        maxLines = 1,
                        modifier = Modifier.testTag("basic_live_preview")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // 5x4 Circular/Pill Keypad
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val gap = 10.dp
                val cellWidth = (maxWidth - gap * 3) / 4
                val buttonHeight = (cellWidth * 0.88f).coerceIn(58.dp, 86.dp)

                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    // Row 1: Backspace | C/AC | % | ÷
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        CalcKeypadButton(
                            label = "⌫",
                            icon = Icons.AutoMirrored.Outlined.Backspace,
                            iconContentDescription = stringResource(R.string.cd_backspace_button),
                            backgroundColor = KeypadFunctionBg,
                            testTag = "btn_backspace",
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            onLongClick = onAllClear,
                            onClick = onBackspace
                        )
                        CalcKeypadButton(
                            label = clearLabel,
                            backgroundColor = KeypadFunctionBg,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Medium,
                            testTag = "btn_clear",
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            onLongClick = onAllClear,
                            onClick = onClearEntryOrAll
                        )
                        CalcKeypadButton(
                            label = "%",
                            backgroundColor = KeypadFunctionBg,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Medium,
                            testTag = "btn_percent",
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            onClick = onPercentClick
                        )
                        CalcKeypadButton(
                            label = "÷",
                            backgroundColor = KeypadOperatorOrange,
                            fontSize = 32.sp,
                            testTag = "btn_divide",
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            onClick = { onOperatorClick("÷") }
                        )
                    }

                    // Row 2: 7 8 9 ×
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        listOf("7", "8", "9").forEach { d ->
                            CalcKeypadButton(
                                label = d,
                                backgroundColor = KeypadDigitBg,
                                fontSize = 30.sp,
                                testTag = "btn_$d",
                                modifier = Modifier.weight(1f).height(buttonHeight),
                                onClick = { onDigitClick(d) }
                            )
                        }
                        CalcKeypadButton(
                            label = "×",
                            backgroundColor = KeypadOperatorOrange,
                            fontSize = 32.sp,
                            testTag = "btn_multiply",
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            onClick = { onOperatorClick("×") }
                        )
                    }

                    // Row 3: 4 5 6 −
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        listOf("4", "5", "6").forEach { d ->
                            CalcKeypadButton(
                                label = d,
                                backgroundColor = KeypadDigitBg,
                                fontSize = 30.sp,
                                testTag = "btn_$d",
                                modifier = Modifier.weight(1f).height(buttonHeight),
                                onClick = { onDigitClick(d) }
                            )
                        }
                        CalcKeypadButton(
                            label = "−",
                            backgroundColor = KeypadOperatorOrange,
                            fontSize = 32.sp,
                            testTag = "btn_minus",
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            onClick = { onOperatorClick("−") }
                        )
                    }

                    // Row 4: 1 2 3 +
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        listOf("1", "2", "3").forEach { d ->
                            CalcKeypadButton(
                                label = d,
                                backgroundColor = KeypadDigitBg,
                                fontSize = 30.sp,
                                testTag = "btn_$d",
                                modifier = Modifier.weight(1f).height(buttonHeight),
                                onClick = { onDigitClick(d) }
                            )
                        }
                        CalcKeypadButton(
                            label = "+",
                            backgroundColor = KeypadOperatorOrange,
                            fontSize = 32.sp,
                            testTag = "btn_plus",
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            onClick = { onOperatorClick("+") }
                        )
                    }

                    // Row 5: +/− 0 . =
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        CalcKeypadButton(
                            label = "+/−",
                            backgroundColor = KeypadDigitBg,
                            fontSize = 24.sp,
                            testTag = "btn_sign",
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            onClick = onToggleSign
                        )
                        CalcKeypadButton(
                            label = "0",
                            backgroundColor = KeypadDigitBg,
                            fontSize = 30.sp,
                            testTag = "btn_0",
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            onClick = { onDigitClick("0") }
                        )
                        CalcKeypadButton(
                            label = ".",
                            backgroundColor = KeypadDigitBg,
                            fontSize = 30.sp,
                            testTag = "btn_dot",
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            onClick = { onDigitClick(".") }
                        )
                        CalcKeypadButton(
                            label = "=",
                            backgroundColor = KeypadOperatorOrange,
                            fontSize = 32.sp,
                            testTag = "btn_equals",
                            modifier = Modifier.weight(1f).height(buttonHeight),
                            onClick = onEqualsClick
                        )
                    }
                }
            }
        }
    }
}
