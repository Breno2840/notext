package com.breno2840.notext

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import java.io.ByteArrayOutputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NotextApp() }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun NotextApp() {
        var text by remember { mutableStateOf("") }
        var fileName by remember { mutableStateOf("Sem título") }
        var currentUri by remember { mutableStateOf<Uri?>(null) }
        var dirty by remember { mutableStateOf(false) }
        var page by remember { mutableStateOf("editor") }
        var themeName by remember { mutableStateOf("Verde") }
        var useDynamic by remember { mutableStateOf(true) }

        val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) runCatching {
                contentResolver.openInputStream(uri)?.use { input ->
                    val output = ByteArrayOutputStream()
                    input.copyTo(output)
                    text = TextFileCodec.decode(output.toByteArray())
                }
                currentUri = uri
                fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "Arquivo"
                dirty = false
                page = "editor"
            }
        }
        val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
            if (uri != null) runCatching {
                contentResolver.openOutputStream(uri, "wt")?.use {
                    it.write(TextFileCodec.encode(text, "UTF-8"))
                }
                currentUri = uri
                fileName = uri.lastPathSegment?.substringAfterLast('/') ?: fileName
                dirty = false
            }
        }

        NotextTheme(themeName, useDynamic) {
            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(if (page == "editor") fileName + if (dirty) " •" else "" else when (page) {
                                    "settings" -> "Configurações"
                                    "about" -> "Sobre o Notext"
                                    else -> "Notext"
                                })
                                if (page == "editor") Text("Editor de texto",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        },
                        navigationIcon = {
                            if (page != "editor") IconButton(onClick = { page = "editor" }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                            }
                        },
                        actions = {
                            if (page == "editor") {
                                IconButton(onClick = { openFile.launch(arrayOf("*/*")) }) {
                                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Abrir arquivo")
                                }
                                IconButton(onClick = { saveFile.launch("documento.txt") }) {
                                    Icon(Icons.AutoMirrored.Filled.Save, contentDescription = "Salvar como")
                                }
                                IconButton(onClick = { page = "settings" }) {
                                    Icon(Icons.Default.Settings, contentDescription = "Configurações")
                                }
                            }
                        }
                    )
                }
            ) { padding ->
                when (page) {
                    "settings" -> SettingsScreen(
                        modifier = Modifier.padding(padding),
                        selected = themeName,
                        onTheme = { themeName = it },
                        dynamic = useDynamic,
                        onDynamic = { useDynamic = it },
                        onAbout = { page = "about" }
                    )
                    "about" -> AboutScreen(Modifier.padding(padding))
                    else -> Column(Modifier.fillMaxSize().padding(padding)) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.AutoMirrored.Filled.InsertDriveFile, null,
                                tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(if (currentUri == null) "Novo documento" else "Arquivo aberto",
                                style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.weight(1f))
                            Text("${text.length} caracteres", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .45f))
                        TextField(
                            value = text,
                            onValueChange = { text = it; dirty = true },
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            placeholder = { Text("Comece a escrever…") },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = FontFamily.Monospace),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.background,
                                unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                focusedIndicatorColor = MaterialTheme.colorScheme.background,
                                unfocusedIndicatorColor = MaterialTheme.colorScheme.background
                            )
                        )
                        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Text("UTF-8", style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.weight(1f))
                                Text("Notext • Editor", style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
