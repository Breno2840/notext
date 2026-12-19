# Notext — Resumo de modificações

Este é o registro cumulativo do projeto. Atualizar este mesmo arquivo a cada alteração futura; não criar vários changelogs para as mesmas informações.

## Estado inicial registrado — 19/12/2026

- **Repositório:** `Breno2840/notext`
- **Branch de trabalho:** `main` (única branch existente no momento da verificação).
- **Estado do repositório:** público, com permissão de escrita disponível.
- **Stack identificada:** Android nativo, Kotlin + Jetpack Compose/Material 3, com Java reservado a utilitários específicos.
- **Namespace / applicationId:** `com.breno2840.notext`
- **SDK:** compile/target 36; minSdk 24; JVM 17.
- **Arquivos principais identificados:** `MainActivity.kt`, `NotextTheme.kt`, `SyntaxHighlighter.kt` e `TextFileCodec.java`.

## Direção do produto

Editor Android nativo, rápido e original para texto simples e código. QuickEdit é apenas referência funcional; não copiar telas, identidade visual, recursos gráficos ou implementação proprietária.

Diretrizes registradas no README:
- Abrir, criar, salvar e compartilhar arquivos pelo Storage Access Framework.
- Trabalhar com vários documentos.
- Pesquisa e substituição, desfazer/refazer, números de linha e ir para linha.
- Detectar codificação e permitir seleção explícita.
- Realce de sintaxe, indentação e controles de tipografia.
- Cinco paletas completas com variantes claras/escuras e suporte a cores dinâmicas Material You.
- Configurações, Sobre, créditos e licenças de terceiros.

## Funcionalidades já presentes no histórico do projeto

Com base nos commits existentes até o registro inicial:
- Atalhos de teclado para o editor e tratamento de teclas modificadoras.
- Assistência de edição configurável e barra de ferramentas para dispositivos móveis.
- Correção da ordem de operações ao abrir documentos recentes.
- Compartilhamento do texto pelo editor.
- Detecção de codificações de texto, suporte a BOM UTF-16 e seleção de codificação do documento.
- Implementação inicial do tema e do realce de sintaxe, com classes dedicadas no código-fonte.

> Esta lista registra funcionalidades indicadas pelo histórico de commits e pelos arquivos presentes; não representa uma validação funcional completa de cada fluxo.

## Histórico de alterações deste registro

### 19/12/2026 — Preparação da documentação
- Criado este arquivo para centralizar o histórico de implementação, decisões, arquivos alterados e resultados de testes.
- Nenhuma funcionalidade do aplicativo foi modificada nesta etapa.
- Branch mantida: `main`.

## Regras para próximas alterações

Em cada nova etapa, acrescentar neste arquivo:
1. Data e objetivo da alteração.
2. Arquivos criados, modificados ou removidos.
3. Comportamentos implementados e correções realizadas.
4. O que foi preservado ou deliberadamente não alterado.
5. Testes/build executados e resultado real. Se não forem executados, registrar isso explicitamente.
6. Pendências conhecidas e próximo passo.

Não afirmar que algo foi testado sem executar a validação correspondente. Continuar trabalhando na branch `main`, sem criar outra branch, salvo pedido explícito do usuário.


## 19/12/2026 — Primeira geração do APK e publicação do artefato
- A primeira execução compilou o projeto, mas não publicou o APK como artefato baixável.
- **Arquivo modificado:** `.github/workflows/android.yml`.
- Adicionada a etapa `Upload debug APK`, usando `actions/upload-artifact@v4`.
- Nome do artefato: `notext-debug-apk`; caminho publicado: `app/build/outputs/apk/debug/*.apk`; retenção: 7 dias.
- A etapa falha explicitamente se nenhum APK for encontrado (`if-no-files-found: error`).
- A alteração foi commitada na branch `main`; esse commit dispara uma nova execução para gerar e publicar o APK.
- **Validação do novo fluxo:** aguardando a execução; ainda não há artefato confirmado para download.

## 19/12/2026 — Retenção do artefato ajustada
- **Arquivo modificado:** `.github/workflows/android.yml`.
- Reduzido `retention-days` do APK de depuração de 7 para **1 dia**.
- O artefato continua sendo publicado como `notext-debug-apk` após a compilação.
- Branch mantida: `main`.
