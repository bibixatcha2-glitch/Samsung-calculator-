package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.math.GraphFunction
import com.example.domain.math.MathEngine
import com.example.domain.model.MathNote
import com.example.ui.CalculatorUiState
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentGreen
import com.example.ui.theme.AccentRed
import com.example.ui.theme.DividerSubtle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.KeypadOperatorOrange
import com.example.ui.theme.OledBlack
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceCardHigh
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

private enum class MathNotesSubTab(val title: String) {
    SOLVER("Tenglamalar"),
    HANDWRITING("Qo‘lda yozish"),
    GRAPH("Grafiklar")
}

private data class InkStroke(
    val colorArgb: Int,
    val points: List<Pair<Float, Float>>
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MathNotesScreen(
    state: CalculatorUiState,
    savedNotes: List<MathNote>,
    onTitleChange: (String) -> Unit,
    onContentChange: (String) -> Unit,
    onInsertSnippet: (String) -> Unit,
    onStrokesJsonChange: (String) -> Unit,
    onSaveNote: () -> Unit,
    onNewNote: () -> Unit,
    onLoadNote: (MathNote) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onCopyResult: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(MathNotesSubTab.SOLVER) }
    var showSavedNotesSheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            // Note Header Bar (Title + Save + New + Folder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = state.noteTitle,
                    onValueChange = onTitleChange,
                    singleLine = true,
                    placeholder = { Text("Eslatma nomi", color = TextSecondary) },
                    textStyle = MaterialTheme.typography.titleMedium.copy(color = TextPrimary),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KeypadOperatorOrange,
                        unfocusedBorderColor = DividerSubtle,
                        focusedContainerColor = SurfaceCard,
                        unfocusedContainerColor = SurfaceCard
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("math_note_title_input")
                )

                IconButton(
                    onClick = onSaveNote,
                    modifier = Modifier.testTag("math_note_save_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Save,
                        contentDescription = "Eslatmani saqlash",
                        tint = KeypadOperatorOrange
                    )
                }
                IconButton(
                    onClick = onNewNote,
                    modifier = Modifier.testTag("math_note_new_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Yangi eslatma",
                        tint = TextPrimary
                    )
                }
                IconButton(
                    onClick = { showSavedNotesSheet = true },
                    modifier = Modifier.testTag("math_note_list_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = "Saqlangan eslatmalar",
                        tint = TextPrimary
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Sub-tab selector: Tenglamalar | Qo'lda yozish | Grafiklar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MathNotesSubTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val icon = when (tab) {
                        MathNotesSubTab.SOLVER -> Icons.Rounded.EditNote
                        MathNotesSubTab.HANDWRITING -> Icons.Rounded.Draw
                        MathNotesSubTab.GRAPH -> Icons.Rounded.ShowChart
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { activeTab = tab },
                        leadingIcon = {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                        },
                        label = {
                            Text(
                                text = tab.title,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = KeypadOperatorOrange,
                            selectedLabelColor = Color.Black,
                            selectedLeadingIconColor = Color.Black,
                            containerColor = SurfaceCard,
                            labelColor = TextSecondary,
                            iconColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = DividerSubtle,
                            selectedBorderColor = KeypadOperatorOrange
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("math_tab_${tab.name}")
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            when (activeTab) {
                MathNotesSubTab.SOLVER -> {
                    MathNotesSolverTab(
                        state = state,
                        onContentChange = onContentChange,
                        onInsertSnippet = onInsertSnippet,
                        onCopyResult = onCopyResult,
                        onOpenGraph = { activeTab = MathNotesSubTab.GRAPH }
                    )
                }
                MathNotesSubTab.HANDWRITING -> {
                    MathNotesHandwritingTab(
                        strokesJson = state.noteStrokesJson,
                        onStrokesJsonChange = onStrokesJsonChange,
                        onInsertQuickEquation = { eq ->
                            val sep = if (state.noteContent.isNotEmpty() && !state.noteContent.endsWith("\n")) "\n" else ""
                            onContentChange(state.noteContent + sep + eq)
                            activeTab = MathNotesSubTab.SOLVER
                        }
                    )
                }
                MathNotesSubTab.GRAPH -> {
                    MathNotesGraphTab(
                        graphs = state.noteGraphs,
                        isRadians = state.isRadians,
                        onAddEquation = { eq ->
                            val sep = if (state.noteContent.isNotEmpty() && !state.noteContent.endsWith("\n")) "\n" else ""
                            onContentChange(state.noteContent + sep + eq)
                        }
                    )
                }
            }
        }
    }

    if (showSavedNotesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSavedNotesSheet = false },
            containerColor = SurfaceCardHigh
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Saqlangan matematik eslatmalar",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(Modifier.height(10.dp))
                if (savedNotes.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Hali saqlangan eslatmalar yo‘q. Yuqoridagi Saqlash tugmasini bosing.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 24.dp)
                    ) {
                        items(savedNotes, key = { it.id }) { note ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceCard,
                                border = BorderStroke(1.dp, DividerSubtle),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onLoadNote(note)
                                        showSavedNotesSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = note.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = note.content.lines().firstOrNull().orEmpty(),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Eslatmani o‘chirish",
                                            tint = AccentRed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MathNotesSolverTab(
    state: CalculatorUiState,
    onContentChange: (String) -> Unit,
    onInsertSnippet: (String) -> Unit,
    onCopyResult: (String) -> Unit,
    onOpenGraph: () -> Unit
) {
    val snippets = listOf(
        "x = " to "x=",
        "y = " to "y=",
        "1/2" to "a/b",
        "f(x) = " to "f(x)=",
        "+" to "+",
        "−" to "-",
        "×" to "*",
        "÷" to "/",
        "^2" to "^2",
        "sqrt(" to "√",
        "π" to "π",
        "=" to "="
    )

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick Math / Fraction / Variable Toolbar
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(snippets) { (insertText, label) ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SurfaceCardHigh,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onInsertSnippet(insertText) }
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = KeypadOperatorOrange,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Notebook Editor
            OutlinedTextField(
                value = state.noteContent,
                onValueChange = onContentChange,
                placeholder = {
                    Text(
                        text = "Masalan:\na = 3/4\nb = 1/6\na + b =\nf(x) = x^2 - 4",
                        color = TextSecondary.copy(alpha = 0.7f),
                        fontFamily = JetBrainsMonoFontFamily
                    )
                },
                textStyle = TextStyle(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = TextPrimary
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KeypadOperatorOrange,
                    unfocusedBorderColor = DividerSubtle,
                    focusedContainerColor = SurfaceElevated,
                    unfocusedContainerColor = SurfaceElevated
                ),
                shape = RoundedCornerShape(18.dp),
                minLines = 5,
                maxLines = 12,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("math_note_content_input")
            )

            // Live Evaluated Results Card
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceCard,
                border = BorderStroke(1.dp, DividerSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Jonli yechimlar va kasrlar",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        if (state.noteGraphs.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = KeypadOperatorOrange.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(onClick = onOpenGraph)
                            ) {
                                Text(
                                    text = "Grafikni ko‘rish (${state.noteGraphs.size})",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = KeypadOperatorOrange,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    val evaluatedLines = state.noteLineResults.filter {
                        it.formattedResult != null || it.graphFunction != null || it.error != null
                    }
                    if (evaluatedLines.isEmpty()) {
                        Text(
                            text = "O‘zgaruvchi (x = 5), kasr (2/3 + 1/4 =) yoki funksiya (f(x) = x^2) kiriting.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    } else {
                        evaluatedLines.forEach { lineRes ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = {
                                            val copyVal = lineRes.fractionResult ?: lineRes.formattedResult
                                            if (copyVal != null) onCopyResult(copyVal)
                                        }
                                    )
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lineRes.rawLine.trim(),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = TextSecondary
                                    )
                                    if (lineRes.assignedVariable != null) {
                                        Text(
                                            text = "O‘zgaruvchi: ${lineRes.assignedVariable}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AccentCyan
                                        )
                                    }
                                }

                                Spacer(Modifier.width(8.dp))

                                when {
                                    lineRes.graphFunction != null -> {
                                        Text(
                                            text = "Grafik",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AccentGreen
                                        )
                                    }
                                    lineRes.error != null -> {
                                        Text(
                                            text = lineRes.error,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = AccentRed
                                        )
                                    }
                                    lineRes.formattedResult != null -> {
                                        Column(horizontalAlignment = Alignment.End) {
                                            if (lineRes.fractionResult != null) {
                                                Text(
                                                    text = lineRes.fractionResult,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = KeypadOperatorOrange
                                                )
                                                Text(
                                                    text = "≈ ${lineRes.formattedResult}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = TextSecondary
                                                )
                                            } else {
                                                Text(
                                                    text = lineRes.formattedResult,
                                                    style = MaterialTheme.typography.titleMedium.copy(
                                                        fontFamily = JetBrainsMonoFontFamily,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    color = KeypadOperatorOrange
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MathNotesHandwritingTab(
    strokesJson: String,
    onStrokesJsonChange: (String) -> Unit,
    onInsertQuickEquation: (String) -> Unit
) {
    val strokes = remember(strokesJson) {
        mutableStateListOf<InkStroke>().apply {
            addAll(decodeStrokes(strokesJson))
        }
    }
    var currentPoints by remember { mutableStateOf<List<Pair<Float, Float>>>(emptyList()) }
    var selectedColor by remember { mutableStateOf(KeypadOperatorOrange) }

    val palette = listOf(KeypadOperatorOrange, TextPrimary, AccentCyan, AccentGreen)

    Column(modifier = Modifier.fillMaxSize()) {
        // Ink Color & Canvas Tools
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                palette.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(c)
                            .clickable { selectedColor = c },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selectedColor == c) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(OledBlack)
                            )
                        }
                    }
                }
            }

            Row {
                IconButton(
                    onClick = {
                        if (strokes.isNotEmpty()) {
                            strokes.removeAt(strokes.lastIndex)
                            onStrokesJsonChange(encodeStrokes(strokes))
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Oxirgi chiziqni qaytarish",
                        tint = TextPrimary
                    )
                }
                IconButton(
                    onClick = {
                        strokes.clear()
                        onStrokesJsonChange("[]")
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Doskani tozalash",
                        tint = AccentRed
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Graph-paper Handwriting Canvas
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, DividerSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("handwriting_canvas")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(selectedColor) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    currentPoints = listOf(offset.x to offset.y)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentPoints = currentPoints + (change.position.x to change.position.y)
                                },
                                onDragEnd = {
                                    if (currentPoints.isNotEmpty()) {
                                        strokes.add(InkStroke(selectedColor.toArgb(), currentPoints))
                                        currentPoints = emptyList()
                                        onStrokesJsonChange(encodeStrokes(strokes))
                                    }
                                },
                                onDragCancel = {
                                    currentPoints = emptyList()
                                }
                            )
                        }
                ) {
                    // Subtle notebook grid
                    val step = 28.dp.toPx()
                    var x = step
                    while (x < size.width) {
                        drawLine(
                            color = DividerSubtle.copy(alpha = 0.4f),
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f
                        )
                        x += step
                    }
                    var y = step
                    while (y < size.height) {
                        drawLine(
                            color = DividerSubtle.copy(alpha = 0.4f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                        y += step
                    }

                    // Draw saved strokes
                    for (stroke in strokes) {
                        drawInkStroke(Color(stroke.colorArgb), stroke.points)
                    }
                    // Draw active stroke
                    if (currentPoints.isNotEmpty()) {
                        drawInkStroke(selectedColor, currentPoints)
                    }
                }

                if (strokes.isEmpty() && currentPoints.isEmpty()) {
                    Text(
                        text = "Barmoq yoki stilus bilan tenglama yozing",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary.copy(alpha = 0.65f),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(14.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Quick equation template pills to solve/plot right from handwriting workspace
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val templates = listOf(
                "3/4 + 2/5 =" to "Kasr qo‘shish",
                "x = 15\ny = 2*x + 8 =" to "O‘zgaruvchi",
                "y = sin(x) * 2" to "Sinus grafik",
                "f(x) = x^2 - 4" to "Parabola"
            )
            items(templates) { (eq, label) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCard,
                    border = BorderStroke(1.dp, DividerSubtle),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onInsertQuickEquation(eq) }
                ) {
                    Text(
                        text = "+ $label",
                        style = MaterialTheme.typography.labelMedium,
                        color = KeypadOperatorOrange,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawInkStroke(
    color: Color,
    points: List<Pair<Float, Float>>
) {
    if (points.size == 1) {
        drawCircle(color = color, radius = 3.dp.toPx(), center = Offset(points[0].first, points[0].second))
        return
    }
    val path = Path().apply {
        moveTo(points[0].first, points[0].second)
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val midX = (prev.first + curr.first) / 2f
            val midY = (prev.second + curr.second) / 2f
            quadraticTo(prev.first, prev.second, midX, midY)
        }
        lineTo(points.last().first, points.last().second)
    }
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

@Composable
private fun MathNotesGraphTab(
    graphs: List<GraphFunction>,
    isRadians: Boolean,
    onAddEquation: (String) -> Unit
) {
    var scale by remember { mutableFloatStateOf(40f) } // pixels per math unit
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var inspectedPoint by remember { mutableStateOf<Pair<Double, Double>?>(null) }
    var quickFnInput by remember { mutableStateOf("") }
    val textMeasurer = rememberTextMeasurer()

    val curveColors = listOf(KeypadOperatorOrange, AccentCyan, AccentGreen, Color(0xFFBF5AF2))

    Column(modifier = Modifier.fillMaxSize()) {
        // Quick Graph Equation Input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = quickFnInput,
                onValueChange = { quickFnInput = it },
                singleLine = true,
                placeholder = { Text("Masalan: y = x^2 - 3", color = TextSecondary) },
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    color = TextPrimary
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KeypadOperatorOrange,
                    unfocusedBorderColor = DividerSubtle,
                    focusedContainerColor = SurfaceCard,
                    unfocusedContainerColor = SurfaceCard
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = KeypadOperatorOrange,
                modifier = Modifier
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        val trimmed = quickFnInput.trim()
                        if (trimmed.isNotEmpty()) {
                            val normalized = if (trimmed.contains("=")) trimmed else "y = $trimmed"
                            onAddEquation(normalized)
                            quickFnInput = ""
                        }
                    }
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Chizish",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = Color.Black
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // Graph Canvas
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SurfaceElevated,
            border = BorderStroke(1.dp, DividerSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("math_graph_canvas")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                panOffset += dragAmount
                            }
                        }
                        .pointerInput(graphs, scale, panOffset, isRadians) {
                            detectTapGestures { tapOffset ->
                                val centerX = size.width / 2f + panOffset.x
                                val centerY = size.height / 2f + panOffset.y
                                val mathX = ((tapOffset.x - centerX) / scale).toDouble()
                                val firstFn = graphs.firstOrNull()
                                if (firstFn != null) {
                                    val vars = firstFn.variablesSnapshot + ("x" to mathX)
                                    val res = MathEngine.evaluate(firstFn.expressionBody, isRadians, vars)
                                    if (res is MathEngine.EvalResult.Success) {
                                        inspectedPoint = mathX to res.value
                                    }
                                }
                            }
                        }
                ) {
                    val centerX = size.width / 2f + panOffset.x
                    val centerY = size.height / 2f + panOffset.y

                    // Grid lines
                    val minUnitX = kotlin.math.floor((-centerX) / scale).toInt() - 1
                    val maxUnitX = kotlin.math.ceil((size.width - centerX) / scale).toInt() + 1
                    val minUnitY = kotlin.math.floor((centerY - size.height) / scale).toInt() - 1
                    val maxUnitY = kotlin.math.ceil(centerY / scale).toInt() + 1

                    for (ux in minUnitX..maxUnitX) {
                        val px = centerX + ux * scale
                        drawLine(
                            color = if (ux == 0) TextSecondary else DividerSubtle.copy(alpha = 0.55f),
                            start = Offset(px, 0f),
                            end = Offset(px, size.height),
                            strokeWidth = if (ux == 0) 2f else 1f
                        )
                        if (ux != 0 && scale >= 24f) {
                            drawText(
                                textMeasurer = textMeasurer,
                                text = ux.toString(),
                                topLeft = Offset(px + 3f, (centerY + 4f).coerceIn(4f, size.height - 24f)),
                                style = TextStyle(color = TextSecondary, fontSize = 10.sp)
                            )
                        }
                    }

                    for (uy in minUnitY..maxUnitY) {
                        val py = centerY - uy * scale
                        drawLine(
                            color = if (uy == 0) TextSecondary else DividerSubtle.copy(alpha = 0.55f),
                            start = Offset(0f, py),
                            end = Offset(size.width, py),
                            strokeWidth = if (uy == 0) 2f else 1f
                        )
                        if (uy != 0 && scale >= 24f) {
                            drawText(
                                textMeasurer = textMeasurer,
                                text = uy.toString(),
                                topLeft = Offset((centerX + 4f).coerceIn(4f, size.width - 30f), py + 2f),
                                style = TextStyle(color = TextSecondary, fontSize = 10.sp)
                            )
                        }
                    }

                    // Plot each function
                    graphs.forEachIndexed { idx, fn ->
                        val color = curveColors[idx % curveColors.size]
                        val path = Path()
                        var started = false
                        var prevScreenY = 0f
                        val stepPx = 3f
                        var px = 0f
                        while (px <= size.width) {
                            val mathX = ((px - centerX) / scale).toDouble()
                            val vars = fn.variablesSnapshot + ("x" to mathX)
                            val eval = MathEngine.evaluate(fn.expressionBody, isRadians, vars)
                            if (eval is MathEngine.EvalResult.Success) {
                                val py = centerY - (eval.value.toFloat() * scale)
                                if (py.isFinite() && abs(py) < size.height * 4f) {
                                    if (!started || abs(py - prevScreenY) > size.height * 0.9f) {
                                        path.moveTo(px, py)
                                        started = true
                                    } else {
                                        path.lineTo(px, py)
                                    }
                                    prevScreenY = py
                                } else {
                                    started = false
                                }
                            } else {
                                started = false
                            }
                            px += stepPx
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    // Draw inspected coordinate dot
                    inspectedPoint?.let { (mx, my) ->
                        val px = centerX + (mx.toFloat() * scale)
                        val py = centerY - (my.toFloat() * scale)
                        if (px in 0f..size.width && py in 0f..size.height) {
                            drawCircle(color = Color.White, radius = 6.dp.toPx(), center = Offset(px, py))
                            drawCircle(color = KeypadOperatorOrange, radius = 4.dp.toPx(), center = Offset(px, py))
                        }
                    }
                }

                // Zoom Controls Overlay
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GraphControlBtn(Icons.Rounded.ZoomIn, "Yaqinlashtirish") {
                        scale = (scale * 1.25f).coerceAtMost(180f)
                    }
                    GraphControlBtn(Icons.Rounded.ZoomOut, "Uzoqlashtirish") {
                        scale = (scale * 0.8f).coerceAtLeast(12f)
                    }
                    GraphControlBtn(Icons.Rounded.CenterFocusStrong, "Markazga qaytarish") {
                        scale = 40f
                        panOffset = Offset.Zero
                        inspectedPoint = null
                    }
                }

                // Legend & Inspected Point Pill
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (graphs.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceCard.copy(alpha = 0.88f)
                        ) {
                            Text(
                                text = "Tenglamalarga y = x^2 - 4 kabi funksiya kiriting",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    } else {
                        graphs.forEachIndexed { idx, fn ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SurfaceCard.copy(alpha = 0.88f)
                            ) {
                                Text(
                                    text = fn.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = curveColors[idx % curveColors.size],
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                    inspectedPoint?.let { (mx, my) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = KeypadOperatorOrange
                        ) {
                            Text(
                                text = "x=${MathEngine.formatNumber(mx)}, y=${MathEngine.formatNumber(my)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GraphControlBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    cd: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = SurfaceCardHigh.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, DividerSubtle),
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = cd,
                tint = TextPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private fun encodeStrokes(strokes: List<InkStroke>): String {
    val arr = JSONArray()
    for (s in strokes) {
        val obj = JSONObject()
        obj.put("c", s.colorArgb)
        val pts = JSONArray()
        for ((x, y) in s.points) {
            val pt = JSONArray()
            pt.put(x.toDouble())
            pt.put(y.toDouble())
            pts.put(pt)
        }
        obj.put("p", pts)
        arr.put(obj)
    }
    return arr.toString()
}

private fun decodeStrokes(json: String): List<InkStroke> {
    return runCatching {
        val arr = JSONArray(json)
        val list = mutableListOf<InkStroke>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            val color = obj.getInt("c")
            val ptsArr = obj.getJSONArray("p")
            val pts = mutableListOf<Pair<Float, Float>>()
            for (j in 0 until ptsArr.length()) {
                val pt = ptsArr.getJSONArray(j)
                pts.add(pt.getDouble(0).toFloat() to pt.getDouble(1).toFloat())
            }
            list.add(InkStroke(color, pts))
        }
        list
    }.getOrDefault(emptyList())
}
