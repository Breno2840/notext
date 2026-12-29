## 29/12/2026 — Reformulação visual completa do Notext
- **Arquivos modificados:** `app/src/main/java/com/breno2840/notext/MainActivity.kt`, `app/src/main/java/com/breno2840/notext/NotextTheme.kt`, `docs/RESUMO-MODIFICACOES.md`.
- **Arquivos criados:** `NotextHomeScreen.kt`, `NotextEditorScreen.kt` e `NotextFileBrowserScreen.kt`.
- Reformuladas a tela inicial, o explorador, as configurações e o editor com cartões, hierarquia visual e estados vazios mais claros.
- Adicionados modos de tema **Sistema**, **Claro** e **Escuro**, persistidos em `SharedPreferences`, cinco paletas completas com esquemas claro/escuro e suporte a cores dinâmicas Material You.
- Configurado o editor como multilinha com `singleLine = false` e `maxLines = Int.MAX_VALUE`; a preferência de quebra automática continua persistida e o modo sem quebra usa rolagem horizontal sem inserir quebras no conteúdo.
- Mantidos os acessos a pesquisa/substituição, ir para linha, abas, desfazer/refazer, assistance de edição, abertura, salvamento e codificação.
- A numeração passou a apresentar a **linha atual do cursor** em um cartão compacto, evitando compor uma lista longa e dessincronizada com a rolagem interna do `BasicTextField`.
- **Preservados:** limite de 10 MB para arquivos de texto, validação de conteúdo binário, flows SAF e demais comportamentos de edição.
- **Validação:** `assembleDebug` concluído com sucesso usando JDK 17, Gradle 8.13 e Android SDK temporários; `git diff --check` sem erros.
- **Pendências:** teste visual em aparelho/emulador para confirmar quebra automática, rolagem horizontal, alinhar a numeração completa com o scroll e validar os temas nos dois modos. O build do GitHub Actions será verificado após o push.

## 29/12/2026 — Melhorias de interface e renderização
- **Arquivos modificados:** `app/src/main/java/com/breno2840/notext/MainActivity.kt`, `docs/RESUMO-MODIFICACOES.md`.
- Refatorada a tela inicial com hierarquia visual mais clara, cartão de destaque e documentos recentes apresentados em cartões.
- Substituídas as listas de documentos recentes, arquivos, abas e toolbar por `LazyColumn` e `LazyRow`, com chaves para preservar o estado durante a rolagem.
- O realce de sintaxe deixou de ser recalculado apenas quando a seleção muda; seleção e composição continuam sincronizadas com o cursor.
- Centralizado o cálculo de linha e coluna usado pelo editor e pela barra de status.
- **Preservados:** abertura, Salvamento, codificação, abas, assistance de edição e os demais fluxos existentes.
- **Validação:** `assembleDebug` concluído com sucesso usando JDK, Gradle e Android SDK temporários; `git diff --check` sem erros. O build do GitHub Actions e o teste visual em aparelho ainda precisam ser confirmados.

## 19/12/2026 — Confirmação de saída e proteção contra arquivos incompatíveis
- **Arquivo modificado:** `app/src/main/java/com/breno2840/notext/MainActivity.kt`.
- Na tela inicial, o botão Voltar do Android agora abre uma confirmação de saída com as opções “Sair” e “Continuar usando”.
- O explorador e os fluxos de abertura passaram a rejeitar arquivos com sinais de conteúdo binário, em vez de tentar interpretá-los como texto.
- Adicionado limite de 10 MB para abertura de arquivos, com leitura limitada também no fluxo SAF para evitar carregar arquivos grandes indefinidamente.
- **Preservado:** abertura de arquivos de texto, navegação de pastas, abas e edição.
- A confirmação encerra a própria `MainActivity` somente após o usuário tocar em “Sair”; “Continuar usando” apenas fecha o diálogo.
- **Validação:** alterações enviadas para `main`; build do GitHub Actions e teste no aparelho ainda precisam ser confirmados.

## 19/12/2026 — Correção do botão Voltar do Android no explorador
- **Arquivo modificado:** `app/src/main/java/com/breno2840/notext/MainActivity.kt`.
- Adicionado tratamento do botão Voltar do sistema com `BackHandler` nas telas do explorador, configurações, sobre e licenças.
- No explorador, o botão Voltar do Android agora sobe um nível de pasta; quando já está na raiz, retorna à tela que abriu o explorador.
- A tela de origem é registrada ao abrir o explorador, evitando retornar para uma tela incorreta.
- **Preservado:** fluxo de permissões, listagem, abertura e salvamento de arquivos.
- **Validação:** correção enviada para `main`; build do GitHub Actions ainda precisa ser executado e confirmado, seguido de teste no aparelho.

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


