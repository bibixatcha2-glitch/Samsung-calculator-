package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.CalculatorMode
import com.example.ui.CalculatorViewModel
import com.example.ui.components.CalculatorTopActionBar
import com.example.ui.components.FirstLaunchInstallBanner
import com.example.ui.components.HistoryBottomSheet
import com.example.ui.components.InstallAppSheet
import com.example.ui.components.LivePhoneStatusStrip
import com.example.ui.components.VoiceCalculationSheet
import com.example.ui.components.rememberDeviceStatus
import com.example.ui.screens.BasicCalculatorScreen
import com.example.ui.screens.ConvertScreen
import com.example.ui.screens.MathNotesScreen
import com.example.ui.screens.ScientificCalculatorScreen
import com.example.ui.theme.KeypadOperatorOrange
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SamsungCalculatorTheme
import com.example.ui.theme.SurfaceCardHigh
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.BLACK),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.BLACK)
        )
        setContent {
            SamsungCalculatorTheme {
                SamsungCalculatorRoot()
            }
        }
    }
}

@Composable
fun SamsungCalculatorRoot(
    viewModel: CalculatorViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val historyList by viewModel.historyList.collectAsStateWithLifecycle()
    val mathNotesList by viewModel.mathNotesList.collectAsStateWithLifecycle()
    val installBannerDismissed by viewModel.installBannerDismissed.collectAsStateWithLifecycle()

    val deviceStatus = rememberDeviceStatus()

    var showHistorySheet by remember { mutableStateOf(false) }
    var showVoiceSheet by remember { mutableStateOf(false) }
    var showInstallSheet by remember { mutableStateOf(false) }

    // Return to Basic mode on system Back when in Scientific, Math Notes, or Convert
    BackHandler(enabled = uiState.mode != CalculatorMode.BASIC) {
        viewModel.selectMode(CalculatorMode.BASIC)
    }

    fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("Natija", text))
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = context.getString(R.string.copied_to_clipboard) + ": $text",
                duration = SnackbarDuration.Short
            )
        }
    }

    fun showMessage(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message = msg, duration = SnackbarDuration.Short)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = OledBlack,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = SurfaceCardHigh,
                    contentColor = TextPrimary,
                    actionColor = KeypadOperatorOrange
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Live system-synced time & battery status strip
            LivePhoneStatusStrip(status = deviceStatus)

            // First-launch top recommendation banner to install / download app
            FirstLaunchInstallBanner(
                visible = !installBannerDismissed,
                onInstallClick = { showInstallSheet = true },
                onDismiss = { viewModel.dismissInstallBanner() }
            )

            // Top Action Row: History (left), Mode Pill (center), Voice + Mode Switcher (right)
            CalculatorTopActionBar(
                currentMode = uiState.mode,
                onHistoryClick = { showHistorySheet = true },
                onVoiceClick = { showVoiceSheet = true },
                onSelectMode = { viewModel.selectMode(it) },
                onShowInstallSheet = { showInstallSheet = true }
            )

            // Active Mode Content
            AnimatedContent(
                targetState = uiState.mode,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "calculator_mode_transition"
            ) { mode ->
                when (mode) {
                    CalculatorMode.BASIC -> {
                        BasicCalculatorScreen(
                            state = uiState,
                            onDigitClick = viewModel::onDigitClick,
                            onOperatorClick = viewModel::onOperatorClick,
                            onToggleSign = viewModel::onToggleSign,
                            onPercentClick = viewModel::onPercentClick,
                            onBackspace = viewModel::onBackspace,
                            onClearEntryOrAll = viewModel::onClearEntryOrAll,
                            onAllClear = viewModel::onAllClear,
                            onEqualsClick = viewModel::onEqualsClick,
                            onCopyResult = ::copyToClipboard
                        )
                    }
                    CalculatorMode.SCIENTIFIC -> {
                        ScientificCalculatorScreen(
                            state = uiState,
                            onDigitClick = viewModel::onDigitClick,
                            onOperatorClick = viewModel::onOperatorClick,
                            onToggleSign = viewModel::onToggleSign,
                            onPercentClick = viewModel::onPercentClick,
                            onBackspace = viewModel::onBackspace,
                            onClearEntryOrAll = viewModel::onClearEntryOrAll,
                            onAllClear = viewModel::onAllClear,
                            onEqualsClick = viewModel::onEqualsClick,
                            onToggleSecond = viewModel::toggleSecondFunctions,
                            onToggleRadians = viewModel::toggleRadians,
                            onScientificToken = viewModel::onScientificToken,
                            onPostfixScientific = viewModel::onPostfixScientific,
                            onReciprocalClick = viewModel::onReciprocalClick,
                            onMemoryClear = viewModel::onMemoryClear,
                            onMemoryAdd = viewModel::onMemoryAdd,
                            onMemorySubtract = viewModel::onMemorySubtract,
                            onMemoryRecall = viewModel::onMemoryRecall,
                            onCopyResult = ::copyToClipboard
                        )
                    }
                    CalculatorMode.MATH_NOTES -> {
                        MathNotesScreen(
                            state = uiState,
                            savedNotes = mathNotesList,
                            onTitleChange = viewModel::updateNoteTitle,
                            onContentChange = viewModel::updateNoteContent,
                            onInsertSnippet = viewModel::insertNoteSnippet,
                            onStrokesJsonChange = viewModel::updateNoteStrokesJson,
                            onSaveNote = {
                                viewModel.saveCurrentMathNote()
                                showMessage("Matematik eslatma saqlandi")
                            },
                            onNewNote = viewModel::createNewMathNote,
                            onLoadNote = viewModel::loadMathNote,
                            onDeleteNote = viewModel::deleteMathNote,
                            onCopyResult = ::copyToClipboard
                        )
                    }
                    CalculatorMode.CONVERT -> {
                        ConvertScreen(
                            state = uiState,
                            onSelectCategory = viewModel::selectConvertCategory,
                            onSelectFromUnit = viewModel::selectConvertFromUnit,
                            onSelectToUnit = viewModel::selectConvertToUnit,
                            onSwapUnits = viewModel::swapConvertUnits,
                            onConvertKey = viewModel::onConvertKey,
                            onRefreshRates = { viewModel.refreshCurrencyRates(force = true) },
                            onCopyResult = ::copyToClipboard
                        )
                    }
                }
            }
        }
    }

    if (showHistorySheet) {
        HistoryBottomSheet(
            historyItems = historyList,
            onDismiss = { showHistorySheet = false },
            onSelectItem = viewModel::loadFromHistory,
            onCopyResult = ::copyToClipboard,
            onDeleteItem = viewModel::deleteHistoryItem,
            onClearAll = viewModel::clearHistory
        )
    }

    if (showVoiceSheet) {
        VoiceCalculationSheet(
            lastVoiceResult = uiState.lastVoiceResult,
            onEvaluateSpoken = viewModel::applyVoiceInput,
            onDismiss = { showVoiceSheet = false }
        )
    }

    if (showInstallSheet) {
        InstallAppSheet(
            onDismiss = {
                showInstallSheet = false
                viewModel.dismissInstallBanner()
            },
            onActionMessage = ::showMessage
        )
    }
}
