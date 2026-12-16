package com.breno2840.notext

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private data class Palette(val primary: Color, val secondary: Color, val tertiary: Color)
private val palettes = linkedMapOf(
    "Verde" to Palette(Color(0xFF527A62), Color(0xFF52665A), Color(0xFF806B4D)),
    "Azul" to Palette(Color(0xFF496A91), Color(0xFF53647A), Color(0xFF6C648B)),
    "Violeta" to Palette(Color(0xFF705A91), Color(0xFF695D79), Color(0xFF8A6077)),
    "Âmbar" to Palette(Color(0xFF82632E), Color(0xFF6E624B), Color(0xFF8A5B48)),
    "Rosa" to Palette(Color(0xFF925D70), Color(0xFF765D69), Color(0xFF77668B))
)

@Composable
fun NotextTheme(themeName: String, useDynamic: Boolean, content: @Composable () -> Unit) {
    val palette = palettes[themeName] ?: palettes.getValue("Verde")
    val dark = androidx.compose.foundation.isSystemInDarkTheme()
    val scheme = when {
        useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && dark ->
            dynamicDarkColorScheme(androidx.compose.ui.platform.LocalContext.current)
        useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            dynamicLightColorScheme(androidx.compose.ui.platform.LocalContext.current)
        dark -> darkColorScheme(primary = palette.primary, secondary = palette.secondary, tertiary = palette.tertiary)
        else -> lightColorScheme(primary = palette.primary, secondary = palette.secondary, tertiary = palette.tertiary)
    }
    MaterialTheme(colorScheme = scheme, typography = Typography(), content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    modifier: Modifier,
    selected: String,
    onTheme: (String) -> Unit,
    dynamic: Boolean,
    onDynamic: (Boolean) -> Unit,
    editorFontSize: Float,
    onEditorFontSize: (Float) -> Unit,
    showLineNumbers: Boolean,
    onShowLineNumbers: (Boolean) -> Unit,
    showKeyboardToolbar: Boolean = true,
    onShowKeyboardToolbar: (Boolean) -> Unit = {},
    smartIndent: Boolean = true,
    onSmartIndent: (Boolean) -> Unit = {},
    autoPair: Boolean = true,
    onAutoPair: (Boolean) -> Unit = {},
    onAbout: () -> Unit
) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState())
        .padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text("Aparência", style = MaterialTheme.typography.titleLarge)
        Text("Paleta de cores", style = MaterialTheme.typography.titleMedium)
        palettes.forEach { (name, colors) ->
            Surface(
                onClick = { onTheme(name) },
                shape = MaterialTheme.shapes.large,
                color = if (selected == name) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = colors.primary, shape = MaterialTheme.shapes.extraLarge,
                        modifier = Modifier.size(28.dp)) {}
                    Spacer(Modifier.width(12.dp))
                    Text(name, modifier = Modifier.weight(1f))
                    RadioButton(selected == name, onClick = { onTheme(name) })
                }
            }
        }
        HorizontalDivider()
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Cores dinâmicas", style = MaterialTheme.typography.titleMedium)
                Text("Usar as cores do papel de parede (Android 12+)",
                    style = MaterialTheme.typography.bodySmall)
            }
            Switch(dynamic, onDynamic)
        }
        HorizontalDivider()
        Text("Editor", style = MaterialTheme.typography.titleLarge)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Tamanho da fonte", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.weight(1f))
                Text("${editorFontSize.toInt()} sp", style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary)
            }
            Slider(value = editorFontSize, onValueChange = onEditorFontSize,
                valueRange = 12f..24f, steps = 11)
            Text("Ajuste o tamanho do texto exibido no editor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Numeração de linhas", style = MaterialTheme.typography.titleMedium)
                Text("Exibir números ao lado do texto", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = showLineNumbers, onCheckedChange = onShowLineNumbers)
        }
        HorizontalDivider()
        Text("Assistência de edição", style = MaterialTheme.typography.titleLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Barra de ferramentas", style = MaterialTheme.typography.titleMedium)
                Text("Símbolos e ações rápidas acima do teclado", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = showKeyboardToolbar, onCheckedChange = onShowKeyboardToolbar)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Indentação automática", style = MaterialTheme.typography.titleMedium)
                Text("Manter recuo ao iniciar uma nova linha", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = smartIndent, onCheckedChange = onSmartIndent)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Fechamento automático", style = MaterialTheme.typography.titleMedium)
                Text("Completar parênteses, colchetes e aspas", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = autoPair, onCheckedChange = onAutoPair)
        }
        HorizontalDivider()
        ListItem(
            headlineContent = { Text("Sobre o Notext") },
            supportingContent = { Text("Versão, créditos e licenças") },
            leadingContent = { Icon(Icons.Default.Code, null) },
            modifier = Modifier.fillMaxWidth(),
            trailingContent = { TextButton(onClick = onAbout) { Text("Abrir") } }
        )
    }
}

@Composable
fun AboutScreen(modifier: Modifier) {
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Spacer(Modifier.height(20.dp))
        Surface(shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(76.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Code, null, tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(38.dp))
            }
        }
        Text("Notext", style = MaterialTheme.typography.headlineMedium)
        Text("Editor de texto nativo para Android", style = MaterialTheme.typography.bodyMedium)
        Text("Versão 1.0.0", style = MaterialTheme.typography.labelMedium)
        HorizontalDivider()
        Text("Desenvolvido por Breno2840", style = MaterialTheme.typography.titleMedium)
        Text("Um projeto independente, criado com foco em velocidade, simplicidade e controle.",
            style = MaterialTheme.typography.bodyMedium)
        Text("Créditos e licenças de terceiros serão detalhados aqui conforme as dependências forem incorporadas.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