## 19/12/2026 — Licenças de terceiros e quebra automática de linha
- **Arquivos modificados:** `app/src/main/java/com/breno2840/notext/MainActivity.kt`, `app/src/main/java/com/breno2840/notext/NotextTheme.kt`.
- Adicionada à tela Sobre uma entrada dedicada para **Licenças de terceiros**.
- Criada a tela de licenças com a relação das principais dependências identificadas no Gradle: Kotlin Standard Library, Jetpack Compose UI, Material 3, Material Icons Extended, AndroidX Activity Compose e AndroidX Lifecycle Runtime KTX.
- Incluído o texto integral da Apache License 2.0, usada pelas dependências listadas. A tela esclarece que esses avisos não definem a licença do código original do Notext.
- Adicionada a preferência **Quebra automática de linha** nas configurações do editor. A opção fica ativada por padrão e sua escolha é persistida em SharedPreferences.
- Quando desativada, o campo do editor recebe rolagem horizontal para permitir visualizar linhas longas sem inserir quebras no conteúdo salvo.
- Preservados os fluxos de edição, salvamento, codificação, abas, numeração de linhas e assistência de edição.
- **Validação:** alterações enviadas à branch `main`; compilação e testes ainda aguardando a execução do GitHub Actions. O comportamento de rolagem horizontal também precisa de confirmação prática no dispositivo.


## 19/12/2026 — Salvamento automático configurável
- **Arquivos modificados:** `app/src/main/java/com/breno2840/notext/MainActivity.kt`, `app/src/main/java/com/breno2840/notext/NotextTheme.kt`.
- Adicionada a opção **Salvar automaticamente ao digitar**, desativada por padrão e persistida nas configurações.
- Quando ativada, o Notext aguarda 1,2 segundo sem novas alterações e grava no mesmo URI do documento aberto, sem gerar arquivos extras.
- Ao enviar o app para segundo plano, tenta gravar o documento ativo quando ele já possui um destino autorizado.
- Ao alternar entre abas ou criar uma nova aba, também tenta gravar o documento anterior quando ele já possui um destino, reduzindo o risco de deixar alterações pendentes em abas inativas.
- Ao voltar para o início ou criar outra aba, tenta salvar automaticamente o documento alterado quando há um destino definido. Documentos sem destino continuam protegidos pelo aviso existente, sem criar arquivos aleatórios.
- Se a gravação falhar, o estado de alteração não é limpo e a mensagem de erro permanece disponível.
- Preservados o formato/codificação escolhidos e o fluxo de salvar como.
- **Validação:** implementação enviada para a branch `main`; build e teste em dispositivo aguardando GitHub Actions.


## 19/12/2026 — Explorador de arquivos integrado
- **Arquivo modificado:** `app/src/main/java/com/breno2840/notext/MainActivity.kt`.
- O fluxo principal de abertura passa a usar um navegador de arquivos dentro do Notext.
- Na primeira utilização, o usuário escolhe uma pasta pelo seletor seguro do Android; o aplicativo guarda a autorização persistente.
- A tela lista pastas e arquivos, coloca diretórios primeiro, permite navegar para subpastas, voltar, atualizar e escolher outra pasta.
- Ao tocar em um arquivo, seu conteúdo é aberto em uma nova aba, mantendo detecção de codificação e documentos recentes.
- Não foi solicitada a permissão ampla `MANAGE_EXTERNAL_STORAGE`; o acesso fica limitado ao diretório autorizado pelo usuário.
- **Validação:** commit enviado para `main`. Build e teste no dispositivo ainda precisam ser confirmados pelo GitHub Actions; testar especialmente provedores de documentos e navegação entre pastas.


## 19/12/2026 — Navegador local com acesso amplo ao armazenamento
- **Arquivos modificados:** `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/breno2840/notext/MainActivity.kt`.
- O explorador integrado deixa de depender de uma pasta SAF escolhida e passa a iniciar na raiz do armazenamento compartilhado.
- Android 11 (API 30) ou superior: declara e solicita `MANAGE_EXTERNAL_STORAGE` pela tela especial de acesso a todos os arquivos do próprio aplicativo.
- Android 7 a Android 10: solicita permissões tradicionais de leitura e escrita; a disponibilidade real continua sujeita ao modelo de armazenamento de cada versão.
- A listagem é feita localmente por caminhos de arquivos. O app permite entrar em pastas, voltar, atualizar, abrir documentos, reabrir recentes e salvar alterações no mesmo arquivo.
- As pastas `Android/data` e `Android/obb` são ocultadas na listagem. O sistema Android pode impor outras restrições adicionais a diretórios protegidos.
- O fluxo SAF continua disponível para abrir/salvar documentos por provedores externos, quando aplicável.
- **Privacidade:** a permissão é usada para a navegação local; não foi adicionado envio de arquivos ou conteúdo a servidores. A natureza offline não dispensa a política da Google Play sobre acesso amplo.
- **Validação:** implementação enviada para `main`; build e teste em aparelho ainda aguardando confirmação do GitHub Actions. Testar especialmente permissões em diferentes versões, abrir, editar, salvar e reabrir recentes.


## 19/12/2026 — Refinamento visual do explorador de arquivos
- **Arquivo modificado:** `app/src/main/java/com/breno2840/notext/MainActivity.kt`.
- Removido o título duplicado da pasta no conteúdo: o nome do local permanece apenas na barra superior.
- Removidos os botões circulares de atualização manual e de reinício da navegação. A listagem é carregada automaticamente ao abrir o explorador, entrar em uma pasta e voltar para a pasta anterior.
- Reformulada a lista com linhas mais limpas, ícones em superfícies tonais, metadados discretos e divisórias leves, substituindo os cartões repetidos.
- Mantidos o acesso amplo já concedido, a navegação local, a abertura em abas, a leitura dos arquivos e as restrições do Android.
- **Validação:** alteração enviada para `main`; build do GitHub Actions ainda precisa ser confirmado. A aparência e a navegação devem ser conferidas no aparelho após instalar o APK.
