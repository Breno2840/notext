package com.breno2840.notext

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    wrapLines: Boolean = true,
    onWrapLines: (Boolean) -> Unit = {},
    autoSaveWhileTyping: Boolean = false,
    onAutoSaveWhileTyping: (Boolean) -> Unit = {},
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
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Quebra automática de linha", style = MaterialTheme.typography.titleMedium)
                Text("Ajustar linhas longas à largura da tela", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = wrapLines, onCheckedChange = onWrapLines)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Salvar automaticamente ao digitar", style = MaterialTheme.typography.titleMedium)
                Text("Salvar após uma pausa, no mesmo arquivo aberto. Não cria cópias.", style = MaterialTheme.typography.bodySmall)
            }
            Switch(checked = autoSaveWhileTyping, onCheckedChange = onAutoSaveWhileTyping)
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
fun AboutScreen(modifier: Modifier, onLicenses: () -> Unit) {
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
        OutlinedButton(onClick = onLicenses) {
            Icon(Icons.Default.Description, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Licenças de terceiros")
        }
    }
}

@Composable
fun LicensesScreen(modifier: Modifier) {
    var showApacheLicense by remember { mutableStateOf(false) }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Bibliotecas de terceiros", style = MaterialTheme.typography.headlineSmall)
        Text(
            "O Notext utiliza componentes de código aberto. Abaixo estão as principais dependências incluídas no aplicativo e suas licenças.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider()
        val libraries = listOf(
            "Kotlin Standard Library" to "org.jetbrains.kotlin:kotlin-stdlib",
            "Jetpack Compose UI" to "androidx.compose.ui:ui",
            "Material 3" to "androidx.compose.material3:material3",
            "Material Icons Extended" to "androidx.compose.material:material-icons-extended",
            "AndroidX Activity Compose" to "androidx.activity:activity-compose",
            "AndroidX Lifecycle Runtime KTX" to "androidx.lifecycle:lifecycle-runtime-ktx"
        )
        libraries.forEach { (name, artifact) ->
            ListItem(
                headlineContent = { Text(name) },
                supportingContent = { Text(artifact, style = MaterialTheme.typography.bodySmall) },
                trailingContent = {
                    Text("Apache 2.0", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                }
            )
        }
        HorizontalDivider()
        Text("Apache License, Version 2.0", style = MaterialTheme.typography.titleMedium)
        Text(
            "As bibliotecas listadas são distribuídas sob a Apache License 2.0. Consulte o texto integral da licença abaixo.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedButton(onClick = { showApacheLicense = true }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Description, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Ler texto completo da licença")
        }
        Text(
            "Os avisos de licença se aplicam às dependências de terceiros listadas. Eles não alteram nem definem, por si só, a licença do código original do Notext.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
    if (showApacheLicense) {
        AlertDialog(
            onDismissRequest = { showApacheLicense = false },
            title = { Text("Apache License 2.0") },
            text = {
                Text(
                    APACHE_LICENSE_TEXT,
                    modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showApacheLicense = false }) { Text("Fechar") }
            }
        )
    }
}

private val APACHE_LICENSE_TEXT = """Apache License
Version 2.0, January 2004
http://www.apache.org/licenses/

TERMS AND CONDITIONS FOR USE, REPRODUCTION, AND DISTRIBUTION

1. Definitions.

"License" shall mean the terms and conditions for use, reproduction, and distribution as defined by Sections 1 through 9 of this document.

"Licensor" shall mean the copyright owner or entity authorized by the copyright owner that is granting the License.

"Legal Entity" shall mean the union of the acting entity and all other entities that control, are controlled by, or are under common control with that entity. For the purposes of this definition, "control" means (i) the power, direct or indirect, to cause the direction or management of such entity, whether by contract or otherwise, or (ii) ownership of fifty percent (50%) or more of the outstanding shares, or (iii) beneficial ownership of such entity.

"You" (or "Your") shall mean an individual or Legal Entity exercising permissions granted by this License.

"Source" form shall mean the preferred form for making modifications, including but not limited to software source code, documentation source, and configuration files.

"Object" form shall mean any form resulting from mechanical transformation or translation of a Source form, including but not limited to compiled object code, generated documentation, and conversions to other media types.

"Work" shall mean the work of authorship, whether in Source or Object form, made available under the License, as indicated by a copyright notice that is included in or attached to the work.

"Derivative Works" shall mean any work, whether in Source or Object form, that is based on (or derived from) the Work and for which the editorial revisions, annotations, elaborations, or other modifications represent, as a whole, an original work of authorship.

"Contribution" shall mean any work of authorship, including the original version of the Work and any modifications or additions to that Work or Derivative Works thereof, that is intentionally submitted to Licensor for inclusion in the Work by the copyright owner or by an individual or Legal Entity authorized to submit on behalf of the copyright owner.

"Contributor" shall mean Licensor and any individual or Legal Entity on behalf of whom a Contribution has been received by Licensor and subsequently incorporated within the Work.

2. Grant of Copyright License. Subject to the terms and conditions of this License, each Contributor hereby grants to You a perpetual, worldwide, non-exclusive, no-charge, royalty-free, irrevocable copyright license to reproduce, prepare Derivative Works of, publicly display, publicly perform, sublicense, and distribute the Work and such Derivative Works in Source or Object form.

3. Grant of Patent License. Subject to the terms and conditions of this License, each Contributor hereby grants to You a perpetual, worldwide, non-exclusive, no-charge, royalty-free, irrevocable (except as stated in this section) patent license to make, have made, use, offer to sell, sell, import, and otherwise transfer the Work, where such license applies only to those patent claims licensable by such Contributor that are necessarily infringed by their Contribution(s) alone or by combination of their Contribution(s) with the Work to which such Contribution(s) was submitted. If You institute patent litigation against any entity (including a cross-claim or counterclaim in a lawsuit) alleging that the Work or a Contribution incorporated within the Work constitutes direct or contributory patent infringement, then any patent licenses granted to You under this License for that Work shall terminate as of the date such litigation is filed.

4. Redistribution. You may reproduce and distribute copies of the Work or Derivative Works thereof in any medium, with or without modifications, and in Source or Object form, provided that You meet the following conditions:
(a) You must give any other recipients of the Work or Derivative Works a copy of this License; and
(b) You must cause any modified files to carry prominent notices stating that You changed the files; and
(c) You must retain, in the Source form of any Derivative Works that You distribute, all copyright, patent, trademark, and attribution notices from the Source form of the Work, excluding those notices that do not pertain to any part of the Derivative Works; and
(d) If the Work includes a "NOTICE" text file as part of its distribution, then any Derivative Works that You distribute must include a readable copy of the attribution notices contained within such NOTICE file, excluding those notices that do not pertain to any part of the Derivative Works, in at least one of the following places: within a NOTICE text file distributed as part of the Derivative Works; within the Source form or documentation, if provided along with the Derivative Works; or, within a display generated by the Derivative Works, if and wherever such third-party notices normally appear. The contents of the NOTICE file are for informational purposes only and do not modify the License. You may add Your own attribution notices within Derivative Works that You distribute, alongside or as an addendum to the NOTICE text from the Work, provided that such additional attribution notices cannot be construed as modifying the License.

5. Submission of Contributions. Unless You explicitly state otherwise, any Contribution intentionally submitted for inclusion in the Work by You to Licensor shall be under the terms and conditions of this License, without any additional terms or conditions. Notwithstanding the above, nothing herein shall supersede or modify the terms of any separate license agreement you may have executed with Licensor regarding such Contributions.

6. Trademarks. This License does not grant permission to use the trade names, trademarks, service marks, or product names of the Licensor, except as required for reasonable and customary use in describing the origin of the Work and reproducing the content of the NOTICE file.

7. Disclaimer of Warranty. Unless required by applicable law or agreed to in writing, Licensor provides the Work (and each Contributor provides its Contributions) on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied, including, without limitation, any warranties or conditions of TITLE, NON-INFRINGEMENT, MERCHANTABILITY, or FITNESS FOR A PARTICULAR PURPOSE. You are solely responsible for determining the appropriateness of using or redistributing the Work and assume any risks associated with Your exercise of permissions under this License.

8. Limitation of Liability. In no event and under no legal theory, whether in tort (including negligence), contract, or otherwise, unless required by applicable law (such as deliberate and grossly negligent acts) or agreed to in writing, shall any Contributor be liable to You for damages, including any direct, indirect, special, incidental, or consequential damages of any character arising as a result of this License or out of the use or inability to use the Work (including but not limited to damages for loss of goodwill, work stoppage, computer failure or malfunction, or any and all other commercial damages or losses), even if such Contributor has been advised of the possibility of such damages.

9. Accepting Warranty or Additional Liability. While redistributing the Work or Derivative Works thereof, You may choose to offer, and charge a fee for, acceptance of support, warranty, indemnity, or other liability obligations and/or rights consistent with this License. However, in accepting such obligations, You may act only on Your own behalf and on Your sole responsibility, not on behalf of any other Contributor, and only if You agree to indemnify, defend, and hold each Contributor harmless for any liability incurred by, or claims asserted against, such Contributor by reason of your accepting any such warranty or additional liability.

END OF TERMS AND CONDITIONS

APPENDIX: How to apply the Apache License to your work

To apply the Apache License to your work, attach the following boilerplate notice, with the fields enclosed by brackets "[]" replaced with your own identifying information. (Don't include the brackets!) The text should be enclosed in the appropriate comment syntax for the file format. We also recommend that a file or class name and description of purpose be included on the same "printed page" as the copyright notice for easier identification within third-party archives.

Copyright [yyyy] [name of copyright owner]

Licensed under the Apache License, Version 2.0 (the "License");
you may not use this file except in compliance with the License.
You may obtain a copy of the License at

http://www.apache.org/licenses/LICENSE-2.0

Unless required by applicable law or agreed to in writing, software
distributed under the License is distributed on an "AS IS" BASIS,
WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
See the License for the specific language governing permissions and
limitations under the License."""

