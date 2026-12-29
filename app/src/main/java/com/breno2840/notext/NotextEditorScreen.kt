package com.breno2840.notext

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class EditorCursorPosition(val line: Int, val column: Int)

private val editorToolbarSymbols = listOf("{}", "[]", "()", "\"\"", "''", ";", "=", "=>")

private fun editorCursorPosition(text: String, cursor: Int): EditorCursorPosition {
    val offset = cursor.coerceIn(0, text.length)
    var line = 1
    var lineStart = 0
    for (index in 0 until offset) {
        if (text[index] == '\n') {
            line++
            lineStart = index + 1
        }
    }
    return EditorCursorPosition(line, offset - lineStart + 1)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NotextEditorScreen(
    modifier: Modifier = Modifier,
    tabs: List<EditorTab>,
    activeTabId: Int,
    editorValue: TextFieldValue,
    fileName: String,
    isNewDocument: Boolean,
    dirty: Boolean,
    fileEncoding: String,
    fontSize: Float,
    showLineNumbers: Boolean,
    wrapLines: Boolean,
    showKeyboardToolbar: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    onValueChange: (TextFieldValue) -> Unit,
    onSwitchTab: (Int) -> Unit,
    onCloseTab: (Int) -> Unit,
    onCreateTab: () -> Unit,
    onInsertText: (String, Boolean) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onMoveCursor: (Int) -> Unit,
    onSelectAll: () -> Unit,
    onTab: () -> Unit,
    onSearch: () -> Unit,
    onGoToLine: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val highlightedValue = remember(editorValue.text, fileName, colors) {
        SyntaxHighlighter.highlight(editorValue, fileName, colors)
    }.let { highlighted ->
        highlighted.copy(
            selection = editorValue.selection,
            composition = editorValue.composition
        )
    }
    val position = remember(editorValue.text, editorValue.selection.start) {
        editorCursorPosition(editorValue.text, editorValue.selection.start)
    }
    val editorTextStyle = MaterialTheme.typography.bodyLarge.copy(
        fontFamily = FontFamily.Monospace,
        fontSize = fontSize.sp,
        lineHeight = (fontSize * 1.5f).sp,
        color = colors.onSurface
    )

    Column(modifier.fillMaxSize().background(colors.background)) {
        Surface(color = colors.surfaceContainerLow) {
            LazyRow(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(tabs, key = { it.id }) { tab ->
                    FilterChip(
                        selected = tab.id == activeTabId,
                        onClick = { onSwitchTab(tab.id) },
                        label = {
                            Text(
                                tab.name + if (tab.dirty) " •" else "",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        trailingIcon = if (tabs.size > 1) ({
                            IconButton(onClick = { onCloseTab(tab.id) }, modifier = Modifier.size(24.dp)) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Fechar ${tab.name}",
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }) else null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                }
                item {
                    IconButton(onClick = onCreateTab) {
                        Icon(Icons.Default.Add, contentDescription = "Nova aba")
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = colors.primaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.size(38.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Description,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    SyntaxHighlighter.languageLabel(fileName)
                        ?: if (isNewDocument) "Novo documento" else "Arquivo aberto",
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${editorValue.text.length} caracteres",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant
                )
            }
            Surface(
                color = if (wrapLines) colors.secondaryContainer else colors.surfaceContainerHigh,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    if (wrapLines) "Quebra ativada" else "Sem quebra",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (wrapLines) colors.onSecondaryContainer else colors.onSurfaceVariant
                )
            }
        }
        Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp).weight(1f),
            shape = RoundedCornerShape(24.dp),
            color = colors.surfaceContainerLow,
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.55f))
        ) {
            Row(Modifier.fillMaxSize().padding(vertical = 8.dp)) {
                if (showLineNumbers) {
                    Surface(
                        modifier = Modifier
                            .width(64.dp)
                            .fillMaxHeight()
                            .padding(end = 8.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceContainer.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = position.line.toString(),
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.primary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "linha atual",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                BasicTextField(
                    value = highlightedValue,
                    onValueChange = onValueChange,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .then(if (wrapLines) Modifier else Modifier.horizontalScroll(rememberScrollState()))
                        .onKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.key == Key.Tab) {
                                onTab()
                                true
                            } else {
                                false
                            }
                        },
                    textStyle = editorTextStyle,
                    singleLine = false,
                    maxLines = Int.MAX_VALUE,
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Default
                    ),
                    decorationBox = { innerTextField ->
                        Box {
                            if (editorValue.text.isEmpty()) {
                                Text(
                                    "Comece a escrever…",
                                    color = colors.onSurfaceVariant,
                                    style = editorTextStyle
                                )
                            }
                            innerTextField()
                        }
                    }
                )
            }
        }
        if (showKeyboardToolbar) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                color = colors.surfaceContainerLow
            ) {
                LazyRow(
                    Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        TextButton(onClick = { onInsertText("    ", false) }) { Text("Tab") }
                    }
                    item {
                        IconButton(onClick = onUndo, enabled = canUndo) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Desfazer")
                        }
                    }
                    item {
                        IconButton(onClick = onRedo, enabled = canRedo) {
                            Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Refazer")
                        }
                    }
                    item {
                        TextButton(onClick = { onMoveCursor(-1) }) { Text("←") }
                    }
                    item {
                        TextButton(onClick = { onMoveCursor(1) }) { Text("→") }
                    }
                    items(editorToolbarSymbols) { symbol ->
                        TextButton(
                            onClick = {
                                onInsertText(
                                    symbol,
                                    symbol.length == 2 && symbol.first() in "{[('"
                                )
                            }
                        ) { Text(symbol) }
                    }
                    item {
                        TextButton(onClick = onSearch) { Text("Buscar") }
                    }
                    item {
                        TextButton(onClick = onGoToLine) { Text("Linha") }
                    }
                    item {
                        TextButton(onClick = onSelectAll) { Text("Tudo") }
                    }
                }
            }
        }
        Surface(color = colors.surfaceContainer) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(fileEncoding, style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.width(16.dp))
                Text(
                    "Ln ${position.line}, Col ${position.column}",
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(Modifier.weight(1f))
                Text(
                    if (dirty) "Não salvo" else "Salvo",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (dirty) colors.tertiary else colors.primary
                )
            }
        }
    }
}
