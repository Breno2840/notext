package com.breno2840.notext

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Environment
import android.provider.Settings
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

private const val MAX_TEXT_FILE_BYTES = 10L * 1024L * 1024L

private val toolbarSymbols = listOf("{}", "[]", "()", "\"\"", "''", ";", "=", "=>")

private data class CursorPosition(val line: Int, val column: Int)

private fun cursorPosition(text: String, cursor: Int): CursorPosition {
    val offset = cursor.coerceIn(0, text.length)
    var line = 1
    var lineStart = 0
    for (index in 0 until offset) {
        if (text[index] == '\n') {
            line++
            lineStart = index + 1
        }
    }
    return CursorPosition(line, offset - lineStart + 1)
}

private fun isLikelyBinaryFile(bytes: ByteArray): Boolean {
    if (bytes.isEmpty()) return false
    val hasUtf16Bom = bytes.size >= 2 &&
        ((bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) ||
         (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()))
    if (hasUtf16Bom) return false
    val sampleSize = minOf(bytes.size, 8192)
    var suspicious = 0
    for (index in 0 until sampleSize) {
        val value = bytes[index].toInt() and 0xFF
        if (value == 0 || (value < 0x20 && value != 0x09 && value != 0x0A && value != 0x0C && value != 0x0D)) suspicious++
    }
    return suspicious > maxOf(1, sampleSize / 100)
}

private data class RecentDocument(val uri: String, val name: String)
private data class BrowserEntry(val uri: Uri, val name: String, val directory: Boolean, val size: Long)

