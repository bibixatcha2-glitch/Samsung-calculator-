package com.example.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.domain.model.CalculatorMode
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentRed
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.KeypadOperatorOrange
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardHigh
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import java.util.Date

data class DeviceStatusState(
    val formattedTime: String = "",
    val batteryLevel: Int = 100,
    val isCharging: Boolean = false
)

@Composable
fun rememberDeviceStatus(): DeviceStatusState {
    val context = LocalContext.current

    fun readTime(): String {
        return DateFormat.getTimeFormat(context).format(Date())
    }

    fun readBattery(intent: Intent?): Pair<Int, Boolean> {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        if (intent != null) {
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val pct = if (level >= 0 && scale > 0) (level * 100) / scale else (bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100)
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            return pct.coerceIn(0, 100) to charging
        }
        val pct = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 } ?: 100
        val charging = bm?.isCharging ?: false
        return pct to charging
    }

    var timeText by remember { mutableStateOf(readTime()) }
    val initialBat = remember { readBattery(null) }
    var batteryPct by remember { mutableIntStateOf(initialBat.first) }
    var isCharging by remember { mutableStateOf(initialBat.second) }

    LaunchedEffect(Unit) {
        while (true) {
            timeText = readTime()
            delay(10_000L)
        }
    }

    DisposableEffect(context) {
        val timeReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                timeText = readTime()
            }
        }
        val batteryReceiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val (pct, charging) = readBattery(intent)
                batteryPct = pct
                isCharging = charging
            }
        }
        val timeFilter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        val batteryFilter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)

        ContextCompat.registerReceiver(context, timeReceiver, timeFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
        val stickyBattery = ContextCompat.registerReceiver(context, batteryReceiver, batteryFilter, ContextCompat.RECEIVER_NOT_EXPORTED)
        if (stickyBattery != null) {
            val (pct, charging) = readBattery(stickyBattery)
            batteryPct = pct
            isCharging = charging
        }

        onDispose {
            runCatching { context.unregisterReceiver(timeReceiver) }
            runCatching { context.unregisterReceiver(batteryReceiver) }
        }
    }

    return DeviceStatusState(
        formattedTime = timeText,
        batteryLevel = batteryPct,
        isCharging = isCharging
    )
}

@Composable
fun LivePhoneStatusStrip(
    status: DeviceStatusState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = status.formattedTime,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = TextPrimary
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (status.isCharging) {
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = stringResource(R.string.cd_battery_status),
                    tint = AccentGreen,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = "${status.batteryLevel}%",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = when {
                    status.isCharging -> AccentGreen
                    status.batteryLevel <= 15 -> AccentRed
                    else -> TextPrimary
                }
            )
            BatteryGaugeIcon(
                level = status.batteryLevel,
                isCharging = status.isCharging,
                modifier = Modifier.size(width = 24.dp, height = 12.dp)
            )
        }
    }
}

@Composable
private fun BatteryGaugeIcon(
    level: Int,
    isCharging: Boolean,
    modifier: Modifier = Modifier
) {
    val fillColor = when {
        isCharging -> AccentGreen
        level <= 15 -> AccentRed
        else -> TextPrimary
    }
    Canvas(modifier = modifier) {
        val bodyWidth = size.width - 3.dp.toPx()
        val bodyHeight = size.height
        val stroke = 1.3.dp.toPx()

        drawRoundRect(
            color = TextSecondary,
            topLeft = Offset.Zero,
            size = Size(bodyWidth, bodyHeight),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = stroke)
        )

        // Positive battery terminal nub
        drawRoundRect(
            color = TextSecondary,
            topLeft = Offset(bodyWidth + 1.dp.toPx(), bodyHeight * 0.28f),
            size = Size(2.dp.toPx(), bodyHeight * 0.44f),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
        )

        val inset = 2.dp.toPx()
        val maxFillWidth = (bodyWidth - inset * 2).coerceAtLeast(0f)
        val fillWidth = maxFillWidth * (level / 100f)
        if (fillWidth > 0f) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(inset, inset),
                size = Size(fillWidth, (bodyHeight - inset * 2).coerceAtLeast(0f)),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
        }
    }
}

