package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.KeypadSciActiveBg
import com.example.ui.theme.KeypadSciBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.abs

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ScientificCalculatorScreen(
    state: CalculatorUiState,
    onDigitClick: (String) -> Unit,
    onOperatorClick: (String) -> Unit,
    onToggleSign: () -> Unit,
    onPercentClick: () -> Unit,
    onBackspace: () -> Unit,
    onClearEntryOrAll: () -> Unit,
    onAllClear: () -> Unit,
    onEqualsClick: () -> Unit,
    onToggleSecond: () -> Unit,
    onToggleRadians: () -> Unit,
    onScientificToken: (String) -> Unit,
    onPostfixScientific: (String) -> Unit,
    onReciprocalClick: () -> Unit,
    onMemoryClear: () -> Unit,
    onMemoryAdd: () -> Unit,
    onMemorySubtract: () -> Unit,
    onMemoryRecall: () -> Unit,
    onCopyResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val clearLabel = if (state.justEvaluated || state.expression.isEmpty()) "AC" else "C"
    val second = state.isSecondActive
    val hasMemory = abs(state.memoryValue) > 1e-12

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            // Compact Display Area above 10-row scientific keypad (matching screenshot 1)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.Bottom,
                horizontalAlignment = Alignment.End
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (state.isRadians) "Rad" else "Deg",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(SurfaceCard)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                        if (hasMemory) {
                            Text(
                                text = "M",
                                style = MaterialTheme.typography.labelMedium,
                                color = KeypadOperatorOrange,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(SurfaceCard)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (state.secondaryExpression.isNotEmpty()) {
                        Text(
                            text = state.secondaryExpression,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 18.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = TextSecondary,
                            maxLines = 1,
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                val fontSize = when {
                    state.displayResult.length > 15 -> 28.sp
                    state.displayResult.length > 11 -> 34.sp
                    else -> 44.sp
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
                        .testTag("sci_primary_display"),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = state.displayResult,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = fontSize,
                            lineHeight = fontSize * 1.12f,
                            fontWeight = FontWeight.Normal,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextPrimary,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.horizontalScroll(rememberScrollState())
                    )
                }

                if (state.livePreview.isNotEmpty()) {
                    Text(
                        text = "= ${state.livePreview}",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 16.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = TextSecondary.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                }
            }

            // 5 rows of 6 Scientific Buttons + 5 rows of 4 Main Buttons (matching Screenshot 1!)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val gap = 6.dp
                val sciBtnHeight = ((maxHeight * 0.48f) / 5f).coerceIn(36.dp, 48.dp)
                val mainBtnHeight = ((maxHeight * 0.50f) / 5f).coerceIn(46.dp, 62.dp)

                Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                    // Sci Row 1: ( ) mc m+ m- mr
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        SciBtn("(", { onScientificToken("(") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn(")", { onScientificToken(")") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn("mc", onMemoryClear, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn("m+", onMemoryAdd, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn("m−", onMemorySubtract, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn(
                            label = "mr",
                            onClick = onMemoryRecall,
                            modifier = Modifier.weight(1f).height(sciBtnHeight),
                            bg = if (hasMemory) KeypadSciActiveBg else KeypadSciBg,
                            fg = if (hasMemory) KeypadOperatorOrange else TextPrimary
                        )
                    }

                    // Sci Row 2: 2nd | x² | x³ | xʸ | eˣ/2ˣ | 10ˣ/2ˣ
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        SciBtn(
                            label = "2ⁿᵈ",
                            onClick = onToggleSecond,
                            modifier = Modifier.weight(1f).height(sciBtnHeight),
                            bg = if (second) TextPrimary else KeypadSciBg,
                            fg = if (second) KeypadSciBg else TextPrimary
                        )
                        SciBtn("x²", { onPostfixScientific("^2") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn("x³", { onPostfixScientific("^3") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn("xʸ", { onOperatorClick("^") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn(
                            label = if (second) "2ˣ" else "eˣ",
                            onClick = { onScientificToken(if (second) "2^" else "exp(") },
                            modifier = Modifier.weight(1f).height(sciBtnHeight)
                        )
                        SciBtn(
                            label = if (second) "log₂" else "10ˣ",
                            onClick = { onScientificToken(if (second) "log2(" else "pow10(") },
                            modifier = Modifier.weight(1f).height(sciBtnHeight)
                        )
                    }

                    // Sci Row 3: 1/x | ²√x | ³√x | ʸ√x | ln | log₁₀
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        SciBtn("¹/x", onReciprocalClick, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn("²√x", { onScientificToken("sqrt(") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn("³√x", { onScientificToken("cbrt(") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn("ʸ√x", { onScientificToken("yroot(") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn(
                            label = if (second) "logᵧ" else "ln",
                            onClick = { onScientificToken(if (second) "logy(" else "ln(") },
                            modifier = Modifier.weight(1f).height(sciBtnHeight)
                        )
                        SciBtn(
                            label = if (second) "log₂" else "log₁₀",
                            onClick = { onScientificToken(if (second) "log2(" else "log10(") },
                            modifier = Modifier.weight(1f).height(sciBtnHeight)
                        )
                    }

                    // Sci Row 4: x! | sin | cos | tan | e | EE
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        SciBtn("x!", { onPostfixScientific("!") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn(
                            label = if (second) "sin⁻¹" else "sin",
                            onClick = { onScientificToken(if (second) "asin(" else "sin(") },
                            modifier = Modifier.weight(1f).height(sciBtnHeight)
                        )
                        SciBtn(
                            label = if (second) "cos⁻¹" else "cos",
                            onClick = { onScientificToken(if (second) "acos(" else "cos(") },
                            modifier = Modifier.weight(1f).height(sciBtnHeight)
                        )
                        SciBtn(
                            label = if (second) "tan⁻¹" else "tan",
                            onClick = { onScientificToken(if (second) "atan(" else "tan(") },
                            modifier = Modifier.weight(1f).height(sciBtnHeight)
                        )
                        SciBtn("e", { onScientificToken("e") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn("EE", { onScientificToken("E") }, Modifier.weight(1f).height(sciBtnHeight))
                    }

                    // Sci Row 5: Rand | sinh | cosh | tanh | π | Rad
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        SciBtn("Rand", { onScientificToken("Rand") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn(
                            label = if (second) "sinh⁻¹" else "sinh",
                            onClick = { onScientificToken(if (second) "asinh(" else "sinh(") },
                            modifier = Modifier.weight(1f).height(sciBtnHeight)
                        )
                        SciBtn(
                            label = if (second) "cosh⁻¹" else "cosh",
                            onClick = { onScientificToken(if (second) "acosh(" else "cosh(") },
                            modifier = Modifier.weight(1f).height(sciBtnHeight)
                        )
                        SciBtn(
                            label = if (second) "tanh⁻¹" else "tanh",
                            onClick = { onScientificToken(if (second) "atanh(" else "tanh(") },
                            modifier = Modifier.weight(1f).height(sciBtnHeight)
                        )
                        SciBtn("π", { onScientificToken("π") }, Modifier.weight(1f).height(sciBtnHeight))
                        SciBtn(
                            label = if (state.isRadians) "Deg" else "Rad",
                            onClick = onToggleRadians,
                            modifier = Modifier.weight(1f).height(sciBtnHeight),
                            fg = KeypadOperatorOrange
                        )
                    }

                    // Main 5x4 Keypad
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        CalcKeypadButton(
                            label = "⌫",
                            icon = Icons.AutoMirrored.Outlined.Backspace,
                            iconContentDescription = stringResource(R.string.cd_backspace_button),
                            backgroundColor = KeypadFunctionBg,
                            testTag = "sci_btn_backspace",
                            modifier = Modifier.weight(1f).height(mainBtnHeight),
                            onLongClick = onAllClear,
                            onClick = onBackspace
                        )
                        CalcKeypadButton(
                            label = clearLabel,
                            backgroundColor = KeypadFunctionBg,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Medium,
                            testTag = "sci_btn_clear",
                            modifier = Modifier.weight(1f).height(mainBtnHeight),
                            onLongClick = onAllClear,
                            onClick = onClearEntryOrAll
                        )
                        CalcKeypadButton(
                            label = "%",
                            backgroundColor = KeypadFunctionBg,
                            fontSize = 22.sp,
                            testTag = "sci_btn_percent",
                            modifier = Modifier.weight(1f).height(mainBtnHeight),
                            onClick = onPercentClick
                        )
                        CalcKeypadButton(
                            label = "÷",
                            backgroundColor = KeypadOperatorOrange,
                            fontSize = 26.sp,
                            testTag = "sci_btn_divide",
                            modifier = Modifier.weight(1f).height(mainBtnHeight),
                            onClick = { onOperatorClick("÷") }
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        listOf("7", "8", "9").forEach { d ->
                            CalcKeypadButton(
                                label = d,
                                backgroundColor = KeypadDigitBg,
                                fontSize = 24.sp,
                                testTag = "sci_btn_$d",
                                modifier = Modifier.weight(1f).height(mainBtnHeight),
                                onClick = { onDigitClick(d) }
                            )
                        }
                        CalcKeypadButton(
                            label = "×",
                            backgroundColor = KeypadOperatorOrange,
                            fontSize = 26.sp,
                            testTag = "sci_btn_multiply",
                            modifier = Modifier.weight(1f).height(mainBtnHeight),
                            onClick = { onOperatorClick("×") }
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        listOf("4", "5", "6").forEach { d ->
                            CalcKeypadButton(
                                label = d,
                                backgroundColor = KeypadDigitBg,
                                fontSize = 24.sp,
                                testTag = "sci_btn_$d",
                                modifier = Modifier.weight(1f).height(mainBtnHeight),
                                onClick = { onDigitClick(d) }
                            )
                        }
                        CalcKeypadButton(
                            label = "−",
                            backgroundColor = KeypadOperatorOrange,
                            fontSize = 26.sp,
                            testTag = "sci_btn_minus",
                            modifier = Modifier.weight(1f).height(mainBtnHeight),
                            onClick = { onOperatorClick("−") }
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        listOf("1", "2", "3").forEach { d ->
                            CalcKeypadButton(
                                label = d,
                                backgroundColor = KeypadDigitBg,
                                fontSize = 24.sp,
                                testTag = "sci_btn_$d",
                                modifier = Modifier.weight(1f).height(mainBtnHeight),
                                onClick = { onDigitClick(d) }
                            )
                        }
                        CalcKeypadButton(
                            label = "+",
                            backgroundColor = KeypadOperatorOrange,
                            fontSize = 26.sp,
                            testTag = "sci_btn_plus",
                            modifier = Modifier.weight(1f).height(mainBtnHeight),
                            onClick = { onOperatorClick("+") }
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                        CalcKeypadButton(
                            label = "+/−",
                            backgroundColor = KeypadDigitBg,
                            fontSize = 20.sp,
                            testTag = "sci_btn_sign",
                            modifier = Modifier.weight(1f).height(mainBtnHeight),
                            onClick = onToggleSign
                        )
                        CalcKeypadButton(
                            label = "0",
                            backgroundColor = KeypadDigitBg,
                            fontSize = 24.sp,
                            testTag = "sci_btn_0",
                            modifier = Modifier.weight(1f).height(mainBtnHeight),
                            onClick = { onDigitClick("0") }
                        )
                        CalcKeypadButton(
                            label = ".",
                            backgroundColor = KeypadDigitBg,
                            fontSize = 24.sp,
                            testTag = "sci_btn_dot",
                            modifier = Modifier.weight(1f).height(mainBtnHeight),
                            onClick = { onDigitClick(".") }
                        )
                        CalcKeypadButton(
                            label = "=",
                            backgroundColor = KeypadOperatorOrange,
                            fontSize = 26.sp,
                            testTag = "sci_btn_equals",
                            modifier = Modifier.weight(1f).height(mainBtnHeight),
                            onClick = onEqualsClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SciBtn(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bg: androidx.compose.ui.graphics.Color = KeypadSciBg,
    fg: androidx.compose.ui.graphics.Color = TextPrimary
) {
    CalcKeypadButton(
        label = label,
        backgroundColor = bg,
        contentColor = fg,
        fontSize = if (label.length >= 5) 12.sp else 14.sp,
        fontWeight = FontWeight.Normal,
        testTag = "sci_func_$label",
        modifier = modifier,
        onClick = onClick
    )
}