private data class EditorTab(
    val id: Int,
    val name: String,
    val text: String,
    val uri: Uri?,
    val dirty: Boolean,
    val history: List<TextFieldValue>,
    val historyIndex: Int,
    val encoding: String = "UTF-8"
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NotextApp() }
    }

    private fun checkStorageAccess(): Boolean {
        return if (android.os.Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
        else checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }

    private fun displayName(uri: Uri): String {
        if (uri.scheme == "file") return File(uri.path.orEmpty()).name.ifBlank { "Arquivo" }
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) return cursor.getString(index)
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/') ?: "Arquivo"
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun NotextApp() {
        val prefs = remember { getSharedPreferences("notext_preferences", Context.MODE_PRIVATE) }
        var editorValue by remember { mutableStateOf(TextFieldValue("")) }
        var fileName by remember { mutableStateOf("Sem título") }
        var currentUri by remember { mutableStateOf<Uri?>(null) }
        var dirty by remember { mutableStateOf(false) }
        var fileEncoding by remember { mutableStateOf("UTF-8") }
        var page by remember { mutableStateOf("home") }
        var previousPage by remember { mutableStateOf("home") }
        var recentDocuments by remember {
            mutableStateOf(runCatching {
                val array = org.json.JSONArray(prefs.getString("recent_documents", "[]"))
                (0 until array.length()).mapNotNull { i ->
                    val item = array.optJSONObject(i) ?: return@mapNotNull null
                    val uri = item.optString("uri").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                    RecentDocument(uri, item.optString("name").ifBlank { "Documento" })
                }.take(10)
            }.getOrDefault(emptyList()))
        }
        var themeName by remember { mutableStateOf(prefs.getString("theme", "Verde") ?: "Verde") }
        var useDynamic by remember { mutableStateOf(prefs.getBoolean("dynamic_colors", false)) }
        var editorFontSize by remember { mutableFloatStateOf(prefs.getFloat("editor_font_size", 16f).coerceIn(12f, 24f)) }
        var showLineNumbers by remember { mutableStateOf(prefs.getBoolean("show_line_numbers", true)) }
        var wrapLines by remember { mutableStateOf(prefs.getBoolean("wrap_lines", true)) }
        var autoSaveWhileTyping by remember { mutableStateOf(prefs.getBoolean("auto_save_typing", false)) }
        var hasStorageAccess by remember { mutableStateOf(checkStorageAccess()) }
        var folderStack by remember { mutableStateOf<List<Uri>>(emptyList()) }
        var folderEntries by remember { mutableStateOf<List<BrowserEntry>>(emptyList()) }
        var folderTitle by remember { mutableStateOf("Arquivos") }
        var folderError by remember { mutableStateOf<String?>(null) }
        var showKeyboardToolbar by remember { mutableStateOf(prefs.getBoolean("show_keyboard_toolbar", true)) }
        var smartIndentEnabled by remember { mutableStateOf(prefs.getBoolean("smart_indent", true)) }
        var autoPairEnabled by remember { mutableStateOf(prefs.getBoolean("auto_pair", true)) }
        var showSearch by remember { mutableStateOf(false) }
        var showGoToLine by remember { mutableStateOf(false) }
        var showEncodingDialog by remember { mutableStateOf(false) }
        var showMore by remember { mutableStateOf(false) }
        var pendingDiscard by remember { mutableStateOf("") }
        var showExitConfirmation by remember { mutableStateOf(false) }
        var searchText by remember { mutableStateOf("") }
        var replaceText by remember { mutableStateOf("") }
        var lineInput by remember { mutableStateOf("") }
        var statusMessage by remember { mutableStateOf<String?>(null) }
        val history = remember { mutableStateListOf(TextFieldValue("")) }
        var historyIndex by remember { mutableIntStateOf(0) }
        val tabs = remember { mutableStateListOf(EditorTab(1, "Sem título", "", null, false, listOf(TextFieldValue("")), 0)) }
        var activeTabId by remember { mutableIntStateOf(1) }
        var nextTabId by remember { mutableIntStateOf(2) }

        fun persistRecentDocuments() {
            val array = org.json.JSONArray()
            recentDocuments.forEach { item ->
                array.put(org.json.JSONObject().put("uri", item.uri).put("name", item.name))
            }
            prefs.edit().putString("recent_documents", array.toString()).apply()
        }
        fun addRecent(uri: Uri, name: String) {
            recentDocuments = (listOf(RecentDocument(uri.toString(), name)) +
                recentDocuments.filterNot { it.uri == uri.toString() }).take(10)
            persistRecentDocuments()
        }
        fun persistActiveTab() {
            val index = tabs.indexOfFirst { it.id == activeTabId }
            if (index >= 0) tabs[index] = EditorTab(
                activeTabId, fileName, editorValue.text, currentUri, dirty, history.toList(), historyIndex, fileEncoding
            )
        }
        fun updateDocument(value: TextFieldValue) {
            if (value.text == editorValue.text) {
                editorValue = value
                return
            }
            editorValue = value
            while (history.lastIndex > historyIndex) history.removeAt(history.lastIndex)
            history.add(value)
            if (history.size > 101) history.removeAt(0)
            historyIndex = history.lastIndex
            dirty = true
            persistActiveTab()
        }
        fun applyAutoPair(changed: TextFieldValue): TextFieldValue {
            val oldText = editorValue.text
            val cursor = changed.selection.start
            if (changed.selection.start != changed.selection.end ||
                changed.text.length != oldText.length + 1 || cursor <= 0
            ) return changed

            val inserted = changed.text.getOrNull(cursor - 1) ?: return changed
            if (changed.text.removeRange(cursor - 1, cursor) != oldText) return changed

            // If the typed character is already at the cursor, move over it.
            if (inserted in ")]}\"'" && oldText.getOrNull(cursor) == inserted) {
                return TextFieldValue(oldText, TextRange(cursor + 1), changed.composition)
            }

            val closing = when (inserted) {
                '(' -> ')'
                '[' -> ']'
                '{' -> '}'
                '"' -> '"'
                '\'' -> '\''
                else -> return changed
            }
            if (inserted in setOf('"', '\'') && oldText.getOrNull(cursor - 2) == '\\') {
                return changed
            }

            val updated = changed.text.substring(0, cursor) + closing +
                changed.text.substring(cursor)
            return TextFieldValue(updated, TextRange(cursor), changed.composition)
        }

        fun applySmartIndent(changed: TextFieldValue): TextFieldValue {
            val oldText = editorValue.text
            val cursor = changed.selection.start
            if (changed.text.length != oldText.length + 1 ||
                changed.selection.start != changed.selection.end ||
                cursor <= 0 || changed.text.getOrNull(cursor - 1) != '\n' ||
                changed.text.removeRange(cursor - 1, cursor) != oldText
            ) return changed

            val lineStart = oldText.lastIndexOf('\n').let { if (it < 0) 0 else it + 1 }
            val previousLine = oldText.substring(lineStart)
            val indentation = previousLine.takeWhile { it == ' ' || it == '\t' }
            val trimmed = previousLine.trimEnd()
            val extraIndent = if (trimmed.endsWith('{') || trimmed.endsWith('[') || trimmed.endsWith('(')) {
                "    "
            } else {
                ""
            }
            val insertedIndent = indentation + extraIndent
            if (insertedIndent.isEmpty()) return changed

            val newText = changed.text.substring(0, cursor) + insertedIndent +
                changed.text.substring(cursor)
            return TextFieldValue(
                newText,
                TextRange(cursor + insertedIndent.length),
                changed.composition
            )
        }
        fun loadDocument(value: String, uri: Uri?, name: String, encoding: String = "UTF-8") {
            editorValue = TextFieldValue(value)
            currentUri = uri
            fileName = name
            fileEncoding = encoding
            dirty = false
            history.clear()
            history.add(editorValue)
            historyIndex = 0
            persistActiveTab()
        }
        fun createTab() {
            persistActiveTab()
            val id = nextTabId++
            activeTabId = id
            tabs.add(EditorTab(id, "Sem título", "", null, false, listOf(TextFieldValue("")), 0))
            loadDocument("", null, "Sem título")
        }
        fun openInNewTab(value: String, uri: Uri, name: String, encoding: String) {
            createTab()
            loadDocument(value, uri, name, encoding)
        }
        fun openRecent(item: RecentDocument) {
            runCatching {
                val uri = Uri.parse(item.uri)
                val file = if (uri.scheme == "file") File(uri.path.orEmpty()) else null
                if (file != null && file.length() > MAX_TEXT_FILE_BYTES) error("Arquivo muito grande. O limite para edição é 10 MB.")
                val bytes = if (file != null) {
                    FileInputStream(file).use { it.readBytes() }
                } else {
                    contentResolver.openInputStream(uri)?.use { input ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        var total = 0L
                        while (true) {
                            val count = input.read(buffer)
                            if (count < 0) break
                            total += count
                            if (total > MAX_TEXT_FILE_BYTES) error("Arquivo muito grande. O limite para edição é 10 MB.")
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    } ?: error("Não foi possível ler este arquivo.")
                }
                if (isLikelyBinaryFile(bytes)) error("Este arquivo parece ser binário e não pode ser aberto no editor de texto.")
                openInNewTab(TextFileCodec.decode(bytes), uri, displayName(uri), TextFileCodec.detectCharset(bytes))
                addRecent(uri, displayName(uri))
                page = "editor"
            }.onFailure {
                statusMessage = "Não foi possível abrir este arquivo. Talvez o acesso tenha sido revogado."
                recentDocuments = recentDocuments.filterNot { it.uri == item.uri }
                persistRecentDocuments()
            }
        }
        fun switchTab(id: Int) {
            if (id == activeTabId) return
            persistActiveTab()
            val tab = tabs.firstOrNull { it.id == id } ?: return
            activeTabId = tab.id
            editorValue = TextFieldValue(tab.text)
            fileName = tab.name
            currentUri = tab.uri
            dirty = tab.dirty
            fileEncoding = tab.encoding
            history.clear()
            history.addAll(tab.history)
            if (history.isEmpty()) history.add(editorValue)
            historyIndex = tab.historyIndex.coerceIn(0, history.lastIndex)
        }
        fun closeTab(id: Int) {
            if (tabs.size <= 1) return
            val index = tabs.indexOfFirst { it.id == id }
            if (index < 0) return
            if (tabs[index].dirty) {
                statusMessage = "Salve ou descarte as alterações antes de fechar esta aba."
                return
            }
            tabs.removeAt(index)
            if (id == activeTabId) {
                val replacement = tabs[(index - 1).coerceAtLeast(0)]
                activeTabId = replacement.id
                editorValue = TextFieldValue(replacement.text)
                fileName = replacement.name
                currentUri = replacement.uri
                dirty = replacement.dirty
                fileEncoding = replacement.encoding
                history.clear()
                history.addAll(replacement.history)
                if (history.isEmpty()) history.add(editorValue)
                historyIndex = replacement.historyIndex.coerceIn(0, history.lastIndex)
            }
        }
        fun undo() {
            if (historyIndex > 0) {
                historyIndex--
                editorValue = history[historyIndex]
                dirty = true
                persistActiveTab()
            }
        }
        fun redo() {
            if (historyIndex < history.lastIndex) {
                historyIndex++
                editorValue = history[historyIndex]
                dirty = true
                persistActiveTab()
            }
        }
        fun insertAtCursor(value: String, wrapSelection: Boolean = false) {
            val start = editorValue.selection.min
            val end = editorValue.selection.max
            val selected = editorValue.text.substring(start, end)
            val inserted = if (wrapSelection && start != end) value.first() + selected + value.last() else value
            val cursor = if (wrapSelection && start != end) start + 1 + selected.length else start + value.length
            val updated = editorValue.text.replaceRange(start, end, inserted)
            val selection = if (wrapSelection && start != end) TextRange(start + 1, start + 1 + selected.length) else TextRange(cursor)
            updateDocument(TextFieldValue(updated, selection))
        }
        fun moveCursor(offset: Int) {
            val position = (editorValue.selection.start + offset).coerceIn(0, editorValue.text.length)
            editorValue = editorValue.copy(selection = TextRange(position))
        }
        fun saveTo(uri: Uri): Boolean = runCatching {
            val encoded = TextFileCodec.encode(editorValue.text, fileEncoding)
            if (uri.scheme == "file") {
                FileOutputStream(File(uri.path.orEmpty()), false).use { it.write(encoded) }
            } else {
                contentResolver.openOutputStream(uri, "wt")?.use { it.write(encoded) }
                    ?: error("Não foi possível abrir o destino para gravação.")
            }
            currentUri = uri
            fileName = displayName(uri)
            dirty = false
            addRecent(uri, fileName)
            persistActiveTab()
        }.onFailure { statusMessage = "Falha ao salvar: ${it.localizedMessage ?: "erro desconhecido"}" }.isSuccess

        fun loadFolder(folder: Uri) {
            runCatching {
                val directory = File(folder.path.orEmpty()).canonicalFile
                val root = Environment.getExternalStorageDirectory().canonicalFile
                if (!directory.isDirectory || !directory.canRead()) error("Pasta indisponível ou sem permissão de leitura.")
                if (directory.path != root.path && !directory.path.startsWith(root.path + File.separator)) error("Acesso fora do armazenamento compartilhado bloqueado.")
                val androidDir = File(root, "Android").canonicalFile
                val files = directory.listFiles()?.filterNot { directory == androidDir && it.name in setOf("data", "obb") }.orEmpty()
                folderEntries = files.map { BrowserEntry(Uri.fromFile(it), it.name, it.isDirectory, if (it.isFile) it.length() else 0L) }
                    .sortedWith(compareByDescending<BrowserEntry> { it.directory }.thenBy { it.name.lowercase() })
                folderTitle = if (directory == root) "Armazenamento interno" else directory.name
                folderError = null
            }.onFailure {
                folderEntries = emptyList()
                folderError = it.localizedMessage ?: "Não foi possível acessar esta pasta."
            }
        }
        val legacyStoragePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            hasStorageAccess = checkStorageAccess()
            if (hasStorageAccess) {
                val root = Uri.fromFile(Environment.getExternalStorageDirectory())
                folderStack = listOf(root)
                loadFolder(root)
            } else folderError = "A permissão de armazenamento não foi concedida."
        }
        val allFilesSettings = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            hasStorageAccess = checkStorageAccess()
            if (hasStorageAccess) {
                val root = Uri.fromFile(Environment.getExternalStorageDirectory())
                folderStack = listOf(root)
                loadFolder(root)
            } else folderError = "O acesso a todos os arquivos continua desativado."
        }
        fun requestStorageAccess() {
            if (android.os.Build.VERSION.SDK_INT >= 30) {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))
                allFilesSettings.launch(intent)
            } else {
                legacyStoragePermission.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
            }
        }
        fun showFileBrowser() {
            previousPage = page
            hasStorageAccess = checkStorageAccess()
            page = "files"
            if (hasStorageAccess) {
                val root = Uri.fromFile(Environment.getExternalStorageDirectory())
                folderStack = listOf(root)
                loadFolder(root)
            } else {
                folderEntries = emptyList()
                folderError = "Conceda ao Notext acesso ao armazenamento para navegar por todas as pastas."
            }
        }
        fun openBrowserEntry(entry: BrowserEntry) {
            if (entry.directory) {
                folderStack = folderStack + entry.uri
                loadFolder(entry.uri)
            } else runCatching {
                val file = File(entry.uri.path.orEmpty())
                if (file.length() > MAX_TEXT_FILE_BYTES) error("Arquivo muito grande. O limite para edição é 10 MB.")
                val bytes = FileInputStream(file).use { it.readBytes() }
                if (isLikelyBinaryFile(bytes)) error("Este arquivo parece ser binário e não pode ser aberto no editor de texto.")
                openInNewTab(TextFileCodec.decode(bytes), entry.uri, entry.name, TextFileCodec.detectCharset(bytes))
                addRecent(entry.uri, entry.name)
                page = "editor"
            }.onFailure { statusMessage = "Falha ao abrir: ${it.localizedMessage ?: "erro desconhecido"}" }
        }
        val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) runCatching {
                val bytes = contentResolver.openInputStream(uri)?.use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(8192)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_TEXT_FILE_BYTES) error("Arquivo muito grande. O limite para edição é 10 MB.")
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                } ?: error("Não foi possível ler o arquivo.")
                if (isLikelyBinaryFile(bytes)) error("Este arquivo parece ser binário e não pode ser aberto no editor de texto.")
                runCatching { contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }
                openInNewTab(TextFileCodec.decode(bytes), uri, displayName(uri), TextFileCodec.detectCharset(bytes))
                addRecent(uri, displayName(uri))
                page = "editor"
            }.onFailure { statusMessage = "Falha ao abrir: ${it.localizedMessage ?: "erro desconhecido"}" }
        }
        val saveAs = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            if (uri != null) saveTo(uri)
        }

        LaunchedEffect(editorValue.text, currentUri, dirty, autoSaveWhileTyping, page) {
            if (autoSaveWhileTyping && page == "editor" && dirty && currentUri != null) {
                delay(1200)
                currentUri?.let { uri -> saveTo(uri) }
            }
        }

        DisposableEffect(Unit) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP && dirty) currentUri?.let { uri -> saveTo(uri) }
            }
            lifecycle.addObserver(observer)
            onDispose { lifecycle.removeObserver(observer) }
        }

        BackHandler(enabled = page == "home") {
            showExitConfirmation = true
        }

        BackHandler(enabled = page == "files" || page == "settings" || page == "about" || page == "licenses") {
            when (page) {
                "files" -> {
                    if (folderStack.size > 1) {
                        folderStack = folderStack.dropLast(1)
                        loadFolder(folderStack.last())
                    } else {
                        page = previousPage
                    }
                }
                else -> page = previousPage
            }
        }

        NotextTheme(themeName, useDynamic) {
            val editorColors = MaterialTheme.colorScheme
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(if (page == "editor") fileName + if (dirty) " •" else "" else when (page) {
                                    "settings" -> "Configurações"
                                    "about" -> "Sobre o Notext"
                                    "licenses" -> "Licenças de terceiros"
                                    "files" -> folderTitle
                                    else -> "Notext"
                                })
                                if (page == "editor") Text("Editor de texto",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        navigationIcon = {
                            if (page == "settings" || page == "about" || page == "licenses" || page == "files") IconButton(onClick = { page = previousPage }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                            }
                        },
                        actions = {
                            if (page == "editor") {
                                IconButton(onClick = { if (dirty) pendingDiscard = "open" else showFileBrowser() }) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = "Abrir arquivo")
                                }
                                IconButton(onClick = {
                                    val uri = currentUri
                                    if (uri == null) saveAs.launch(if (fileName == "Sem título") "documento.txt" else fileName)
                                    else saveTo(uri)
                                }) {
                                    Icon(Icons.Default.Save, contentDescription = "Salvar")
                                }
                                IconButton(onClick = { showMore = true }) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "Mais opções")
                                }
                                DropdownMenu(expanded = showMore, onDismissRequest = { showMore = false }) {
                                    DropdownMenuItem(text = { Text("Início") }, leadingIcon = {
                                        Icon(Icons.Default.Home, null)
                                    }, onClick = {
                                        showMore = false
                                        if (dirty && currentUri != null) { saveTo(currentUri!!); page = "home" } else if (dirty) pendingDiscard = "home" else page = "home"
                                    })
                                    DropdownMenuItem(text = { Text("Novo documento") }, leadingIcon = {
                                        Icon(Icons.Default.NoteAdd, null)
                                    }, onClick = {
                                        showMore = false
                                        if (dirty && currentUri != null) { saveTo(currentUri!!); createTab() }
                                        else if (dirty) pendingDiscard = "new"
                                        else createTab()
                                    })
                                    DropdownMenuItem(text = { Text("Salvar como…") }, leadingIcon = {
                                        Icon(Icons.Default.SaveAs, null)
                                    }, onClick = {
                                        showMore = false
                                        saveAs.launch(if (fileName == "Sem título") "documento.txt" else fileName)
                                    })
                                    DropdownMenuItem(
                                        text = { Text("Codificação: $fileEncoding") },
                                        leadingIcon = { Icon(Icons.Default.TextFormat, null) },
                                        onClick = { showMore = false; showEncodingDialog = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Compartilhar texto") },
                                        leadingIcon = { Icon(Icons.Default.Share, null) },
                                        enabled = editorValue.text.isNotBlank(),
                                        onClick = {
                                            showMore = false
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, fileName)
                                                putExtra(Intent.EXTRA_TEXT, editorValue.text)
                                            }
                                            startActivity(Intent.createChooser(shareIntent, "Compartilhar texto"))
                                        }
                                    )
                                    HorizontalDivider()
                                    DropdownMenuItem(text = { Text("Desfazer") }, leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.Undo, null)
                                    }, enabled = historyIndex > 0, onClick = { showMore = false; undo() })
                                    DropdownMenuItem(text = { Text("Refazer") }, leadingIcon = {
                                        Icon(Icons.AutoMirrored.Filled.Redo, null)
                                    }, enabled = historyIndex < history.lastIndex, onClick = { showMore = false; redo() })
                                    DropdownMenuItem(text = { Text("Localizar e substituir") }, leadingIcon = {
                                        Icon(Icons.Default.FindReplace, null)
                                    }, onClick = { showMore = false; showSearch = true })
                                    DropdownMenuItem(text = { Text("Ir para linha") }, leadingIcon = {
                                        Icon(Icons.Default.FormatListNumbered, null)
                                    }, onClick = { showMore = false; showGoToLine = true })
                                    HorizontalDivider()
                                    DropdownMenuItem(text = { Text("Configurações") }, leadingIcon = {
                                        Icon(Icons.Default.Settings, null)
                                    }, onClick = { showMore = false; previousPage = page; page = "settings" })
                                }
                            }
                        }
                    )
                }
            ) { padding ->
                when (page) {
                    "home" -> HomeScreen(
                        modifier = Modifier.padding(padding),
                        recentDocuments = recentDocuments,
                        onCreate = { createTab(); page = "editor" },
                        onOpen = { if (dirty) pendingDiscard = "open" else showFileBrowser() },
                        onRecent = { openRecent(it) },
                        onRemoveRecent = { item ->
                            recentDocuments = recentDocuments.filterNot { it.uri == item.uri }
                            persistRecentDocuments()
                        }
                    )
                    "files" -> FileBrowserScreen(
                        modifier = Modifier.padding(padding),
                        entries = folderEntries,
                        error = folderError,
                        canGoBack = folderStack.size > 1,
                        hasStorageAccess = hasStorageAccess,
                        onRequestAccess = { requestStorageAccess() },
                        onBack = {
                            if (folderStack.size > 1) {
                                folderStack = folderStack.dropLast(1)
                                loadFolder(folderStack.last())
                            }
                        },
                        onEntry = { openBrowserEntry(it) }
                    )
                    "settings" -> SettingsScreen(
                        modifier = Modifier.padding(padding),
                        selected = themeName,
                        onTheme = {
                            themeName = it
                            prefs.edit().putString("theme", it).apply()
                        },
                        dynamic = useDynamic,
                        onDynamic = {
                            useDynamic = it
                            prefs.edit().putBoolean("dynamic_colors", it).apply()
                        },
                        editorFontSize = editorFontSize,
                        onEditorFontSize = {
                            editorFontSize = it
                            prefs.edit().putFloat("editor_font_size", it).apply()
                        },
                        showLineNumbers = showLineNumbers,
                        onShowLineNumbers = {
                            showLineNumbers = it
                            prefs.edit().putBoolean("show_line_numbers", it).apply()
                        },
                        wrapLines = wrapLines,
                        onWrapLines = {
                            wrapLines = it
                            prefs.edit().putBoolean("wrap_lines", it).apply()
                        },
                        autoSaveWhileTyping = autoSaveWhileTyping,
                        onAutoSaveWhileTyping = {
                            autoSaveWhileTyping = it
                            prefs.edit().putBoolean("auto_save_typing", it).apply()
                        },
                        showKeyboardToolbar = showKeyboardToolbar,
                        onShowKeyboardToolbar = {
                            showKeyboardToolbar = it
                            prefs.edit().putBoolean("show_keyboard_toolbar", it).apply()
                        },
                        smartIndent = smartIndentEnabled,
                        onSmartIndent = {
                            smartIndentEnabled = it
                            prefs.edit().putBoolean("smart_indent", it).apply()
                        },
                        autoPair = autoPairEnabled,
                        onAutoPair = {
                            autoPairEnabled = it
                            prefs.edit().putBoolean("auto_pair", it).apply()
                        },
                        onAbout = { previousPage = page; page = "about" }
                    )
                    "about" -> AboutScreen(Modifier.padding(padding), onLicenses = { previousPage = page; page = "licenses" })
                    "licenses" -> LicensesScreen(Modifier.padding(padding))
                    else -> Column(Modifier.fillMaxSize().padding(padding)) {
                        val highlightedValue = remember(editorValue.text, fileName, editorColors) {
                            SyntaxHighlighter.highlight(editorValue, fileName, editorColors)
                        }.let { highlighted ->
                            highlighted.copy(
                                selection = editorValue.selection,
                                composition = editorValue.composition
                            )
                        }
                        LazyRow(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items(tabs, key = { it.id }) { tab ->
                                FilterChip(
                                    selected = tab.id == activeTabId,
                                    onClick = { if (dirty && currentUri != null) saveTo(currentUri!!); switchTab(tab.id) },
                                    label = { Text(tab.name + if (tab.dirty) " •" else "", maxLines = 1) },
                                    trailingIcon = if (tabs.size > 1) ({
                                        IconButton(onClick = { closeTab(tab.id) }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Default.Close, contentDescription = "Fechar ${tab.name}", modifier = Modifier.size(14.dp))
                                        }
                                    }) else null,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                            item {
                                IconButton(onClick = {
                                    if (dirty && currentUri != null) saveTo(currentUri!!)
                                    createTab()
                                }) {
                                    Icon(Icons.Default.Add, contentDescription = "Nova aba")
                                }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Description, null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                SyntaxHighlighter.languageLabel(fileName)
                                    ?: if (currentUri == null) "Novo documento" else "Arquivo aberto",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.weight(1f))
                            Text("${editorValue.text.length} caracteres",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
                        val position = remember(editorValue.text, editorValue.selection.start) {
                            cursorPosition(editorValue.text, editorValue.selection.start)
                        }
                        val lineCount = remember(editorValue.text) {
                            editorValue.text.count { it == '\n' } + 1
                        }
                        Row(Modifier.fillMaxSize().weight(1f)) {
                            val activeLine = position.line
                            if (showLineNumbers) Column(
                                modifier = Modifier
                                    .width(56.dp)
                                    .fillMaxHeight()
                                    .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = .55f))
                                    .padding(top = 12.dp, bottom = 12.dp),
                                horizontalAlignment = Alignment.End
                            ) {
                                repeat(lineCount) { index ->
                                    Text(
                                        text = (index + 1).toString(),
                                        modifier = Modifier.padding(end = 10.dp),
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = editorFontSize.sp,
                                            lineHeight = (editorFontSize * 1.5f).sp
                                        ),
                                        color = if (index + 1 == activeLine) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .65f)
                                    )
                                }
                            }
                            BasicTextField(
                                value = highlightedValue,
                                onValueChange = { changed ->
                                    var value = TextFieldValue(changed.text, changed.selection, changed.composition)
                                    if (autoPairEnabled) value = applyAutoPair(value)
                                    if (smartIndentEnabled) value = applySmartIndent(value)
                                    updateDocument(value)
                                },
                                modifier = Modifier.fillMaxSize().weight(1f).padding(horizontal = 16.dp, vertical = 12.dp)
                                    .then(if (wrapLines) Modifier else Modifier.horizontalScroll(rememberScrollState()))
                                    .onKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown && event.key == Key.Tab) {
                                            val start = editorValue.selection.min
                                            val end = editorValue.selection.max
                                            val updated = editorValue.text.replaceRange(start, end, "    ")
                                            updateDocument(TextFieldValue(
                                                updated,
                                                TextRange(start + 4),
                                                null
                                            ))
                                            true
                                        } else {
                                            false
                                        }
                                    },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = editorFontSize.sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    lineHeight = (editorFontSize * 1.5f).sp
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Default),
                                decorationBox = { innerTextField ->
                                    Box {
                                        if (editorValue.text.isEmpty()) {
                                            Text("Comece a escrever…",
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                style = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace, fontSize = editorFontSize.sp))
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                        }
                        if (showKeyboardToolbar) {
                            LazyRow(
                                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                item {
                                    TextButton(onClick = { insertAtCursor("    ") }, contentPadding = PaddingValues(horizontal = 9.dp)) { Text("Tab") }
                                }
                                item {
                                    TextButton(onClick = { undo() }, enabled = historyIndex > 0, contentPadding = PaddingValues(horizontal = 9.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Desfazer", modifier = Modifier.size(18.dp))
                                    }
                                }
                                item {
                                    TextButton(onClick = { redo() }, enabled = historyIndex < history.lastIndex, contentPadding = PaddingValues(horizontal = 9.dp)) {
                                        Icon(Icons.AutoMirrored.Filled.Redo, contentDescription = "Refazer", modifier = Modifier.size(18.dp))
                                    }
                                }
                                item {
                                    TextButton(onClick = { moveCursor(-1) }, contentPadding = PaddingValues(horizontal = 9.dp)) { Text("←") }
                                }
                                item {
                                    TextButton(onClick = { moveCursor(1) }, contentPadding = PaddingValues(horizontal = 9.dp)) { Text("→") }
                                }
                                items(toolbarSymbols) { symbol ->
                                    TextButton(
                                        onClick = { insertAtCursor(symbol, wrapSelection = symbol.length == 2 && symbol.first() in "{[('" ) },
                                        contentPadding = PaddingValues(horizontal = 9.dp)
                                    ) { Text(symbol) }
                                }
                                item {
                                    TextButton(onClick = {
                                        editorValue = editorValue.copy(selection = TextRange(0, editorValue.text.length))
                                    }, contentPadding = PaddingValues(horizontal = 9.dp)) { Text("Tudo") }
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
                        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text(fileEncoding, style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.width(16.dp))
                                Text("Ln ${position.line}, Col ${position.column}", style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.weight(1f))
                                Text(if (dirty) "Não salvo" else "Salvo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        if (showExitConfirmation) {
            AlertDialog(
                onDismissRequest = { showExitConfirmation = false },
                title = { Text("Sair do Notext?") },
                text = { Text("Tem certeza de que deseja fechar o aplicativo?") },
                confirmButton = {
                    TextButton(onClick = {
                        showExitConfirmation = false
                        this@MainActivity.finish()
                    }) { Text("Sair") }
                },
                dismissButton = {
                    TextButton(onClick = { showExitConfirmation = false }) { Text("Continuar usando") }
                }
            )
        }
        if (pendingDiscard.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { pendingDiscard = "" },
                title = { Text("Descartar alterações?") },
                text = { Text("Este documento tem alterações que ainda não foram salvas.") },
                confirmButton = {
                    TextButton(onClick = {
                        val target = pendingDiscard
                        pendingDiscard = ""
                        when (target) {
                            "open" -> showFileBrowser()
                            "home" -> page = "home"
                            else -> { createTab(); page = "editor" }
                        }
                    }) { Text("Descartar") }
                },
                dismissButton = { TextButton(onClick = { pendingDiscard = "" }) { Text("Cancelar") } }
            )
        }
        if (showSearch) {
            AlertDialog(
                onDismissRequest = { showSearch = false },
                title = { Text("Localizar e substituir") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(searchText, { searchText = it }, label = { Text("Localizar") },
                            singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(replaceText, { replaceText = it }, label = { Text("Substituir por") },
                            singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (searchText.isNotEmpty()) {
                            val start = editorValue.selection.end.coerceIn(0, editorValue.text.length)
                            var found = editorValue.text.indexOf(searchText, start)
                            if (found < 0) found = editorValue.text.indexOf(searchText)
                            if (found >= 0) editorValue = editorValue.copy(selection = TextRange(found, found + searchText.length))
                            else statusMessage = "Texto não encontrado."
                        }
                    }) { Text("Próximo") }
                },
                dismissButton = {
                    Row {
                        TextButton(onClick = {
                            if (searchText.isNotEmpty()) {
                                val updated = editorValue.text.replace(searchText, replaceText)
                                if (updated != editorValue.text) updateDocument(TextFieldValue(updated))
                            }
                            showSearch = false
                        }) { Text("Substituir tudo") }
                        TextButton(onClick = { showSearch = false }) { Text("Fechar") }
                    }
                }
            )
        }
        if (showEncodingDialog) {
            val encodings = listOf("UTF-8", "UTF-16LE", "UTF-16BE", "windows-1252", "ISO-8859-1")
            AlertDialog(
                onDismissRequest = { showEncodingDialog = false },
                title = { Text("Codificação do arquivo") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Escolha como o documento será salvo. A detecção automática é usada ao abrir arquivos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        encodings.forEach { encoding ->
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = fileEncoding.equals(encoding, ignoreCase = true),
                                    onClick = {
                                        fileEncoding = encoding
                                        if (currentUri != null) dirty = true
                                        persistActiveTab()
                                        showEncodingDialog = false
                                    }
                                )
                                Text(
                                    if (encoding == "windows-1252") "Windows-1252" else encoding,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showEncodingDialog = false }) { Text("Fechar") }
                }
            )
        }
        if (showGoToLine) {
            AlertDialog(
                onDismissRequest = { showGoToLine = false },
                title = { Text("Ir para linha") },
                text = {
                    OutlinedTextField(lineInput, { lineInput = it.filter(Char::isDigit) },
                        label = { Text("Número da linha") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                },
                confirmButton = {
                    TextButton(onClick = {
                        val target = (lineInput.toIntOrNull() ?: 1).coerceAtLeast(1)
                        var offset = 0
                        repeat(target - 1) {
                            val next = editorValue.text.indexOf('\n', offset)
                            if (next >= 0) offset = next + 1
                        }
                        editorValue = editorValue.copy(selection = TextRange(offset.coerceAtMost(editorValue.text.length)))
                        lineInput = ""
                        showGoToLine = false
                    }) { Text("Ir") }
                },
                dismissButton = { TextButton(onClick = { showGoToLine = false }) { Text("Cancelar") } }
            )
        }
        statusMessage?.let { message ->
            AlertDialog(onDismissRequest = { statusMessage = null }, confirmButton = {
                TextButton(onClick = { statusMessage = null }) { Text("OK") }
            }, text = { Text(message) })
        }
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier = Modifier,
    recentDocuments: List<RecentDocument>,
    onCreate: () -> Unit,
    onOpen: () -> Unit,
    onRecent: (RecentDocument) -> Unit,
    onRemoveRecent: (RecentDocument) -> Unit
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Notext",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text("Seus documentos", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Crie um texto ou continue de onde parou.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                FilledTonalButton(
                    onClick = onCreate,
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Icon(Icons.Default.NoteAdd, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Novo")
                }
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier.weight(1f).height(56.dp)
                ) {
                    Icon(Icons.Default.FolderOpen, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Abrir")
                }
            }
        }
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Editor local e rápido",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            "Seus documentos ficam neste dispositivo.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                        )
                    }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Recentes", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                if (recentDocuments.isNotEmpty()) {
                    Text(
                        "${recentDocuments.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (recentDocuments.isEmpty()) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        Icons.Default.Description,
                        contentDescription = null,
                        modifier = Modifier.size(42.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .65f)
                    )
                    Text("Ainda não há documentos", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Os arquivos que você abrir ou salvar aparecerão aqui.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            itemsIndexed(recentDocuments, key = { index, document -> "${document.uri}#$index" }) { _, document ->
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { onRecent(document) },
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = MaterialTheme.shapes.large
                    ) {
                        Row(
                            Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(document.name, maxLines = 1, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Arquivo local",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = { onRemoveRecent(document) }) {
                        Icon(Icons.Default.Close, contentDescription = "Remover dos recentes")
                    }
                }
            }
        }
    }
}

 
@Composable
private fun FileBrowserScreen(
    modifier: Modifier = Modifier,
    entries: List<BrowserEntry>,
    error: String?,
    canGoBack: Boolean,
    hasStorageAccess: Boolean,
    onRequestAccess: () -> Unit,
    onBack: () -> Unit,
    onEntry: (BrowserEntry) -> Unit
) {
    Column(
        modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hasStorageAccess) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Default.FolderOff,
                    contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("Acesso ao armazenamento", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Permita que o Notext gerencie os arquivos para navegar pelo armazenamento interno. O acesso é local: seus documentos não são enviados a servidores.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(onClick = onRequestAccess) { Text("Conceder acesso") }
            }
        } else {
            if (canGoBack) {
                TextButton(
                    onClick = onBack,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Pasta anterior")
                }
            }

            if (error != null) {
                Text(error, color = MaterialTheme.colorScheme.error)
            } else if (entries.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Default.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(44.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("Esta pasta está vazia", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Os arquivos adicionados aqui aparecerão neste local.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Text(
                    "${entries.size} itens",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    itemsIndexed(entries, key = { _, entry -> entry.uri.toString() }) { index, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEntry(entry) }
                                .padding(horizontal = 4.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (entry.directory) MaterialTheme.colorScheme.secondaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (entry.directory) Icons.Default.Folder
                                        else Icons.Default.Description,
                                        contentDescription = null,
                                        tint = if (entry.directory) MaterialTheme.colorScheme.onSecondaryContainer
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.name,
                                    maxLines = 1,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    if (entry.directory) "Pasta"
                                    else if (entry.size > 0) "${entry.size / 1024} KB" else "Documento",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (entry.directory) {
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "Abrir pasta",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Icon(
                                    Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        if (index < entries.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 62.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                        }
                    }
                }
            }
            Text(
                "Android/data e Android/obb permanecem protegidas pelo sistema.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
