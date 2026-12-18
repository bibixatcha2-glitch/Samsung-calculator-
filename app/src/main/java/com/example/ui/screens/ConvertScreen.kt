package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.math.ConversionCategory
import com.example.domain.math.ConversionUnit
import com.example.domain.math.UnitConverterEngine
import com.example.ui.CalculatorUiState
import com.example.ui.components.CalcKeypadButton
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.KeypadDigitBg
import com.example.ui.theme.KeypadFunctionBg
import com.example.ui.theme.KeypadOperatorOrange
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ConvertScreen(
    state: CalculatorUiState,
    onSelectCategory: (ConversionCategory) -> Unit,
    onSelectFromUnit: (ConversionUnit) -> Unit,
    onSelectToUnit: (ConversionUnit) -> Unit,
    onSwapUnits: () -> Unit,
    onConvertKey: (String) -> Unit,
    onRefreshRates: () -> Unit,
    onCopyResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var pickingFrom by remember { mutableStateOf<Boolean?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // Category Selector Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(ConversionCategory.entries) { category ->
                        val selected = category == state.convertCategory
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCategory(category) },
                            label = {
                                Text(
                                    text = category.titleUz,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = KeypadOperatorOrange,
                                selectedLabelColor = Color.Black,
                                containerColor = SurfaceCard,
                                labelColor = TextSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = DividerSubtle,
                                selectedBorderColor = KeypadOperatorOrange
                            ),
                            modifier = Modifier.testTag("convert_cat_${category.name}")
                        )
                    }
                }

                if (state.convertCategory == ConversionCategory.CURRENCY) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val updatedText = if (state.currencyUpdatedAt > 0L) {
                            val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
                            "Jonli kurs • ${fmt.format(Date(state.currencyUpdatedAt))}"
                        } else {
                            "Oflayn baza kursi"
                        }
                        Text(
                            text = updatedText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                            color = TextSecondary
                        )
                        IconButton(
                            onClick = onRefreshRates,
                            modifier = Modifier.testTag("refresh_rates_button")
                        ) {
                            if (state.isRefreshingRates) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = KeypadOperatorOrange
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Kursni yangilash",
                                    tint = KeypadOperatorOrange,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(8.dp))
                }

                // From & To Conversion Cards with Swap Button
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        UnitValueCard(
                            label = "Dan",
                            unit = state.convertFromUnit,
                            valueText = state.convertInputText,
                            isOutput = false,
                            onUnitClick = { pickingFrom = true },
                            onLongPressValue = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCopyResult(state.convertInputText)
                            },
                            testTag = "convert_from_card"
                        )

                        UnitValueCard(
                            label = "Ga",
                            unit = state.convertToUnit,
                            valueText = state.convertOutputText,
                            isOutput = true,
                            onUnitClick = { pickingFrom = false },
                            onLongPressValue = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onCopyResult("${state.convertOutputText} ${state.convertToUnit.symbol}")
                            },
                            testTag = "convert_to_card"
                        )
                    }

                    // Center Swap Button
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(KeypadOperatorOrange)
                            .clickable(onClick = onSwapUnits)
                            .testTag("convert_swap_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = "Birliklarni almashtirish",
                            tint = Color.Black,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Numeric Keypad for Convert
            val gap = 10.dp
            val btnHeight = 56.dp
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    CalcKeypadButton(
                        label = "7", backgroundColor = KeypadDigitBg, fontSize = 26.sp,
                        testTag = "conv_7", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("7") }
                    CalcKeypadButton(
                        label = "8", backgroundColor = KeypadDigitBg, fontSize = 26.sp,
                        testTag = "conv_8", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("8") }
                    CalcKeypadButton(
                        label = "9", backgroundColor = KeypadDigitBg, fontSize = 26.sp,
                        testTag = "conv_9", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("9") }
                    CalcKeypadButton(
                        label = "⌫", icon = Icons.AutoMirrored.Outlined.Backspace,
                        iconContentDescription = "O‘chirish",
                        backgroundColor = KeypadFunctionBg,
                        testTag = "conv_del", modifier = Modifier.weight(1f).height(btnHeight),
                        onLongClick = { onConvertKey("AC") }
                    ) { onConvertKey("DEL") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    CalcKeypadButton(
                        label = "4", backgroundColor = KeypadDigitBg, fontSize = 26.sp,
                        testTag = "conv_4", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("4") }
                    CalcKeypadButton(
                        label = "5", backgroundColor = KeypadDigitBg, fontSize = 26.sp,
                        testTag = "conv_5", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("5") }
                    CalcKeypadButton(
                        label = "6", backgroundColor = KeypadDigitBg, fontSize = 26.sp,
                        testTag = "conv_6", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("6") }
                    CalcKeypadButton(
                        label = "AC", backgroundColor = KeypadFunctionBg, fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                        testTag = "conv_ac", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("AC") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    CalcKeypadButton(
                        label = "1", backgroundColor = KeypadDigitBg, fontSize = 26.sp,
                        testTag = "conv_1", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("1") }
                    CalcKeypadButton(
                        label = "2", backgroundColor = KeypadDigitBg, fontSize = 26.sp,
                        testTag = "conv_2", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("2") }
                    CalcKeypadButton(
                        label = "3", backgroundColor = KeypadDigitBg, fontSize = 26.sp,
                        testTag = "conv_3", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("3") }
                    CalcKeypadButton(
                        label = "⇅", backgroundColor = KeypadOperatorOrange, fontSize = 24.sp,
                        testTag = "conv_swap", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onSwapUnits() }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
                    CalcKeypadButton(
                        label = "+/−", backgroundColor = KeypadDigitBg, fontSize = 22.sp,
                        testTag = "conv_sign", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("SIGN") }
                    CalcKeypadButton(
                        label = "0", backgroundColor = KeypadDigitBg, fontSize = 26.sp,
                        testTag = "conv_0", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("0") }
                    CalcKeypadButton(
                        label = ".", backgroundColor = KeypadDigitBg, fontSize = 26.sp,
                        testTag = "conv_dot", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey(".") }
                    CalcKeypadButton(
                        label = "00", backgroundColor = KeypadDigitBg, fontSize = 22.sp,
                        testTag = "conv_00", modifier = Modifier.weight(1f).height(btnHeight)
                    ) { onConvertKey("00") }
                }
            }
        }
    }

    if (pickingFrom != null) {
        val isFrom = pickingFrom == true
        val units = UnitConverterEngine.unitsFor(state.convertCategory)
        ModalBottomSheet(
            onDismissRequest = { pickingFrom = null },
            containerColor = SurfaceCardHigh
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Text(
                    text = if (isFrom) "Qaysi birlikdan" else "Qaysi birlikka",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )
                LazyColumn {
                    items(units) { unit ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isFrom) onSelectFromUnit(unit) else onSelectToUnit(unit)
                                    pickingFrom = null
                                }
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = unit.nameUz,
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "${unit.code} (${unit.symbol})",
                                style = MaterialTheme.typography.labelLarge,
                                color = KeypadOperatorOrange
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun UnitValueCard(
    label: String,
    unit: ConversionUnit,
    valueText: String,
    isOutput: Boolean,
    onUnitClick: () -> Unit,
    onLongPressValue: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, if (isOutput) KeypadOperatorOrange.copy(alpha = 0.45f) else DividerSubtle),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = onLongPressValue
            )
            .testTag(testTag)
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCardHigh,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onUnitClick)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${unit.code} • ${unit.nameUz}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Birlikni tanlash",
                            tint = KeypadOperatorOrange,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontSize = 34.sp,
                        fontWeight = if (isOutput) FontWeight.SemiBold else FontWeight.Light,
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (isOutput) KeypadOperatorOrange else TextPrimary,
                    textAlign = TextAlign.End,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .horizontalScroll(rememberScrollState())
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = unit.symbol,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
}