@Composable
fun FirstLaunchInstallBanner(
    visible: Boolean,
    onInstallClick: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp),
            shape = RoundedCornerShape(18.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, KeypadOperatorOrange.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KeypadOperatorOrange.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = KeypadOperatorOrange,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.install_banner_title),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.install_banner_subtitle),
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp, lineHeight = 15.sp),
                        color = TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = onInstallClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = KeypadOperatorOrange,
                        contentColor = Color.Black
                    ),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("install_banner_cta"),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.install_banner_action),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("install_banner_dismiss")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Yopish",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun CalculatorTopActionBar(
    currentMode: CalculatorMode,
    onHistoryClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onSelectMode: (CalculatorMode) -> Unit,
    onShowInstallSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Top-Left History Icon Button (matching screenshot)
        IconButton(
            onClick = onHistoryClick,
            modifier = Modifier.testTag("history_button")
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SurfaceCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.History,
                    contentDescription = stringResource(R.string.cd_history_button),
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Subtle Mode Pill in Center
        Surface(
            shape = RoundedCornerShape(50),
            color = SurfaceCard.copy(alpha = 0.75f),
            border = BorderStroke(1.dp, DividerSubtle),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { menuExpanded = true }
                .testTag("mode_pill")
        ) {
            Text(
                text = currentMode.labelUz,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
            )
        }

        // Top-Right Voice + Mode Switcher Icon Buttons
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            IconButton(
                onClick = onVoiceClick,
                modifier = Modifier.testTag("voice_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(SurfaceCard),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mic,
                        contentDescription = stringResource(R.string.cd_voice_button),
                        tint = KeypadOperatorOrange,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { menuExpanded = true },
                    modifier = Modifier.testTag("mode_switcher_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SurfaceCard),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Calculate,
                            contentDescription = stringResource(R.string.cd_mode_button),
                            tint = TextPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    containerColor = SurfaceCardHigh,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    ModeMenuItem(
                        title = stringResource(R.string.mode_basic),
                        icon = Icons.Outlined.Calculate,
                        selected = currentMode == CalculatorMode.BASIC,
                        testTag = "menu_mode_basic",
                        onClick = {
                            menuExpanded = false
                            onSelectMode(CalculatorMode.BASIC)
                        }
                    )
                    ModeMenuItem(
                        title = stringResource(R.string.mode_scientific),
                        icon = Icons.Outlined.Functions,
                        selected = currentMode == CalculatorMode.SCIENTIFIC,
                        testTag = "menu_mode_scientific",
                        onClick = {
                            menuExpanded = false
                            onSelectMode(CalculatorMode.SCIENTIFIC)
                        }
                    )
                    ModeMenuItem(
                        title = stringResource(R.string.mode_math_notes),
                        icon = Icons.Outlined.Draw,
                        selected = currentMode == CalculatorMode.MATH_NOTES,
                        testTag = "menu_mode_math_notes",
                        onClick = {
                            menuExpanded = false
                            onSelectMode(CalculatorMode.MATH_NOTES)
                        }
                    )
                    ModeMenuItem(
                        title = stringResource(R.string.mode_convert),
                        icon = Icons.Outlined.SwapHoriz,
                        selected = currentMode == CalculatorMode.CONVERT,
                        testTag = "menu_mode_convert",
                        onClick = {
                            menuExpanded = false
                            onSelectMode(CalculatorMode.CONVERT)
                        }
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "Asosiy ekranga / APK yuklash",
                                style = MaterialTheme.typography.bodyMedium,
                                color = KeypadOperatorOrange
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = KeypadOperatorOrange
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onShowInstallSheet()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeMenuItem(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    DropdownMenuItem(
        modifier = Modifier.testTag(testTag),
        text = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (selected) KeypadOperatorOrange else TextPrimary
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) KeypadOperatorOrange else TextSecondary
            )
        },
        trailingIcon = {
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = KeypadOperatorOrange,
                    modifier = Modifier.size(18.dp)
                )
            }
        },
        onClick = onClick
    )
}
